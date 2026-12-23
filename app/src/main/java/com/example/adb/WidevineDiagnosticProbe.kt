package com.example.adb

import android.media.MediaDrm
import android.media.UnsupportedSchemeException
import android.os.Build
import androidx.compose.runtime.Immutable
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class WidevineSecurityLevel(val shortCode: String, val label: String) {
    L1("L1", "Widevine L1 (Hardware TEE)"),
    L2("L2", "Widevine L2 (Partial Hardware)"),
    L3("L3", "Widevine L3 (Software Only)"),
    UNAVAILABLE("N/A", "Widevine Unavailable"),
    UNKNOWN("?", "Level Unknown / Restricted")
}

enum class WidevineScanSource(val label: String) {
    ADB_TV("Connected TV (ADB)"),
    LOCAL_DEVICE("This Device (Local)")
}

@Immutable
data class StreamingCapabilityItem(
    val appName: String,
    val protectionType: String,
    val maxResolution: String,
    val note: String,
    val isCappedByL3: Boolean
)

@Immutable
data class WidevineDiagnosticReport(
    val scanSource: WidevineScanSource,
    val securityLevel: WidevineSecurityLevel,
    val vendor: String = "Unknown",
    val version: String = "Unknown",
    val systemId: String = "Unknown",
    val maxHdcpLevel: String = "Unknown",
    val currentHdcpLevel: String = "Unknown",
    val maxNumberOfSessions: String = "Unknown",
    val drmServiceStatus: String = "Unknown",
    val drmHalAndLibStatus: String = "Unknown",
    val verifiedBootState: String = "Restricted / Unknown",
    val bootloaderLockState: String = "Restricted / Unknown",
    val buildTags: String = "Unknown",
    val firstApiLevel: String = "Unknown",
    val deviceLabel: String = "",
    val scannedAtLabel: String = "",
    val rawExcerpt: String = "",
    val capabilities: List<StreamingCapabilityItem> = emptyList()
) {
    val summaryLabel: String
        get() = when (securityLevel) {
            WidevineSecurityLevel.L1 -> "Widevine L1 (Full HD / 4K Capable)"
            WidevineSecurityLevel.L2 -> "Widevine L2 (Limited Hardware DRM)"
            WidevineSecurityLevel.L3 -> "Widevine L3 (SD DRM Only)"
            WidevineSecurityLevel.UNAVAILABLE -> "Widevine DRM Unavailable"
            WidevineSecurityLevel.UNKNOWN -> "Widevine Level Restricted / Unknown"
        }

    fun toPlainTextSummary(): String = buildString {
        appendLine("Rescue MyTV - Widevine DRM Diagnostic Report")
        appendLine("Scan Source: ${scanSource.label}")
        if (deviceLabel.isNotBlank()) appendLine("Device: $deviceLabel")
        if (scannedAtLabel.isNotBlank()) appendLine("Scanned At: $scannedAtLabel")
        appendLine("Security Level: ${securityLevel.label}")
        appendLine("Vendor: $vendor")
        appendLine("Version: $version")
        appendLine("System ID: $systemId")
        appendLine("HDCP Max / Current: $maxHdcpLevel / $currentHdcpLevel")
        appendLine("Max DRM Sessions: $maxNumberOfSessions")
        appendLine("DRM Service: $drmServiceStatus")
        appendLine("TEE / HAL Library: $drmHalAndLibStatus")
        appendLine("Verified Boot: $verifiedBootState")
        appendLine("Bootloader Lock: $bootloaderLockState")
        appendLine("Build Tags: $buildTags")
        appendLine("First API Level: $firstApiLevel")
        if (capabilities.isNotEmpty()) {
            appendLine("Playback Expectations:")
            for (cap in capabilities) {
                appendLine("- ${cap.appName}: ${cap.maxResolution} (${cap.protectionType})")
            }
        }
        if (securityLevel == WidevineSecurityLevel.L3) {
            appendLine("Note: Factory Widevine L3 lacks hardware TEE provisioning and cannot be converted to L1 via software or ADB.")
        }
    }.trim()
}

/**
 * Read-only Widevine DRM diagnostic utility supporting both:
 * 1) Local Android MediaDrm API inspection on the device running Rescue MyTV.
 * 2) Remote ADB shell parsing of `dumpsys media.drm` and read-only system properties on a connected TV.
 *
 * Performs zero system writes and never attempts to patch or bypass DRM protections.
 */
object WidevineDiagnosticProbe {

    // Official Widevine Modular DRM scheme UUID: edef8ba9-79d6-4ace-a3c8-27dcd51d21ed
    val WIDEVINE_UUID: UUID = UUID(-0x121074568629b532L, -0x5c37d8232ae2de13L)

    private val timeFormat = ThreadLocal.withInitial {
        SimpleDateFormat("HH:mm:ss", Locale.US)
    }

    fun inspectLocalDevice(): WidevineDiagnosticReport {
        val deviceName = "${Build.MANUFACTURER} ${Build.MODEL}".trim()
        val nowLabel = timeFormat.get()?.format(Date()).orEmpty()
        val buildTags = Build.TAGS?.takeIf { it.isNotBlank() } ?: "Unknown"
        val firstApi = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            readLocalSystemPropViaReflection("ro.product.first_api_level").ifBlank { "SDK ${Build.VERSION.SDK_INT}" }
        } else {
            "SDK ${Build.VERSION.SDK_INT}"
        }
        val verifiedBoot = readLocalSystemPropViaReflection("ro.boot.verifiedbootstate")
            .ifBlank { "Restricted / Unknown" }
        val flashLockedRaw = readLocalSystemPropViaReflection("ro.boot.flash.locked")
        val lockState = normalizeLockState(flashLockedRaw)

        if (!MediaDrm.isCryptoSchemeSupported(WIDEVINE_UUID)) {
            return WidevineDiagnosticReport(
                scanSource = WidevineScanSource.LOCAL_DEVICE,
                securityLevel = WidevineSecurityLevel.UNAVAILABLE,
                drmServiceStatus = "Widevine crypto scheme not supported",
                verifiedBootState = verifiedBoot,
                bootloaderLockState = lockState,
                buildTags = buildTags,
                firstApiLevel = firstApi,
                deviceLabel = deviceName,
                scannedAtLabel = nowLabel,
                capabilities = buildCapabilities(WidevineSecurityLevel.UNAVAILABLE)
            )
        }

        var drm: MediaDrm? = null
        return try {
            drm = MediaDrm(WIDEVINE_UUID)
            val levelRaw = drm.safeGetProperty("securityLevel")
            val vendor = drm.safeGetProperty("vendor").ifBlank { "Google" }
            val version = drm.safeGetProperty("version").ifBlank { "Unknown" }
            val systemId = drm.safeGetProperty("systemId").ifBlank { "Unknown" }
            val maxHdcp = drm.safeGetProperty("maxHdcpLevel").ifBlank { "Unknown" }
            val currentHdcp = drm.safeGetProperty("hdcpLevel").ifBlank { "Unknown" }
            val maxSessions = drm.safeGetProperty("maxNumberOfSessions").ifBlank { "Unknown" }
            val level = parseSecurityLevel(levelRaw)

            WidevineDiagnosticReport(
                scanSource = WidevineScanSource.LOCAL_DEVICE,
                securityLevel = level,
                vendor = vendor,
                version = version,
                systemId = systemId,
                maxHdcpLevel = maxHdcp,
                currentHdcpLevel = currentHdcp,
                maxNumberOfSessions = maxSessions,
                drmServiceStatus = "Active (MediaDrm API)",
                drmHalAndLibStatus = if (level == WidevineSecurityLevel.L1) "Hardware TEE Active" else "Software / CDM Mode",
                verifiedBootState = verifiedBoot,
                bootloaderLockState = lockState,
                buildTags = buildTags,
                firstApiLevel = firstApi,
                deviceLabel = deviceName,
                scannedAtLabel = nowLabel,
                rawExcerpt = "securityLevel=$levelRaw\nvendor=$vendor\nversion=$version\nsystemId=$systemId\nmaxHdcp=$maxHdcp\nhdcp=$currentHdcp",
                capabilities = buildCapabilities(level)
            )
        } catch (_: UnsupportedSchemeException) {
            WidevineDiagnosticReport(
                scanSource = WidevineScanSource.LOCAL_DEVICE,
                securityLevel = WidevineSecurityLevel.UNAVAILABLE,
                drmServiceStatus = "UnsupportedSchemeException",
                verifiedBootState = verifiedBoot,
                bootloaderLockState = lockState,
                buildTags = buildTags,
                firstApiLevel = firstApi,
                deviceLabel = deviceName,
                scannedAtLabel = nowLabel,
                capabilities = buildCapabilities(WidevineSecurityLevel.UNAVAILABLE)
            )
        } catch (t: Throwable) {
            WidevineDiagnosticReport(
                scanSource = WidevineScanSource.LOCAL_DEVICE,
                securityLevel = WidevineSecurityLevel.UNKNOWN,
                drmServiceStatus = "Read error (${t.javaClass.simpleName})",
                verifiedBootState = verifiedBoot,
                bootloaderLockState = lockState,
                buildTags = buildTags,
                firstApiLevel = firstApi,
                deviceLabel = deviceName,
                scannedAtLabel = nowLabel,
                capabilities = buildCapabilities(WidevineSecurityLevel.UNKNOWN)
            )
        } finally {
            runCatching {
                if (drm != null) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        drm.close()
                    } else {
                        @Suppress("DEPRECATION")
                        drm.release()
                    }
                }
            }
        }
    }

    fun parseAdbDump(
        deviceLabel: String,
        drmDump: String,
        drmServiceEnabled: String,
        drmLibStatus: String,
        verifiedBoot: String,
        flashLocked: String,
        buildTags: String,
        firstApiLevel: String
    ): WidevineDiagnosticReport {
        val nowLabel = timeFormat.get()?.format(Date()).orEmpty()
        val levelRaw = extractDumpValue(
            drmDump,
            listOf(
                Regex("""security[ _-]?level\s*[:=]\s*([^\r\n,;]+)""", RegexOption.IGNORE_CASE),
                Regex("""\b(L1|L2|L3)\b""")
            )
        )
        val vendor = extractDumpValue(
            drmDump,
            listOf(Regex("""vendor\s*[:=]\s*([^\r\n,;]+)""", RegexOption.IGNORE_CASE))
        ).ifBlank { if (drmDump.contains("widevine", ignoreCase = true)) "Google" else "Unknown" }

        val version = extractDumpValue(
            drmDump,
            listOf(Regex("""(?:widevine[ _-]?version|version)\s*[:=]\s*([^\r\n,;]+)""", RegexOption.IGNORE_CASE))
        ).ifBlank { "Unknown" }

        val systemId = extractDumpValue(
            drmDump,
            listOf(Regex("""system[ _-]?id\s*[:=]\s*([^\r\n,;]+)""", RegexOption.IGNORE_CASE))
        ).ifBlank { "Unknown" }

        val maxHdcp = extractDumpValue(
            drmDump,
            listOf(Regex("""max[ _-]?hdcp[ _-]?level\s*[:=]\s*([^\r\n,;]+)""", RegexOption.IGNORE_CASE))
        ).ifBlank { "Unknown" }

        val currentHdcp = extractDumpValue(
            drmDump,
            listOf(Regex("""(?:current[ _-]?)?hdcp[ _-]?level\s*[:=]\s*([^\r\n,;]+)""", RegexOption.IGNORE_CASE))
        ).ifBlank { "Unknown" }

        val maxSessions = extractDumpValue(
            drmDump,
            listOf(Regex("""max[ _-]?(?:number[ _-]?of[ _-]?)?sessions\s*[:=]\s*(\d+)""", RegexOption.IGNORE_CASE))
        ).ifBlank { "Unknown" }

        val detectedLevel = when {
            levelRaw.isNotBlank() -> parseSecurityLevel(levelRaw)
            drmDump.contains("widevine", ignoreCase = true) -> WidevineSecurityLevel.UNKNOWN
            drmDump.isBlank() -> WidevineSecurityLevel.UNKNOWN
            else -> WidevineSecurityLevel.UNKNOWN
        }

        val normalizedService = when (drmServiceEnabled.trim().lowercase()) {
            "true", "1", "running" -> "Enabled (Running)"
            "false", "0" -> "Disabled"
            else -> if (drmDump.isNotBlank()) "Responding via dumpsys" else "Restricted / No Output"
        }

        val normalizedHal = when {
            drmLibStatus.contains("libwvdrmengine", ignoreCase = true) -> "libwvdrmengine.so Present"
            drmLibStatus.contains("drm", ignoreCase = true) -> "DRM HAL Detected"
            else -> "Restricted / Not Visible"
        }

        val excerptLines = drmDump.lineSequence()
            .map { it.trim() }
            .filter { line ->
                line.isNotEmpty() && (
                    line.contains("widevine", ignoreCase = true) ||
                        line.contains("security", ignoreCase = true) ||
                        line.contains("systemid", ignoreCase = true) ||
                        line.contains("system id", ignoreCase = true) ||
                        line.contains("hdcp", ignoreCase = true) ||
                        line.contains("vendor", ignoreCase = true) ||
                        line.contains("version", ignoreCase = true) ||
                        line.contains("session", ignoreCase = true)
                    )
            }
            .take(12)
            .joinToString("\n")

        return WidevineDiagnosticReport(
            scanSource = WidevineScanSource.ADB_TV,
            securityLevel = detectedLevel,
            vendor = vendor,
            version = version,
            systemId = systemId,
            maxHdcpLevel = maxHdcp,
            currentHdcpLevel = currentHdcp,
            maxNumberOfSessions = maxSessions,
            drmServiceStatus = normalizedService,
            drmHalAndLibStatus = normalizedHal,
            verifiedBootState = verifiedBoot.trim().ifBlank { "Restricted / Unknown" },
            bootloaderLockState = normalizeLockState(flashLocked),
            buildTags = buildTags.trim().ifBlank { "Unknown" },
            firstApiLevel = firstApiLevel.trim().ifBlank { "Unknown" },
            deviceLabel = deviceLabel,
            scannedAtLabel = nowLabel,
            rawExcerpt = excerptLines.ifBlank { "No matching Widevine properties returned by dumpsys media.drm." },
            capabilities = buildCapabilities(detectedLevel)
        )
    }

    fun buildCapabilities(level: WidevineSecurityLevel): List<StreamingCapabilityItem> = when (level) {
        WidevineSecurityLevel.L1 -> listOf(
            StreamingCapabilityItem("YouTube", "Non-DRM (VP9 / AV1)", "Up to 4K 60fps", "Uses hardware video decoder", false),
            StreamingCapabilityItem("Netflix", "Widevine L1 + HDCP", "Up to 1080p / 4K", "Depends on Netflix model certification", false),
            StreamingCapabilityItem("Prime Video", "Widevine L1 + HDCP", "Up to 1080p / 4K", "Requires HDCP 2.2 for 4K", false),
            StreamingCapabilityItem("JioHotstar / Disney+", "Widevine L1", "Up to 1080p / 4K", "Hardware TEE path enabled", false),
            StreamingCapabilityItem("SonyLIV / ZEE5", "Widevine L1", "Up to 1080p / 4K", "Full HD/UHD stream eligible", false)
        )
        WidevineSecurityLevel.L2 -> listOf(
            StreamingCapabilityItem("YouTube", "Non-DRM (VP9 / AV1)", "Up to 1080p / 4K", "Not affected by Widevine level", false),
            StreamingCapabilityItem("Netflix", "Widevine L1 Required", "480p - 540p SD", "L2 does not unlock HD Netflix", true),
            StreamingCapabilityItem("Prime Video", "Widevine L1 Required", "480p - 540p SD", "Hardware video path missing", true),
            StreamingCapabilityItem("JioHotstar / Disney+", "Widevine L1 Required", "480p - 720p", "Capped by partial DRM level", true),
            StreamingCapabilityItem("SonyLIV / ZEE5", "Widevine L1 Required", "480p - 720p", "Full HD requires L1 TEE", true)
        )
        WidevineSecurityLevel.L3 -> listOf(
            StreamingCapabilityItem("YouTube", "Non-DRM (VP9 / AV1)", "Up to 1080p / 4K", "Not restricted by Widevine L3", false),
            StreamingCapabilityItem("Netflix", "Widevine L3 (Software)", "480p - 540p SD", "Hardware TEE key missing on TV", true),
            StreamingCapabilityItem("Prime Video", "Widevine L3 (Software)", "480p SD", "Capped without L1 certificate", true),
            StreamingCapabilityItem("JioHotstar / Disney+", "Widevine L3 (Software)", "480p - 540p SD", "HD/4K requires L1 hardware", true),
            StreamingCapabilityItem("SonyLIV / ZEE5", "Widevine L3 (Software)", "480p - 720p", "Most DRM titles capped at SD", true)
        )
        WidevineSecurityLevel.UNAVAILABLE, WidevineSecurityLevel.UNKNOWN -> listOf(
            StreamingCapabilityItem("YouTube", "Non-DRM (VP9 / AV1)", "Up to 1080p / 4K", "Works without Widevine DRM", false),
            StreamingCapabilityItem("Netflix", "Widevine DRM", "Verify after scan", "Level could not be confirmed", false),
            StreamingCapabilityItem("Prime Video", "Widevine DRM", "Verify after scan", "Level could not be confirmed", false),
            StreamingCapabilityItem("JioHotstar / Disney+", "Widevine DRM", "Verify after scan", "Level could not be confirmed", false),
            StreamingCapabilityItem("SonyLIV / ZEE5", "Widevine DRM", "Verify after scan", "Level could not be confirmed", false)
        )
    }

    private fun MediaDrm.safeGetProperty(key: String): String = runCatching {
        getPropertyString(key).trim()
    }.getOrDefault("")

    private fun parseSecurityLevel(raw: String): WidevineSecurityLevel {
        val normalized = raw.trim().uppercase(Locale.US)
        return when {
            normalized.contains("L1") -> WidevineSecurityLevel.L1
            normalized.contains("L2") -> WidevineSecurityLevel.L2
            normalized.contains("L3") -> WidevineSecurityLevel.L3
            else -> WidevineSecurityLevel.UNKNOWN
        }
    }

    private fun normalizeLockState(raw: String): String = when (raw.trim()) {
        "1" -> "Locked"
        "0" -> "Unlocked"
        "" -> "Restricted / Unknown"
        else -> raw.trim()
    }

    private fun extractDumpValue(dump: String, patterns: List<Regex>): String {
        for (regex in patterns) {
            val match = regex.find(dump) ?: continue
            val value = match.groupValues.getOrNull(1)?.trim().orEmpty()
            if (value.isNotEmpty()) return value
        }
        return ""
    }

    private fun readLocalSystemPropViaReflection(propKey: String): String = runCatching {
        val spClass = Class.forName("android.os.SystemProperties")
        val method = spClass.getMethod("get", String::class.java, String::class.java)
        (method.invoke(null, propKey, "") as? String).orEmpty().trim()
    }.getOrDefault("")
}
