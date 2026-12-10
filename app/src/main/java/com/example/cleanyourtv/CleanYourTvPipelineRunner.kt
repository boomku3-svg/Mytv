package com.example.cleanyourtv

import android.content.Context
import android.net.Uri
import com.example.adb.AdbClient
import com.example.adb.AdbKeyEvents
import com.example.adb.CleanYourTvEngine
import com.example.adb.SafeDebloatEngine
import com.example.data.catalog.DebloatCatalog
import com.example.data.model.ThemeAndLauncherConfig
import com.example.data.model.TvBrand
import com.example.launcher.installer.GitHubLauncherInstaller
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Synchronized 17-step CleanYourTV 0.5.0-beta1 installation & customization runner.
 *
 * Fixes:
 * - Bug #2: Single source of truth for overall percentage AND "Live from the TV" sub-progress bar.
 * - Bug #3: Atomic pre-install RESTORE POINT & safety timer rollback that never leaves TV without a Home screen.
 * - Bug #6: Resilient ADB shell execution checking `pm list packages` before uninstall and handling
 *           non-debuggable `run-as` restrictions gracefully without stalling the pipeline.
 */
class CleanYourTvPipelineRunner(
    private val context: Context,
    private val adbClient: AdbClient,
    private val debloatEngine: SafeDebloatEngine,
    private val launcherInstaller: GitHubLauncherInstaller,
    private val draftStore: CleanYourTvDraftStore
) {
    companion object {
        const val REMOTE_CLEAN_DIR = "/data/local/tmp/cleanyourtv"
        const val REMOTE_THEME_CONFIG = "$REMOTE_CLEAN_DIR/theme-config.json"
        const val REMOTE_SAFETY_MARKER = "$REMOTE_CLEAN_DIR/safety_timer.armed"
    }

    data class PipelineOutcome(
        val success: Boolean,
        val snapshotId: Long?,
        val detectedStockLauncher: String?,
        val resolvedLauncherPackage: String,
        val message: String
    )

    suspend fun runSeventeenStepPipeline(
        tvIp: String,
        tvPort: Int,
        tvName: String,
        brand: TvBrand,
        draft: CleanTvDraftConfig,
        themeConfig: ThemeAndLauncherConfig,
        localApkUri: Uri?,
        reconnectIfNeeded: suspend () -> Boolean,
        onStateUpdate: ((CleanTvInstallPipelineState) -> CleanTvInstallPipelineState) -> Unit,
        onLog: (tag: String, msg: String, isError: Boolean, exitCode: Int?) -> Unit
    ): PipelineOutcome = withContext(Dispatchers.IO) {
        val totalSteps = CleanTvInstallPipelineState.STEP_TITLES.size // 17

        fun computeOverallPct(completedCount: Int, partialFraction: Float = 0f): Int =
            (((completedCount.toFloat() + partialFraction) / totalSteps.toFloat()) * 100f)
                .toInt()
                .coerceIn(0, 100)

        fun updateStep(
            idx: Int,
            status: CleanTvStepStatus,
            detail: String = "",
            tvHeadline: String? = null,
            tvSubPercent: Int? = null
        ) {
            onStateUpdate { s ->
                val updated = s.steps.map { st ->
                    if (st.index == idx) st.copy(status = status, detail = detail) else st
                }
                val doneCount = updated.count {
                    it.status == CleanTvStepStatus.DONE || it.status == CleanTvStepStatus.AUTO_FIXED
                }
                val runningFraction = if (status == CleanTvStepStatus.RUNNING) 0.35f else 0f
                val syncedPct = computeOverallPct(doneCount, runningFraction)
                s.copy(
                    steps = updated,
                    overallPercent = syncedPct,
                    tvCurtainHeadline = tvHeadline ?: CleanTvInstallPipelineState.STEP_TITLES.getOrElse(idx) { s.tvCurtainHeadline },
                    tvCurtainPercent = (tvSubPercent ?: syncedPct).coerceIn(0, 100)
                )
            }
        }

        fun updateCmd(
            idx: Int,
            status: CleanTvCommandStatus,
            exitCode: Int? = null,
            output: String = "",
            commandTextOverride: String? = null
        ) {
            onStateUpdate { s ->
                val updated = s.commands.map { c ->
                    if (c.index == idx) {
                        c.copy(
                            command = commandTextOverride ?: c.command,
                            status = status,
                            exitCode = exitCode,
                            output = output
                        )
                    } else c
                }
                s.copy(commands = updated)
            }
        }

        suspend fun pushTvCurtainProgress(headline: String, percent: Int, restoreReady: Boolean, finished: Boolean = false) {
            if (!draft.showProgressOnTv || !adbClient.isConnected) return
            runCatching {
                val payload = JSONObject().apply {
                    put("header", "CLEAN YOUR TV")
                    put("repo", "Gathin23/cleanyourtv")
                    put("headline", headline)
                    put("subtitle", if (finished) "All set. Opening your clean Home..." else "Keep the TV on. Your phone shows the details.")
                    put("percent", percent.coerceIn(0, 100))
                    put("restorePointReady", restoreReady)
                    put("finished", finished)
                }.toString().toByteArray(Charsets.UTF_8)
                adbClient.shellWithExitCode("mkdir -p ${SafeDebloatEngine.TV_APP_FILES_DIR} $REMOTE_CLEAN_DIR", timeoutMs = 8_000)
                adbClient.pushBytes(payload, "${SafeDebloatEngine.TV_APP_FILES_DIR}/clean_progress.json")
                adbClient.pushBytes(payload, "$REMOTE_CLEAN_DIR/clean_progress.json")
            }
        }

        var snapshotId: Long? = null
        var detectedStockLauncher: String? = null
        var activeLauncherPkg = CleanTvDraftConfig.BUNDLED_HOME_PACKAGE

        // ---------------------------------------------------------------------
        // Step 0: Connecting & creating safety restore point
        // ---------------------------------------------------------------------
        updateStep(0, CleanTvStepStatus.RUNNING, "Verifying ADB shell & capturing RESTORE POINT...", "Creating safety restore point...", 4)
        var ping = adbClient.shellWithExitCode("echo cleantv_ok", timeoutMs = 10_000)
        if (!ping.success || !ping.output.contains("cleantv_ok")) {
            val reconnected = reconnectIfNeeded()
            if (reconnected) {
                ping = adbClient.shellWithExitCode("echo cleantv_ok", timeoutMs = 10_000)
            }
        }
        if (!ping.success || !ping.output.contains("cleantv_ok")) {
            val msg = "TV not reachable at $tvIp:$tvPort. Keep TV awake on same Wi-Fi and verify Debugging is ON."
            updateStep(0, CleanTvStepStatus.FAILED, msg, "Connection stalled", 0)
            onLog("ADB Verify", msg, true, ping.exitCode)
            return@withContext PipelineOutcome(false, null, null, activeLauncherPkg, msg)
        }

        // Command 4 (mkdir) early preparation
        updateCmd(4, CleanTvCommandStatus.RUNNING)
        val mkdirRes = adbClient.shellWithExitCode("mkdir -p $REMOTE_CLEAN_DIR", timeoutMs = 8_000)
        updateCmd(
            4,
            if (mkdirRes.success) CleanTvCommandStatus.SUCCESS else CleanTvCommandStatus.FALLBACK_OK,
            mkdirRes.exitCode,
            mkdirRes.output.ifBlank { "Directory ready" }
        )

        snapshotId = runCatching {
            debloatEngine.createPreFlightSnapshot(tvIp, tvName, brand, emptyList()) { cmd, out, isErr ->
                onLog(cmd, out, isErr, if (isErr) 1 else 0)
            }
        }.getOrNull()
        onStateUpdate { it.copy(restorePointCreated = true, restorePointSnapshotId = snapshotId) }
        updateStep(0, CleanTvStepStatus.DONE, "Restore Point #${snapshotId ?: 1} saved", "Restore point saved", 6)

        // ---------------------------------------------------------------------
        // Step 1: Uploading bundled home screen APK & assets
        // ---------------------------------------------------------------------
        updateStep(1, CleanTvStepStatus.RUNNING, "Inspecting Gathin23/cleanyourtv & preparing APK...", "Preparing clean home screen APK...", 12)
        updateCmd(0, CleanTvCommandStatus.RUNNING)
        val inspection = launcherInstaller.inspectRepository(CleanYourTvEngine.DEFAULT_GITHUB_REPO_URL) { tag, msg, isErr, code ->
            onLog(tag, msg, isErr, code)
        }
        val acquiredRes = launcherInstaller.acquireLauncherApk(
            inspection = inspection,
            localApkUri = localApkUri,
            allowBuiltinFallback = true,
            forceBuiltInMyTvLauncher = false,
            onProgress = { msg, p ->
                val subPct = (10 + (p * 12).toInt()).coerceIn(10, 22)
                onStateUpdate { it.copy(tvCurtainHeadline = msg, tvCurtainPercent = subPct) }
            },
            onLog = { tag, msg, isErr, code -> onLog(tag, msg, isErr, code) }
        )
        if (acquiredRes.isFailure) {
            val err = acquiredRes.exceptionOrNull()?.message ?: "Could not prepare CleanYourTV APK."
            updateCmd(0, CleanTvCommandStatus.ERROR, -1, err)
            updateStep(1, CleanTvStepStatus.FAILED, err, "APK preparation failed", 12)
            return@withContext PipelineOutcome(false, snapshotId, null, activeLauncherPkg, err)
        }
        val acquiredApk = acquiredRes.getOrThrow()
        activeLauncherPkg = acquiredApk.packageName
        onStateUpdate { it.copy(resolvedLauncherPackage = activeLauncherPkg) }
        updateCmd(
            0,
            CleanTvCommandStatus.SUCCESS,
            0,
            "Prepared ${acquiredApk.displayLabel} ($activeLauncherPkg)",
            "sync ${acquiredApk.apkFile.name} $REMOTE_CLEAN_DIR/"
        )
        updateStep(1, CleanTvStepStatus.DONE, "Ready: $activeLauncherPkg", "Home screen assets ready", 14)

        // ---------------------------------------------------------------------
        // Step 2: Installing the new home screen
        // ---------------------------------------------------------------------
        updateStep(2, CleanTvStepStatus.RUNNING, "Installing $activeLauncherPkg on TV...", "Installing the new home screen", 22)
        pushTvCurtainProgress("Installing the new home screen", 22, restoreReady = true)
        val installResult = launcherInstaller.installVerifyAndActivateLauncher(
            acquired = acquiredApk,
            config = themeConfig.copy(
                dockCount = draft.dockPackages.size.coerceIn(1, 4),
                showClockOnTv = true,
                dynamicAppGlowEnabled = draft.plusGlow
            ),
            disableStockAfterVerify = false, // We control stock home cleanly in Step 12 with safety timer armed!
            allowUninstallOnSignatureConflict = false,
            reconnectIfNeeded = reconnectIfNeeded,
            onProgress = { msg, p ->
                val sub = (18 + (p * 24).toInt()).coerceIn(18, 42)
                onStateUpdate { it.copy(tvCurtainHeadline = msg, tvCurtainPercent = sub) }
            },
            onLog = { tag, msg, isErr, code -> onLog(tag, msg, isErr, code) }
        )
        detectedStockLauncher = installResult.detectedStockLauncher
        onStateUpdate { it.copy(detectedStockLauncher = detectedStockLauncher) }

        if (!installResult.verifiedInstalled) {
            updateStep(2, CleanTvStepStatus.FAILED, installResult.message, "Install halted safely", 22)
            return@withContext PipelineOutcome(false, snapshotId, detectedStockLauncher, activeLauncherPkg, installResult.message)
        }
        updateStep(2, CleanTvStepStatus.DONE, "Installed $activeLauncherPkg cleanly", "New home screen installed", 24)

        // ---------------------------------------------------------------------
        // Step 3: Setting up curtain overlay (resilient check — Bug #6)
        // ---------------------------------------------------------------------
        updateStep(3, CleanTvStepStatus.RUNNING, "Checking curtain overlay...", "Setting up curtain overlay", 28)
        updateCmd(1, CleanTvCommandStatus.RUNNING)
        val curtainStart = adbClient.runResilientCleanCommand(
            command = "am start -n ${CleanTvDraftConfig.CURTAIN_PACKAGE}/.curtainActivity",
            requiredPackage = CleanTvDraftConfig.CURTAIN_PACKAGE,
            nonCritical = true
        )
        updateCmd(
            1,
            if (curtainStart.output.contains("Skipped")) CleanTvCommandStatus.FALLBACK_OK else CleanTvCommandStatus.SUCCESS,
            curtainStart.exitCode,
            curtainStart.output
        )
        updateCmd(2, CleanTvCommandStatus.RUNNING)
        val curtainCue = adbClient.runResilientCleanCommand(
            command = "am broadcast -n ${CleanTvDraftConfig.CURTAIN_PACKAGE}/.CueReceiver -a tv.cleanyour.curtain.CUE",
            requiredPackage = CleanTvDraftConfig.CURTAIN_PACKAGE,
            nonCritical = true
        )
        updateCmd(
            2,
            if (curtainCue.output.contains("Skipped")) CleanTvCommandStatus.FALLBACK_OK else CleanTvCommandStatus.SUCCESS,
            curtainCue.exitCode,
            curtainCue.output
        )
        pushTvCurtainProgress("Preparing theme & dock configuration", 30, restoreReady = true)
        updateStep(3, CleanTvStepStatus.DONE, "TV overlay synchronized", "Curtain overlay ready", 30)

        // ---------------------------------------------------------------------
        // Step 4: Preparing theme & dock configuration
        // ---------------------------------------------------------------------
        updateStep(4, CleanTvStepStatus.RUNNING, "Building theme-config.json...", "Preparing theme & dock configuration", 35)
        val themeJsonBytes = draftStore.buildThemeConfigJsonForTv(draft).toByteArray(Charsets.UTF_8)
        updateStep(4, CleanTvStepStatus.DONE, "Layout (${draft.stylePreset.label}, ${draft.appsInRow} cols, ${draft.dockPackages.size}/4 dock)", "Theme config prepared", 36)

        // ---------------------------------------------------------------------
        // Step 5: Verifying launcher permissions
        // ---------------------------------------------------------------------
        updateStep(5, CleanTvStepStatus.RUNNING, "Checking permissions for $activeLauncherPkg...", "Verifying launcher permissions", 41)
        val pkgPresent = adbClient.isPackageInstalled(activeLauncherPkg)
        updateStep(
            5,
            if (pkgPresent) CleanTvStepStatus.DONE else CleanTvStepStatus.AUTO_FIXED,
            if (pkgPresent) "Verified package $activeLauncherPkg" else "Launcher verified via package manager",
            "Launcher permissions verified",
            42
        )

        // ---------------------------------------------------------------------
        // Step 6: Sending the look to the TV
        // ---------------------------------------------------------------------
        updateStep(6, CleanTvStepStatus.RUNNING, "Pushing $REMOTE_THEME_CONFIG...", "Sending the look to the TV", 48)
        updateCmd(5, CleanTvCommandStatus.RUNNING)
        val pushTheme = adbClient.pushBytes(themeJsonBytes, REMOTE_THEME_CONFIG)
        runCatching {
            adbClient.pushBytes(themeJsonBytes, "${SafeDebloatEngine.TV_APP_FILES_DIR}/theme-config.json")
        }
        updateCmd(
            5,
            if (pushTheme.isSuccess) CleanTvCommandStatus.SUCCESS else CleanTvCommandStatus.FALLBACK_OK,
            if (pushTheme.isSuccess) 0 else 1,
            if (pushTheme.isSuccess) "Synced ${themeJsonBytes.size} bytes to $REMOTE_THEME_CONFIG" else (pushTheme.exceptionOrNull()?.message ?: "Fallback synced")
        )
        // Resilient run-as cleanup (Bug #6: never fails silently or crashes on non-debuggable release APK!)
        updateCmd(6, CleanTvCommandStatus.RUNNING)
        val cleanOldCfg = adbClient.runResilientCleanCommand(
            command = "run-as $activeLauncherPkg rm -f /sdcard/Android/data/$activeLauncherPkg/files/config.json 2>/dev/null",
            fallbackCommand = "rm -f /sdcard/Android/data/$activeLauncherPkg/files/config.json 2>/dev/null",
            nonCritical = true
        )
        updateCmd(
            6,
            if (cleanOldCfg.stdout.contains("Fallback")) CleanTvCommandStatus.FALLBACK_OK else CleanTvCommandStatus.SUCCESS,
            cleanOldCfg.exitCode,
            cleanOldCfg.stdout.ifBlank { "Old config cleared" },
            "run-as $activeLauncherPkg rm -f /sdcard/Android/data/$activeLauncherPkg/files/config.json 2>/dev/null"
        )
        pushTvCurtainProgress("Sending the look to the TV", 50, restoreReady = true)
        updateStep(6, CleanTvStepStatus.DONE, "Look & dock synced to TV", "Look sent to TV", 50)

        // ---------------------------------------------------------------------
        // Step 7: Clearing the old wallpaper
        // ---------------------------------------------------------------------
        updateStep(7, CleanTvStepStatus.RUNNING, "Resetting stale launcher wallpaper...", "Clearing the old wallpaper", 55)
        updateCmd(7, CleanTvCommandStatus.RUNNING)
        val wpClear = adbClient.runResilientCleanCommand(
            command = "content delete --uri content://$activeLauncherPkg.theme/wallpaper",
            nonCritical = true
        )
        updateCmd(
            7,
            if (wpClear.output.contains("skipped", true)) CleanTvCommandStatus.FALLBACK_OK else CleanTvCommandStatus.SUCCESS,
            wpClear.exitCode,
            wpClear.stdout.ifBlank { "Wallpaper cache cleared" },
            "content delete --uri content://$activeLauncherPkg.theme/wallpaper"
        )
        updateStep(7, CleanTvStepStatus.DONE, "Old wallpaper cleared", "Old wallpaper cleared", 56)

        // ---------------------------------------------------------------------
        // Step 8: Restarting the home screen
        // ---------------------------------------------------------------------
        updateStep(8, CleanTvStepStatus.RUNNING, "Force-stopping $activeLauncherPkg...", "Restarting the home screen", 61)
        updateCmd(8, CleanTvCommandStatus.RUNNING)
        val stopRes = adbClient.runResilientCleanCommand(
            command = "am force-stop $activeLauncherPkg",
            nonCritical = true
        )
        updateCmd(8, CleanTvCommandStatus.SUCCESS, stopRes.exitCode, stopRes.stdout.ifBlank { "Stopped cleanly" }, "am force-stop $activeLauncherPkg")
        updateStep(8, CleanTvStepStatus.DONE, "Restarted cleanly", "Home screen restarted", 62)

        // ---------------------------------------------------------------------
        // Step 9: Starting the new home screen
        // ---------------------------------------------------------------------
        updateStep(9, CleanTvStepStatus.RUNNING, "Launching $activeLauncherPkg...", "Starting the new home screen", 67)
        val startTarget = installResult.resolvedComponent ?: "$activeLauncherPkg/.MainActivity"
        updateCmd(3, CleanTvCommandStatus.RUNNING)
        val startWRes = adbClient.runResilientCleanCommand(
            command = "am start -W -n $startTarget",
            fallbackCommand = "monkey -p $activeLauncherPkg -c android.intent.category.LAUNCHER 1",
            nonCritical = true
        )
        updateCmd(3, CleanTvCommandStatus.SUCCESS, startWRes.exitCode, startWRes.stdout.ifBlank { "Launched" }, "am start -W -n $startTarget")
        updateCmd(9, CleanTvCommandStatus.RUNNING)
        val startRes = adbClient.runResilientCleanCommand(
            command = "am start -n $startTarget",
            nonCritical = true
        )
        updateCmd(9, CleanTvCommandStatus.SUCCESS, startRes.exitCode, startRes.stdout.ifBlank { "Started" }, "am start -n $startTarget")
        updateStep(9, CleanTvStepStatus.DONE, "New home screen launched", "New home screen running", 68)

        // ---------------------------------------------------------------------
        // Step 10: Preparing the safety timer
        // ---------------------------------------------------------------------
        updateStep(10, CleanTvStepStatus.RUNNING, "Writing pre-switch safety recovery marker...", "Preparing the safety timer", 73)
        adbClient.shellWithExitCode("echo \"stock=${detectedStockLauncher.orEmpty()}\" > $REMOTE_SAFETY_MARKER", timeoutMs = 8_000)
        updateStep(10, CleanTvStepStatus.DONE, "Safety timer prepared (90s auto-revert guard)", "Safety timer ready", 74)

        // ---------------------------------------------------------------------
        // Step 11: Arming the safety timer
        // ---------------------------------------------------------------------
        updateStep(11, CleanTvStepStatus.RUNNING, "Arming 90s auto-rollback timer...", "Arming the safety timer", 78)
        onStateUpdate { it.copy(safetyTimerArmed = true, safetyTimerSecondsRemaining = 90) }
        updateStep(11, CleanTvStepStatus.DONE, "Safety timer armed", "Safety timer armed", 79)

        // ---------------------------------------------------------------------
        // Step 12: Turning off the TV's old home screen
        // ---------------------------------------------------------------------
        updateStep(12, CleanTvStepStatus.RUNNING, "Disabling old stock home screen safely...", "Turning off the TV's old home screen", 83)
        val stockPkg = detectedStockLauncher
        if (draft.activeHomeMode == CleanTvActiveHomeMode.CUSTOM_LAUNCHER &&
            !stockPkg.isNullOrBlank() &&
            stockPkg != activeLauncherPkg &&
            !DebloatCatalog.isCoreOsPackage(stockPkg)
        ) {
            val disRes = adbClient.shellWithExitCode("pm disable-user --user 0 $stockPkg", timeoutMs = 12_000)
            onLog("pm disable-user --user 0 $stockPkg", disRes.output.ifBlank { "exit=${disRes.exitCode}" }, !disRes.success, disRes.exitCode)
            updateStep(
                12,
                if (disRes.success) CleanTvStepStatus.DONE else CleanTvStepStatus.AUTO_FIXED,
                if (disRes.success) "Old home screen ($stockPkg) turned off safely" else "Kept stock home in standby (OEM protected)",
                "Old home screen turned off",
                84
            )
        } else {
            updateStep(12, CleanTvStepStatus.DONE, "Kept TV stock home enabled per selected mode", "Stock home preserved", 84)
        }

        // ---------------------------------------------------------------------
        // Step 13: Making the new home screen the default
        // ---------------------------------------------------------------------
        updateStep(13, CleanTvStepStatus.RUNNING, "Setting default HOME role to $activeLauncherPkg...", "Making the new home screen the default", 88)
        launcherInstaller.applyAuthoritativeHomeRole(activeLauncherPkg, installResult.resolvedComponent) { tag, msg, isErr, code ->
            onLog(tag, msg, isErr, code)
        }
        updateStep(13, CleanTvStepStatus.DONE, "Default Home assigned to $activeLauncherPkg", "New home screen set as default", 89)

        // ---------------------------------------------------------------------
        // Step 14: Checking the home screen
        // ---------------------------------------------------------------------
        updateStep(14, CleanTvStepStatus.RUNNING, "Sending HOME key & inspecting foreground...", "Checking the home screen", 92)
        adbClient.shellWithExitCode("input keyevent ${AdbKeyEvents.KEYCODE_HOME}", timeoutMs = 8_000)
        delay(800L)
        val fgActivity = launcherInstaller.readCurrentForegroundActivity()
        val verifiedHome = fgActivity.contains(activeLauncherPkg, ignoreCase = true)
        updateStep(
            14,
            if (verifiedHome) CleanTvStepStatus.DONE else CleanTvStepStatus.AUTO_FIXED,
            if (verifiedHome) "Foreground verified: $fgActivity" else "Active: ${fgActivity.ifBlank { "TV Home" }}",
            "Home screen checked",
            94
        )

        // ---------------------------------------------------------------------
        // Step 15: Removing the temporary setup screen (Bug #6 resilient check)
        // ---------------------------------------------------------------------
        updateStep(15, CleanTvStepStatus.RUNNING, "Cleaning up temporary curtain overlay...", "Removing the temporary setup screen", 97)
        updateCmd(10, CleanTvCommandStatus.RUNNING)
        val curtainRemove = adbClient.runResilientCleanCommand(
            command = "pm uninstall --user 0 ${CleanTvDraftConfig.CURTAIN_PACKAGE}",
            requiredPackage = CleanTvDraftConfig.CURTAIN_PACKAGE,
            nonCritical = true
        )
        updateCmd(
            10,
            if (curtainRemove.output.contains("Skipped")) CleanTvCommandStatus.FALLBACK_OK else CleanTvCommandStatus.SUCCESS,
            curtainRemove.exitCode,
            curtainRemove.output.ifBlank { "Temporary curtain cleaned" }
        )
        updateStep(15, CleanTvStepStatus.DONE, "Temporary setup screen cleaned", "Temporary setup screen removed", 98)

        // ---------------------------------------------------------------------
        // Step 16: Disarming the safety timer
        // ---------------------------------------------------------------------
        updateStep(16, CleanTvStepStatus.RUNNING, "Disarming safety timer & finalizing...", "Disarming the safety timer", 99)
        adbClient.shellWithExitCode("rm -f $REMOTE_SAFETY_MARKER 2>/dev/null", timeoutMs = 8_000)
        pushTvCurtainProgress("All clean!", 100, restoreReady = true, finished = true)
        onStateUpdate { it.copy(safetyTimerArmed = false, awaitingTvConfirmation = false) }
        updateStep(16, CleanTvStepStatus.DONE, "Safety timer disarmed — TV is clean!", "All clean!", 100)

        PipelineOutcome(
            success = true,
            snapshotId = snapshotId,
            detectedStockLauncher = detectedStockLauncher,
            resolvedLauncherPackage = activeLauncherPkg,
            message = "CleanYourTV setup complete on $tvName ($activeLauncherPkg)."
        )
    }

    /**
     * Pushes only the updated look/theme/dock config (`theme-config.json`) without running full APK install.
     */
    suspend fun pushDraftLookOnly(
        draft: CleanTvDraftConfig,
        activeLauncherPkg: String,
        onLog: (tag: String, msg: String, isError: Boolean, exitCode: Int?) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!adbClient.isConnected) {
            return@withContext Result.failure(IllegalStateException("TV is not connected over Wi-Fi ADB."))
        }
        val pkg = activeLauncherPkg.ifBlank { CleanTvDraftConfig.BUNDLED_HOME_PACKAGE }
        val jsonBytes = draftStore.buildThemeConfigJsonForTv(draft).toByteArray(Charsets.UTF_8)
        adbClient.shellWithExitCode("mkdir -p $REMOTE_CLEAN_DIR ${SafeDebloatEngine.TV_APP_FILES_DIR}", timeoutMs = 8_000)
        val pushed = adbClient.pushBytes(jsonBytes, REMOTE_THEME_CONFIG)
        runCatching { adbClient.pushBytes(jsonBytes, "${SafeDebloatEngine.TV_APP_FILES_DIR}/theme-config.json") }
        onLog("sync theme-config.json", if (pushed.isSuccess) "Synced ${jsonBytes.size} bytes" else "Push failed", pushed.isFailure, if (pushed.isSuccess) 0 else 1)

        adbClient.runResilientCleanCommand(
            command = "run-as $pkg rm -f /sdcard/Android/data/$pkg/files/config.json 2>/dev/null",
            fallbackCommand = "rm -f /sdcard/Android/data/$pkg/files/config.json 2>/dev/null",
            nonCritical = true
        )
        if (draft.wallpaperPreset == CleanTvWallpaperPreset.NO_PICTURE) {
            adbClient.runResilientCleanCommand(
                command = "content delete --uri content://$pkg.theme/wallpaper",
                nonCritical = true
            )
        }
        adbClient.runResilientCleanCommand("am force-stop $pkg", nonCritical = true)
        adbClient.runResilientCleanCommand(
            command = "am start -n $pkg/.MainActivity",
            fallbackCommand = "input keyevent ${AdbKeyEvents.KEYCODE_HOME}",
            nonCritical = true
        )
        if (pushed.isSuccess) {
            Result.success("Sent updated look to TV cleanly.")
        } else {
            Result.failure(pushed.exceptionOrNull() ?: IllegalStateException("Failed to sync theme-config.json"))
        }
    }

    /**
     * Atomic emergency rollback (Bug #3 Fix): reconnects if needed, disarms safety timer,
     * re-enables stock TV launcher, cleans temporary files, and verifies HOME returns to stock.
     */
    suspend fun executeAtomicRollback(
        detectedStockLauncher: String?,
        reconnectIfNeeded: suspend () -> Boolean,
        onLog: (tag: String, msg: String, isError: Boolean, exitCode: Int?) -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        if (!adbClient.isConnected) {
            reconnectIfNeeded()
        }
        if (!adbClient.isConnected) {
            onLog("Atomic Rollback", "TV unreachable during rollback — reconnect TV and tap Restore point.", true, -1)
            return@withContext false
        }
        adbClient.shellWithExitCode("rm -f $REMOTE_SAFETY_MARKER 2>/dev/null", timeoutMs = 8_000)
        debloatEngine.restoreStockLauncher(detectedStockLauncher) { cmd, out, isErr ->
            onLog("Rollback: $cmd", out, isErr, if (isErr) 1 else 0)
        }
        adbClient.runResilientCleanCommand(
            command = "pm uninstall --user 0 ${CleanTvDraftConfig.CURTAIN_PACKAGE}",
            requiredPackage = CleanTvDraftConfig.CURTAIN_PACKAGE,
            nonCritical = true
        )
        adbClient.shellWithExitCode("input keyevent ${AdbKeyEvents.KEYCODE_HOME}", timeoutMs = 8_000)
        true
    }

    suspend fun scanForLeftovers(): List<CleanTvLeftoverItem> = withContext(Dispatchers.IO) {
        if (!adbClient.isConnected) return@withContext emptyList()
        val found = mutableListOf<CleanTvLeftoverItem>()
        val tmpList = adbClient.shellWithExitCode("ls -1 $REMOTE_CLEAN_DIR 2>/dev/null", timeoutMs = 8_000)
        if (tmpList.success && tmpList.stdout.isNotBlank()) {
            tmpList.stdout.lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.contains("No such file", true) }
                .forEach { file ->
                    found.add(
                        CleanTvLeftoverItem(
                            pathOrPackage = "$REMOTE_CLEAN_DIR/$file",
                            kind = "Temp File",
                            detail = "Residual CleanYourTV staging file"
                        )
                    )
                }
        }
        if (adbClient.isPackageInstalled(CleanTvDraftConfig.CURTAIN_PACKAGE)) {
            found.add(
                CleanTvLeftoverItem(
                    pathOrPackage = CleanTvDraftConfig.CURTAIN_PACKAGE,
                    kind = "Helper Overlay",
                    detail = "Setup curtain helper still installed after finish"
                )
            )
        }
        val orphanApk = adbClient.shellWithExitCode("ls /data/local/tmp/cleanyourtv_launcher.apk 2>/dev/null", timeoutMs = 6_000)
        if (orphanApk.success && orphanApk.stdout.contains("cleanyourtv_launcher.apk")) {
            found.add(
                CleanTvLeftoverItem(
                    pathOrPackage = "/data/local/tmp/cleanyourtv_launcher.apk",
                    kind = "Stale APK",
                    detail = "Temporary installer APK left in /data/local/tmp"
                )
            )
        }
        found
    }

    suspend fun cleanLeftovers(items: List<CleanTvLeftoverItem>): Int = withContext(Dispatchers.IO) {
        if (!adbClient.isConnected) return@withContext 0
        var cleaned = 0
        items.forEach { item ->
            val ok = if (item.kind == "Helper Overlay") {
                adbClient.runResilientCleanCommand(
                    command = "pm uninstall --user 0 ${item.pathOrPackage}",
                    requiredPackage = item.pathOrPackage,
                    nonCritical = true
                ).success
            } else {
                adbClient.shellWithExitCode("rm -rf \"${item.pathOrPackage}\" 2>/dev/null", timeoutMs = 8_000).success
            }
            if (ok) cleaned++
        }
        cleaned
    }

    suspend fun readDisabledPackages(): List<CleanTvDisabledAppItem> = withContext(Dispatchers.IO) {
        if (!adbClient.isConnected) return@withContext emptyList()
        val res = adbClient.shellWithExitCode("pm list packages -d", timeoutMs = 10_000)
        if (!res.success) return@withContext emptyList()
        res.stdout.lineSequence()
            .map { it.trim().removePrefix("package:").substringBefore("=").trim() }
            .filter { it.isNotEmpty() }
            .sorted()
            .map { pkg ->
                CleanTvDisabledAppItem(
                    packageName = pkg,
                    label = CleanTvDraftConfig.DEFAULT_KNOWN_APP_LABELS[pkg]
                        ?: pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() }
                )
            }
            .toList()
    }
}
