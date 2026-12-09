package com.example.adb

import android.content.Context
import com.example.data.catalog.DebloatCatalog
import com.example.data.local.PreferencesRepository
import com.example.data.local.RestoreSnapshotEntity
import com.example.data.local.TvRepository
import com.example.data.model.AuditFinding
import com.example.data.model.DebloatPackageRule
import com.example.data.model.InstalledTvApp
import com.example.data.model.ThemeAndLauncherConfig
import com.example.data.model.TvBrand
import com.example.launcher.installer.PmInstallParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream

data class DebloatExecutionSummary(
    val snapshotId: Long,
    val disabledCount: Int,
    val skippedProtectedCount: Int,
    val failedPackages: List<String>,
    val ramFreedMb: Int
)

data class LauncherTakeoverResult(
    val success: Boolean,
    val message: String,
    val verifiedActiveHome: Boolean,
    val detectedStockLauncher: String?
)

/**
 * Safety-first ADB Debloat, Pre-Flight Backup, Resumable Restore, Post-Update Audit,
 * and Auto-Launcher Takeover pipeline.
 */
class SafeDebloatEngine(
    private val context: Context,
    private val adbClient: AdbClient,
    private val tvRepository: TvRepository,
    private val preferencesRepository: PreferencesRepository
) {

    companion object {
        const val TV_MYTV_DIR = "/sdcard/Download/MyTV"
        const val TV_APP_FILES_DIR = "/sdcard/Android/data/com.aistudio.mytv.kzvqmx/files"
        const val MYTV_PACKAGE_NAME = "com.aistudio.mytv.kzvqmx"
        const val MYTV_LAUNCHER_COMPONENT = "com.aistudio.mytv.kzvqmx/com.example.tv.TvLauncherActivity"
    }

    suspend fun isMyTvInstalledOnTv(): Boolean {
        val res = adbClient.shell("pm path $MYTV_PACKAGE_NAME")
        return res.success && res.output.contains("package:", ignoreCase = true)
    }

    suspend fun fetchInstalledPackages(onLog: (String, String, Boolean) -> Unit): List<InstalledTvApp> {
        val enabledRes = adbClient.shell("pm list packages -e")
        onLog("pm list packages -e", "${enabledRes.output.lines().size} enabled packages", !enabledRes.success)
        if (!enabledRes.success) return emptyList()

        val disabledRes = adbClient.shell("pm list packages -d")
        val thirdPartyRes = adbClient.shell("pm list packages -3")

        val enabledSet = parsePackageList(enabledRes.output)
        val disabledSet = parsePackageList(disabledRes.output)
        val thirdPartySet = parsePackageList(thirdPartyRes.output)

        val all = (enabledSet + disabledSet).sorted()
        return all.map { pkg ->
            InstalledTvApp(
                packageName = pkg,
                label = prettifyPackageLabel(pkg),
                isSystem = pkg !in thirdPartySet,
                isEnabled = pkg in enabledSet,
                isLauncher = pkg in DebloatCatalog.STOCK_LAUNCHER_PACKAGES || pkg == context.packageName
            )
        }
    }

    suspend fun detectWifiSetupTrap(onLog: (String, String, Boolean) -> Unit): Boolean {
        val enabledRes = adbClient.shell("pm list packages -e")
        val enabledSet = parsePackageList(enabledRes.output)
        val hasSetupWizard = DebloatCatalog.WIFI_SETUP_TRAP_PACKAGES.any { it in enabledSet }
        if (!hasSetupWizard) return false

        val wifiRes = adbClient.shell("dumpsys wifi | grep -i setupwraith")
        onLog("dumpsys wifi (Wi-Fi trap check)", wifiRes.output.ifBlank { "Setup wizard active" }, false)
        return true
    }

    suspend fun createPreFlightSnapshot(
        tvIp: String,
        tvName: String,
        brand: TvBrand,
        plannedDisables: List<String>,
        onLog: (String, String, Boolean) -> Unit
    ): Long {
        val enabledOut = adbClient.shell("pm list packages -e").output
        val disabledOut = adbClient.shell("pm list packages -d").output
        val globalSettings = adbClient.shell("settings list global").output.take(4000)
        val secureSettings = adbClient.shell("settings list secure").output.take(4000)
        val systemSettings = adbClient.shell("settings list system").output.take(4000)

        val enabledPkgs = parsePackageList(enabledOut)
        val disabledPkgs = parsePackageList(disabledOut)
        val stockLauncher = DebloatCatalog.STOCK_LAUNCHER_PACKAGES.firstOrNull { it in enabledPkgs }
            ?: "com.google.android.apps.tv.launcherx"

        val settingsJson = JSONObject().apply {
            put("global", globalSettings)
            put("secure", secureSettings)
            put("system", systemSettings)
        }.toString()

        val snapshot = RestoreSnapshotEntity(
            tvIp = tvIp,
            tvName = tvName,
            brandId = brand.id,
            enabledPackagesJson = JSONArray(enabledPkgs).toString(),
            disabledPackagesJson = JSONArray(disabledPkgs).toString(),
            settingsSnapshotJson = settingsJson,
            stockLauncherPkg = stockLauncher,
            disabledByMyTvJson = JSONArray(plannedDisables).toString()
        )
        val snapshotId = tvRepository.saveSnapshot(snapshot)
        onLog(
            "Pre-Flight Restore Snapshot #$snapshotId",
            "Backed up ${enabledPkgs.size} enabled & ${disabledPkgs.size} disabled packages + system settings.",
            false
        )
        return snapshotId
    }

    /**
     * Executes safe non-destructive debloat (`pm disable-user --user 0`) sequentially after mandatory backup.
     */
    suspend fun executeSafeDebloat(
        tvIp: String,
        tvName: String,
        brand: TvBrand,
        selectedRules: List<DebloatPackageRule>,
        onProgress: (stepText: String, fraction: Float) -> Unit,
        onLog: (String, String, Boolean) -> Unit
    ): DebloatExecutionSummary {
        onProgress("Capturing mandatory pre-flight backup...", 0.05f)
        val ramBeforeMb = readFreeRamMb()

        val safeTargets = mutableListOf<DebloatPackageRule>()
        var protectedSkipped = 0
        for (rule in selectedRules) {
            if (DebloatCatalog.isProtectedPackage(rule.packageName)) {
                protectedSkipped++
                onLog(
                    "ANTI-BRICK SHIELD",
                    "Blocked protected package ${rule.packageName}",
                    true
                )
            } else {
                safeTargets.add(rule)
            }
        }

        val snapshotId = createPreFlightSnapshot(
            tvIp = tvIp,
            tvName = tvName,
            brand = brand,
            plannedDisables = safeTargets.map { it.packageName },
            onLog = onLog
        )

        var disabledCount = 0
        val failed = mutableListOf<String>()
        val total = safeTargets.size.coerceAtLeast(1)

        safeTargets.forEachIndexed { index, rule ->
            val progress = 0.15f + (0.80f * (index.toFloat() / total.toFloat()))
            onProgress("Disabling ${rule.displayName} (${index + 1}/$total)...", progress)
            val cmd = "pm disable-user --user 0 ${rule.packageName}"
            val res = adbClient.shell(cmd)
            val verified = res.success && (
                res.output.contains("disabled-user", ignoreCase = true) ||
                    res.output.contains("new state", ignoreCase = true)
                )
            if (verified) {
                disabledCount++
                onLog(cmd, res.output.ifBlank { "disabled-user" }, false)
            } else {
                failed.add(rule.packageName)
                onLog(cmd, res.output.ifBlank { res.errorMessage ?: "Not installed on this TV" }, true)
            }
        }

        val ramAfterMb = readFreeRamMb()
        val measuredDelta = (ramAfterMb - ramBeforeMb).coerceAtLeast(0)
        val estimatedDelta = safeTargets.take(disabledCount).sumOf { it.estimatedRamMb }
        val finalRamFreed = if (measuredDelta > 15) measuredDelta else estimatedDelta

        onProgress("Optimization complete", 1f)
        return DebloatExecutionSummary(
            snapshotId = snapshotId,
            disabledCount = disabledCount,
            skippedProtectedCount = protectedSkipped,
            failedPackages = failed,
            ramFreedMb = finalRamFreed
        )
    }

    /**
     * One-Tap "Undo Everything" Resumable Restore:
     * Re-enables packages in reverse order and restores stock launcher.
     */
    suspend fun undoEverythingResumable(
        tvIp: String,
        snapshot: RestoreSnapshotEntity,
        onProgress: (String, Float) -> Unit,
        onLog: (String, String, Boolean) -> Unit
    ): Pair<Int, Int> {
        var queue = tvRepository.getPendingRestoreTasks(tvIp)
        if (queue.isEmpty()) {
            val disabledList = parseJsonArray(snapshot.disabledByMyTvJson).reversed()
            val withStock = (disabledList + snapshot.stockLauncherPkg).distinct()
            tvRepository.queueResumableRestore(snapshot.id, tvIp, withStock)
            queue = tvRepository.getPendingRestoreTasks(tvIp)
        }

        var restored = 0
        var remaining = queue.size
        val total = queue.size.coerceAtLeast(1)

        for ((index, task) in queue.withIndex()) {
            onProgress("Restoring ${task.packageName} (${index + 1}/$total)...", index.toFloat() / total)
            val cmd = "pm enable ${task.packageName}"
            val res = adbClient.shell(cmd)
            if (res.success) {
                tvRepository.completeRestoreTask(task.id)
                restored++
                remaining--
                onLog(cmd, res.output.ifBlank { "enabled" }, false)
            } else {
                onLog(cmd, res.errorMessage ?: "Connection interrupted — queue saved for resume", true)
                return restored to remaining
            }
        }

        // Restore stock home activity
        if (snapshot.stockLauncherPkg.isNotBlank()) {
            val homeCmd = "cmd package set-home-activity ${snapshot.stockLauncherPkg}"
            val res = adbClient.shell(homeCmd)
            onLog(homeCmd, res.output.ifBlank { "Stock launcher restored" }, !res.success)
        }
        tvRepository.clearRestoreTasks(tvIp)
        onProgress("All packages & stock launcher restored", 1f)
        return restored to 0
    }

    /**
     * Post-Update "Check My TV" Auditor:
     * Detects if an OTA firmware update silently re-enabled bloatware or reverted My TV Home.
     */
    suspend fun auditAfterOtaUpdate(
        tvIp: String,
        brand: TvBrand,
        onLog: (String, String, Boolean) -> Unit
    ): List<AuditFinding> {
        val findings = mutableListOf<AuditFinding>()
        val enabledRes = adbClient.shell("pm list packages -e")
        onLog("OTA Audit: pm list packages -e", "Scanning enabled packages...", !enabledRes.success)
        if (!enabledRes.success) return findings

        val enabledSet = parsePackageList(enabledRes.output)
        val latestSnapshot = tvRepository.getLatestSnapshotForTv(tvIp)
        val previouslyDisabled = latestSnapshot?.let { parseJsonArray(it.disabledByMyTvJson).toSet() }.orEmpty()

        val brandRules = DebloatCatalog.rulesForBrand(brand)
        for (rule in brandRules) {
            if (rule.packageName in enabledSet) {
                if (rule.packageName in previouslyDisabled) {
                    findings.add(
                        AuditFinding(
                            packageName = rule.packageName,
                            displayName = rule.displayName,
                            categoryTitle = rule.category.title,
                            reason = "Re-enabled by a TV firmware update after your previous optimization.",
                            severity = "Re-enabled"
                        )
                    )
                } else if (rule.category.defaultEnabled) {
                    findings.add(
                        AuditFinding(
                            packageName = rule.packageName,
                            displayName = rule.displayName,
                            categoryTitle = rule.category.title,
                            reason = "Active OEM bloat/ad package detected on this ${brand.shortName} TV.",
                            severity = "Active Bloat"
                        )
                    )
                }
            }
        }

        // Check active home launcher
        val activityRes = adbClient.shell("dumpsys activity activities | grep -i mResumedActivity")
        onLog("OTA Audit: dumpsys activity", activityRes.output.take(120), false)
        val stockReverted = DebloatCatalog.STOCK_LAUNCHER_PACKAGES.any {
            activityRes.output.contains(it, ignoreCase = true)
        }
        if (stockReverted) {
            findings.add(
                AuditFinding(
                    packageName = "home.launcher",
                    displayName = "Stock Ad-Filled Home Launcher Active",
                    categoryTitle = "Home Launcher",
                    reason = "The manufacturer stock launcher is currently active instead of My TV Home.",
                    severity = "Launcher Reverted"
                )
            )
        }
        return findings
    }

    /**
     * Pushes the Dual-Mode My TV APK (`applicationInfo.sourceDir`) to `/data/local/tmp/cleanyourtv_launcher.apk`,
     * installs via `pm install -r -d`, cleans up temp file, confirms `pm list packages`, sets Home activity,
     * launches cleanly with `-W -S`, and verifies REAL foreground topResumedActivity.
     */
    suspend fun pushAndActivateMyTvLauncher(
        config: ThemeAndLauncherConfig,
        disableStockAfterVerify: Boolean,
        onProgress: (String, Float) -> Unit,
        onLog: (String, String, Boolean) -> Unit
    ): LauncherTakeoverResult = withContext(Dispatchers.IO) {
        val apkFile = File(context.applicationInfo.sourceDir)
        if (!apkFile.exists()) {
            return@withContext LauncherTakeoverResult(
                success = false,
                message = "Could not locate installed APK file on device.",
                verifiedActiveHome = false,
                detectedStockLauncher = null
            )
        }

        val remoteTempApk = "/data/local/tmp/cleanyourtv_launcher.apk"
        onProgress("Preparing TV config folders...", 0.08f)
        adbClient.shellWithExitCode("mkdir -p $TV_MYTV_DIR $TV_APP_FILES_DIR")
        adbClient.shellWithExitCode("rm -f $remoteTempApk")

        onProgress("Pushing My TV dual-mode APK to TV...", 0.15f)
        val pushApk = FileInputStream(apkFile).use { stream ->
            adbClient.pushStream(
                inputStream = stream,
                totalBytes = apkFile.length(),
                remotePath = remoteTempApk,
                onProgress = { pct ->
                    onProgress("Uploading APK (${(pct * 100).toInt()}%)...", 0.15f + pct * 0.42f)
                }
            )
        }
        if (pushApk.isFailure) {
            val err = pushApk.exceptionOrNull()?.message ?: "APK push failed"
            onLog("sync push $remoteTempApk", err, true)
            return@withContext LauncherTakeoverResult(false, err, false, null)
        }
        onLog("sync push $remoteTempApk", "APK uploaded (${apkFile.length() / 1024} KB)", false)

        onProgress("Installing My TV Launcher on TV...", 0.62f)
        var installRes = adbClient.shellWithExitCode("pm install -r -d $remoteTempApk", timeoutMs = 95_000)
        var eval = PmInstallParser.evaluate(installRes)
        onLog("pm install -r -d $remoteTempApk", eval.rawDiagnostics, !eval.succeeded)

        if (!eval.succeeded && eval.isInsufficientStorage) {
            onLog("Auto-Fix Storage", "TV storage low — running pm trim-caches 999G & retrying install...", false)
            adbClient.shellWithExitCode("pm trim-caches 999G", timeoutMs = 30_000)
            installRes = adbClient.shellWithExitCode("pm install -r -d $remoteTempApk", timeoutMs = 95_000)
            eval = PmInstallParser.evaluate(installRes)
            onLog("pm install storage-retry", eval.rawDiagnostics, !eval.succeeded)
        } else if (!eval.succeeded && eval.isRetryableError) {
            onLog("Auto-Fix Retry", "Cleaning stale /data/local/tmp/*.apk and retrying pm install once...", false)
            adbClient.shellWithExitCode("rm -f /data/local/tmp/*.apk")
            FileInputStream(apkFile).use { stream ->
                adbClient.pushStream(stream, apkFile.length(), remoteTempApk)
            }
            installRes = adbClient.shellWithExitCode("pm install -r -d $remoteTempApk", timeoutMs = 95_000)
            eval = PmInstallParser.evaluate(installRes)
            onLog("pm install auto-fix retry", eval.rawDiagnostics, !eval.succeeded)
        }

        // Always remove temp APK from /data/local/tmp/
        adbClient.shellWithExitCode("rm -f $remoteTempApk")

        if (!eval.succeeded) {
            return@withContext LauncherTakeoverResult(
                success = false,
                message = "${eval.summaryReason} (${eval.rawDiagnostics})",
                verifiedActiveHome = false,
                detectedStockLauncher = null
            )
        }

        // Confirm package exists in pm list packages (or cmd package dump) BEFORE changing Home or disabling stock launcher
        val listCheck = adbClient.shellWithExitCode("pm list packages $MYTV_PACKAGE_NAME")
        var pkgConfirmed = listCheck.output.lineSequence().any { it.trim() == "package:$MYTV_PACKAGE_NAME" }
        if (!pkgConfirmed) {
            val dumpCheck = adbClient.shellWithExitCode("cmd package dump $MYTV_PACKAGE_NAME | grep -m 1 \"Package \\[$MYTV_PACKAGE_NAME\\]\"")
            pkgConfirmed = dumpCheck.exitCode == 0 && dumpCheck.output.contains("Package [$MYTV_PACKAGE_NAME]")
        }
        onLog("pm list packages $MYTV_PACKAGE_NAME", if (pkgConfirmed) "Confirmed installed" else "Package not found! (${listCheck.formatRawDiagnostics()})", !pkgConfirmed)
        if (!pkgConfirmed) {
            return@withContext LauncherTakeoverResult(
                success = false,
                message = "Package $MYTV_PACKAGE_NAME was not found after install.",
                verifiedActiveHome = false,
                detectedStockLauncher = null
            )
        }

        onProgress("Syncing custom color theme & dock config.json...", 0.76f)
        syncConfigToTv(config, onLog)

        onProgress("Setting My TV as default Home Launcher...", 0.84f)
        val setHomeRes = adbClient.shellWithExitCode("cmd package set-home-activity $MYTV_LAUNCHER_COMPONENT")
        onLog("cmd package set-home-activity [exit=${setHomeRes.exitCode}]", setHomeRes.output.ifBlank { "OK" }, !setHomeRes.success)

        // Launch cleanly with -W -S so stale singleTask instances never emit "Activity not started" warning!
        val startCmd = "am start -W -S -a android.intent.action.MAIN -c android.intent.category.HOME -n $MYTV_LAUNCHER_COMPONENT --es look_id \"${config.launcherLookId}\""
        val startRes = adbClient.shellWithExitCode(startCmd)
        onLog("am start TvLauncherActivity [exit=${startRes.exitCode}]", startRes.output.ifBlank { "Started" }, !startRes.success)

        kotlinx.coroutines.delay(900L)
        val fgActivity = readRealForegroundActivity()
        val verified = fgActivity.contains(MYTV_PACKAGE_NAME, ignoreCase = true)
        onLog(
            "Verify Foreground Activity",
            if (verified) "Verified LIVE in foreground: $fgActivity" else "Foreground is: ${fgActivity.ifBlank { "unknown" }}",
            !verified
        )

        val enabledSet = parsePackageList(adbClient.shellWithExitCode("pm list packages -e").output)
        val detectedStock = DebloatCatalog.STOCK_LAUNCHER_PACKAGES.firstOrNull { it in enabledSet }

        if (disableStockAfterVerify && verified && detectedStock != null) {
            onProgress("Disabling stock launcher ($detectedStock)...", 0.95f)
            val disableRes = adbClient.shellWithExitCode("pm disable-user --user 0 $detectedStock")
            onLog("pm disable-user --user 0 $detectedStock [exit=${disableRes.exitCode}]", disableRes.output, !disableRes.success)
            if (disableRes.success) {
                adbClient.shellWithExitCode("cmd package set-home-activity $MYTV_LAUNCHER_COMPONENT")
            }
        }

        onProgress(if (verified) "My TV Launcher is LIVE!" else "Installed — verify on TV", 1f)
        LauncherTakeoverResult(
            success = verified || startRes.success,
            message = if (verified) {
                "My TV Launcher installed & verified LIVE on your TV ($fgActivity)!"
            } else {
                "Installed $MYTV_PACKAGE_NAME, but foreground reported \"$fgActivity\". Check Live ADB Logs."
            },
            verifiedActiveHome = verified,
            detectedStockLauncher = detectedStock
        )
    }

    /**
     * Immediately applies any chosen TV Launcher Look (Apple TV, Projectivy, OLED Minimal, etc.)
     * LIVE on the connected TV: auto-installs My TV APK if missing, pushes the look's 1080p wallpaper
     * and config.json to zero-permission app-specific storage, sets default home activity, launches
     * with `-W -S` (preventing stale singleTask warnings), and verifies real foreground focus!
     */
    suspend fun applyLauncherLookLiveOnTv(
        look: com.example.ui.theme.TvLauncherLook,
        config: ThemeAndLauncherConfig,
        onProgress: (String, Float) -> Unit,
        onLog: (String, String, Boolean) -> Unit
    ): LauncherTakeoverResult = withContext(Dispatchers.IO) {
        val installed = isMyTvInstalledOnTv()
        if (!installed) {
            onProgress("Installing My TV Launcher on TV first...", 0.10f)
            onLog("Auto-Install Launcher", "My TV Launcher not found on TV — installing automatically...", false)
            val installResult = pushAndActivateMyTvLauncher(
                config = config,
                disableStockAfterVerify = false,
                onProgress = { msg, pct -> onProgress(msg, 0.10f + pct * 0.55f) },
                onLog = onLog
            )
            if (!installResult.success) {
                return@withContext installResult
            }
        }

        onProgress("Pushing ${look.name} wallpaper & layout to TV...", 0.70f)
        adbClient.shellWithExitCode("mkdir -p $TV_MYTV_DIR $TV_APP_FILES_DIR")
        val wp = com.example.ui.theme.WallpaperCatalog.byId(look.wallpaperId)
        val jpegBytes = runCatching {
            com.example.ui.theme.WallpaperCatalog.renderToJpegBytes(context, wp)
        }.getOrNull()
        val finalConfig = if (jpegBytes != null && jpegBytes.isNotEmpty()) {
            val remoteWp = "$TV_APP_FILES_DIR/wallpaper.jpg"
            adbClient.pushBytes(jpegBytes, remoteWp)
            adbClient.pushBytes(jpegBytes, "$TV_MYTV_DIR/wallpaper.jpg")
            onLog("Push Look Wallpaper", "${wp.name} (${jpegBytes.size / 1024} KB) synced", false)
            config.copy(
                launcherLookId = look.id,
                tvLauncherStyle = look.fallbackStyle,
                wallpaperId = look.wallpaperId,
                customWallpaperPath = remoteWp
            )
        } else {
            config.copy(
                launcherLookId = look.id,
                tvLauncherStyle = look.fallbackStyle,
                wallpaperId = look.wallpaperId
            )
        }

        syncConfigToTv(finalConfig, onLog)

        onProgress("Activating ${look.name} on TV screen...", 0.88f)
        val setHomeRes = adbClient.shellWithExitCode("cmd package set-home-activity $MYTV_LAUNCHER_COMPONENT")
        onLog("cmd package set-home-activity [exit=${setHomeRes.exitCode}]", setHomeRes.output.ifBlank { "OK" }, !setHomeRes.success)

        // Use -W -S so stale singleTask instances are restarted cleanly with the new look_id & wallpaper!
        val startCmd = "am start -W -S -a android.intent.action.MAIN -c android.intent.category.HOME -n $MYTV_LAUNCHER_COMPONENT --es look_id \"${look.id}\""
        val startRes = adbClient.shellWithExitCode(startCmd)
        onLog("am start TvLauncherActivity (${look.id}) [exit=${startRes.exitCode}]", startRes.output.ifBlank { "Launched" }, !startRes.success)

        kotlinx.coroutines.delay(800L)
        val fgActivity = readRealForegroundActivity()
        val verified = fgActivity.contains(MYTV_PACKAGE_NAME, ignoreCase = true)
        onLog(
            "Verify Foreground Look",
            if (verified) "Verified LIVE in foreground: $fgActivity" else "Foreground reported: ${fgActivity.ifBlank { "unknown" }}",
            !verified
        )
        val enabledSet = parsePackageList(adbClient.shellWithExitCode("pm list packages -e").output)
        val detectedStock = DebloatCatalog.STOCK_LAUNCHER_PACKAGES.firstOrNull { it in enabledSet }

        onProgress(if (verified) "${look.name} is LIVE on your TV!" else "Look synced — verify on TV", 1f)
        LauncherTakeoverResult(
            success = verified || startRes.success,
            message = if (verified) {
                "\"${look.name}\" is now LIVE on your TV Home screen!"
            } else {
                "\"${look.name}\" synced, but foreground reported \"$fgActivity\"."
            },
            verifiedActiveHome = verified,
            detectedStockLauncher = detectedStock
        )
    }

    private suspend fun readRealForegroundActivity(): String {
        val topRes = adbClient.shellWithExitCode("dumpsys activity activities | grep -E 'topResumedActivity|mResumedActivity|ResumedActivity' | head -n 3")
        val regex = Regex("([a-zA-Z0-9_]+(?:\\.[a-zA-Z0-9_]+)+/[a-zA-Z0-9_.\\$]+)")
        val fromActivities = regex.find(topRes.output)?.groupValues?.getOrNull(1)
        if (!fromActivities.isNullOrBlank()) return fromActivities
        val winRes = adbClient.shellWithExitCode("dumpsys window | grep -E 'mCurrentFocus|mFocusedApp' | head -n 3")
        return regex.find(winRes.output)?.groupValues?.getOrNull(1) ?: ""
    }

    /**
     * Safety rollback: re-enables stock TV launcher (if disabled) and switches home back to it.
     */
    suspend fun restoreStockLauncher(
        preferredStockPkg: String?,
        onLog: (String, String, Boolean) -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        val targetStock = preferredStockPkg ?: run {
            val allRaw = adbClient.shell("pm list packages").output
            val allSet = parsePackageList(allRaw)
            DebloatCatalog.STOCK_LAUNCHER_PACKAGES.firstOrNull { it in allSet }
        }
        if (targetStock != null) {
            val enableRes = adbClient.shell("pm enable $targetStock")
            onLog("Restore TV Home (pm enable)", "$targetStock → ${enableRes.output.ifBlank { "OK" }}", !enableRes.success)
            val resolveRes = adbClient.shell("cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME $targetStock")
            val comp = resolveRes.output.lineSequence().map { it.trim() }.lastOrNull { it.contains("/") }
            if (comp != null) {
                adbClient.shell("cmd package set-home-activity --user 0 $comp")
                adbClient.shell("cmd package set-home-activity $comp")
                adbClient.shell("cmd role add-role-holder --user 0 android.app.role.HOME $targetStock")
                adbClient.shell("am start -n $comp")
            } else {
                adbClient.shell("cmd role add-role-holder --user 0 android.app.role.HOME $targetStock")
                adbClient.shell("monkey -p $targetStock 1")
            }
            onLog("Restore TV Home", "Restored previous TV home ($targetStock)", false)
            true
        } else {
            adbClient.shell("input keyevent 3")
            onLog("Restore Stock Launcher", "Sent HOME key fallback", false)
            false
        }
    }

    suspend fun syncConfigToTv(
        config: ThemeAndLauncherConfig,
        onLog: (String, String, Boolean) -> Unit
    ): Boolean {
        adbClient.shell("mkdir -p $TV_MYTV_DIR $TV_APP_FILES_DIR")
        val bytes = preferencesRepository.serializeConfigToJson(config).toByteArray(Charsets.UTF_8)
        val appResult = adbClient.pushBytes(bytes, "$TV_APP_FILES_DIR/config.json")
        val legacyResult = adbClient.pushBytes(bytes, "$TV_MYTV_DIR/config.json")
        val ok = appResult.isSuccess || legacyResult.isSuccess
        val themeName = com.example.ui.theme.ThemeCatalog.byId(config.themeId).name
        onLog(
            "sync push config.json (dual-dir)",
            if (ok) "Synced look=${config.launcherLookId}, theme=$themeName" else "Sync failed",
            !ok
        )
        return ok
    }

    suspend fun disableAdbDebuggingForUsbPower(onLog: (String, String, Boolean) -> Unit): Boolean {
        val cmd = "settings put global adb_enabled 0"
        val res = adbClient.shell(cmd)
        onLog(cmd, res.output.ifBlank { "USB Debugging turned off to restore TV USB port power" }, !res.success)
        return res.success
    }

    private suspend fun readFreeRamMb(): Int {
        val memOut = adbClient.shell("dumpsys meminfo | grep -i \"Free RAM\"")
        val regex = Regex("([0-9,]+)\\s*[Kk]")
        val match = regex.find(memOut.output) ?: return 0
        val kb = match.groupValues[1].replace(",", "").toIntOrNull() ?: 0
        return kb / 1024
    }

    private fun parsePackageList(raw: String): Set<String> {
        return raw.lineSequence()
            .map { it.trim() }
            .filter { it.startsWith("package:") }
            .map { it.removePrefix("package:").substringBefore("=").trim() }
            .filter { it.isNotEmpty() }
            .toSet()
    }

    private fun parseJsonArray(json: String): List<String> {
        return runCatching {
            val arr = JSONArray(json)
            List(arr.length()) { arr.getString(it) }
        }.getOrDefault(emptyList())
    }

    private fun prettifyPackageLabel(pkg: String): String {
        val last = pkg.substringAfterLast(".")
        return last.replace("_", " ").replaceFirstChar { it.uppercase() }
    }
}
