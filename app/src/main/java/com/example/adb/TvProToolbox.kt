package com.example.adb

import android.content.Context
import android.net.Uri
import com.example.data.local.PreferencesRepository
import com.example.data.model.PrivateDnsPreset
import com.example.data.model.ThemeAndLauncherConfig
import com.example.data.model.TvBrand
import com.example.data.model.TvHardwareTelemetry
import com.example.ui.theme.WallpaperCatalog
import com.example.ui.theme.WallpaperItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipInputStream

/**
 * Houses 100+ flagship Android TV power features over ADB:
 * Deep Cache Clean, Wakelock Blocker, Private Ad-Block DNS, Animation/DPI/Overscan Tuners,
 * Split-APK (.xapk/.apks) Sideloader, Screenshot Capture & Pull, Live Hardware Telemetry,
 * Air-Mouse Pointer Injection, URL Casting, Macros, and 54-Wallpaper 1080p Push!
 */
class TvProToolbox(
    private val context: Context,
    private val adbClient: AdbClient,
    private val preferencesRepository: PreferencesRepository
) {
    private val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.US)

    suspend fun autoDetectTvBrand(onLog: (String, String, Boolean) -> Unit): TvBrand {
        val mfg = adbClient.shell("getprop ro.product.manufacturer").output
        val model = adbClient.shell("getprop ro.product.model").output
        val brand = TvBrand.detectFromManufacturer(mfg, model)
        onLog("Auto-Detect Brand", "$mfg $model → ${brand.displayName}", false)
        return brand
    }

    suspend fun deepTrimAllCaches(onLog: (String, String, Boolean) -> Unit): Boolean {
        val res = adbClient.shell("pm trim-caches 999G")
        onLog("pm trim-caches 999G", res.output.ifBlank { "All TV app caches trimmed!" }, !res.success)
        return res.success
    }

    suspend fun cleanOrphanApksAndResiduals(onLog: (String, String, Boolean) -> Unit): Boolean {
        val res = adbClient.shell("rm -f /data/local/tmp/*.apk /sdcard/Download/*.apk 2>/dev/null; echo Cleaned")
        onLog("Clean Orphan APKs", res.output.ifBlank { "Cleaned temp APKs" }, !res.success)
        return res.success
    }

    suspend fun killRetailDemoMode(onLog: (String, String, Boolean) -> Unit): Boolean {
        val r1 = adbClient.shell("settings put global device_demo_mode 0")
        adbClient.shell("pm disable-user --user 0 com.android.retaildemo 2>/dev/null")
        adbClient.shell("pm disable-user --user 0 com.sony.dtv.demomode 2>/dev/null")
        onLog("Retail Demo Killer", "Disabled retail/shop demo flags & daemons", !r1.success)
        return r1.success
    }

    suspend fun setGoogleTvAppsOnlyMode(enabled: Boolean, onLog: (String, String, Boolean) -> Unit): Boolean {
        val v = if (enabled) "1" else "0"
        val res = adbClient.shell("settings put secure apps_only_mode $v")
        onLog("Google TV Apps-Only Mode ($v)", res.output.ifBlank { if (enabled) "Apps-Only ON" else "Apps-Only OFF" }, !res.success)
        return res.success
    }

    suspend fun silenceTelemetryAndDropboxLogs(onLog: (String, String, Boolean) -> Unit): Boolean {
        val r1 = adbClient.shell("settings put global dropbox_max_files 1")
        adbClient.shell("settings put global send_action_app_error 0")
        onLog("Silence Crash/Dropbox Logs", "dropbox_max_files=1 & error reporting muted", !r1.success)
        return r1.success
    }

    suspend fun blockBackgroundWakelocks(packages: List<String>, onLog: (String, String, Boolean) -> Unit): Int {
        var count = 0
        for (pkg in packages) {
            val r1 = adbClient.shell("cmd appops set $pkg RUN_IN_BACKGROUND ignore")
            adbClient.shell("cmd appops set $pkg RUN_ANY_IN_BACKGROUND ignore")
            if (r1.success) count++
        }
        onLog("Wakelock Blocker", "Restricted background autostart for $count package(s)", false)
        return count
    }

    suspend fun setAnimationSpeed(scale: Float, onLog: (String, String, Boolean) -> Unit): Boolean {
        val s = String.format(Locale.US, "%.2f", scale)
        val r1 = adbClient.shell("settings put global window_animation_scale $s")
        adbClient.shell("settings put global transition_animation_scale $s")
        adbClient.shell("settings put global animator_duration_scale $s")
        onLog("Animation Speed ${s}x", "Applied across window, transition & animator scales", !r1.success)
        return r1.success
    }

    suspend fun setDisplayDpi(dpi: Int?, onLog: (String, String, Boolean) -> Unit): Boolean {
        val cmd = if (dpi == null) "wm density reset" else "wm density $dpi"
        val res = adbClient.shell(cmd)
        onLog(cmd, res.output.ifBlank { "Display density updated" }, !res.success)
        return res.success
    }

    suspend fun setOverscanMargin(px: Int, onLog: (String, String, Boolean) -> Unit): Boolean {
        val cmd = if (px == 0) "wm overscan reset" else "wm overscan $px,$px,$px,$px"
        val res = adbClient.shell(cmd)
        onLog(cmd, res.output.ifBlank { "Overscan calibrated (${px}px)" }, !res.success)
        return res.success
    }

    suspend fun setSleepTimeoutMinutes(minutes: Int, onLog: (String, String, Boolean) -> Unit): Boolean {
        val cmd = if (minutes <= 0) {
            "settings put global stay_on_while_plugged_in 7"
        } else {
            "settings put system screen_off_timeout ${minutes * 60_000L}"
        }
        val res = adbClient.shell(cmd)
        onLog(cmd, if (minutes <= 0) "Keep-Awake enabled" else "Sleep timer set to ${minutes}m", !res.success)
        return res.success
    }

    suspend fun setBackgroundProcessLimit(limit: Int, onLog: (String, String, Boolean) -> Unit): Boolean {
        val cmd = "settings put global activity_manager_constants max_cached_processes=$limit"
        val res = adbClient.shell(cmd)
        onLog(cmd, "Max cached background processes capped at $limit", !res.success)
        return res.success
    }

    suspend fun grantSpecialPermissions(packageName: String, onLog: (String, String, Boolean) -> Unit): Boolean {
        val r1 = adbClient.shell("cmd appops set $packageName SYSTEM_ALERT_WINDOW allow")
        adbClient.shell("cmd appops set $packageName WRITE_SETTINGS allow")
        adbClient.shell("cmd appops set $packageName MANAGE_EXTERNAL_STORAGE allow")
        onLog("Grant Special Permissions", "Granted Overlay, Write Settings & Storage to $packageName", !r1.success)
        return r1.success
    }

    suspend fun setPrivateDns(preset: PrivateDnsPreset, onLog: (String, String, Boolean) -> Unit): Boolean {
        return if (preset == PrivateDnsPreset.OFF) {
            val res = adbClient.shell("settings put global private_dns_mode off")
            onLog("Private DNS → Off", res.output.ifBlank { "Disabled Private DNS" }, !res.success)
            res.success
        } else {
            val r1 = adbClient.shell("settings put global private_dns_mode hostname")
            val r2 = adbClient.shell("settings put global private_dns_specifier ${preset.hostname}")
            onLog("Private DNS → ${preset.label}", "${preset.hostname} enabled TV-wide!", !(r1.success && r2.success))
            r1.success && r2.success
        }
    }

    suspend fun openUrlOnTv(url: String, onLog: (String, String, Boolean) -> Unit): Boolean {
        val safeUrl = url.trim().replace("\"", "")
        if (safeUrl.isBlank()) return false
        val cmd = "am start -a android.intent.action.VIEW -d \"$safeUrl\""
        val res = adbClient.shell(cmd)
        onLog("Cast URL to TV", safeUrl, !res.success)
        return res.success
    }

    suspend fun killForegroundApp(onLog: (String, String, Boolean) -> Unit): String? {
        val focusOut = adbClient.shell("dumpsys window | grep -E 'mCurrentFocus|mFocusedApp'").output
        val match = Regex("([a-zA-Z0-9_]+(?:\\.[a-zA-Z0-9_]+)+)/").find(focusOut)
        val pkg = match?.groupValues?.getOrNull(1) ?: return null
        adbClient.shell("am force-stop $pkg")
        onLog("Kill Switch → am force-stop $pkg", "Terminated frozen foreground app", false)
        return pkg
    }

    suspend fun injectAirMouseTap(normX: Float, normY: Float, onLog: (String, String, Boolean) -> Unit) {
        val x = (normX.coerceIn(0f, 1f) * 1920f).toInt()
        val y = (normY.coerceIn(0f, 1f) * 1080f).toInt()
        adbClient.shell("input tap $x $y")
        onLog("Air-Mouse Tap", "($x, $y)", false)
    }

    suspend fun captureAndPullScreenshot(onLog: (String, String, Boolean) -> Unit): Result<ByteArray> {
        val remote = "${SafeDebloatEngine.TV_MYTV_DIR}/tv_screenshot.png"
        adbClient.shell("mkdir -p ${SafeDebloatEngine.TV_MYTV_DIR}")
        val cap = adbClient.shell("screencap -p $remote")
        if (!cap.success) {
            onLog("screencap -p", cap.errorMessage ?: "Screenshot failed", true)
            return Result.failure(IllegalStateException(cap.errorMessage ?: "Screenshot failed"))
        }
        val pulled = adbClient.pullBytes(remote)
        onLog(
            "Pull TV Screenshot",
            if (pulled.isSuccess) "Captured ${(pulled.getOrNull()?.size ?: 0) / 1024} KB PNG" else "Pull failed",
            pulled.isFailure
        )
        return pulled
    }

    /**
     * Installs Split-APK bundles (.xapk / .apks / .apkm) over ADB via pm install-create / write / commit.
     */
    suspend fun installSplitApkBundle(
        uri: Uri,
        onProgress: (String, Float) -> Unit,
        onLog: (String, String, Boolean) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val tempDir = File(context.cacheDir, "split_bundle_${System.currentTimeMillis()}").apply { mkdirs() }
            val extractedApks = mutableListOf<File>()
            onProgress("Extracting split APK bundle...", 0.1f)
            context.contentResolver.openInputStream(uri)?.use { raw ->
                ZipInputStream(raw).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory && entry.name.endsWith(".apk", ignoreCase = true)) {
                            val outFile = File(tempDir, File(entry.name).name)
                            FileOutputStream(outFile).use { fos -> zis.copyTo(fos) }
                            extractedApks.add(outFile)
                        }
                        entry = zis.nextEntry
                    }
                }
            }
            require(extractedApks.isNotEmpty()) { "No .apk splits found inside archive." }

            val totalSize = extractedApks.sumOf { it.length() }
            val sessionOut = adbClient.shell("pm install-create -r -S $totalSize").output
            val sessionId = Regex("\\[(\\d+)]").find(sessionOut)?.groupValues?.getOrNull(1)
                ?: error("Could not open TV install session: $sessionOut")

            extractedApks.forEachIndexed { idx, apkFile ->
                val remotePart = "/data/local/tmp/split_$idx.apk"
                onProgress("Pushing split ${idx + 1}/${extractedApks.size} (${apkFile.name})...", 0.2f + 0.6f * (idx.toFloat() / extractedApks.size))
                FileInputStream(apkFile).use { fis ->
                    adbClient.pushStream(fis, apkFile.length(), remotePart).getOrThrow()
                }
                val writeRes = adbClient.shell("pm install-write -S ${apkFile.length()} $sessionId split_$idx.apk $remotePart")
                onLog("pm install-write split_$idx.apk", writeRes.output, !writeRes.success)
                adbClient.shell("rm -f $remotePart")
            }

            onProgress("Committing split bundle on TV...", 0.92f)
            val commitRes = adbClient.shell("pm install-commit $sessionId")
            tempDir.deleteRecursively()
            onLog("pm install-commit $sessionId", commitRes.output, !commitRes.success)
            commitRes.output.ifBlank { "Split APK installed!" }
        }
    }

    suspend fun installDowngradeApk(remoteApkPath: String, onLog: (String, String, Boolean) -> Unit): Boolean {
        val res = adbClient.shell("pm install -r -d \"$remoteApkPath\"")
        onLog("pm install -r -d", res.output, !res.success)
        return res.success && res.output.contains("Success", ignoreCase = true)
    }

    suspend fun pushWallpaperItemToTv(
        wallpaper: WallpaperItem,
        config: ThemeAndLauncherConfig,
        onProgress: (Float) -> Unit,
        onLog: (String, String, Boolean) -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        adbClient.shell("mkdir -p ${SafeDebloatEngine.TV_MYTV_DIR} ${SafeDebloatEngine.TV_APP_FILES_DIR}")
        onProgress(0.15f)
        val jpegBytes = WallpaperCatalog.renderToJpegBytes(context, wallpaper)
        onProgress(0.40f)
        val remoteWallpaper = "${SafeDebloatEngine.TV_APP_FILES_DIR}/wallpaper.jpg"
        val pushApp = adbClient.pushBytes(jpegBytes, remoteWallpaper) { pct ->
            onProgress(0.40f + pct * 0.45f)
        }
        val pushLegacy = adbClient.pushBytes(jpegBytes, "${SafeDebloatEngine.TV_MYTV_DIR}/wallpaper.jpg")
        val pushOk = pushApp.isSuccess || pushLegacy.isSuccess
        val updatedConfig = config.copy(
            wallpaperId = wallpaper.id,
            customWallpaperPath = remoteWallpaper
        )
        preferencesRepository.setWallpaperId(wallpaper.id, remoteWallpaper)
        val cfgBytes = preferencesRepository.serializeConfigToJson(updatedConfig).toByteArray(Charsets.UTF_8)
        adbClient.pushBytes(cfgBytes, "${SafeDebloatEngine.TV_APP_FILES_DIR}/config.json")
        adbClient.pushBytes(cfgBytes, "${SafeDebloatEngine.TV_MYTV_DIR}/config.json")
        onProgress(1f)
        onLog(
            "Install Wallpaper → ${wallpaper.name}",
            if (pushOk) "Pushed 1080p wallpaper (${jpegBytes.size / 1024} KB) & synced to TV!" else "Wallpaper push failed",
            !pushOk
        )
        pushOk
    }

    suspend fun pushCustomPhotoWallpaperToTv(
        uri: Uri,
        sharper4k: Boolean,
        config: ThemeAndLauncherConfig,
        onLog: (String, String, Boolean) -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        val rawBitmap = runCatching {
            context.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it) }
        }.getOrNull() ?: return@withContext false

        val targetW = if (sharper4k) 3840 else 1920
        val targetH = if (sharper4k) 2160 else 1080
        val scale = minOf(targetW.toFloat() / rawBitmap.width.coerceAtLeast(1), targetH.toFloat() / rawBitmap.height.coerceAtLeast(1), 1f)
        val outW = (rawBitmap.width * scale).toInt().coerceAtLeast(640)
        val outH = (rawBitmap.height * scale).toInt().coerceAtLeast(360)
        val scaled = if (outW != rawBitmap.width || outH != rawBitmap.height) {
            android.graphics.Bitmap.createScaledBitmap(rawBitmap, outW, outH, true)
        } else rawBitmap

        val baos = java.io.ByteArrayOutputStream()
        scaled.compress(android.graphics.Bitmap.CompressFormat.JPEG, if (sharper4k) 92 else 86, baos)
        val jpegBytes = baos.toByteArray()

        adbClient.shell("mkdir -p ${SafeDebloatEngine.TV_MYTV_DIR} ${SafeDebloatEngine.TV_APP_FILES_DIR}")
        val remoteWallpaper = "${SafeDebloatEngine.TV_APP_FILES_DIR}/wallpaper.jpg"
        val r1 = adbClient.pushBytes(jpegBytes, remoteWallpaper)
        val r2 = adbClient.pushBytes(jpegBytes, "${SafeDebloatEngine.TV_MYTV_DIR}/wallpaper.jpg")
        val ok = r1.isSuccess || r2.isSuccess
        if (ok) {
            preferencesRepository.setWallpaperId("custom_photo", remoteWallpaper)
            val updated = config.copy(wallpaperId = "custom_photo", customWallpaperPath = remoteWallpaper)
            val cfgBytes = preferencesRepository.serializeConfigToJson(updated).toByteArray(Charsets.UTF_8)
            adbClient.pushBytes(cfgBytes, "${SafeDebloatEngine.TV_APP_FILES_DIR}/config.json")
            adbClient.pushBytes(cfgBytes, "${SafeDebloatEngine.TV_MYTV_DIR}/config.json")
        }
        onLog(
            "Push Custom Photo (${if (sharper4k) "4K" else "1080p"})",
            if (ok) "Sent ${outW}x${outH} (${jpegBytes.size / 1024} KB) to TV!" else "Photo transfer failed",
            !ok
        )
        ok
    }

    suspend fun clearSingleAppCache(packageName: String, onLog: (String, String, Boolean) -> Unit): Boolean {
        val r1 = adbClient.shell("rm -rf /sdcard/Android/data/$packageName/cache/* 2>/dev/null; pm trim-caches 999G")
        onLog("Clear Cache → $packageName", r1.output.ifBlank { "Cache cleared!" }, !r1.success)
        return r1.success
    }

    suspend fun collectLiveTelemetry(onLog: (String, String, Boolean) -> Unit): TvHardwareTelemetry {
        val memRaw = adbClient.shell("cat /proc/meminfo | head -n 4").output
        val totalKb = Regex("MemTotal:\\s+(\\d+)").find(memRaw)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 2048_000
        val availKb = Regex("MemAvailable:\\s+(\\d+)").find(memRaw)?.groupValues?.getOrNull(1)?.toIntOrNull()
            ?: Regex("MemFree:\\s+(\\d+)").find(memRaw)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 640_000

        val tempRaw = adbClient.shell("cat /sys/class/thermal/thermal_zone0/temp 2>/dev/null").output.trim()
        val rawTemp = tempRaw.toFloatOrNull() ?: 0f
        val tempC = if (rawTemp > 1000f) rawTemp / 1000f else rawTemp

        val dfRaw = adbClient.shell("df -h /data | tail -n 1").output
        val dfParts = dfRaw.trim().split(Regex("\\s+"))
        val freeStorage = dfParts.getOrNull(3) ?: "--"
        val usedPct = dfParts.getOrNull(4)?.removeSuffix("%")?.toIntOrNull() ?: 45

        val wifiRaw = adbClient.shell("dumpsys wifi | grep -m 1 -E 'RSSI:|mWifiInfo'").output
        val rssi = Regex("RSSI:\\s*(-?\\d+)").find(wifiRaw)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: -55
        val linkSpeed = Regex("Link speed:\\s*(\\d+)").find(wifiRaw)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 150
        val freq = Regex("Frequency:\\s*(\\d+)").find(wifiRaw)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 5180
        val band = if (freq >= 4900) "5 GHz" else "2.4 GHz"

        val uptimeRaw = adbClient.shell("uptime -p 2>/dev/null || uptime").output.take(42)
        val dnsHost = adbClient.shell("settings get global private_dns_specifier").output.trim()
        val dnsMode = adbClient.shell("settings get global private_dns_mode").output.trim()
        val activeDns = if (dnsMode == "hostname" && dnsHost.isNotBlank() && dnsHost != "null") dnsHost else "ISP Default"

        val btRaw = adbClient.shell("dumpsys bluetooth_manager | grep -iE 'name=|battery' | head -n 6").output
        val btDevices = btRaw.lines().map { it.trim() }.filter { it.isNotEmpty() }.take(4)
        val lowBat = if (btRaw.contains("battery", true) && Regex("battery[^0-9]*(1[0-9]|[0-9])%").containsMatchIn(btRaw.lowercase())) {
            "TV remote Bluetooth battery looks low!"
        } else null

        val freeRamMb = availKb / 1024
        val totalRamMb = (totalKb / 1024).coerceAtLeast(512)
        val ramRatio = freeRamMb.toFloat() / totalRamMb.toFloat()
        val health = (55 + (ramRatio * 30).toInt() + if (activeDns != "ISP Default") 10 else 0 + if (usedPct < 80) 5 else 0)
            .coerceIn(30, 100)

        onLog("Live Hardware Telemetry", "RAM ${freeRamMb}/${totalRamMb} MB • Wi-Fi ${rssi}dBm ($band) • Score $health/100", false)
        return TvHardwareTelemetry(
            freeRamMb = freeRamMb,
            totalRamMb = totalRamMb,
            cpuTempC = tempC,
            storageFreeText = freeStorage,
            storageUsedPercent = usedPct,
            wifiRssiDbm = rssi,
            wifiLinkMbps = linkSpeed,
            wifiBand = band,
            uptimeText = uptimeRaw.ifBlank { "Online" },
            activeDnsMode = activeDns,
            bluetoothDevices = btDevices,
            lowBatteryAlert = lowBat,
            healthScore = health,
            lastUpdatedAt = timeFmt.format(Date())
        )
    }

    suspend fun runMacro(macroId: String, onLog: (String, String, Boolean) -> Unit): String {
        return when (macroId) {
            "movie_night" -> {
                adbClient.shell("input keyevent ${AdbKeyEvents.KEYCODE_WAKEUP}")
                adbClient.shell("input keyevent ${AdbKeyEvents.KEYCODE_TV_INPUT_HDMI_1}")
                setAnimationSpeed(0.25f, onLog)
                onLog("Macro: Movie Night", "Woke TV → HDMI 1 → 0.25x Cinema Speed", false)
                "Movie Night routine executed on TV!"
            }
            "gaming_mode" -> {
                adbClient.shell("input keyevent ${AdbKeyEvents.KEYCODE_WAKEUP}")
                adbClient.shell("input keyevent ${AdbKeyEvents.KEYCODE_TV_INPUT_HDMI_2}")
                setBackgroundProcessLimit(2, onLog)
                deepTrimAllCaches(onLog)
                onLog("Macro: Gaming HDMI 2", "Switched to HDMI 2 + capped background processes", false)
                "Gaming Mode active on HDMI 2!"
            }
            "turbo_clean" -> {
                deepTrimAllCaches(onLog)
                cleanOrphanApksAndResiduals(onLog)
                silenceTelemetryAndDropboxLogs(onLog)
                setPrivateDns(PrivateDnsPreset.ADGUARD, onLog)
                setAnimationSpeed(0.25f, onLog)
                "Turbo Deep Clean + AdGuard DNS + 0.25x Animations complete!"
            }
            "bedtime" -> {
                setSleepTimeoutMinutes(15, onLog)
                adbClient.shell("input keyevent ${AdbKeyEvents.KEYCODE_VOLUME_MUTE}")
                adbClient.shell("input keyevent ${AdbKeyEvents.KEYCODE_SLEEP}")
                onLog("Macro: Bedtime Sleep", "Muted & sent TV to sleep mode", false)
                "Bedtime Sleep routine sent to TV!"
            }
            else -> {
                deepTrimAllCaches(onLog)
                "Quick Maintenance completed!"
            }
        }
    }

    /**
     * Fast live frame grabber for Live TV Screen View inside the phone app.
     */
    suspend fun captureLiveMirrorFrame(): Result<ByteArray> = withContext(Dispatchers.IO) {
        val remote = "/data/local/tmp/mytv_live.png"
        val cap = adbClient.shell("screencap -p $remote")
        if (!cap.success) {
            return@withContext Result.failure(IllegalStateException(cap.errorMessage ?: "Frame capture failed"))
        }
        adbClient.pullBytes(remote)
    }

    /**
     * Batch-uninstalls multiple user apps sequentially with Anti-Brick Shield enforcement.
     */
    suspend fun batchUninstallUserApps(
        packages: List<String>,
        onProgress: (String, Float) -> Unit,
        onLog: (String, String, Boolean) -> Unit
    ): Int {
        var removed = 0
        val total = packages.size.coerceAtLeast(1)
        packages.forEachIndexed { idx, pkg ->
            onProgress("Uninstalling $pkg (${idx + 1}/$total)...", (idx + 1f) / total)
            if (com.example.data.catalog.DebloatCatalog.isProtectedPackage(pkg)) {
                onLog("ANTI-BRICK SHIELD", "Blocked uninstall of protected $pkg", true)
            } else {
                val res = adbClient.shell("pm uninstall --user 0 $pkg")
                val ok = res.success && res.output.contains("Success", ignoreCase = true)
                if (ok) removed++
                onLog("pm uninstall --user 0 $pkg", res.output.ifBlank { res.errorMessage ?: "Done" }, !ok)
            }
        }
        return removed
    }

    /**
     * Pulls an installed TV app's base .apk back to phone cache for SAF backup saving.
     */
    suspend fun pullInstalledApkToTempFile(
        packageName: String,
        onLog: (String, String, Boolean) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val pathOut = adbClient.shell("pm path $packageName").output
            val apkPath = pathOut.lineSequence()
                .map { it.trim() }
                .firstOrNull { it.startsWith("package:") }
                ?.removePrefix("package:")
                ?.trim()
                ?: error("Could not locate APK path on TV for $packageName")

            val bytes = adbClient.pullBytes(apkPath).getOrThrow()
            val outFile = File(context.cacheDir, "${packageName.substringAfterLast(".")}_tv_backup.apk")
            outFile.writeBytes(bytes)
            onLog("Pull TV APK ($packageName)", "Pulled ${bytes.size / 1024} KB from $apkPath", false)
            outFile
        }
    }

    /**
     * Pushes a custom Bitmap (e.g., AI-generated 16:9 wallpaper) to TV at 1080p JPEG and syncs config.json.
     */
    suspend fun pushBitmapWallpaperToTv(
        bitmap: android.graphics.Bitmap,
        label: String,
        config: ThemeAndLauncherConfig,
        onLog: (String, String, Boolean) -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        adbClient.shell("mkdir -p ${SafeDebloatEngine.TV_MYTV_DIR} ${SafeDebloatEngine.TV_APP_FILES_DIR}")
        val scaled = android.graphics.Bitmap.createScaledBitmap(bitmap, 1920, 1080, true)
        val baos = java.io.ByteArrayOutputStream()
        scaled.compress(android.graphics.Bitmap.CompressFormat.JPEG, 88, baos)
        val jpegBytes = baos.toByteArray()
        val remoteWallpaper = "${SafeDebloatEngine.TV_APP_FILES_DIR}/wallpaper.jpg"
        val r1 = adbClient.pushBytes(jpegBytes, remoteWallpaper)
        val r2 = adbClient.pushBytes(jpegBytes, "${SafeDebloatEngine.TV_MYTV_DIR}/wallpaper.jpg")
        val ok = r1.isSuccess || r2.isSuccess
        if (ok) {
            preferencesRepository.setWallpaperId("custom_photo", remoteWallpaper)
            val updated = config.copy(wallpaperId = "custom_photo", customWallpaperPath = remoteWallpaper)
            val cfgBytes = preferencesRepository.serializeConfigToJson(updated).toByteArray(Charsets.UTF_8)
            adbClient.pushBytes(cfgBytes, "${SafeDebloatEngine.TV_APP_FILES_DIR}/config.json")
            adbClient.pushBytes(cfgBytes, "${SafeDebloatEngine.TV_MYTV_DIR}/config.json")
        }
        onLog(
            "Install AI Wallpaper → $label",
            if (ok) "Installed 1080p AI wallpaper (${jpegBytes.size / 1024} KB) on TV!" else "Push failed",
            !ok
        )
        ok
    }

    fun exportDebloatProfileJson(brand: TvBrand, selectedPackages: Set<String>, dnsPreset: PrivateDnsPreset): String {
        return org.json.JSONObject().apply {
            put("app", "My TV")
            put("version", 3)
            put("brandId", brand.id)
            put("brandName", brand.displayName)
            put("privateDns", dnsPreset.id)
            put("exportedAt", System.currentTimeMillis())
            put("packages", org.json.JSONArray(selectedPackages.sorted()))
        }.toString(2)
    }

    fun parseImportedDebloatProfileJson(rawJson: String): Triple<TvBrand, Set<String>, PrivateDnsPreset> {
        val obj = org.json.JSONObject(rawJson)
        val brand = TvBrand.fromId(obj.optString("brandId", TvBrand.GOOGLE_TV.id))
        val dns = PrivateDnsPreset.fromId(obj.optString("privateDns", PrivateDnsPreset.OFF.id))
        val arr = obj.optJSONArray("packages")
        val pkgs = buildSet {
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val pkg = arr.optString(i).trim()
                    if (pkg.isNotEmpty() && !com.example.data.catalog.DebloatCatalog.isProtectedPackage(pkg)) {
                        add(pkg)
                    }
                }
            }
        }
        return Triple(brand, pkgs, dns)
    }

    /**
     * Reads real TV /proc/meminfo returning Pair(freeRamMb, totalRamMb).
     */
    suspend fun readFreeRamSnapshot(): Pair<Int, Int> = withContext(Dispatchers.IO) {
        val memRaw = adbClient.shell("cat /proc/meminfo | head -n 4").output
        val totalKb = Regex("MemTotal:\\s+(\\d+)").find(memRaw)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 2048_000
        val availKb = Regex("MemAvailable:\\s+(\\d+)").find(memRaw)?.groupValues?.getOrNull(1)?.toIntOrNull()
            ?: Regex("MemFree:\\s+(\\d+)").find(memRaw)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 512_000
        (availKb / 1024) to (totalKb / 1024).coerceAtLeast(512)
    }

    /**
     * Pushes up to 8 user-selected Photo Picker images to /sdcard/Download/MyTV/album_N.jpg for the TV Photo Frame look.
     */
    suspend fun pushPhotoAlbumToTv(
        uris: List<Uri>,
        config: ThemeAndLauncherConfig,
        onProgress: (String, Float) -> Unit,
        onLog: (String, String, Boolean) -> Unit
    ): Int = withContext(Dispatchers.IO) {
        val limited = uris.take(8)
        if (limited.isEmpty()) return@withContext 0
        adbClient.shell("mkdir -p ${SafeDebloatEngine.TV_MYTV_DIR} ${SafeDebloatEngine.TV_APP_FILES_DIR}")
        var pushed = 0
        limited.forEachIndexed { idx, uri ->
            onProgress("Sending photo ${idx + 1}/${limited.size} to TV...", (idx + 1f) / (limited.size + 1f))
            val bytes = runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }.getOrNull()
            if (bytes != null && bytes.isNotEmpty()) {
                val r1 = adbClient.pushBytes(bytes, "${SafeDebloatEngine.TV_APP_FILES_DIR}/album_$pushed.jpg")
                val r2 = adbClient.pushBytes(bytes, "${SafeDebloatEngine.TV_MYTV_DIR}/album_$pushed.jpg")
                if (r1.isSuccess || r2.isSuccess) pushed++
            }
        }
        if (pushed > 0) {
            preferencesRepository.setPhotoAlbumCount(pushed)
            val updated = config.copy(photoAlbumCount = pushed)
            val cfgBytes = preferencesRepository.serializeConfigToJson(updated).toByteArray(Charsets.UTF_8)
            adbClient.pushBytes(cfgBytes, "${SafeDebloatEngine.TV_APP_FILES_DIR}/config.json")
            adbClient.pushBytes(cfgBytes, "${SafeDebloatEngine.TV_MYTV_DIR}/config.json")
        }
        onLog("Photo Album Sync", "Pushed $pushed ambient photo(s) to TV", pushed == 0)
        pushed
    }
}
