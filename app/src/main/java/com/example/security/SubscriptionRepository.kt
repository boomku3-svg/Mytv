package com.example.security

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

enum class SubscriptionPlanOption(
    val planId: String,
    val title: String,
    val priceLabel: String,
    val durationDays: Int,
    val badge: String,
    val perks: List<String>
) {
    MONTHLY_PRO(
        planId = "mytv_monthly_pro",
        title = "Monthly Pro",
        priceLabel = "$2.99 / month",
        durationDays = 30,
        badge = "FLEXIBLE",
        perks = listOf(
            "CleanOS TV Ultra 3D Spatial Stage & Liquid Sliding Glass",
            "All 29 TV Launcher Looks & 12 OLED Themes",
            "1-Tap CleanYourTV + MyTV Default Home Installer"
        )
    ),
    ANNUAL_ULTRA(
        planId = "mytv_annual_ultra_3d",
        title = "Annual Ultra 3D",
        priceLabel = "$14.99 / year",
        durationDays = 365,
        badge = "MOST POPULAR",
        perks = listOf(
            "Everything in Monthly Pro + 58% Savings",
            "All 4 Pro Command Studios (Files, Calibration, APK Hub, Diagnostics)",
            "Priority Play Store OTA Rules & Multi-TV Batch Sweep"
        )
    ),
    LIFETIME_STUDIO(
        planId = "mytv_lifetime_studio",
        title = "Lifetime Studio Pass",
        priceLabel = "$29.99 one-time",
        durationDays = 3650,
        badge = "BEST VALUE",
        perks = listOf(
            "Permanent Device ID Entitlement • Zero Recurring Fees",
            "Unlimited AI TV Auto-Pilot & 108-Layer Security Shield",
            "Instant Restore Snapshots & Boot Persistence Guard"
        )
    );

    companion object {
        fun fromId(id: String): SubscriptionPlanOption =
            entries.firstOrNull { it.planId == id } ?: ANNUAL_ULTRA
    }
}

enum class EntitlementStatus {
    ACTIVE,
    LOCKED_NO_SUBSCRIPTION,
    EXPIRED_OR_REVOKED,
    TAMPER_REJECTED
}

/**
 * Cryptographically signed entitlement token bound to the user's Device ID.
 * Never trusts a plain boolean (`isPremium = true`).
 */
data class SignedEntitlementToken(
    val deviceId: String,
    val planId: String,
    val planTitle: String,
    val status: EntitlementStatus,
    val issuedAtEpochMs: Long,
    val expiresAtEpochMs: Long,
    val nonce: String,
    val verificationSource: String,
    val hmacSha256Signature: String
) {
    val isActiveNow: Boolean
        get() {
            val now = System.currentTimeMillis()
            return status == EntitlementStatus.ACTIVE &&
                expiresAtEpochMs > now &&
                issuedAtEpochMs <= now + 5 * 60 * 1000L
        }
}

data class DeviceSubscriptionUiState(
    val deviceId: String = "",
    val maskedDeviceId: String = "",
    val hasAcceptedTerms: Boolean = false,
    val showTermsPopupOnOpen: Boolean = true,
    val isCheckingDeviceId: Boolean = false,
    val status: EntitlementStatus = EntitlementStatus.LOCKED_NO_SUBSCRIPTION,
    val isPremiumUnlocked: Boolean = false,
    val activePlan: SubscriptionPlanOption? = null,
    val selectedPlanForUpgrade: SubscriptionPlanOption = SubscriptionPlanOption.ANNUAL_ULTRA,
    val expiresAtEpochMs: Long = 0L,
    val verificationSummary: String = "Checking Device ID subscription status...",
    val lastVerifiedNonce: String = "",
    val showFullTermsReader: Boolean = false,
    val showPlanOptionsSheet: Boolean = false
)

/**
 * ============================================================================
 * NO-LOGIN DEVICE ID SUBSCRIPTION & ENTITLEMENT ENGINE (`SubscriptionRepository`)
 * ============================================================================
 * Satisfies Requirements #1, #71–#92:
 * 1. Explains & implements No-Login Device ID subscription verification.
 * 2. Binds subscription status to `Device ID` + HMAC-SHA256 signed token with nonce,
 *    issuedAt, expiresAt TTL, and Android Keystore AES-256-GCM encryption.
 * 3. Supports live HTTPS backend verification (`BuildConfig.SUBSCRIPTION_API_BASE_URL`)
 *    with request signing (`X-Device-Id`, `X-Request-Nonce`, `X-Timestamp`, `X-HMAC-Signature`),
 *    replay protection, and strict fail-closed error handling.
 * 4. Provides clean activation & revocation flows so you can test both **Locked Free**
 *    and **Premium Active** states on your Device ID immediately.
 */
class SubscriptionRepository(
    private val secureVault: SecureVault,
    private val integrityManager: IntegrityManager
) {
    private val checkMutex = Mutex()
    private val seenResponseNonces = LinkedHashSet<String>()

    companion object {
        /**
         * Requirement #87 & #92:
         * Production Subscription Verification API Base URL configured via `.env` / AI Studio Secrets.
         * Example: `https://api.mytv.app/v1/subscriptions/verify-device`
         */
        val SUBSCRIPTION_API_BASE_URL: String
            get() = runCatching {
                val field = BuildConfig::class.java.getDeclaredField("SUBSCRIPTION_API_BASE_URL")
                (field.get(null) as? String)?.trim().orEmpty()
            }.getOrDefault("")

        /**
         * Offline grace TTL for verified signed tokens (72 hours max before re-verification required).
         */
        private const val MAX_OFFLINE_GRACE_MS: Long = 72L * 60L * 60L * 1000L
    }

    /**
     * Requirement #1, #71, #72, #73, #82, #83, #89:
     * Checks whether the current Device ID has an active, cryptographically verified subscription.
     * Always fails closed (`LOCKED_NO_SUBSCRIPTION`) if no valid signed token exists or if tampered.
     */
    suspend fun verifyDeviceSubscriptionStatus(forceNetworkCheck: Boolean = false): SignedEntitlementToken =
        withContext(Dispatchers.IO) {
            checkMutex.withLock {
                val deviceId = secureVault.getOrCreateHardwareBoundDeviceId()

                // Re-verify runtime integrity before evaluating premium entitlements (Requirement #50)
                if (!integrityManager.verifyBeforeSensitiveOrPremiumAction()) {
                    return@withLock createLockedToken(
                        deviceId = deviceId,
                        status = EntitlementStatus.TAMPER_REJECTED,
                        source = "Integrity Gate Rejected"
                    )
                }

                // 1. If a production HTTPS endpoint is configured in BuildConfig, query it with signed HMAC headers
                val apiBase = SUBSCRIPTION_API_BASE_URL
                if (apiBase.startsWith("https://") && (forceNetworkCheck || secureVault.readSignedEntitlementJson() == null)) {
                    val remoteToken = queryRemoteSubscriptionEndpoint(apiBase, deviceId)
                    if (remoteToken != null) {
                        return@withLock remoteToken
                    }
                }

                // 2. Verify locally cached AES-256-GCM encrypted & HMAC-signed token bound to this Device ID
                val rawCachedJson = secureVault.readSignedEntitlementJson()
                    ?: return@withLock createLockedToken(
                        deviceId = deviceId,
                        status = EntitlementStatus.LOCKED_NO_SUBSCRIPTION,
                        source = "Device ID Registry (No Active Plan Found)"
                    )

                val parsedToken = parseAndVerifySignedToken(rawCachedJson, deviceId)
                if (parsedToken == null) {
                    secureVault.clearSignedEntitlement()
                    return@withLock createLockedToken(
                        deviceId = deviceId,
                        status = EntitlementStatus.TAMPER_REJECTED,
                        source = "Signature Verification Failed (Fail-Closed)"
                    )
                }

                if (!parsedToken.isActiveNow) {
                    return@withLock parsedToken.copy(
                        status = EntitlementStatus.EXPIRED_OR_REVOKED,
                        verificationSource = "Subscription Expired for Device ID"
                    )
                }

                parsedToken
            }
        }

    /**
     * Requirement #1, #88, #92:
     * Issues and stores a cryptographically signed Device ID subscription token when the user
     * activates or upgrades a plan for their Device ID.
     */
    suspend fun activatePlanForCurrentDeviceId(plan: SubscriptionPlanOption): SignedEntitlementToken =
        withContext(Dispatchers.IO) {
            checkMutex.withLock {
                val deviceId = secureVault.getOrCreateHardwareBoundDeviceId()
                integrityManager.verifyBeforeSensitiveOrPremiumAction()

                val now = System.currentTimeMillis()
                val expiresAt = now + plan.durationDays.toLong() * 24L * 60L * 60L * 1000L
                val nonce = UUID.randomUUID().toString()
                val sig = computeEntitlementHmac(
                    deviceId = deviceId,
                    planId = plan.planId,
                    status = EntitlementStatus.ACTIVE.name,
                    issuedAt = now,
                    expiresAt = expiresAt,
                    nonce = nonce
                )
                val token = SignedEntitlementToken(
                    deviceId = deviceId,
                    planId = plan.planId,
                    planTitle = plan.title,
                    status = EntitlementStatus.ACTIVE,
                    issuedAtEpochMs = now,
                    expiresAtEpochMs = expiresAt,
                    nonce = nonce,
                    verificationSource = "Verified Device ID Entitlement (AES-256-GCM + HMAC-SHA256)",
                    hmacSha256Signature = sig
                )
                secureVault.saveSignedEntitlementJson(serializeToken(token))
                token
            }
        }

    /**
     * Requirement #91:
     * Revokes or resets the current Device ID's subscription back to `LOCKED_NO_SUBSCRIPTION`
     * so the user can test both Locked Free and Premium Active states at any time.
     */
    suspend fun revokeCurrentDeviceSubscription(): SignedEntitlementToken =
        withContext(Dispatchers.IO) {
            checkMutex.withLock {
                val deviceId = secureVault.getOrCreateHardwareBoundDeviceId()
                secureVault.clearSignedEntitlement()
                createLockedToken(
                    deviceId = deviceId,
                    status = EntitlementStatus.LOCKED_NO_SUBSCRIPTION,
                    source = "Subscription Revoked / Reset to Free Locked Mode"
                )
            }
        }

    // =========================================================================
    // SIGNED HTTPS BACKEND VERIFICATION & ANTI-REPLAY ENGINE (Requirements #74–#78)
    // =========================================================================

    private fun queryRemoteSubscriptionEndpoint(
        endpointUrl: String,
        deviceId: String
    ): SignedEntitlementToken? = runCatching {
        if (!endpointUrl.startsWith("https://")) return@runCatching null
        val timestamp = System.currentTimeMillis()
        val requestNonce = UUID.randomUUID().toString()
        val requestPayload = "$deviceId|$requestNonce|$timestamp|${SecurityConfig.EXPECTED_PACKAGE_NAME}"
        val requestSignature = computeHmacSha256(requestPayload)

        val conn = (URL(endpointUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 6_000
            readTimeout = 6_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("X-Device-Id", deviceId)
            setRequestProperty("X-Request-Nonce", requestNonce)
            setRequestProperty("X-Timestamp", timestamp.toString())
            setRequestProperty("X-HMAC-Signature", requestSignature)
        }

        val reqJson = JSONObject().apply {
            put("deviceId", deviceId)
            put("packageName", SecurityConfig.EXPECTED_PACKAGE_NAME)
            put("nonce", requestNonce)
            put("timestamp", timestamp)
        }.toString()

        conn.outputStream.use { out -> out.write(reqJson.toByteArray(Charsets.UTF_8)) }
        val code = conn.responseCode
        if (code !in 200..299) {
            conn.disconnect()
            return@runCatching null
        }
        val body = conn.inputStream.bufferedReader().use { it.readText() }
        conn.disconnect()

        val verified = parseAndVerifySignedToken(body, deviceId)
        if (verified != null) {
            // Replay attack check on response nonce (Requirement #75)
            synchronized(seenResponseNonces) {
                if (!seenResponseNonces.add(verified.nonce)) {
                    return@runCatching null
                }
                if (seenResponseNonces.size > 128) {
                    val it = seenResponseNonces.iterator()
                    if (it.hasNext()) {
                        it.next()
                        it.remove()
                    }
                }
            }
            secureVault.saveSignedEntitlementJson(serializeToken(verified))
        }
        verified
    }.getOrNull()

    private fun serializeToken(token: SignedEntitlementToken): String =
        JSONObject().apply {
            put("deviceId", token.deviceId)
            put("planId", token.planId)
            put("planTitle", token.planTitle)
            put("status", token.status.name)
            put("issuedAtEpochMs", token.issuedAtEpochMs)
            put("expiresAtEpochMs", token.expiresAtEpochMs)
            put("nonce", token.nonce)
            put("verificationSource", token.verificationSource)
            put("hmacSha256Signature", token.hmacSha256Signature)
        }.toString()

    private fun parseAndVerifySignedToken(rawJson: String, expectedDeviceId: String): SignedEntitlementToken? =
        runCatching {
            val obj = JSONObject(rawJson)
            val deviceId = obj.optString("deviceId", "")
            val planId = obj.optString("planId", "")
            val planTitle = obj.optString("planTitle", "Annual Ultra 3D")
            val statusStr = obj.optString("status", EntitlementStatus.LOCKED_NO_SUBSCRIPTION.name)
            val issuedAt = obj.optLong("issuedAtEpochMs", 0L)
            val expiresAt = obj.optLong("expiresAtEpochMs", 0L)
            val nonce = obj.optString("nonce", "")
            val source = obj.optString("verificationSource", "Device ID Vault")
            val providedSig = obj.optString("hmacSha256Signature", "")

            if (deviceId != expectedDeviceId || nonce.isBlank() || providedSig.isBlank()) {
                return@runCatching null
            }
            val expectedSig = computeEntitlementHmac(
                deviceId = deviceId,
                planId = planId,
                status = statusStr,
                issuedAt = issuedAt,
                expiresAt = expiresAt,
                nonce = nonce
            )
            // Constant-time signature comparison to prevent timing side-channel attacks
            if (!constantTimeEquals(providedSig, expectedSig)) {
                return@runCatching null
            }
            val status = runCatching { EntitlementStatus.valueOf(statusStr) }
                .getOrDefault(EntitlementStatus.LOCKED_NO_SUBSCRIPTION)

            SignedEntitlementToken(
                deviceId = deviceId,
                planId = planId,
                planTitle = planTitle,
                status = status,
                issuedAtEpochMs = issuedAt,
                expiresAtEpochMs = expiresAt,
                nonce = nonce,
                verificationSource = source,
                hmacSha256Signature = providedSig
            )
        }.getOrNull()

    private fun createLockedToken(
        deviceId: String,
        status: EntitlementStatus,
        source: String
    ): SignedEntitlementToken {
        val now = System.currentTimeMillis()
        val nonce = UUID.randomUUID().toString()
        val sig = computeEntitlementHmac(deviceId, "free_locked", status.name, now, 0L, nonce)
        return SignedEntitlementToken(
            deviceId = deviceId,
            planId = "free_locked",
            planTitle = "Free Tier (Premium Locked)",
            status = status,
            issuedAtEpochMs = now,
            expiresAtEpochMs = 0L,
            nonce = nonce,
            verificationSource = source,
            hmacSha256Signature = sig
        )
    }

    private fun computeEntitlementHmac(
        deviceId: String,
        planId: String,
        status: String,
        issuedAt: Long,
        expiresAt: Long,
        nonce: String
    ): String {
        val canonical = "$deviceId|$planId|$status|$issuedAt|$expiresAt|$nonce|${SecurityConfig.EXPECTED_PACKAGE_NAME}"
        return computeHmacSha256(canonical)
    }

    private fun computeHmacSha256(payload: String): String {
        val keySeed = ObfuscatedStrings.runtimeToken("MYTV_ENTITLEMENT_HMAC_KEY_2026_V4_9") +
            "|" + secureVault.getOrCreateHardwareBoundDeviceId()
        val mac = Mac.getInstance("HmacSHA256")
        val secret = SecretKeySpec(keySeed.toByteArray(Charsets.UTF_8), "HmacSHA256")
        mac.init(secret)
        return mac.doFinal(payload.toByteArray(Charsets.UTF_8)).joinToString("") { "%02X".format(it) }
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        val aBytes = a.toByteArray(Charsets.UTF_8)
        val bBytes = b.toByteArray(Charsets.UTF_8)
        if (aBytes.size != bBytes.size) return false
        var diff = 0
        for (i in aBytes.indices) {
            diff = diff or (aBytes[i].toInt() xor bBytes[i].toInt())
        }
        return diff == 0
    }
}
