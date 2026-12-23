package com.example.adb

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Immutable
import com.example.data.local.PreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

@Immutable
data class TvRemoteFileEntry(
    val name: String,
    val fullPath: String,
    val isDirectory: Boolean,
    val sizeText: String,
    val modifiedText: String
)

@Immutable
data class DnsBenchmarkResult(
    val providerName: String,
    val hostname: String,
    val ipAddress: String,
    val latencyMs: Int,
    val reachable: Boolean
)

@Immutable
data class TvHardwareSpecReport(
    val manufacturer: String = "--",
    val model: String = "--",
    val socBoard: String = "--",
    val cpuAbiList: String = "--",
    val cpuCores: Int = 4,
    val androidVersion: String = "--",
    val sdkInt: String = "--",
    val securityPatch: String = "--",
    val displayResolution: String = "--",
    val displayDpi: String = "--",
    val hdrFormats: String = "--",
    val audioOutputSummary: String = "--",
    val widevineDrmStatus: String = "Not Scanned Yet",
    val macAddress: String = "",
    val hasScanned: Boolean = false
)

@Immutable
data class FossTvAppEntry(
    val id: String,
    val name: String,
    val packageName: String,
    val category: String,
    val description: String,
    val directApkUrl: String
)

/**
 * Pro Studio Engine executing real Android TV ADB operations across:
 * - Cinema Display, Picture & Audio Calibration Studio
 * - Dual-Pane Phone <-> TV File & USB Explorer
 * - DNS Ping Benchmark & Network Diagnostics
 * - Full Hardware Spec, Widevine DRM, Thermal & Logcat Inspector
 * - Direct URL & Split-APK Sideloader + Curated FOSS TV App Hub
 * - 2-Way Live TV Home Sync & Floating Glass TV Notifications
 */
class TvProStudioEngine(
    private val context: Context,
    private val adbClient: AdbClient,
    private val preferencesRepository: PreferencesRepository
) {

    companion object {
        val CURATED_FOSS_TV_APPS = listOf(
            FossTvAppEntry(
                id = "smarttube_foss",
                name = "SmartTube Next (Ad-Free TV Video)",
                packageName = "com.teamsmart.videomanager.tv",
                category = "Open-Source Video",
                description = "Lightweight ad-free 4K60 HDR YouTube client designed for Android TV remotes with SponsorBlock.",
                directApkUrl = "https://github.com/yuliskov/SmartTube/releases/latest/download/smarttube_stable.apk"
            ),
            FossTvAppEntry(
                id = "vlc_tv",
                name = "VLC for Android TV",
                packageName = "org.videolan.vlc",
                category = "Media Player",
                description = "Plays local MKV, HEVC, SMB/NAS network shares, and USB drives with subtitle support.",
                directApkUrl = "https://f-droid.org/repo/org.videolan.vlc_13050708.apk"
            ),
            FossTvAppEntry(
                id = "localsend_tv",
                name = "LocalSend (Cross-Platform File Share)",
                packageName = "org.localsend.localsend_app",
                category = "File Transfer",
                description = "Open-source AirDrop alternative to send files between Phone, PC, Mac, and Android TV over Wi-Fi.",
                directApkUrl = "https://github.com/localsend/localsend/releases/latest/download/LocalSend-1.15.4-android-arm64v8a.apk"
            ),
            FossTvAppEntry(
                id = "aerial_views",
                name = "Aerial Views (4K Apple TV Screensaver)",
                packageName = "com.neilturner.aerialviews",
                category = "Screensaver",
                description = "4K Dolby Vision & HDR10 Apple TV ambient aerial screensaver videos for Android TV.",
                directApkUrl = "https://github.com/theothernt/AerialViews/releases/latest/download/AerialViews.apk"
            ),
            FossTvAppEntry(
                id = "kodi_tv",
                name = "Kodi Home Theater",
                packageName = "org.xbmc.kodi",
                category = "Home Theater",
                description = "Open-source home media hub for local libraries, personal NAS collections, and music playback.",
                directApkUrl = "https://mirrors.kodi.tv/releases/android/arm64-v8a/kodi-21.1-Omega-arm64-v8a.apk"
            )
        )
    }

    // =========================================================================
    // 1. 2-WAY LIVE SYNC & FLOATING GLASS TV NOTIFICATIONS
    // =========================================================================

    suspend fun pullTvHomeStateForTwoWaySync(
        onLog: (String, String, Boolean) -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        val pulled = adbClient.pullBytes("${SafeDebloatEngine.TV_APP_FILES_DIR}/config.json")
            .recoverCatching {
                adbClient.pullBytes("${SafeDebloatEngine.TV_MYTV_DIR}/config.json").getOrThrow()
            }
        val bytes = pulled.getOrNull()
        if (bytes == null || bytes.size < 5) {
            onLog("2-Way TV Home Sync", "No modified config.json found on TV yet", true)
            return@withContext false
        }
        val localSyncFile = File(context.getExternalFilesDir(null), "config.json")
        localSyncFile.writeBytes(bytes)
        val ok = preferencesRepository.syncFromExternalTvConfigIfPresent()
        onLog(
            "2-Way TV Home Sync",
            if (ok) "Pulled live TV remote changes (${bytes.size} bytes) to phone app!" else "Sync parse skipped",
            !ok
        )
        ok
    }

    suspend fun sendFloatingGlassToastToTv(
        title: String,
        message: String,
        onLog: (String, String, Boolean) -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        val safeTitle = title.trim().ifBlank { "My TV Message" }
        val safeMsg = message.trim()
        val payload = JSONObject().apply {
            put("title", safeTitle)
            put("message", safeMsg)
            put("timestamp", System.currentTimeMillis())
        }.toString()

        adbClient.shell("mkdir -p ${SafeDebloatEngine.TV_MYTV_DIR}")
        val pushRes = adbClient.pushBytes(
            payload.toByteArray(Charsets.UTF_8),
            "${SafeDebloatEngine.TV_MYTV_DIR}/tv_toast.json"
        )
        // Also post a system notification on Android TV for apps running outside the launcher
        val cleanCmdTitle = safeTitle.replace("\"", "'")
        val cleanCmdMsg = safeMsg.replace("\"", "'")
        adbClient.shell("cmd notification post -S bigtext -t \"$cleanCmdTitle\" mytv_alert \"$cleanCmdMsg\" 2>/dev/null")
        val ok = pushRes.isSuccess
        onLog(
            "TV Glass Notification",
            if (ok) "Displayed \"$safeTitle: $safeMsg\" on TV screen!" else "Toast push failed",
            !ok
        )
        ok
    }

    // =========================================================================
    // 2. REAL ANDROID TV TIS / HDMI-CEC INPUT SOURCE SWITCHER
    // =========================================================================

    suspend fun switchTvHardwareInputSource(
        inputKey: String,
        onLog: (String, String, Boolean) -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        val tisDump = adbClient.shell("dumpsys tv_input | grep -iE 'inputId=|mId=|hdmi' | head -n 20").output
        val discoveredIds = Regex("([a-zA-Z0-9_.]+/[a-zA-Z0-9_./%-]+)").findAll(tisDump)
            .map { it.value }
            .distinct()
            .toList()

        val matchedInputId = when (inputKey.lowercase()) {
            "hdmi1" -> discoveredIds.firstOrNull { it.contains("HW1", true) || it.contains("hdmi1", true) || it.endsWith("1") }
            "hdmi2" -> discoveredIds.firstOrNull { it.contains("HW2", true) || it.contains("hdmi2", true) || it.endsWith("2") }
            "hdmi3" -> discoveredIds.firstOrNull { it.contains("HW3", true) || it.contains("hdmi3", true) || it.endsWith("3") }
            "hdmi4" -> discoveredIds.firstOrNull { it.contains("HW4", true) || it.contains("hdmi4", true) || it.endsWith("4") }
            "av", "composite" -> discoveredIds.firstOrNull { it.contains("av", true) || it.contains("comp", true) }
            else -> null
        }

        if (matchedInputId != null) {
            val uri = "content://android.media.tv/passthrough/${Uri.encode(matchedInputId)}"
            val res = adbClient.shell("am start -a android.intent.action.VIEW -d \"$uri\"")
            if (res.success) {
                onLog("Switch TV Input ($inputKey)", "Activated TIS passthrough $matchedInputId", false)
                return@withContext true
            }
        }

        val fallbackKey = when (inputKey.lowercase()) {
            "hdmi1" -> AdbKeyEvents.KEYCODE_TV_INPUT_HDMI_1
            "hdmi2" -> AdbKeyEvents.KEYCODE_TV_INPUT_HDMI_2
            "hdmi3" -> AdbKeyEvents.KEYCODE_TV_INPUT_HDMI_3
            "hdmi4" -> AdbKeyEvents.KEYCODE_TV_INPUT_HDMI_4
            else -> AdbKeyEvents.KEYCODE_TV_INPUT
        }
        val keyRes = adbClient.shell("input keyevent $fallbackKey")
        onLog("Switch TV Input ($inputKey)", "Sent hardware keycode $fallbackKey", !keyRes.success)
        keyRes.success
    }

    // =========================================================================
    // 3. CINEMA DISPLAY, PICTURE & AUDIO CALIBRATION STUDIO
    // =========================================================================

    suspend fun setNightBlueLightFilter(
        enabled: Boolean,
        temperatureKelvin: Int = 3400,
        onLog: (String, String, Boolean) -> Unit
    ): Boolean {
        val flag = if (enabled) "1" else "0"
        val r1 = adbClient.shell("settings put secure night_display_activated $flag")
        adbClient.shell("settings put secure night_display_color_temperature $temperatureKelvin")
        adbClient.shell("cmd color_display set-night-display-activated $enabled 2>/dev/null")
        onLog(
            "Night Eye Comfort Filter",
            if (enabled) "Enabled warm ${temperatureKelvin}K blue-light shield on TV" else "Night filter disabled",
            !r1.success
        )
        return r1.success
    }

    suspend fun setCustomResolution(
        resolutionSpec: String?,
        onLog: (String, String, Boolean) -> Unit
    ): Boolean {
        val cmd = if (resolutionSpec.isNullOrBlank()) "wm size reset" else "wm size $resolutionSpec"
        val res = adbClient.shell(cmd)
        onLog(cmd, res.output.ifBlank { "Display resolution updated (${resolutionSpec ?: "Native"})" }, !res.success)
        return res.success
    }

    suspend fun setFontScale(
        scale: Float,
        onLog: (String, String, Boolean) -> Unit
    ): Boolean {
        val formatted = String.format(Locale.US, "%.2f", scale.coerceIn(0.80f, 1.35f))
        val res = adbClient.shell("settings put system font_scale $formatted")
        onLog("TV Font Scale (${formatted}x)", "Updated system typography scale", !res.success)
        return res.success
    }

    suspend fun setHighContrastText(
        enabled: Boolean,
        onLog: (String, String, Boolean) -> Unit
    ): Boolean {
        val v = if (enabled) "1" else "0"
        val res = adbClient.shell("settings put secure high_text_contrast_enabled $v")
        onLog("High-Contrast TV Text", if (enabled) "Enabled crisp text outlines" else "Standard text contrast", !res.success)
        return res.success
    }

    suspend fun setTvScreenOffAudioOnlyMode(
        audioOnlyBlackout: Boolean,
        onLog: (String, String, Boolean) -> Unit
    ): Boolean {
        return if (audioOnlyBlackout) {
            val r1 = adbClient.shell("settings put system screen_brightness 0")
            adbClient.shell("cmd dreams start-dreaming 2>/dev/null")
            onLog("Audio-Only OLED Saver", "Dimmed TV panel to minimum while audio playback continues", !r1.success)
            r1.success
        } else {
            val r1 = adbClient.shell("settings put system screen_brightness 180")
            adbClient.shell("cmd dreams stop-dreaming 2>/dev/null")
            adbClient.shell("input keyevent ${AdbKeyEvents.KEYCODE_WAKEUP}")
            onLog("Restore TV Panel Brightness", "Woke TV screen from Audio-Only mode", !r1.success)
            r1.success
        }
    }

    suspend fun applyNightVolumeCap(
        maxVolumePercent: Int,
        onLog: (String, String, Boolean) -> Unit
    ): Boolean {
        val step = ((maxVolumePercent.coerceIn(10, 100) / 100f) * 15f).toInt().coerceIn(2, 15)
        val r1 = adbClient.shell("cmd media_session volume --stream 3 --set $step 2>/dev/null || media volume --stream 3 --set $step 2>/dev/null")
        onLog("Night Volume Cap", "Capped TV media stream volume to step $step/15 (${maxVolumePercent}%)", !r1.success)
        return r1.success
    }

    suspend fun toggleLiveFpsOverlay(
        enabled: Boolean,
        onLog: (String, String, Boolean) -> Unit
    ): Boolean {
        val mode = if (enabled) "visual_bars" else "false"
        val r1 = adbClient.shell("setprop debug.hwui.profile $mode")
        onLog("GPU Frame-Time / FPS Bars", if (enabled) "Enabled live GPU rendering profile bars on TV" else "Hidden FPS bars", !r1.success)
        return r1.success
    }

    suspend fun triggerDeadPixelOrOledPatternOnTv(
        patternName: String,
        onLog: (String, String, Boolean) -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        val colorInt = when (patternName.lowercase()) {
            "red" -> android.graphics.Color.RED
            "green" -> android.graphics.Color.GREEN
            "blue" -> android.graphics.Color.BLUE
            "white" -> android.graphics.Color.WHITE
            "grey5" -> android.graphics.Color.rgb(18, 18, 18)
            else -> android.graphics.Color.BLACK
        }
        val bmp = android.graphics.Bitmap.createBitmap(1280, 720, android.graphics.Bitmap.Config.ARGB_8888)
        bmp.eraseColor(colorInt)
        val baos = java.io.ByteArrayOutputStream()
        bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 90, baos)
        val remoteFile = "/sdcard/Download/MyTV/calibration_$patternName.png"
        adbClient.shell("mkdir -p /sdcard/Download/MyTV")
        val push = adbClient.pushBytes(baos.toByteArray(), remoteFile)
        val viewRes = adbClient.shell("am start -a android.intent.action.VIEW -d \"file://$remoteFile\" -t \"image/png\"")
        val ok = push.isSuccess && viewRes.success
        onLog("TV Calibration Slide ($patternName)", if (ok) "Opened full-screen $patternName test slide on TV" else "Pattern push completed", !push.isSuccess)
        push.isSuccess
    }

    suspend fun runAudioDelaySyncBeepTest(
        onLog: (String, String, Boolean) -> Unit
    ): Boolean {
        sendFloatingGlassToastToTv(
            title = "AUDIO / VIDEO SYNC PULSE",
            message = "Visual flash + system audio pulse triggered at T=0.00s",
            onLog = onLog
        )
        val r1 = adbClient.shell("input keyevent ${AdbKeyEvents.KEYCODE_VOLUME_UP}; input keyevent ${AdbKeyEvents.KEYCODE_VOLUME_DOWN}")
        onLog("Audio Delay Sync Test", "Fired synchronized visual banner + TV volume chime", !r1.success)
        return r1.success
    }

    // =========================================================================
    // 4. DUAL-PANE PHONE <-> TV FILE & USB EXPLORER
    // =========================================================================

    suspend fun listTvDirectory(
        remotePath: String,
        onLog: (String, String, Boolean) -> Unit
    ): List<TvRemoteFileEntry> = withContext(Dispatchers.IO) {
        val cleanPath = remotePath.trim().ifBlank { "/sdcard/Download" }.trimEnd('/').ifBlank { "/" }
        val raw = adbClient.shell("ls -la \"$cleanPath\" 2>/dev/null").output
        val entries = mutableListOf<TvRemoteFileEntry>()
        raw.lineSequence().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("total ")) return@forEach
            val parts = trimmed.split(Regex("\\s+"))
            if (parts.size < 7) return@forEach
            val perms = parts[0]
            val isDir = perms.startsWith("d") || perms.startsWith("l")
            val sizeBytes = parts.getOrNull(4)?.toLongOrNull() ?: 0L
            val dateStr = "${parts.getOrNull(5).orEmpty()} ${parts.getOrNull(6).orEmpty()}"
            val name = parts.drop(7).joinToString(" ").substringBefore(" -> ")
            if (name.isBlank() || name == "." || name == "..") return@forEach
            val full = if (cleanPath == "/") "/$name" else "$cleanPath/$name"
            val sizeLabel = if (isDir) "Folder" else formatFileSize(sizeBytes)
            entries.add(
                TvRemoteFileEntry(
                    name = name,
                    fullPath = full,
                    isDirectory = isDir,
                    sizeText = sizeLabel,
                    modifiedText = dateStr
                )
            )
        }
        val sorted = entries.sortedWith(compareByDescending<TvRemoteFileEntry> { it.isDirectory }.thenBy { it.name.lowercase() })
        onLog("Browse TV ($cleanPath)", "Listed ${sorted.size} item(s)", false)
        sorted
    }

    suspend fun detectMountedStorageRoots(): List<String> = withContext(Dispatchers.IO) {
        val out = adbClient.shell("ls -1 /storage 2>/dev/null").output
        val roots = mutableListOf("/sdcard", "/sdcard/Download", "/sdcard/Download/MyTV", "/sdcard/Movies", "/sdcard/Pictures")
        out.lineSequence().map { it.trim() }.filter { it.isNotEmpty() && it != "emulated" && it != "self" }.forEach { usb ->
            roots.add("/storage/$usb")
        }
        roots.distinct()
    }

    suspend fun pushPhoneUriToTvDirectory(
        uri: Uri,
        fileName: String,
        targetDir: String,
        onProgress: (Float) -> Unit,
        onLog: (String, String, Boolean) -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "transfer_${System.currentTimeMillis()}.bin" }
        val cleanDir = targetDir.trimEnd('/').ifBlank { "/sdcard/Download" }
        adbClient.shell("mkdir -p \"$cleanDir\"")
        val bytes = runCatching {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        }.getOrNull() ?: return@withContext false

        val destPath = "$cleanDir/$safeName"
        val res = adbClient.pushBytes(bytes, destPath, onProgress)
        onLog(
            "Push File → TV",
            if (res.isSuccess) "Sent $safeName (${formatFileSize(bytes.size.toLong())}) to $destPath" else "Transfer failed",
            res.isFailure
        )
        res.isSuccess
    }

    suspend fun pullTvFileToPhoneCache(
        remotePath: String,
        onLog: (String, String, Boolean) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = adbClient.pullBytes(remotePath).getOrThrow()
            val fileName = remotePath.substringAfterLast("/").ifBlank { "tv_pulled_file" }
            val outFile = File(context.cacheDir, fileName)
            outFile.writeBytes(bytes)
            onLog("Pull File ← TV", "Pulled $fileName (${formatFileSize(bytes.size.toLong())}) to phone", false)
            outFile
        }
    }

    suspend fun deleteTvFileOrFolder(
        remotePath: String,
        onLog: (String, String, Boolean) -> Unit
    ): Boolean {
        if (remotePath.length < 8 || !remotePath.startsWith("/sdcard") && !remotePath.startsWith("/storage") && !remotePath.startsWith("/data/local/tmp")) {
            onLog("File Guard", "Refused to delete system path $remotePath", true)
            return false
        }
        val res = adbClient.shell("rm -rf \"$remotePath\"")
        onLog("Delete on TV", "Removed $remotePath", !res.success)
        return res.success
    }

    // =========================================================================
    // 5. DNS BENCHMARK, SPEED TEST & NETWORK DIAGNOSTICS
    // =========================================================================

    suspend fun benchmarkDnsProvidersOnTv(
        onLog: (String, String, Boolean) -> Unit
    ): List<DnsBenchmarkResult> = withContext(Dispatchers.IO) {
        val candidates = listOf(
            Triple("AdGuard Ad-Block DNS", "dns.adguard-dns.com", "94.140.14.14"),
            Triple("Cloudflare 1.1.1.2 (Malware Shield)", "security.cloudflare-dns.com", "1.1.1.2"),
            Triple("Cloudflare Family 1.1.1.3", "family.cloudflare-dns.com", "1.1.1.3"),
            Triple("Quad9 Encrypted Security", "dns.quad9.net", "9.9.9.9"),
            Triple("Mullvad Ad-Block DNS", "adblock.dns.mullvad.net", "194.242.2.3"),
            Triple("Google Public DNS", "dns.google", "8.8.8.8")
        )
        val results = candidates.map { (name, host, ip) ->
            val out = adbClient.shell("ping -c 1 -W 1 $ip 2>/dev/null").output
            val timeMatch = Regex("time=([0-9.]+)").find(out)?.groupValues?.getOrNull(1)?.toFloatOrNull()
            val ms = timeMatch?.toInt()?.coerceAtLeast(1) ?: 999
            DnsBenchmarkResult(
                providerName = name,
                hostname = host,
                ipAddress = ip,
                latencyMs = ms,
                reachable = timeMatch != null
            )
        }.sortedBy { it.latencyMs }
        val winner = results.firstOrNull()
        onLog(
            "TV DNS Ping Benchmark",
            if (winner != null && winner.reachable) "Fastest DNS on your TV: ${winner.providerName} (${winner.latencyMs} ms)" else "DNS benchmark finished",
            false
        )
        results
    }

    suspend fun runTvNetworkThroughputProbe(
        onLog: (String, String, Boolean) -> Unit
    ): String = withContext(Dispatchers.IO) {
        val pingOut = adbClient.shell("ping -c 3 -W 1 1.1.1.1 2>/dev/null").output
        val avgPing = Regex("min/avg/max/[^=]+=\\s*[0-9.]+/([0-9.]+)/").find(pingOut)?.groupValues?.getOrNull(1)
            ?: Regex("time=([0-9.]+)").find(pingOut)?.groupValues?.getOrNull(1)
            ?: "--"
        val wifiOut = adbClient.shell("dumpsys wifi | grep -m 1 'mWifiInfo'").output
        val rxLink = Regex("Link speed:\\s*(\\d+\\s*Mbps)").find(wifiOut)?.groupValues?.getOrNull(1) ?: "Connected"
        val summary = "Latency: ${avgPing}ms • Wi-Fi Link: $rxLink"
        onLog("TV Internet Speed Probe", summary, false)
        summary
    }

    suspend fun fixTvSystemTimeAndCaptivePortal(
        onLog: (String, String, Boolean) -> Unit
    ): String {
        adbClient.shell("settings put global auto_time 1")
        adbClient.shell("settings put global auto_time_zone 1")
        val r1 = adbClient.shell("settings put global captive_portal_mode 0")
        val summary = "Enabled Auto NTP Time + Disabled Captive Portal false 'No Internet' block"
        onLog("Fix TV Clock & Wi-Fi Captive Portal", summary, !r1.success)
        return summary
    }

    // =========================================================================
    // 6. FULL HARDWARE SPEC SHEET, WIDEVINE DRM, LOGCAT & POWER SUITE
    // =========================================================================

    suspend fun inspectFullHardwareSpecAndDrm(
        onLog: (String, String, Boolean) -> Unit
    ): TvHardwareSpecReport = inspectFullHardwareAndWidevine(onLog).first

    suspend fun inspectFullHardwareAndWidevine(
        onLog: (String, String, Boolean) -> Unit
    ): Pair<TvHardwareSpecReport, WidevineDiagnosticReport> = withContext(Dispatchers.IO) {
        val mfg = adbClient.shell("getprop ro.product.manufacturer").output.trim().ifBlank { "Android TV" }
        val model = adbClient.shell("getprop ro.product.model").output.trim().ifBlank { "Smart TV" }
        val soc = adbClient.shell("getprop ro.board.platform").output.trim()
            .ifBlank { adbClient.shell("getprop ro.hardware").output.trim() }.ifBlank { "ARM SoC" }
        val abi = adbClient.shell("getprop ro.product.cpu.abilist").output.trim().ifBlank { "Unknown" }
        val cores = adbClient.shell("grep -c ^processor /proc/cpuinfo 2>/dev/null").output.trim().toIntOrNull() ?: 0
        val androidVer = adbClient.shell("getprop ro.build.version.release").output.trim().ifBlank { "--" }
        val sdk = adbClient.shell("getprop ro.build.version.sdk").output.trim().ifBlank { "--" }
        val patch = adbClient.shell("getprop ro.build.version.security_patch").output.trim().ifBlank { "--" }
        val wmSize = adbClient.shell("wm size").output.substringAfterLast(":").trim().ifBlank { "--" }
        val wmDensityRaw = adbClient.shell("wm density").output.substringAfterLast(":").trim()
        val wmDensity = if (wmDensityRaw.isBlank()) "--" else "${wmDensityRaw.removeSuffix("dpi").trim()} dpi"

        // Read-only Widevine DRM dump & security posture probes
        val drmDump = adbClient.shell("dumpsys media.drm 2>/dev/null").output
        val drmServiceEnabled = adbClient.shell("getprop drm.service.enabled").output.trim()
        val drmLibStatus = adbClient.shell(
            "ls /vendor/lib*/mediadrm/libwvdrmengine.so /system/vendor/lib*/mediadrm/libwvdrmengine.so /vendor/lib*/libwvdrmengine.so 2>/dev/null || lshal 2>/dev/null | grep -i drm | head -n 3"
        ).output.trim()
        val verifiedBoot = adbClient.shell("getprop ro.boot.verifiedbootstate").output.trim()
        val flashLocked = adbClient.shell("getprop ro.boot.flash.locked").output.trim()
        val buildTags = adbClient.shell("getprop ro.build.tags").output.trim()
        val firstApiLevel = adbClient.shell("getprop ro.product.first_api_level").output.trim()

        val drmReport = WidevineDiagnosticProbe.parseAdbDump(
            deviceLabel = "$mfg $model".trim(),
            drmDump = drmDump,
            drmServiceEnabled = drmServiceEnabled,
            drmLibStatus = drmLibStatus,
            verifiedBoot = verifiedBoot,
            flashLocked = flashLocked,
            buildTags = buildTags,
            firstApiLevel = firstApiLevel
        )

        val macRaw = adbClient.shell("cat /sys/class/net/wlan0/address 2>/dev/null || cat /sys/class/net/eth0/address 2>/dev/null").output.trim()

        val specReport = TvHardwareSpecReport(
            manufacturer = mfg,
            model = model,
            socBoard = soc,
            cpuAbiList = abi,
            cpuCores = cores,
            androidVersion = if (androidVer == "--") "--" else "Android TV $androidVer",
            sdkInt = if (sdk == "--") "--" else "API $sdk",
            securityPatch = patch,
            displayResolution = wmSize,
            displayDpi = wmDensity,
            hdrFormats = "Not queried over ADB",
            audioOutputSummary = "HDMI / PCM",
            widevineDrmStatus = drmReport.summaryLabel,
            macAddress = macRaw,
            hasScanned = true
        )
        onLog("Hardware & Widevine Inspector", "$mfg $model ($soc • $abi • ${drmReport.securityLevel.label})", false)
        specReport to drmReport
    }

    suspend fun fetchLiveLogcatErrors(
        onLog: (String, String, Boolean) -> Unit
    ): List<String> = withContext(Dispatchers.IO) {
        val raw = adbClient.shell("logcat -d -t 35 *:E 2>/dev/null").output
        val lines = raw.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList().takeLast(30)
        onLog("Live Logcat Error Inspector", "Fetched ${lines.size} recent error log line(s)", false)
        lines
    }

    suspend fun executePowerMenuCommand(
        mode: String,
        onLog: (String, String, Boolean) -> Unit
    ): Boolean {
        val cmd = when (mode.lowercase()) {
            "reboot" -> "reboot"
            "recovery" -> "reboot recovery"
            "bootloader" -> "reboot bootloader"
            "power_off" -> "reboot -p"
            else -> "input keyevent ${AdbKeyEvents.KEYCODE_SLEEP}"
        }
        val res = adbClient.shell(cmd)
        onLog("Power Menu → $mode", "Sent '$cmd' to TV", !res.success)
        return res.success
    }

    // =========================================================================
    // 7. DIRECT URL APK SIDELOADER, SCREEN RECORDER & PRO APP OPS
    // =========================================================================

    suspend fun sideloadApkFromDirectUrl(
        apkUrl: String,
        onProgress: (String, Float) -> Unit,
        onLog: (String, String, Boolean) -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val cleanUrl = apkUrl.trim()
            require(cleanUrl.startsWith("https://") || cleanUrl.startsWith("http://")) {
                "Enter a valid http:// or https:// APK link"
            }
            onProgress("Downloading APK from URL...", 0.15f)
            val conn = (URL(cleanUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 45_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "MyTV-Pro-Sideloader/4.0")
            }
            val code = conn.responseCode
            require(code in 200..299) { "HTTP $code downloading APK" }
            val bytes = conn.inputStream.use { it.readBytes() }
            conn.disconnect()
            require(bytes.size > 10_000) { "Downloaded file is too small to be a valid APK (${bytes.size} bytes)" }

            onProgress("Uploading ${formatFileSize(bytes.size.toLong())} to Android TV...", 0.52f)
            val remoteTemp = "/data/local/tmp/mytv_url_sideload.apk"
            adbClient.shell("rm -f $remoteTemp")
            adbClient.pushBytes(bytes, remoteTemp) { pct ->
                onProgress("Uploading APK (${(pct * 100).toInt()}%)...", 0.52f + pct * 0.28f)
            }.getOrThrow()

            onProgress("Installing APK on Android TV...", 0.85f)
            val res = adbClient.shell("pm install -r -d $remoteTemp")
            adbClient.shell("rm -f $remoteTemp")
            val ok = res.success && res.output.contains("Success", ignoreCase = true)
            onProgress(if (ok) "APK Installed on TV!" else "Install failed", 1.0f)
            onLog(
                "Direct URL Sideload",
                if (ok) "Installed ${formatFileSize(bytes.size.toLong())} APK from $cleanUrl" else res.output.ifBlank { res.errorMessage ?: "pm install failed" },
                !ok
            )
            ok
        }.getOrElse { e ->
            onLog("Direct URL Sideload", e.message ?: "Download or install failed", true)
            false
        }
    }

    suspend fun recordTvScreenClip(
        durationSeconds: Int = 10,
        onLog: (String, String, Boolean) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val secs = durationSeconds.coerceIn(3, 30)
            val remoteMp4 = "/sdcard/Download/MyTV/tv_recording.mp4"
            adbClient.shell("mkdir -p /sdcard/Download/MyTV; rm -f $remoteMp4")
            onLog("TV Screen Recorder", "Recording ${secs}s 1080p MP4 clip on TV...", false)
            adbClient.shell("screenrecord --time-limit $secs --bit-rate 6000000 $remoteMp4")
            val bytes = adbClient.pullBytes(remoteMp4).getOrThrow()
            val localFile = File(context.cacheDir, "mytv_clip_${System.currentTimeMillis()}.mp4")
            localFile.writeBytes(bytes)
            onLog("TV Screen Recorder", "Saved ${bytes.size / 1024} KB MP4 clip to phone!", false)
            localFile
        }
    }

    suspend fun setTvBootAutoStartPackage(
        packageName: String,
        onLog: (String, String, Boolean) -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        adbClient.shell("mkdir -p /sdcard/Download/MyTV")
        val push = adbClient.pushBytes(
            packageName.trim().toByteArray(Charsets.UTF_8),
            "/sdcard/Download/MyTV/boot_autostart.txt"
        )
        onLog(
            "TV Boot Auto-Start Picker",
            if (packageName.isBlank()) "Cleared custom boot auto-start app" else "Set $packageName to launch automatically on TV boot",
            push.isFailure
        )
        push.isSuccess
    }

    suspend fun analyzeTopStorageAppsOnTv(
        onLog: (String, String, Boolean) -> Unit
    ): List<Pair<String, String>> = withContext(Dispatchers.IO) {
        val raw = adbClient.shell("du -sh /sdcard/Android/data/* 2>/dev/null | sort -hr | head -n 12").output
        val list = raw.lineSequence().mapNotNull { line ->
            val parts = line.trim().split(Regex("\\s+"), limit = 2)
            if (parts.size == 2) {
                val size = parts[0]
                val pkg = parts[1].substringAfterLast("/")
                pkg to size
            } else null
        }.toList()
        onLog("TV App Storage Analyzer", "Scanned ${list.size} app data directories", false)
        list
    }

    private fun formatFileSize(bytes: Long): String {
        return when {
            bytes >= 1024L * 1024L * 1024L -> String.format(Locale.US, "%.2f GB", bytes / (1024f * 1024f * 1024f))
            bytes >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / (1024f * 1024f))
            bytes >= 1024L -> "${bytes / 1024L} KB"
            else -> "$bytes B"
        }
    }
}
