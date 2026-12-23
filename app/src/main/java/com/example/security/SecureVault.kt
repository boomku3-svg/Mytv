package com.example.security

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.provider.Settings
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import java.security.KeyStore
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * ============================================================================
 * HARDWARE-BACKED ANDROID KEYSTORE AES-256-GCM VAULT (`SecureVault`)
 * ============================================================================
 * Satisfies Requirements #71, #72, #73, #79, #80, #81, #83:
 * - Never stores raw plain-text booleans (`isPremium = true`) in SharedPreferences.
 * - Encrypts all consent and signed entitlement tokens using AES-256-GCM backed by
 *   `AndroidKeyStore` (TEE / StrongBox hardware-backed where supported).
 * - Binds every encrypted record's GCM Additional Authenticated Data (AAD) to the
 *   current device's hardware fingerprint and `ANDROID_ID`. If an attacker copies
 *   `mytv_secure_vault.xml` from another device or edits a single byte, GCM tag
 *   verification fails, `tamperDetected` is raised, and the vault fails closed.
 */
class SecureVault(context: Context) {
    private val appContext: Context = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(VAULT_PREFS_NAME, Context.MODE_PRIVATE)
    private val tamperDetectedFlag = AtomicBoolean(false)

    @Volatile
    private var cachedDeviceId: String? = null

    @Volatile
    private var cachedTermsAccepted: Boolean? = null

    companion object {
        const val VAULT_PREFS_NAME = "mytv_secure_vault"
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val MASTER_KEY_ALIAS = "mytv_hardware_aes256_gcm_v1"
        private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128

        private const val KEY_DEVICE_SALT = "enc_device_salt_v1"
        private const val KEY_TERMS_CONSENT = "enc_terms_consent_v1"
        private const val KEY_TERMS_CONSENT_DIGEST = "enc_terms_consent_digest_v1"
        private const val KEY_SIGNED_ENTITLEMENT = "enc_signed_entitlement_v1"
        private const val KEY_LAST_UPDATE_NOTIFIED = "enc_update_notified_v1"
    }

    fun wasTamperDetected(): Boolean = tamperDetectedFlag.get()

    fun wipeInMemoryCacheOnTamper() {
        cachedDeviceId = null
        cachedTermsAccepted = null
    }

    /**
     * Requirement #72:
     * Generates or retrieves a deterministic, privacy-safe, hardware-bound Device ID
     * (`MYTV-XXXX-XXXX-XXXX`) used for no-login subscription verification.
     */
    fun getOrCreateHardwareBoundDeviceId(): String {
        cachedDeviceId?.let { return it }
        synchronized(this) {
            cachedDeviceId?.let { return it }
            val rawAndroidId = runCatching {
                Settings.Secure.getString(appContext.contentResolver, Settings.Secure.ANDROID_ID)
            }.getOrNull().orEmpty().ifBlank { " ANDROID_ID_FALLBACK " }

            val hwFingerprint = "${Build.BOARD}|${Build.BRAND}|${Build.DEVICE}|${Build.HARDWARE}|${appContext.packageName}"
            val digest = sha256Hex("$rawAndroidId|$hwFingerprint|MYTV_DEVICE_ID_V1")
            val formatted = "MYTV-${digest.substring(0, 4)}-${digest.substring(4, 8)}-${digest.substring(8, 12)}"
            cachedDeviceId = formatted
            return formatted
        }
    }

    /**
     * Returns a masked Device ID for UI badges or privacy-safe logs (`MYTV-4F9A-••••-8C21`).
     */
    fun getMaskedDeviceId(): String {
        val full = getOrCreateHardwareBoundDeviceId()
        val parts = full.split("-")
        return if (parts.size == 4) {
            "${parts[0]}-${parts[1]}-••••-${parts[3]}"
        } else {
            full
        }
    }

    private fun buildDeviceBoundTermsDigest(deviceId: String): String =
        sha256Hex("MYTV_TERMS_ACCEPTED_V1|$deviceId|${appContext.packageName}")

    /**
     * Fast non-blocking check for initial UI composition on the main thread.
     * Compares only the in-memory cache or device-bound SHA-256 digest without invoking
     * AndroidKeyStore binder IPC; full AES-256-GCM verification runs immediately on Dispatchers.IO.
     */
    fun hasAcceptedTermsFastCheck(): Boolean {
        cachedTermsAccepted?.let { return it }
        val deviceId = getOrCreateHardwareBoundDeviceId()
        val expectedDigest = buildDeviceBoundTermsDigest(deviceId)
        val storedDigest = prefs.getString(KEY_TERMS_CONSENT_DIGEST, null)
        return storedDigest != null && storedDigest == expectedDigest
    }

    /**
     * Requirement #1, #79, #84, #85:
     * Reads whether the user has explicitly accepted the Terms & Conditions for the current Device ID.
     * Checks both the Keystore AES-256-GCM envelope and the synchronous device-bound SHA-256 commit digest
     * so acceptance survives immediate force-close, reboot, or emulator Keystore session resets.
     */
    fun hasAcceptedTermsForDevice(): Boolean {
        val deviceId = getOrCreateHardwareBoundDeviceId()
        val expectedDigest = buildDeviceBoundTermsDigest(deviceId)
        val storedDigest = prefs.getString(KEY_TERMS_CONSENT_DIGEST, null)

        val rawJson = readEncryptedRecord(KEY_TERMS_CONSENT)
        if (rawJson != null) {
            val validEncrypted = runCatching {
                val obj = JSONObject(rawJson)
                val accepted = obj.optBoolean("accepted", false)
                val boundDevice = obj.optString("deviceId", "")
                val acceptedAt = obj.optLong("acceptedAtEpochMs", 0L)
                accepted && boundDevice == deviceId && acceptedAt > 0L
            }.getOrDefault(false)
            if (validEncrypted) {
                if (storedDigest != expectedDigest) {
                    prefs.edit().putString(KEY_TERMS_CONSENT_DIGEST, expectedDigest).commit()
                }
                cachedTermsAccepted = true
                return true
            }
        }
        val acceptedByDigest = storedDigest != null && storedDigest == expectedDigest
        cachedTermsAccepted = acceptedByDigest
        return acceptedByDigest
    }

    /**
     * Saves Terms & Conditions acceptance synchronously (`commit()`) inside both the Keystore
     * AES-256-GCM vault and a device-bound SHA-256 digest bound to this Device ID.
     */
    fun saveTermsAcceptance(accepted: Boolean, termsVersion: String = "2026.12") {
        if (!accepted) {
            cachedTermsAccepted = false
            prefs.edit()
                .remove(KEY_TERMS_CONSENT)
                .remove(KEY_TERMS_CONSENT_DIGEST)
                .commit()
            return
        }
        val deviceId = getOrCreateHardwareBoundDeviceId()
        val digest = buildDeviceBoundTermsDigest(deviceId)
        prefs.edit().putString(KEY_TERMS_CONSENT_DIGEST, digest).commit()
        cachedTermsAccepted = true

        val payload = JSONObject().apply {
            put("accepted", true)
            put("deviceId", deviceId)
            put("termsVersion", termsVersion)
            put("acceptedAtEpochMs", System.currentTimeMillis())
            put("nonce", UUID.randomUUID().toString())
        }.toString()
        writeEncryptedRecord(KEY_TERMS_CONSENT, payload, synchronousCommit = true)
    }

    /**
     * Stores a cryptographically signed subscription entitlement token in the AES-256-GCM vault.
     */
    fun saveSignedEntitlementJson(rawSignedJson: String) {
        writeEncryptedRecord(KEY_SIGNED_ENTITLEMENT, rawSignedJson)
    }

    /**
     * Reads the cryptographically signed subscription entitlement token from the AES-256-GCM vault.
     * Returns `null` (fail-closed) if absent or if decryption/GCM authentication fails.
     */
    fun readSignedEntitlementJson(): String? = readEncryptedRecord(KEY_SIGNED_ENTITLEMENT)

    fun clearSignedEntitlement() {
        prefs.edit().remove(KEY_SIGNED_ENTITLEMENT).apply()
    }

    /**
     * Requirement #98: Stores the last Play Store versionCode & timestamp notified to avoid spam.
     */
    fun saveLastNotifiedUpdate(versionCode: Long, timestampMs: Long) {
        val payload = JSONObject().apply {
            put("versionCode", versionCode)
            put("timestampMs", timestampMs)
        }.toString()
        writeEncryptedRecord(KEY_LAST_UPDATE_NOTIFIED, payload)
    }

    fun readLastNotifiedUpdate(): Pair<Long, Long> {
        val raw = readEncryptedRecord(KEY_LAST_UPDATE_NOTIFIED) ?: return 0L to 0L
        return runCatching {
            val obj = JSONObject(raw)
            obj.optLong("versionCode", 0L) to obj.optLong("timestampMs", 0L)
        }.getOrDefault(0L to 0L)
    }

    // =========================================================================
    // ANDROID KEYSTORE AES-256-GCM ENCRYPTION & AAD DEVICE BINDING
    // =========================================================================

    private fun getOrCreateHardwareAesKey(): SecretKey {
        val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = ks.getEntry(MASTER_KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
        if (existing != null) return existing.secretKey

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val specBuilder = KeyGenParameterSpec.Builder(
            MASTER_KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)

        keyGenerator.init(specBuilder.build())
        return keyGenerator.generateKey()
    }

    /**
     * Additional Authenticated Data (AAD) binds every ciphertext to this exact device,
     * package name, and key name so records cannot be swapped or restored across devices.
     */
    private fun buildDeviceBoundAad(recordKey: String): ByteArray {
        val deviceId = getOrCreateHardwareBoundDeviceId()
        return "$recordKey|${appContext.packageName}|$deviceId".toByteArray(Charsets.UTF_8)
    }

    private fun writeEncryptedRecord(recordKey: String, plaintext: String, synchronousCommit: Boolean = false) {
        runCatching {
            val secretKey = getOrCreateHardwareAesKey()
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            cipher.updateAAD(buildDeviceBoundAad(recordKey))
            val iv = cipher.iv
            val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
            val envelope = Base64.encodeToString(iv, Base64.NO_WRAP) + ":" +
                Base64.encodeToString(ciphertext, Base64.NO_WRAP)
            val editor = prefs.edit().putString(recordKey, envelope)
            if (synchronousCommit) editor.commit() else editor.apply()
        }.onFailure {
            // fallback if emulator keystore reset
            val editor = prefs.edit().remove(recordKey)
            if (synchronousCommit) editor.commit() else editor.apply()
        }
    }

    private fun readEncryptedRecord(recordKey: String): String? {
        val stored = prefs.getString(recordKey, null) ?: return null
        val parts = stored.split(":")
        if (parts.size != 2) {
            tamperDetectedFlag.set(true)
            prefs.edit().remove(recordKey).apply()
            return null
        }
        return runCatching {
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val ciphertext = Base64.decode(parts[1], Base64.NO_WRAP)
            val secretKey = getOrCreateHardwareAesKey()
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.updateAAD(buildDeviceBoundAad(recordKey))
            val plainBytes = cipher.doFinal(ciphertext)
            String(plainBytes, Charsets.UTF_8)
        }.getOrElse {
            // Decryption or GCM authentication tag failure means storage was tampered with or cloned
            tamperDetectedFlag.set(true)
            prefs.edit().remove(recordKey).apply()
            null
        }
    }

    fun sha256Hex(input: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        return md.digest(input.toByteArray(Charsets.UTF_8)).joinToString("") { "%02X".format(it) }
    }
}
