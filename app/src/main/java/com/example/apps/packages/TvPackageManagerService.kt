package com.example.apps.packages

import android.net.Uri
import com.example.adb.AdbClient
import com.example.adb.SafeDebloatEngine
import com.example.adb.TvProToolbox
import com.example.data.catalog.DebloatCatalog
import com.example.data.model.InstalledTvApp
import com.example.launcher.installer.PmInstallParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Modular App & Package Manager Service (`apps/packages`).
 * Handles package inspection, safe enable/disable with Anti-Brick Shield (guarding core OS
 * packages AND the currently active launcher), force-stop, cache clearing, batch uninstall,
 * and APK / split XAPK installation with real exit codes and explicit downgrade gating.
 */
class TvPackageManagerService(
    private val adbClient: AdbClient,
    private val debloatEngine: SafeDebloatEngine,
    private val proToolbox: TvProToolbox
) {
    suspend fun listInstalledApps(
        onLog: (String, String, Boolean, Int?) -> Unit
    ): List<InstalledTvApp> = debloatEngine.fetchInstalledPackages { cmd, out, isErr ->
        onLog(cmd, out, isErr, if (isErr) 1 else 0)
    }

    suspend fun launchPackage(
        packageName: String,
        onLog: (String, String, Boolean, Int?) -> Unit
    ): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val cleanPkg = packageName.trim()
        if (cleanPkg.isBlank() || !cleanPkg.contains(".")) {
            return@withContext false to "Enter a valid Android package name (e.g. com.google.android.youtube.tv)."
        }
        val lbRes = adbClient.shellWithExitCode("monkey -p $cleanPkg -c android.intent.category.LEANBACK_LAUNCHER 1")
        if (lbRes.success && !lbRes.output.contains("No activities found", ignoreCase = true)) {
            onLog("Launch Leanback: $cleanPkg", lbRes.output.ifBlank { "Launched" }, false, lbRes.exitCode)
            return@withContext true to "Launched $cleanPkg on TV"
        }
        val mainRes = adbClient.shellWithExitCode("monkey -p $cleanPkg 1")
        val ok = mainRes.success && !mainRes.output.contains("No activities found", ignoreCase = true)
        onLog("Launch App: $cleanPkg", mainRes.output.ifBlank { mainRes.errorMessage ?: "Failed" }, !ok, mainRes.exitCode)
        ok to if (ok) "Launched $cleanPkg on TV" else "Could not launch $cleanPkg (exit=${mainRes.exitCode}): ${mainRes.output.take(100)}"
    }

    suspend fun setPackageEnabled(
        app: InstalledTvApp,
        activeLauncherPkg: String?,
        onLog: (String, String, Boolean, Int?) -> Unit
    ): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        if (app.isEnabled && DebloatCatalog.isProtectedPackage(app.packageName, activeLauncherPkg)) {
            val msg = "Anti-Brick Shield protects ${app.packageName} from being disabled."
            onLog("Anti-Brick Shield", msg, true, 1)
            return@withContext false to msg
        }
        val cmd = if (app.isEnabled) "pm disable-user --user 0 ${app.packageName}" else "pm enable ${app.packageName}"
        val res = adbClient.shellWithExitCode(cmd)
        onLog(cmd, res.output.ifBlank { res.errorMessage ?: "Done" }, !res.success, res.exitCode)
        res.success to if (res.success) {
            if (app.isEnabled) "Turned off ${app.label} on TV" else "Turned on ${app.label} on TV"
        } else {
            "Failed (exit=${res.exitCode}): ${res.output.take(120)}"
        }
    }

    suspend fun forceStop(packageName: String, onLog: (String, String, Boolean, Int?) -> Unit): Boolean {
        val res = adbClient.shellWithExitCode("am force-stop $packageName")
        onLog("am force-stop $packageName", res.output.ifBlank { "Stopped" }, !res.success, res.exitCode)
        return res.success
    }

    suspend fun clearCache(packageName: String, onLog: (String, String, Boolean, Int?) -> Unit): Boolean {
        return proToolbox.clearSingleAppCache(packageName) { cmd, out, isErr ->
            onLog(cmd, out, isErr, if (isErr) 1 else 0)
        }
    }

    suspend fun installRemoteApk(
        remoteApkPath: String,
        allowDowngrade: Boolean,
        cleanupTempAfter: Boolean = false,
        onLog: (String, String, Boolean, Int?) -> Unit
    ): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val flags = if (allowDowngrade) "-r -d" else "-r"
        val cmd = "pm install $flags \"$remoteApkPath\""
        val res = adbClient.shellWithExitCode(cmd, timeoutMs = 95_000)
        if (cleanupTempAfter && remoteApkPath.startsWith("/data/local/tmp/")) {
            adbClient.shellWithExitCode("rm -f \"$remoteApkPath\"")
        }
        val eval = PmInstallParser.evaluate(res)
        onLog(cmd, eval.rawDiagnostics, !eval.succeeded, res.exitCode)
        eval.succeeded to if (eval.succeeded) "APK installed on TV (Success)!" else "${eval.summaryReason} (${eval.rawDiagnostics.take(140)})"
    }

    suspend fun installSplitBundle(
        uri: Uri,
        onProgress: (String, Float) -> Unit,
        onLog: (String, String, Boolean, Int?) -> Unit
    ): Result<String> = proToolbox.installSplitApkBundle(
        uri = uri,
        onProgress = onProgress,
        onLog = { cmd, out, isErr -> onLog(cmd, out, isErr, if (isErr) 1 else 0) }
    )
}
