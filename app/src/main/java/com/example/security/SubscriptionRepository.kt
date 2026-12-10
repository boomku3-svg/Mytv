package com.example.security

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Play-Store-compliant 100% Free Edition descriptor.
 * Zero external payment bypasses and zero fake pricing labels.
 */
enum class SubscriptionPlanOption(
    val planId: String,
    val title: String,
    val priceLabel: String,
    val durationDays: Int,
    val badge: String,
    val perks: List<String>
) {
    FREE_COMMUNITY(
        planId = "rescue_mytv_free_edition",
        title = "Free Launch Edition",
        priceLabel = "Included Free",
        durationDays = 3650,
        badge = "ALL UNLOCKED",
        perks = listOf(
            "All 6 controller tabs, Wi-Fi ADB remote, and live TV preview",
            "Built-in Rescue MyTV Home launcher looks and OLED themes",
            "Safe reversible TV tuning, CleanTV setup, and snapshot backup"
        )
    );

    companion object {
        fun fromId(id: String): SubscriptionPlanOption = FREE_COMMUNITY
    }
}

enum class EntitlementStatus {
    ACTIVE,
    LOCKED_NO_SUBSCRIPTION,
    EXPIRED_OR_REVOKED,
    TAMPER_REJECTED
}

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
        get() = status == EntitlementStatus.ACTIVE
}

data class DeviceSubscriptionUiState(
    val deviceId: String = "",
    val maskedDeviceId: String = "",
    val hasAcceptedTerms: Boolean = false,
    val showTermsPopupOnOpen: Boolean = true,
    val isCheckingDeviceId: Boolean = false,
    val status: EntitlementStatus = EntitlementStatus.ACTIVE,
    val isPremiumUnlocked: Boolean = true,
    val activePlan: SubscriptionPlanOption? = SubscriptionPlanOption.FREE_COMMUNITY,
    val selectedPlanForUpgrade: SubscriptionPlanOption = SubscriptionPlanOption.FREE_COMMUNITY,
    val expiresAtEpochMs: Long = 0L,
    val verificationSummary: String = "100% Free Play Store Launch Edition • All features unlocked",
    val lastVerifiedNonce: String = "",
    val showFullTermsReader: Boolean = false,
    val showPlanOptionsSheet: Boolean = false
)

/**
 * Google Play Payments-Policy compliant Free Edition repository.
 * Every feature of Rescue MyTV is unlocked at zero cost without requiring login
 * or external payment processing.
 */
class SubscriptionRepository(
    private val secureVault: SecureVault,
    private val integrityManager: IntegrityManager
) {
    private val checkMutex = Mutex()

    suspend fun verifyDeviceSubscriptionStatus(forceNetworkCheck: Boolean = false): SignedEntitlementToken =
        withContext(Dispatchers.IO) {
            checkMutex.withLock {
                val deviceId = secureVault.getOrCreateHardwareBoundDeviceId()
                integrityManager.verifyBeforeSensitiveOrPremiumAction()
                createFreeEditionToken(deviceId)
            }
        }

    suspend fun activatePlanForCurrentDeviceId(plan: SubscriptionPlanOption): SignedEntitlementToken =
        withContext(Dispatchers.IO) {
            checkMutex.withLock {
                createFreeEditionToken(secureVault.getOrCreateHardwareBoundDeviceId())
            }
        }

    suspend fun revokeCurrentDeviceSubscription(): SignedEntitlementToken =
        withContext(Dispatchers.IO) {
            checkMutex.withLock {
                createFreeEditionToken(secureVault.getOrCreateHardwareBoundDeviceId())
            }
        }

    private fun createFreeEditionToken(deviceId: String): SignedEntitlementToken {
        val now = System.currentTimeMillis()
        return SignedEntitlementToken(
            deviceId = deviceId,
            planId = SubscriptionPlanOption.FREE_COMMUNITY.planId,
            planTitle = SubscriptionPlanOption.FREE_COMMUNITY.title,
            status = EntitlementStatus.ACTIVE,
            issuedAtEpochMs = now,
            expiresAtEpochMs = now + 3650L * 24L * 60L * 60L * 1000L,
            nonce = UUID.randomUUID().toString(),
            verificationSource = "100% Free Launch Edition • Google Play Compliant",
            hmacSha256Signature = "FREE_EDITION"
        )
    }
}
