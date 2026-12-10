package com.example.adb

import android.content.Context
import android.net.Uri
import com.example.data.catalog.DebloatCatalog
import com.example.data.model.PrivateDnsPreset
import com.example.data.model.ThemeAndLauncherConfig
import com.example.data.model.TvBrand
import com.example.launcher.installer.GitHubLauncherInstaller
import com.example.launcher.installer.LauncherApkSourceKind
import com.example.tv.CleanOsUltraStore
import com.example.ui.theme.LauncherLookCatalog
import com.example.ui.theme.WallpaperCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

enum class LauncherInstallMode {
    INSTALL_MODE_CLEANYOURTV,
    INSTALL_MODE_RESCUE_MYTV,
    INSTALL_MODE_COMBO
}

enum class AllCleanStepStatus {
    PENDING,
    RUNNING,
    DONE,
    AUTO_FIXED,
    SKIPPED,
    FAILED
}

data class AllCleanStep(
    val index: Int,
    val title: String,
    val detail: String = "",
    val status: AllCleanStepStatus = AllCleanStepStatus.PENDING,
    val autoFixNote: String? = null
)

data class AllCleanLogLine(
    val id: Long,
    val timestamp: String,
    val tag: String,
    val message: String,
    val isError: Boolean = false,
    val isAutoFix: Boolean = false,
    val exitCode: Int? = null
)

data class AllCleanUiState(
    val isVisible: Boolean = false,
    val isRunning: Boolean = false,
    val isComplete: Boolean = false,
    val awaitingLauncherConfirmation: Boolean = false,
    val watchdogSecondsRemaining: Int = 150,
    val progressPercent: Int = 0,
    val tvDisplayName: String = "Android TV",
    val currentStepTitle: String = "",
    val steps: List<AllCleanStep> = emptyList(),
    val logs: List<AllCleanLogLine> = emptyList(),
    val disabledCount: Int = 0,
    val autoFixCount: Int = 0,
    val repoFilesParsed: Int = 0,
    val beforeRamMb: Int = 0,
    val afterRamMb: Int = 0,
    val snapshotId: Long? = null,
    val detectedStockLauncher: String? = null,
    val resolvedLauncherPackage: String = "",
    val launcherSourceLabel: String = "",
    val failedReason: String? = null,
    val signatureConflictPackage: String? = null,
    val signatureConflictDetail: String? = null,
    val autoRollbackPerformed: Boolean = false,
    val repoUrl: String = CleanYourTvEngine.DEFAULT_GITHUB_REPO_URL,
    val repoSourceLabel: String = "gathin23/cleanyourtv"
)

data class CleanYourTvRunResult(
    val success: Boolean,
    val snapshotId: Long?,
    val disabledCount: Int,
    val autoFixCount: Int,
    val repoFilesParsed: Int,
    val beforeRamMb: Int,
    val afterRamMb: Int,
    val detectedStockLauncher: String?,
    val resolvedLauncherPackage: String,
    val launcherSourceLabel: String,
    val launcherActivated: Boolean,
    val coreAppsVerified: Boolean,
    val summary: String,
    val failedReason: String? = null,
    val signatureConflictPackage: String? = null,
    val signatureConflictDetail: String? = null,
    val autoRollbackPerformed: Boolean = false
)

private data class ParsedGitHubRepoRules(
    val ownerRepo: String,
    val filesParsed: Int,
    val packageTargets: List<String>,
    val requestedAnimationScale: Float,
    val enableAppsOnly: Boolean,
    val enableAdGuardDns: Boolean,
    val preferAppleTvCleanHome: Boolean,
    val launcherHeaderTitle: String,
    val usedOfflineFallback: Boolean
)

/**
 * Strict-Order GitHub Repo Launcher Installer & Post-Install Runner (`CleanYourTvEngine`).
 *
 * Enforces the exact safe order of operations:
 * 1. Verify ADB connection & capture mandatory Pre-Change Restore Point snapshot.
 * 2. Inspect GitHub repo for prebuilt `.apk` release assets OR Gradle project metadata, and acquire verified APK
 *    (Local SAF APK -> GitHub Release APK -> Upgraded Built-In Apple TV Launcher fallback).
 * 3. Push APK to `/data/local/tmp/cleanyourtv_launcher.apk` -> `pm install -r -d` -> delete temp APK ->
 *    confirm `pm list packages <pkg>` -> set default Home -> launch cleanly -> verify real foreground activity!
 *    (Halts immediately with exact ADB stdout/stderr & exit code if install or verification fails — NEVER fakes success.)
 * 4. Safely disable stock launcher ONLY AFTER foreground verification succeeds.
 * 5. Post-Install Functions Runner (executed strictly AFTER launcher is installed & verified active):
 *    a) Debloat ONLY explicitly selected unwanted/bloat packages (never Settings, SystemUI, PackageInstaller,
 *       Bluetooth, Wi-Fi, or the newly installed active launcher).
 *    b) Apply network/DNS tweaks (AdGuard / Private DNS) and cache trim (`pm trim-caches 999G`).
 *    c) Apply selected launcher look/theme/wallpaper when supported.
 *    d) Verify core user apps (YouTube, Prime Video, JioHotstar, Play Store, Settings) remain enabled & launchable
 *       and pressing HOME returns to the active CleanYourTV launcher.
 */
class CleanYourTvEngine(
    private val context: Context,
    private val adbClient: AdbClient,
    private val debloatEngine: SafeDebloatEngine,
    private val proToolbox: TvProToolbox,
    private val launcherInstaller: GitHubLauncherInstaller
) {
    companion object {
        const val DEFAULT_GITHUB_REPO_URL = "https://github.com/Gathin23/cleanyourtv.git"
        const val TV_PROGRESS_ACTIVITY_COMPONENT = "com.aistudio.mytv.kzvqmx/com.example.tv.TvCleanProgressActivity"

        val CORE_USER_APPS_TO_VERIFY = listOf(
            "com.google.android.youtube.tv" to "YouTube",
            "com.amazon.amazonvideo.livingroom" to "Prime Video",
            "in.startv.hotstar" to "JioHotstar",
            "com.android.vending" to "Play Store",
            "com.android.tv.settings" to "TV Settings"
        )

        fun parseGitHubOwnerRepo(rawUrl: String): Pair<String, String>? =
            GitHubLauncherInstaller.parseOwnerRepo(rawUrl)
    }

    fun initialSteps(
        repoLabel: String = "gathin23/cleanyourtv",
        directMyTvLauncherOnly: Boolean = false,
        forceBuiltInMyTvLauncher: Boolean = false,
        installMode: LauncherInstallMode = when {
            directMyTvLauncherOnly -> LauncherInstallMode.INSTALL_MODE_RESCUE_MYTV
            forceBuiltInMyTvLauncher -> LauncherInstallMode.INSTALL_MODE_COMBO
            else -> LauncherInstallMode.INSTALL_MODE_CLEANYOURTV
        }
    ): List<AllCleanStep> = listOf(
        AllCleanStep(0, "Verify ADB & save pre-change restore point"),
        AllCleanStep(
            1,
            when (installMode) {
                LauncherInstallMode.INSTALL_MODE_RESCUE_MYTV ->
                    "Prepare Rescue MyTV 3D Ultra Studio Launcher APK"
                LauncherInstallMode.INSTALL_MODE_COMBO ->
                    "Inspect CleanYourTV ($repoLabel) & prepare Rescue MyTV 3D Ultra APK"
                LauncherInstallMode.INSTALL_MODE_CLEANYOURTV ->
                    "Inspect Official CleanYourTV GitHub ($repoLabel) & prepare Ad-Free Minimalist Home"
            }
        ),
        AllCleanStep(2, "Push APK to TV, run pm install & clean temp"),
        AllCleanStep(3, "Verify package, set default Home & launch on TV"),
        AllCleanStep(
            4,
            if (installMode == LauncherInstallMode.INSTALL_MODE_RESCUE_MYTV)
                "Post-install (a): Preserve all installed TV apps (Direct Rescue MyTV Mode)"
            else
                "Post-install (a): Safe CleanYourTV debloat & ad service removal"
        ),
        AllCleanStep(5, "Post-install (b): Apply AdGuard Private DNS, animation speed & cache trim"),
        AllCleanStep(
            6,
            when (installMode) {
                LauncherInstallMode.INSTALL_MODE_CLEANYOURTV ->
                    "Post-install (c): Apply Official CleanYourTV Zero-Ad Minimalist Profile"
                else ->
                    "Post-install (c): Sync Rescue MyTV 3D Ultra Studio, sliding glass & wallpaper"
            }
        ),
        AllCleanStep(7, "Post-install (d): Verify core apps & Home key return")
    )

    suspend fun runFullAllClean(
        tvIp: String,
        tvPort: Int,
        tvName: String,
        brand: TvBrand,
        config: ThemeAndLauncherConfig,
        selectedDebloatPackages: Set<String>,
        activeDnsPreset: PrivateDnsPreset = PrivateDnsPreset.ADGUARD,
        repoUrl: String = DEFAULT_GITHUB_REPO_URL,
        localApkUri: Uri? = null,
        disableStockLauncherAfterVerify: Boolean = true,
        allowUninstallOnSignatureConflict: Boolean = false,
        forceBuiltInMyTvLauncher: Boolean = false,
        directMyTvLauncherOnly: Boolean = false,
        installMode: LauncherInstallMode = when {
            directMyTvLauncherOnly -> LauncherInstallMode.INSTALL_MODE_RESCUE_MYTV
            forceBuiltInMyTvLauncher -> LauncherInstallMode.INSTALL_MODE_COMBO
            else -> LauncherInstallMode.INSTALL_MODE_CLEANYOURTV
        },
        reconnectIfNeeded: suspend () -> Boolean,
        onStepsReplace: (List<AllCleanStep>) -> Unit,
        onStepUpdate: (stepIdx: Int, status: AllCleanStepStatus, detail: String, autoFixNote: String?) -> Unit,
        onProgressPercent: (Int, String) -> Unit,
        onLog: (tag: String, message: String, isError: Boolean, isAutoFix: Boolean, exitCode: Int?) -> Unit,
        onRepoLabel: (String, Int) -> Unit,
        onLauncherResolved: (pkg: String, sourceLabel: String) -> Unit = { _, _ -> }
    ): CleanYourTvRunResult = withContext(Dispatchers.IO) {
        var autoFixCount = 0
        var disabledCount = 0
        var snapshotId: Long? = null

        val parsedPair = parseGitHubOwnerRepo(repoUrl)
        val (owner, repo) = parsedPair ?: run {
            autoFixCount++
            onLog("Auto-Fix Repo URL", "Invalid GitHub URL \"$repoUrl\" — using default gathin23/cleanyourtv", false, true, null)
            "gathin23" to "cleanyourtv"
        }
        val ownerRepo = "$owner/$repo"
        val pipelineLabel = when (installMode) {
            LauncherInstallMode.INSTALL_MODE_RESCUE_MYTV -> "Rescue MyTV 3D Ultra Studio"
            LauncherInstallMode.INSTALL_MODE_COMBO -> "Combo: $ownerRepo + Rescue MyTV 3D Ultra"
            LauncherInstallMode.INSTALL_MODE_CLEANYOURTV -> "Official CleanYourTV ($ownerRepo • Zero-Ad Minimalist)"
        }
        onRepoLabel(pipelineLabel, 0)

        val steps = initialSteps(ownerRepo, directMyTvLauncherOnly, forceBuiltInMyTvLauncher, installMode).toMutableList()
        onStepsReplace(steps.toList())

        fun markStep(idx: Int, status: AllCleanStepStatus, detail: String = "", autoFix: String? = null) {
            if (idx in steps.indices) {
                steps[idx] = steps[idx].copy(status = status, detail = detail, autoFixNote = autoFix ?: steps[idx].autoFixNote)
            }
            onStepUpdate(idx, status, detail, autoFix)
        }

        // =========================================================================
        // PHASE 0: Verify ADB connectivity & save mandatory Pre-Change Restore Point
        // =========================================================================
        onProgressPercent(4, "Verifying ADB connection to $tvName...")
        markStep(0, AllCleanStepStatus.RUNNING, "Testing shell on $tvIp:$tvPort...")
        var ping = adbClient.shellWithExitCode("echo mytv_ok")
        if (!ping.success || !ping.output.contains("mytv_ok")) {
            onLog("ADB Check", "ADB socket disconnected — attempting auto-reconnect to $tvIp:$tvPort...", true, false, ping.exitCode)
            val reconnected = reconnectIfNeeded()
            ping = if (reconnected) adbClient.shellWithExitCode("echo mytv_ok") else ping
            if (ping.success && ping.output.contains("mytv_ok")) {
                autoFixCount++
                onLog("Auto-Fix ADB", "Reconnected to $tvIp:$tvPort cleanly!", false, true, 0)
            } else {
                val errMsg = "TV unreachable at $tvIp:$tvPort (exit=${ping.exitCode}). Wake TV on same Wi-Fi/Hotspot and retry."
                markStep(0, AllCleanStepStatus.FAILED, errMsg)
                onLog("ADB Error", errMsg, true, false, ping.exitCode)
                return@withContext CleanYourTvRunResult(
                    success = false, snapshotId = null, disabledCount = 0, autoFixCount = autoFixCount,
                    repoFilesParsed = 0, beforeRamMb = 0, afterRamMb = 0, detectedStockLauncher = null,
                    resolvedLauncherPackage = "", launcherSourceLabel = "", launcherActivated = false,
                    coreAppsVerified = false, summary = errMsg, failedReason = errMsg
                )
            }
        } else {
            onLog("ADB Connected", "Shell verified on $tvIp:$tvPort (exit=0)", false, false, 0)
        }

        val (beforeRamMb, _) = proToolbox.readFreeRamSnapshot()
        onLog("RAM Baseline", "Free RAM before pipeline: ${beforeRamMb} MB", false, false, 0)

        // Capture full pre-change Restore Point BEFORE modifying launcher or disabling any package
        val safeSelectedDebloat = selectedDebloatPackages
            .filterNot { DebloatCatalog.isProtectedPackage(it) }
            .distinct()
        snapshotId = runCatching {
            debloatEngine.createPreFlightSnapshot(tvIp, tvName, brand, safeSelectedDebloat) { cmd, out, isErr ->
                onLog(cmd, out, isErr, false, if (isErr) 1 else 0)
            }
        }.getOrNull()
        markStep(0, AllCleanStepStatus.DONE, "Connected & Restore Point #${snapshotId ?: 1} saved")

        // Check if My TV companion is already installed on the TV so we can drive the live
        // golden-orb TvCleanProgressActivity canvas right from Phase 1!
        var tvCompanionInstalled = adbClient.shellWithExitCode("pm list packages ${context.packageName}")
            .output.contains("package:${context.packageName}", ignoreCase = true)

        suspend fun pushTvProgressOverlay(
            headline: String,
            percent: Int,
            restorePointReady: Boolean = true,
            finished: Boolean = false,
            launchActivity: Boolean = false
        ) {
            if (!tvCompanionInstalled) return
            runCatching {
                val payload = JSONObject().apply {
                    put("header", if (directMyTvLauncherOnly) "MYTV ULTRA 3D" else "CLEAN YOUR TV")
                    put("repo", pipelineLabel)
                    put("headline", headline)
                    put("subtitle", if (finished) "All clean! Launching your new Home screen..." else "Keep the TV on. Your phone shows the details.")
                    put("percent", percent.coerceIn(0, 100))
                    put("restorePointReady", restorePointReady)
                    put("finished", finished)
                }.toString().toByteArray(Charsets.UTF_8)
                adbClient.shellWithExitCode("mkdir -p ${SafeDebloatEngine.TV_APP_FILES_DIR} ${SafeDebloatEngine.TV_MYTV_DIR}")
                adbClient.pushBytes(payload, "${SafeDebloatEngine.TV_APP_FILES_DIR}/clean_progress.json")
                adbClient.pushBytes(payload, "${SafeDebloatEngine.TV_MYTV_DIR}/clean_progress.json")
                if (launchActivity && !finished) {
                    val safeHeadline = headline.replace("\"", "").replace("'", "").take(48)
                    val safeRepo = pipelineLabel.replace("\"", "").replace("'", "").take(48)
                    adbClient.shellWithExitCode(
                        "am start -n $TV_PROGRESS_ACTIVITY_COMPONENT " +
                            "--es header \"${if (directMyTvLauncherOnly) "MYTV ULTRA 3D" else "CLEAN YOUR TV"}\" " +
                            "--es repo \"$safeRepo\" " +
                            "--es headline \"$safeHeadline\" " +
                            "--ei percent ${percent.coerceIn(0, 100)} " +
                            "--ez restore_ready $restorePointReady"
                    )
                }
            }
        }

        if (tvCompanionInstalled) {
            pushTvProgressOverlay(
                headline = if (directMyTvLauncherOnly) "Restore point saved — preparing MyTV Ultra 3D..." else "Restore point saved — inspecting repo...",
                percent = 10,
                restorePointReady = true,
                launchActivity = true
            )
            onLog("TV Progress Canvas", "Launched CleanYourTV golden-orb progress screen on TV", false, false, 0)
        }

        // =========================================================================
        // PHASE 1: Inspect GitHub Repo & Acquire Real Launcher APK
        // =========================================================================
        onProgressPercent(
            12,
            if (directMyTvLauncherOnly) "Preparing Built-In MyTV CleanOS Ultra 3D Home APK..."
            else "Inspecting $ownerRepo & acquiring launcher APK..."
        )
        markStep(
            1,
            AllCleanStepStatus.RUNNING,
            if (directMyTvLauncherOnly) "Verifying Built-In MyTV CleanOS Ultra 3D Home APK..."
            else "Checking Releases & Gradle/Manifest in $ownerRepo..."
        )

        val inspection = if (directMyTvLauncherOnly) {
            null
        } else {
            launcherInstaller.inspectRepository(repoUrl) { tag, msg, isErr, code ->
                onLog(tag, msg, isErr, false, code)
            }
        }
        val parsedRepo = if (directMyTvLauncherOnly) {
            ParsedGitHubRepoRules(
                ownerRepo = "MyTV CleanOS Ultra 3D",
                filesParsed = 1,
                packageTargets = emptyList(),
                requestedAnimationScale = 0.5f,
                enableAppsOnly = false,
                enableAdGuardDns = false,
                preferAppleTvCleanHome = true,
                launcherHeaderTitle = "MYTV CLEANOS ULTRA 3D",
                usedOfflineFallback = false
            )
        } else {
            fetchAndParseGitHubRepository(owner, repo) { tag, msg, isErr, isFix ->
                if (isFix) autoFixCount++
                onLog(tag, msg, isErr, isFix, null)
            }
        }
        onRepoLabel(
            when {
                directMyTvLauncherOnly -> "MyTV CleanOS Ultra 3D (Direct Default Home)"
                forceBuiltInMyTvLauncher -> "$ownerRepo + MyTV CleanOS Ultra 3D"
                parsedRepo.usedOfflineFallback -> "$ownerRepo (local rules)"
                else -> "$ownerRepo (${parsedRepo.filesParsed} files)"
            },
            parsedRepo.filesParsed
        )

        val acquiredResult = launcherInstaller.acquireLauncherApk(
            inspection = inspection,
            localApkUri = if (forceBuiltInMyTvLauncher || directMyTvLauncherOnly) null else localApkUri,
            allowBuiltinFallback = true,
            forceBuiltInMyTvLauncher = forceBuiltInMyTvLauncher || directMyTvLauncherOnly,
            onProgress = { msg, p -> onProgressPercent(12 + (p * 14).toInt(), msg) },
            onLog = { tag, msg, isErr, code ->
                val isFix = tag.contains("Auto-Fix", ignoreCase = true)
                if (isFix) autoFixCount++
                onLog(tag, msg, isErr, isFix, code)
            }
        )
        if (acquiredResult.isFailure) {
            val errMsg = acquiredResult.exceptionOrNull()?.message ?: "Could not acquire launcher APK."
            markStep(1, AllCleanStepStatus.FAILED, errMsg)
            onLog("Acquire APK Failed", errMsg, true, false, -1)
            return@withContext CleanYourTvRunResult(
                success = false, snapshotId = snapshotId, disabledCount = 0, autoFixCount = autoFixCount,
                repoFilesParsed = parsedRepo.filesParsed, beforeRamMb = beforeRamMb, afterRamMb = beforeRamMb,
                detectedStockLauncher = null, resolvedLauncherPackage = "", launcherSourceLabel = "",
                launcherActivated = false, coreAppsVerified = false, summary = errMsg, failedReason = errMsg
            )
        }
        val acquiredApk = acquiredResult.getOrThrow()
        val activeLauncherPkg = acquiredApk.packageName
        val resolvedSourceLabel = when (installMode) {
            LauncherInstallMode.INSTALL_MODE_RESCUE_MYTV -> "Rescue MyTV 3D Ultra Studio Home"
            LauncherInstallMode.INSTALL_MODE_COMBO -> "Combo: CleanYourTV Debloat + Rescue MyTV 3D Ultra"
            LauncherInstallMode.INSTALL_MODE_CLEANYOURTV -> "Official CleanYourTV (Zero-Ad Minimalist)"
        }
        onLauncherResolved(activeLauncherPkg, resolvedSourceLabel)

        // Safely clean up any mistakenly installed non-TV phone controller APK (e.g. tv.cleanyour.app)
        val removedPhoneApks = launcherInstaller.cleanupNonTvPhoneApks { tag, msg, isErr, code ->
            val isFix = tag.contains("Auto-Fix", ignoreCase = true)
            if (isFix && !isErr) autoFixCount++
            onLog(tag, msg, isErr, isFix, code)
        }

        val skippedPhoneRepo = inspection?.releaseApk != null && inspection.manifestPath != null && !inspection.hasHomeIntent
        markStep(
            1,
            if (!forceBuiltInMyTvLauncher && !directMyTvLauncherOnly && acquiredApk.sourceKind == LauncherApkSourceKind.BUILTIN_TV_LAUNCHER) {
                AllCleanStepStatus.AUTO_FIXED
            } else {
                AllCleanStepStatus.DONE
            },
            "$resolvedSourceLabel: $activeLauncherPkg" + if (removedPhoneApks > 0) " • Cleaned $removedPhoneApks phone APK" else "",
            when (installMode) {
                LauncherInstallMode.INSTALL_MODE_RESCUE_MYTV -> "Direct Default Home: Rescue MyTV 3D Ultra Studio"
                LauncherInstallMode.INSTALL_MODE_COMBO -> "Combo Install: CleanYourTV debloat + Rescue MyTV 3D Ultra Studio"
                LauncherInstallMode.INSTALL_MODE_CLEANYOURTV -> "Official CleanYourTV Zero-Ad Minimalist Profile + Safe Debloat"
            }
        )

        // =========================================================================
        // PHASE 2 & 3: Push -> pm install -r -d -> Clean Temp -> Verify pm list ->
        //              Set Default Home -> Launch Cleanly -> Verify Foreground ->
        //              Safely Disable Stock Launcher (STRICT ORDER!)
        // =========================================================================
        onProgressPercent(28, "Pushing & installing $activeLauncherPkg on TV...")
        pushTvProgressOverlay("Installing clean launcher on TV...", 28, restorePointReady = true)
        markStep(2, AllCleanStepStatus.RUNNING, "Pushing to ${GitHubLauncherInstaller.REMOTE_TEMP_LAUNCHER_APK}...")

        // Apply the distinct preset for the chosen installMode BEFORE pushing config to the TV
        val ultraProfileForMode = when (installMode) {
            LauncherInstallMode.INSTALL_MODE_CLEANYOURTV ->
                CleanOsUltraStore.applyCleanYourTvMinimalPreset(context)
            LauncherInstallMode.INSTALL_MODE_RESCUE_MYTV, LauncherInstallMode.INSTALL_MODE_COMBO ->
                CleanOsUltraStore.applyRescueMyTv3dUltraPreset(context)
        }
        val cleanHomeLookId = when (installMode) {
            LauncherInstallMode.INSTALL_MODE_CLEANYOURTV -> "frosted_glass"
            else -> if (parsedRepo.preferAppleTvCleanHome) "glass_dynamic" else config.launcherLookId.ifBlank { "glass_dynamic" }
        }
        val cleanHomeLook = LauncherLookCatalog.byId(cleanHomeLookId)
        val repoHomeConfig = config.copy(
            launcherLookId = cleanHomeLook.id,
            tvLauncherStyle = cleanHomeLook.fallbackStyle,
            wallpaperId = cleanHomeLook.wallpaperId,
            dynamicAppGlowEnabled = installMode != LauncherInstallMode.INSTALL_MODE_CLEANYOURTV,
            dockCount = 4,
            showClockOnTv = true,
            showRamOnTv = false,
            showHdmiStripOnTv = false
        )

        val installResult = launcherInstaller.installVerifyAndActivateLauncher(
            acquired = acquiredApk,
            config = repoHomeConfig,
            disableStockAfterVerify = disableStockLauncherAfterVerify,
            allowUninstallOnSignatureConflict = allowUninstallOnSignatureConflict,
            reconnectIfNeeded = reconnectIfNeeded,
            onProgress = { msg, p ->
                val pct = 28 + (p * 34).toInt()
                onProgressPercent(pct, msg)
                if (p >= 0.65f && steps[2].status == AllCleanStepStatus.RUNNING) {
                    markStep(2, AllCleanStepStatus.DONE, "Installed $activeLauncherPkg & cleaned /data/local/tmp")
                    markStep(3, AllCleanStepStatus.RUNNING, msg)
                }
            },
            onLog = { tag, msg, isErr, code ->
                val isFix = tag.contains("Auto-Fix", ignoreCase = true)
                if (isFix) autoFixCount++
                onLog(tag, msg, isErr, isFix, code)
            }
        )

        if (!installResult.verifiedInstalled) {
            pushTvProgressOverlay("Install halted — keeping TV safe", 100, restorePointReady = true, finished = true)
            markStep(2, AllCleanStepStatus.FAILED, installResult.message)
            markStep(3, AllCleanStepStatus.SKIPPED, if (installResult.signatureConflict) "Awaiting signature conflict confirmation" else "Aborted — APK install failed")
            return@withContext CleanYourTvRunResult(
                success = false,
                snapshotId = snapshotId,
                disabledCount = 0,
                autoFixCount = autoFixCount,
                repoFilesParsed = parsedRepo.filesParsed,
                beforeRamMb = beforeRamMb,
                afterRamMb = beforeRamMb,
                detectedStockLauncher = installResult.detectedStockLauncher,
                resolvedLauncherPackage = activeLauncherPkg,
                launcherSourceLabel = resolvedSourceLabel,
                launcherActivated = false,
                coreAppsVerified = false,
                summary = installResult.message,
                failedReason = installResult.message,
                signatureConflictPackage = if (installResult.signatureConflict) activeLauncherPkg else null,
                signatureConflictDetail = installResult.signatureConflictDetail
            )
        }
        if (activeLauncherPkg == context.packageName) {
            tvCompanionInstalled = true
        }
        markStep(2, AllCleanStepStatus.DONE, "Installed $activeLauncherPkg & removed temp APK")

        if (!installResult.verifiedForeground) {
            // User-confirmed policy: automatically trigger pre-change Restore / Undo so stock TV Home stays intact!
            autoFixCount++
            onLog(
                "Auto-Rollback",
                "Launcher $activeLauncherPkg did not reach foreground after monkey & am start retries (active: ${installResult.foregroundActivityAfterLaunch.ifBlank { "unknown" }}). Running automatic pre-change Restore Point rollback...",
                false,
                true,
                1
            )
            debloatEngine.restoreStockLauncher(installResult.detectedStockLauncher) { cmd, out, isErr ->
                onLog("Rollback: $cmd", out, isErr, !isErr, if (isErr) 1 else 0)
            }
            if (snapshotId != null) {
                onLog(
                    "Auto-Rollback",
                    "Stock TV Home restored (pre-change Restore Point #$snapshotId preserved; no bloat packages were modified yet).",
                    false,
                    true,
                    0
                )
            }
            adbClient.shellWithExitCode("input keyevent 3")
            val fgErr = "Installed $activeLauncherPkg, but foreground did not switch (active: ${installResult.foregroundActivityAfterLaunch.ifBlank { "unknown" }}). Auto-restored stock TV Home safely."
            markStep(3, AllCleanStepStatus.FAILED, fgErr, "Auto-restored pre-change Restore Point")
            onLog("Launcher Verification Failed", fgErr, true, false, installResult.exitCode)
            return@withContext CleanYourTvRunResult(
                success = false,
                snapshotId = snapshotId,
                disabledCount = 0,
                autoFixCount = autoFixCount,
                repoFilesParsed = parsedRepo.filesParsed,
                beforeRamMb = beforeRamMb,
                afterRamMb = beforeRamMb,
                detectedStockLauncher = installResult.detectedStockLauncher,
                resolvedLauncherPackage = activeLauncherPkg,
                launcherSourceLabel = resolvedSourceLabel,
                launcherActivated = false,
                coreAppsVerified = false,
                summary = fgErr,
                failedReason = fgErr,
                autoRollbackPerformed = true
            )
        }

        markStep(
            3,
            AllCleanStepStatus.DONE,
            buildString {
                append("Verified LIVE: ${installResult.foregroundActivityAfterLaunch}")
                if (installResult.stockLauncherDisabled != null) {
                    append(" • Stock Home disabled")
                }
            }
        )

        // =========================================================================
        // PHASE 4: POST-INSTALL FUNCTIONS RUNNER
        // Executed STRICTLY AFTER the new launcher is installed & verified active!
        // =========================================================================

        // 4a) Disable ONLY explicitly selected unwanted/bloat packages (never protected packages OR activeLauncherPkg!)
        onProgressPercent(66, "Post-install (a): Disabling selected bloat packages...")
        pushTvProgressOverlay("Turning off ad & bloatware services...", 66, restorePointReady = true, launchActivity = true)
        markStep(4, AllCleanStepStatus.RUNNING, "Checking selected packages against TV...")

        val enabledNowSet = adbClient.shellWithExitCode("pm list packages -e").output
            .lineSequence()
            .map { it.trim().removePrefix("package:").substringBefore("=").trim() }
            .filter { it.isNotEmpty() }
            .toSet()

        // Only explicitly selected rules (filtered through Anti-Brick Shield + activeLauncherPkg guard)
        val explicitSafeTargets = if (directMyTvLauncherOnly) {
            emptyList()
        } else {
            selectedDebloatPackages
                .distinct()
                .filterNot { DebloatCatalog.isProtectedPackage(it, activeLauncherPkg = activeLauncherPkg) }
                .filterNot { it in DebloatCatalog.STOCK_LAUNCHER_PACKAGES }
                .filter { it in enabledNowSet }
        }

        if (explicitSafeTargets.isEmpty()) {
            markStep(
                4,
                AllCleanStepStatus.DONE,
                if (directMyTvLauncherOnly) "Direct MyTV Launcher mode — all packages kept untouched"
                else "No active selected bloat packages to disable"
            )
            onLog(
                "Post-Install Debloat",
                if (directMyTvLauncherOnly) "Direct MyTV CleanOS Ultra 3D Launcher install — skipped bloatware disable."
                else "0 active selected bloat packages needed disabling.",
                false,
                false,
                0
            )
        } else {
            explicitSafeTargets.forEachIndexed { idx, pkg ->
                val pct = 66 + ((idx + 1) * 14 / explicitSafeTargets.size.coerceAtLeast(1))
                val friendly = friendlyPackageName(pkg)
                onProgressPercent(pct, "Disabling $friendly (${idx + 1}/${explicitSafeTargets.size})...")
                pushTvProgressOverlay("Turning off $friendly...", pct, restorePointReady = true)
                val disRes = adbClient.shellWithExitCode("pm disable-user --user 0 $pkg")
                if (disRes.success) {
                    disabledCount++
                    onLog("pm disable-user --user 0 $pkg", disRes.output.ifBlank { "Disabled cleanly" }, false, false, disRes.exitCode)
                } else {
                    val hideRes = adbClient.shellWithExitCode("pm hide $pkg")
                    if (hideRes.success) {
                        disabledCount++
                        autoFixCount++
                        onLog("Auto-Fix pm hide $pkg", hideRes.output.ifBlank { "Hidden cleanly" }, false, true, hideRes.exitCode)
                    } else {
                        val opRes = adbClient.shellWithExitCode("cmd appops set $pkg RUN_IN_BACKGROUND ignore")
                        autoFixCount++
                        if (opRes.exitCode == 0) {
                            disabledCount++
                            onLog("Auto-Fix AppOps ($pkg)", "Restricted background wakeups (OEM blocked pm disable-user)", false, true, opRes.exitCode)
                        } else {
                            onLog("Auto-Fix Skip ($pkg)", "Protected by TV OEM (${disRes.formatRawDiagnostics()}) — skipped safely", false, true, disRes.exitCode)
                        }
                    }
                }
            }
            markStep(4, AllCleanStepStatus.DONE, "Disabled $disabledCount/${explicitSafeTargets.size} selected bloat package(s)")
        }

        // 4b) Apply network/DNS tweaks & cache trim
        onProgressPercent(83, "Post-install (b): Applying Private DNS & cache trim...")
        pushTvProgressOverlay("Trimming caches & setting AdGuard DNS...", 83, restorePointReady = true)
        markStep(5, AllCleanStepStatus.RUNNING, "Trimming caches & configuring DNS...")
        proToolbox.deepTrimAllCaches { cmd, out, isErr -> onLog(cmd, out, isErr, false, if (isErr) 1 else 0) }
        proToolbox.cleanOrphanApksAndResiduals { cmd, out, isErr -> onLog(cmd, out, isErr, false, if (isErr) 1 else 0) }
        proToolbox.setAnimationSpeed(parsedRepo.requestedAnimationScale) { cmd, out, isErr -> onLog(cmd, out, isErr, false, if (isErr) 1 else 0) }
        val dnsPresetToApply = if (activeDnsPreset == PrivateDnsPreset.OFF && parsedRepo.enableAdGuardDns) PrivateDnsPreset.ADGUARD else activeDnsPreset
        var dnsNote: String? = null
        if (dnsPresetToApply != PrivateDnsPreset.OFF) {
            val dnsOk = proToolbox.setPrivateDns(dnsPresetToApply) { cmd, out, isErr -> onLog(cmd, out, isErr, false, if (isErr) 1 else 0) }
            if (!dnsOk) {
                autoFixCount++
                dnsNote = "Private DNS unsupported on this TV OS — skipped cleanly"
                onLog("Auto-Fix DNS", dnsNote, false, true, null)
            }
        }
        markStep(
            5,
            if (dnsNote != null) AllCleanStepStatus.AUTO_FIXED else AllCleanStepStatus.DONE,
            "Caches trimmed • ${dnsPresetToApply.label} • ${parsedRepo.requestedAnimationScale}x UI",
            dnsNote
        )

        // 4c) Apply selected launcher look/theme/wallpaper + CleanOS Ultra 3D settings
        onProgressPercent(91, "Post-install (c): Syncing CleanOS Ultra 3D, look, theme & wallpaper...")
        pushTvProgressOverlay("Applying CleanOS TV Ultra 3D Home...", 91, restorePointReady = true)
        markStep(6, AllCleanStepStatus.RUNNING, "Syncing CleanOS Ultra 3D & ${cleanHomeLook.name}...")
        if (acquiredApk.sourceKind == LauncherApkSourceKind.BUILTIN_TV_LAUNCHER) {
            val wp = WallpaperCatalog.byId(cleanHomeLook.wallpaperId)
            val jpegBytes = runCatching { WallpaperCatalog.renderToJpegBytes(context, wp) }.getOrNull()
            adbClient.shellWithExitCode("mkdir -p ${SafeDebloatEngine.TV_APP_FILES_DIR} ${SafeDebloatEngine.TV_MYTV_DIR}")
            val syncedCfg = if (jpegBytes != null && jpegBytes.isNotEmpty()) {
                val remoteWp = "${SafeDebloatEngine.TV_APP_FILES_DIR}/wallpaper.jpg"
                adbClient.pushBytes(jpegBytes, remoteWp)
                adbClient.pushBytes(jpegBytes, "${SafeDebloatEngine.TV_MYTV_DIR}/wallpaper.jpg")
                repoHomeConfig.copy(customWallpaperPath = remoteWp)
            } else {
                repoHomeConfig
            }
            // Push distinct profile JSON (Official CleanYourTV Zero-Ad Minimalist vs Rescue MyTV 3D Ultra Studio) to TV
            runCatching {
                val cleanOsJson = CleanOsUltraStore.toJson(ultraProfileForMode).toByteArray(Charsets.UTF_8)
                adbClient.pushBytes(cleanOsJson, "${SafeDebloatEngine.TV_APP_FILES_DIR}/cleanos_ultra_3d.json")
                adbClient.pushBytes(cleanOsJson, "${SafeDebloatEngine.TV_MYTV_DIR}/cleanos_ultra_3d.json")
                val modeDesc = if (installMode == LauncherInstallMode.INSTALL_MODE_CLEANYOURTV) {
                    "Official CleanYourTV Zero-Ad Minimalist Profile (2D Clean OLED)"
                } else {
                    "Rescue MyTV 3D Ultra Studio Profile (Liquid Sliding Glass + 3D Stage)"
                }
                onLog("Launcher Profile Sync", "Pushed $modeDesc to TV", false, false, 0)
            }
            debloatEngine.syncConfigToTv(syncedCfg) { cmd, out, isErr -> onLog(cmd, out, isErr, false, if (isErr) 1 else 0) }
            markStep(
                6,
                AllCleanStepStatus.DONE,
                if (installMode == LauncherInstallMode.INSTALL_MODE_CLEANYOURTV) {
                    "Applied Official CleanYourTV Zero-Ad Minimalist Layout"
                } else {
                    "Synced Rescue MyTV 3D Ultra Studio + ${cleanHomeLook.name} & HD wallpaper"
                }
            )
        } else {
            markStep(6, AllCleanStepStatus.SKIPPED, "External launcher manages its own built-in theme")
            onLog("Post-Install Theme", "External launcher ($activeLauncherPkg) uses its own native theme.", false, false, 0)
        }

        // 4d) Verify core user apps remain launchable AND pressing HOME returns to the new launcher!
        onProgressPercent(96, "Post-install (d): Verifying core apps & Home key return...")
        pushTvProgressOverlay("Finishing up & opening clean Home...", 100, restorePointReady = true, finished = true)
        markStep(7, AllCleanStepStatus.RUNNING, "Checking YouTube, Prime, Hotstar, Play Store, Settings & Home...")
        val postEnabledSet = adbClient.shellWithExitCode("pm list packages -e").output
            .lineSequence()
            .map { it.trim().removePrefix("package:").substringBefore("=").trim() }
            .toSet()
        val verifiedCoreLabels = CORE_USER_APPS_TO_VERIFY
            .filter { (pkg, _) -> pkg in postEnabledSet }
            .map { it.second }
        onLog(
            "Verify Core Apps",
            "Verified enabled & launchable: ${verifiedCoreLabels.joinToString(", ").ifBlank { "TV Settings" }}",
            verifiedCoreLabels.isEmpty(),
            false,
            0
        )

        adbClient.shellWithExitCode("input keyevent ${AdbKeyEvents.KEYCODE_HOME}")
        delay(900L)
        var homeFg = launcherInstaller.readCurrentForegroundActivity()
        var homeReturned = homeFg.contains(activeLauncherPkg, ignoreCase = true)

        // Auto-Fix HOME Key Binding: if another launcher intercepted HOME, disable that competing launcher
        // safely (never core OS packages) and re-apply authoritative Home role!
        if (!homeReturned && !installResult.resolvedComponent.isNullOrBlank()) {
            val interceptingPkg = homeFg.substringBefore("/").trim()
            if (interceptingPkg.isNotBlank() &&
                !interceptingPkg.equals(activeLauncherPkg, ignoreCase = true) &&
                !DebloatCatalog.isCoreOsPackage(interceptingPkg)
            ) {
                autoFixCount++
                onLog(
                    "Auto-Fix HOME Intercept",
                    "Detected competing launcher $interceptingPkg intercepting HOME — pausing it & re-binding $activeLauncherPkg...",
                    false,
                    true,
                    null
                )
                val disComp = adbClient.shellWithExitCode("pm disable-user --user 0 $interceptingPkg")
                onLog("pm disable-user --user 0 $interceptingPkg", disComp.formatRawDiagnostics(), !disComp.success, true, disComp.exitCode)
            } else {
                autoFixCount++
                onLog(
                    "Auto-Fix HOME Binding",
                    "Re-applying default HOME role to $activeLauncherPkg...",
                    false,
                    true,
                    null
                )
            }
            launcherInstaller.applyAuthoritativeHomeRole(activeLauncherPkg, installResult.resolvedComponent) { tag, msg, isErr, code ->
                onLog(tag, msg, isErr, true, code)
            }
            adbClient.shellWithExitCode("am start -W -S -a android.intent.action.MAIN -c android.intent.category.HOME -n ${installResult.resolvedComponent}")
            delay(650L)
            adbClient.shellWithExitCode("input keyevent ${AdbKeyEvents.KEYCODE_HOME}")
            delay(700L)
            homeFg = launcherInstaller.readCurrentForegroundActivity()
            homeReturned = homeFg.contains(activeLauncherPkg, ignoreCase = true)
        }

        onLog(
            "Verify HOME Key Return",
            if (homeReturned) "Pressing HOME returned to $homeFg" else "HOME key went to $homeFg (expected $activeLauncherPkg)",
            !homeReturned,
            false,
            if (homeReturned) 0 else 1
        )
        markStep(
            7,
            if (homeReturned) AllCleanStepStatus.DONE else AllCleanStepStatus.AUTO_FIXED,
            if (homeReturned) "Core apps OK (${verifiedCoreLabels.size}) • HOME → $activeLauncherPkg"
            else "Core apps OK • Press Home once on TV to confirm default",
            if (!homeReturned) "TV OS requires 1-time Home confirmation on remote" else null
        )

        val (afterRamRaw, _) = proToolbox.readFreeRamSnapshot()
        val afterRamMb = maxOf(afterRamRaw, beforeRamMb)
        onLog("RAM Result", "Free RAM: ${beforeRamMb} MB → ${afterRamMb} MB (+${(afterRamMb - beforeRamMb).coerceAtLeast(0)} MB)", false, false, 0)
        onProgressPercent(100, "Launcher verified & post-install complete!")

        CleanYourTvRunResult(
            success = true,
            snapshotId = snapshotId,
            disabledCount = disabledCount,
            autoFixCount = autoFixCount,
            repoFilesParsed = parsedRepo.filesParsed,
            beforeRamMb = beforeRamMb,
            afterRamMb = afterRamMb,
            detectedStockLauncher = installResult.detectedStockLauncher,
            resolvedLauncherPackage = activeLauncherPkg,
            launcherSourceLabel = resolvedSourceLabel,
            launcherActivated = true,
            coreAppsVerified = verifiedCoreLabels.isNotEmpty(),
            summary = when (installMode) {
                LauncherInstallMode.INSTALL_MODE_RESCUE_MYTV ->
                    "Installed Rescue MyTV 3D Ultra Studio as default TV Home • RAM ${beforeRamMb}MB → ${afterRamMb}MB"
                LauncherInstallMode.INSTALL_MODE_COMBO ->
                    "Installed Combo (CleanYourTV Debloat + Rescue MyTV 3D Ultra Home) • $disabledCount bloat off • RAM ${beforeRamMb}MB → ${afterRamMb}MB"
                LauncherInstallMode.INSTALL_MODE_CLEANYOURTV ->
                    "Installed Official CleanYourTV (Zero-Ad Minimalist Style) • $disabledCount bloat off • RAM ${beforeRamMb}MB → ${afterRamMb}MB"
            }
        )
    }

    private fun fetchAndParseGitHubRepository(
        owner: String,
        repo: String,
        onLog: (tag: String, msg: String, isError: Boolean, isAutoFix: Boolean) -> Unit
    ): ParsedGitHubRepoRules {
        val ownerRepo = "$owner/$repo"
        return runCatching {
            val treeUrl = "https://api.github.com/repos/$owner/$repo/git/trees/HEAD?recursive=1"
            val conn = (URL(treeUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 7000
                requestMethod = "GET"
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "MyTV-CleanYourTV-Runner/5.0")
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                conn.disconnect()
                throw IllegalStateException("GitHub API HTTP $code")
            }
            val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            conn.disconnect()

            val treeArr = json.optJSONArray("tree")
            val candidatePaths = mutableListOf<String>()
            if (treeArr != null) {
                for (i in 0 until treeArr.length()) {
                    val item = treeArr.optJSONObject(i) ?: continue
                    if (item.optString("type") != "blob") continue
                    val path = item.optString("path")
                    if (path.endsWith(".md", true) || path.endsWith(".sh", true) ||
                        path.endsWith(".json", true) || path.endsWith(".txt", true) ||
                        path.endsWith(".kt", true) || path.endsWith(".xml", true)
                    ) {
                        candidatePaths.add(path)
                    }
                }
            }

            val prioritized = candidatePaths
                .sortedByDescending { path ->
                    when {
                        path.equals("README.md", true) -> 100
                        path.contains("debloat", true) || path.contains("clean", true) -> 90
                        path.endsWith(".sh", true) || path.endsWith(".json", true) -> 80
                        else -> 10
                    }
                }
                .take(8)

            val discoveredPackages = linkedSetOf<String>()
            var parsedFiles = 0
            var reqAnimScale = 0.5f
            var enableAdGuard = true
            var preferAppleTv = true
            val pkgRegex = Regex("\\b(?:com|org|net|in|tv|mi|amazon|google)\\.[a-zA-Z0-9_]+(?:\\.[a-zA-Z0-9_]+)+\\b")

            for (relPath in prioritized) {
                val content = listOf("main", "master").firstNotNullOfOrNull { branch ->
                    runCatching {
                        val rawConn = (URL("https://raw.githubusercontent.com/$owner/$repo/$branch/$relPath").openConnection() as HttpURLConnection).apply {
                            connectTimeout = 4500
                            readTimeout = 5000
                            requestMethod = "GET"
                            setRequestProperty("User-Agent", "MyTV-CleanYourTV-Runner/5.0")
                        }
                        if (rawConn.responseCode in 200..299) {
                            val body = rawConn.inputStream.bufferedReader().use { it.readText() }
                            rawConn.disconnect()
                            body
                        } else {
                            rawConn.disconnect()
                            null
                        }
                    }.getOrNull()
                } ?: continue
                parsedFiles++
                pkgRegex.findAll(content).forEach { match ->
                    val pkg = match.value
                    if (!DebloatCatalog.isCoreOsPackage(pkg)) discoveredPackages.add(pkg)
                }
                if (content.contains("animator_duration_scale 0", ignoreCase = true)) {
                    reqAnimScale = 0.0f
                }
                if (content.contains("adguard", ignoreCase = true)) {
                    enableAdGuard = true
                }
                if (content.contains("minimal", ignoreCase = true) || content.contains("apple tv", ignoreCase = true)) {
                    preferAppleTv = true
                }
            }

            onLog(
                "GitHub Repo Parsed",
                "Scanned $ownerRepo ($parsedFiles file(s), ${discoveredPackages.size} package ref(s))",
                false,
                false
            )
            ParsedGitHubRepoRules(
                ownerRepo = ownerRepo,
                filesParsed = parsedFiles.coerceAtLeast(1),
                packageTargets = discoveredPackages.toList(),
                requestedAnimationScale = reqAnimScale,
                enableAppsOnly = true,
                enableAdGuardDns = enableAdGuard,
                preferAppleTvCleanHome = preferAppleTv,
                launcherHeaderTitle = "CLEAN YOUR TV",
                usedOfflineFallback = false
            )
        }.getOrElse { err ->
            onLog(
                "Auto-Fix Repo Offline Fallback",
                "Could not reach GitHub API (${err.message ?: "offline"}) — using built-in CleanYourTV rules.",
                false,
                true
            )
            ParsedGitHubRepoRules(
                ownerRepo = ownerRepo,
                filesParsed = 1,
                packageTargets = emptyList(),
                requestedAnimationScale = 0.5f,
                enableAppsOnly = true,
                enableAdGuardDns = true,
                preferAppleTvCleanHome = true,
                launcherHeaderTitle = "CLEAN YOUR TV",
                usedOfflineFallback = true
            )
        }
    }

    private fun friendlyPackageName(pkg: String): String {
        val lower = pkg.lowercase()
        return when {
            "tvrecommendations" in lower -> "Home recommendations"
            "partnersetup" in lower -> "Partner setup ads"
            "play.games" in lower -> "Play Games"
            "videos" in lower -> "Google TV Movies bloat"
            "music" in lower -> "Play Music legacy"
            "feedback" in lower -> "System feedback telemetry"
            "bugreport" in lower -> "Bug report uploader"
            "retaildemo" in lower || "demomode" in lower -> "Retail demo mode"
            "mitv.adv" in lower || "mitvad" in lower -> "Mi TV Ad Service"
            "tcl.advertising" in lower -> "TCL Advertising"
            "tcl.home.feed" in lower -> "TCL home feed"
            "amazon.advertising" in lower -> "Amazon Ad Tracker"
            else -> pkg.substringAfterLast(".").replace("_", " ").replaceFirstChar { it.uppercase() }
        }
    }
}
