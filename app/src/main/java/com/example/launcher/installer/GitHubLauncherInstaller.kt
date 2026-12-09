package com.example.launcher.installer

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import com.example.adb.AdbClient
import com.example.adb.SafeDebloatEngine
import com.example.data.catalog.DebloatCatalog
import com.example.data.model.InstalledLauncherInfo
import com.example.data.model.ThemeAndLauncherConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

enum class LauncherApkSourceKind(val label: String) {
    LOCAL_APK("Local APK File"),
    GITHUB_RELEASE_APK("GitHub Release APK"),
    BUILTIN_TV_LAUNCHER("Built-In TV Launcher (Fallback)")
}

data class GitHubApkReleaseAsset(
    val name: String,
    val downloadUrl: String,
    val sizeBytes: Long,
    val releaseTag: String
)

data class GitHubRepoInspection(
    val ownerRepo: String,
    val repoUrl: String,
    val releaseApk: GitHubApkReleaseAsset? = null,
    val isGradleProject: Boolean = false,
    val gradleFilePath: String? = null,
    val detectedApplicationId: String? = null,
    val manifestPath: String? = null,
    val hasHomeIntent: Boolean = false,
    val hasLeanbackLauncherIntent: Boolean = false,
    val hasLauncherIntent: Boolean = false,
    val buildCommandHint: String = "",
    val summary: String = ""
)

data class AcquiredLauncherApk(
    val sourceKind: LauncherApkSourceKind,
    val apkFile: File,
    val packageName: String,
    val displayLabel: String,
    val versionName: String?,
    val isTemporaryCacheFile: Boolean
)

data class LauncherInstallPipelineResult(
    val success: Boolean,
    val packageName: String,
    val resolvedComponent: String?,
    val sourceKind: LauncherApkSourceKind,
    val verifiedInstalled: Boolean,
    val verifiedForeground: Boolean,
    val foregroundActivityAfterLaunch: String,
    val stockLauncherDisabled: String?,
    val detectedStockLauncher: String?,
    val message: String,
    val exitCode: Int
)

/**
 * Modular Launcher Installer & GitHub Repo Inspector (`launcher/installer`).
 *
 * Handles:
 * 1. Inspecting any GitHub repository (default: https://github.com/gathin23/cleanyourtv) for
 *    prebuilt `.apk` release assets OR Android Gradle source metadata (`applicationId`, HOME/LEANBACK intents).
 * 2. Acquiring & verifying a real `.apk` (Local SAF APK -> GitHub Release APK -> Built-In TV Launcher fallback).
 *    Note: External APKs are strictly pushed over ADB to the connected Android TV and never executed on the phone.
 * 3. Strict ADB install order of operations:
 *    Push `/data/local/tmp/cleanyourtv_launcher.apk` -> `pm install -r -d` -> delete temp APK ->
 *    verify `pm list packages` -> resolve real HOME/LEANBACK component -> `set-home-activity` ->
 *    launch cleanly (without stale singleTask warnings) -> verify foreground activity changed ->
 *    safely disable stock launcher only after verification.
 */
class GitHubLauncherInstaller(
    private val context: Context,
    private val adbClient: AdbClient,
    private val debloatEngine: SafeDebloatEngine
) {
    companion object {
        const val DEFAULT_REPO_URL = "https://github.com/gathin23/cleanyourtv"
        const val REMOTE_TEMP_LAUNCHER_APK = "/data/local/tmp/cleanyourtv_launcher.apk"

        fun parseOwnerRepo(rawUrl: String): Pair<String, String>? {
            val cleaned = rawUrl.trim()
                .removeSuffix("/")
                .removeSuffix(".git")
                .replace("git@github.com:", "https://github.com/")
            val regex = Regex("(?:https?://)?(?:www\\.)?github\\.com/([A-Za-z0-9_.-]+)/([A-Za-z0-9_.-]+)")
            val match = regex.find(cleaned)
            if (match != null) return match.groupValues[1] to match.groupValues[2]
            val shortRegex = Regex("^([A-Za-z0-9_.-]+)/([A-Za-z0-9_.-]+)$")
            return shortRegex.find(cleaned)?.let { it.groupValues[1] to it.groupValues[2] }
        }
    }

    /**
     * Inspects a GitHub repo for:
     * - Prebuilt `.apk` release assets via GitHub Releases API
     * - Android Gradle project (`build.gradle` / `build.gradle.kts`) & `AndroidManifest.xml`
     *   for `applicationId` and `HOME` / `LEANBACK_LAUNCHER` / `LAUNCHER` intent filters.
     */
    suspend fun inspectRepository(
        repoUrl: String,
        onLog: (tag: String, msg: String, isError: Boolean, exitCode: Int?) -> Unit
    ): GitHubRepoInspection = withContext(Dispatchers.IO) {
        val pair = parseOwnerRepo(repoUrl) ?: ("gathin23" to "cleanyourtv")
        val (owner, repo) = pair
        val ownerRepo = "$owner/$repo"

        onLog("GitHub Inspect", "Checking releases & project structure for $ownerRepo...", false, null)

        // 1. Check GitHub Releases API for pre-built .apk assets
        var releaseApk: GitHubApkReleaseAsset? = null
        runCatching {
            val relUrl = URL("https://api.github.com/repos/$owner/$repo/releases")
            val conn = (relUrl.openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 7000
                requestMethod = "GET"
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "MyTV-Launcher-Installer/5.0")
            }
            val code = conn.responseCode
            if (code in 200..299) {
                val raw = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()
                val arr = JSONArray(raw)
                val apkCandidates = mutableListOf<GitHubApkReleaseAsset>()
                for (i in 0 until arr.length()) {
                    val rel = arr.optJSONObject(i) ?: continue
                    val tag = rel.optString("tag_name", "release")
                    val assets = rel.optJSONArray("assets") ?: continue
                    for (j in 0 until assets.length()) {
                        val asset = assets.optJSONObject(j) ?: continue
                        val name = asset.optString("name")
                        val dl = asset.optString("browser_download_url")
                        val size = asset.optLong("size", 0L)
                        if (name.endsWith(".apk", ignoreCase = true) && dl.startsWith("https://")) {
                            apkCandidates.add(GitHubApkReleaseAsset(name, dl, size, tag))
                        }
                    }
                }
                // Prioritize launcher/tv/release APKs
                releaseApk = apkCandidates.sortedBy { candidate ->
                    val n = candidate.name.lowercase()
                    when {
                        "launcher" in n && "release" in n -> 0
                        "launcher" in n || "tv" in n -> 1
                        "release" in n -> 2
                        else -> 3
                    }
                }.firstOrNull()
                if (releaseApk != null) {
                    onLog(
                        "GitHub Releases",
                        "Found prebuilt APK: ${releaseApk!!.name} (${releaseApk!!.sizeBytes / 1024} KB, ${releaseApk!!.releaseTag})",
                        false,
                        code
                    )
                } else {
                    onLog("GitHub Releases", "No prebuilt .apk asset published in GitHub Releases for $ownerRepo.", false, code)
                }
            } else {
                conn.disconnect()
                onLog("GitHub Releases", "Releases API returned HTTP $code for $ownerRepo", code >= 500, code)
            }
        }.onFailure { err ->
            onLog("GitHub Releases", "Could not query releases (${err.message?.take(80)})", true, null)
        }

        // 2. Inspect Git Tree for Gradle build scripts & AndroidManifest.xml
        var gradlePath: String? = null
        var manifestPath: String? = null
        var defaultBranch = "main"
        val treePaths = mutableListOf<String>()

        runCatching {
            val treeUrl = URL("https://api.github.com/repos/$owner/$repo/git/trees/HEAD?recursive=1")
            val conn = (treeUrl.openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 7000
                requestMethod = "GET"
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "MyTV-Launcher-Installer/5.0")
            }
            val code = conn.responseCode
            if (code in 200..299) {
                val raw = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()
                val arr = JSONObject(raw).optJSONArray("tree")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        if (obj.optString("type") == "blob") {
                            treePaths.add(obj.optString("path"))
                        }
                    }
                }
            } else {
                conn.disconnect()
            }
        }

        gradlePath = treePaths
            .filter {
                val l = it.lowercase()
                l.endsWith("app/build.gradle.kts") || l.endsWith("app/build.gradle") || l == "build.gradle.kts" || l == "build.gradle"
            }
            .sortedBy { if (it.contains("launcher", true) || it.endsWith("app/build.gradle.kts") || it.endsWith("app/build.gradle")) 0 else 1 }
            .firstOrNull()

        manifestPath = treePaths
            .filter { it.endsWith("src/main/AndroidManifest.xml", ignoreCase = true) }
            .sortedBy { if (it.contains("launcher", true) || it.startsWith("app/")) 0 else 1 }
            .firstOrNull()

        // Fallback probe if Tree API was rate-limited
        if (gradlePath == null) {
            for (candidate in listOf("launcher/app/build.gradle.kts", "launcher/app/build.gradle", "app/build.gradle.kts", "app/build.gradle")) {
                if (fetchRawText(owner, repo, candidate, listOf("main", "master")) != null) {
                    gradlePath = candidate
                    break
                }
            }
        }
        if (manifestPath == null) {
            for (candidate in listOf("launcher/app/src/main/AndroidManifest.xml", "app/src/main/AndroidManifest.xml")) {
                if (fetchRawText(owner, repo, candidate, listOf("main", "master")) != null) {
                    manifestPath = candidate
                    break
                }
            }
        }

        var detectedAppId: String? = null
        if (gradlePath != null) {
            val gradleText = fetchRawText(owner, repo, gradlePath, listOf(defaultBranch, "master"))
            if (gradleText != null) {
                detectedAppId = Regex("""applicationId\s*(?:=|\s)\s*["']([A-Za-z0-9_.]+)["']""")
                    .find(gradleText)?.groupValues?.getOrNull(1)
                    ?: Regex("""namespace\s*(?:=|\s)\s*["']([A-Za-z0-9_.]+)["']""")
                        .find(gradleText)?.groupValues?.getOrNull(1)
                onLog(
                    "Gradle Inspect",
                    "Detected Gradle project at $gradlePath • applicationId=${detectedAppId ?: "unspecified"}",
                    false,
                    null
                )
            }
        }

        var hasHome = false
        var hasLeanback = false
        var hasLauncher = false
        if (manifestPath != null) {
            val manifestText = fetchRawText(owner, repo, manifestPath, listOf(defaultBranch, "master"))
            if (manifestText != null) {
                hasHome = manifestText.contains("android.intent.category.HOME")
                hasLeanback = manifestText.contains("android.intent.category.LEANBACK_LAUNCHER")
                hasLauncher = manifestText.contains("android.intent.category.LAUNCHER")
                if (detectedAppId == null) {
                    detectedAppId = Regex("""package\s*=\s*["']([A-Za-z0-9_.]+)["']""")
                        .find(manifestText)?.groupValues?.getOrNull(1)
                }
                onLog(
                    "Manifest Inspect",
                    "$manifestPath • HOME=$hasHome, LEANBACK=$hasLeanback, LAUNCHER=$hasLauncher",
                    false,
                    null
                )
            }
        }

        val isGradle = gradlePath != null
        val gradleDir = gradlePath?.substringBefore("/app/build.gradle", "")?.takeIf { it.isNotBlank() && it != gradlePath }
        val buildHint = if (isGradle) {
            val cdPart = if (!gradleDir.isNullOrBlank()) "cd $gradleDir && " else ""
            "git clone https://github.com/$ownerRepo.git && ${cdPart}./gradlew assembleRelease"
        } else {
            "Pick a compiled launcher .apk file or run with built-in Apple TV-style launcher."
        }

        val summary = when {
            releaseApk != null ->
                "Ready: Prebuilt APK ${releaseApk!!.name} (${releaseApk!!.sizeBytes / 1024} KB) found in $ownerRepo Releases."
            isGradle ->
                "Source Gradle project ($gradlePath, appId=${detectedAppId ?: "unknown"}, HOME=$hasHome, LEANBACK=$hasLeanback). No prebuilt .apk in Releases — pick a built .apk or run with upgraded Built-In TV Launcher."
            else ->
                "Repo $ownerRepo has no prebuilt .apk release — will apply repo debloat/clean rules + upgraded Built-In TV Launcher (or pick a local .apk)."
        }

        GitHubRepoInspection(
            ownerRepo = ownerRepo,
            repoUrl = repoUrl.trim().ifBlank { DEFAULT_REPO_URL },
            releaseApk = releaseApk,
            isGradleProject = isGradle,
            gradleFilePath = gradlePath,
            detectedApplicationId = detectedAppId,
            manifestPath = manifestPath,
            hasHomeIntent = hasHome,
            hasLeanbackLauncherIntent = hasLeanback,
            hasLauncherIntent = hasLauncher,
            buildCommandHint = buildHint,
            summary = summary
        )
    }

    /**
     * Resolves and verifies the actual installable `.apk` file to push over ADB to the connected Android TV.
     * Priority: Local SAF `.apk` URI -> GitHub Release `.apk` asset -> Built-in TV Launcher fallback.
     */
    suspend fun acquireLauncherApk(
        inspection: GitHubRepoInspection?,
        localApkUri: Uri?,
        allowBuiltinFallback: Boolean = true,
        onProgress: (String, Float) -> Unit,
        onLog: (tag: String, msg: String, isError: Boolean, exitCode: Int?) -> Unit
    ): Result<AcquiredLauncherApk> = withContext(Dispatchers.IO) {
        // Priority 1: User-selected local APK file
        if (localApkUri != null) {
            onProgress("Verifying selected local launcher APK...", 0.15f)
            val tempFile = File(context.cacheDir, "selected_tv_launcher_${System.currentTimeMillis()}.apk")
            val copied = runCatching {
                context.contentResolver.openInputStream(localApkUri)?.use { inp ->
                    FileOutputStream(tempFile).use { out -> inp.copyTo(out) }
                } ?: error("Could not read selected local APK file.")
            }
            if (copied.isFailure) {
                tempFile.delete()
                val err = copied.exceptionOrNull()?.message ?: "Failed reading local APK"
                onLog("Local APK Error", err, true, -1)
                return@withContext Result.failure(IllegalStateException(err))
            }
            val parsed = verifyApkFile(tempFile)
            if (parsed == null) {
                tempFile.delete()
                val err = "Selected file is not a valid installable Android APK."
                onLog("APK Verify Failed", err, true, -1)
                return@withContext Result.failure(IllegalArgumentException(err))
            }
            onLog(
                "Local APK Verified",
                "Package=${parsed.first}, version=${parsed.second ?: "?"}, size=${tempFile.length() / 1024} KB",
                false,
                0
            )
            return@withContext Result.success(
                AcquiredLauncherApk(
                    sourceKind = LauncherApkSourceKind.LOCAL_APK,
                    apkFile = tempFile,
                    packageName = parsed.first,
                    displayLabel = parsed.third ?: parsed.first,
                    versionName = parsed.second,
                    isTemporaryCacheFile = true
                )
            )
        }

        // Priority 2: Prebuilt GitHub Release APK asset (strictly for ADB push to remote TV)
        val releaseAsset = inspection?.releaseApk
        if (releaseAsset != null) {
            onProgress("Downloading ${releaseAsset.name} from GitHub Releases...", 0.10f)
            val tempFile = File(context.cacheDir, "github_tv_launcher_${System.currentTimeMillis()}.apk")
            val dlRes = runCatching {
                val conn = (URL(releaseAsset.downloadUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10_000
                    readTimeout = 20_000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "MyTV-Launcher-Installer/5.0")
                }
                val code = conn.responseCode
                if (code !in 200..299) {
                    conn.disconnect()
                    error("HTTP $code downloading ${releaseAsset.name}")
                }
                val total = conn.contentLengthLong.takeIf { it > 0 } ?: releaseAsset.sizeBytes
                conn.inputStream.use { inp ->
                    FileOutputStream(tempFile).use { out ->
                        val buf = ByteArray(16 * 1024)
                        var readTotal = 0L
                        while (true) {
                            val n = inp.read(buf)
                            if (n <= 0) break
                            out.write(buf, 0, n)
                            readTotal += n
                            if (total > 0) {
                                onProgress(
                                    "Downloading ${releaseAsset.name} (${(readTotal * 100 / total).toInt()}%)...",
                                    0.10f + (readTotal.toFloat() / total.toFloat()).coerceIn(0f, 1f) * 0.20f
                                )
                            }
                        }
                    }
                }
                conn.disconnect()
            }
            if (dlRes.isSuccess) {
                val parsed = verifyApkFile(tempFile)
                if (parsed != null) {
                    onLog(
                        "GitHub APK Verified",
                        "Downloaded ${releaseAsset.name} -> package=${parsed.first} (v${parsed.second ?: "?"})",
                        false,
                        0
                    )
                    return@withContext Result.success(
                        AcquiredLauncherApk(
                            sourceKind = LauncherApkSourceKind.GITHUB_RELEASE_APK,
                            apkFile = tempFile,
                            packageName = parsed.first,
                            displayLabel = parsed.third ?: releaseAsset.name.removeSuffix(".apk"),
                            versionName = parsed.second,
                            isTemporaryCacheFile = true
                        )
                    )
                } else {
                    tempFile.delete()
                    onLog("GitHub APK Invalid", "Downloaded asset ${releaseAsset.name} failed APK archive verification.", true, -1)
                }
            } else {
                tempFile.delete()
                onLog("GitHub Download Failed", dlRes.exceptionOrNull()?.message ?: "Download failed", true, -1)
            }
        }

        // Priority 3: Upgraded built-in dual-mode TV Launcher fallback
        if (!allowBuiltinFallback) {
            return@withContext Result.failure(IllegalStateException("No prebuilt GitHub Release APK or local APK available."))
        }
        val selfApk = File(context.applicationInfo.sourceDir)
        if (!selfApk.exists()) {
            return@withContext Result.failure(IllegalStateException("Built-in TV launcher APK not found on device."))
        }
        onLog(
            "Launcher Source",
            "No prebuilt .apk in ${inspection?.ownerRepo ?: "repo"} Releases — using upgraded Built-In Apple TV Launcher (${context.packageName})",
            false,
            0
        )
        Result.success(
            AcquiredLauncherApk(
                sourceKind = LauncherApkSourceKind.BUILTIN_TV_LAUNCHER,
                apkFile = selfApk,
                packageName = context.packageName,
                displayLabel = "My TV Home (Apple TV Style)",
                versionName = null,
                isTemporaryCacheFile = false
            )
        )
    }

    /**
     * Strict Order-of-Operations ADB Install, Verification & Home Activation:
     * 1. Push APK to `/data/local/tmp/cleanyourtv_launcher.apk`
     * 2. Run `pm install -r -d /data/local/tmp/cleanyourtv_launcher.apk` (with real exit code check)
     * 3. Always remove `/data/local/tmp/cleanyourtv_launcher.apk`
     * 4. Confirm package is installed via `pm list packages <pkg>` BEFORE modifying any launcher
     * 5. Resolve real HOME/LEANBACK component -> `cmd package set-home-activity`
     * 6. Launch cleanly (`monkey` for external APKs, `am start -W -S` for built-in) -> verify top resumed/focused foreground activity!
     * 7. Only after foreground verification succeeds, optionally disable stock launcher safely.
     */
    suspend fun installVerifyAndActivateLauncher(
        acquired: AcquiredLauncherApk,
        config: ThemeAndLauncherConfig,
        disableStockAfterVerify: Boolean,
        onProgress: (String, Float) -> Unit,
        onLog: (tag: String, msg: String, isError: Boolean, exitCode: Int?) -> Unit
    ): LauncherInstallPipelineResult = withContext(Dispatchers.IO) {
        val targetPkg = acquired.packageName
        val isBuiltIn = acquired.sourceKind == LauncherApkSourceKind.BUILTIN_TV_LAUNCHER && targetPkg == SafeDebloatEngine.MYTV_PACKAGE_NAME

        try {
            // 1. Push APK to /data/local/tmp/cleanyourtv_launcher.apk
            onProgress("Pushing ${acquired.displayLabel} to TV...", 0.12f)
            val pushRes = FileInputStream(acquired.apkFile).use { stream ->
                adbClient.pushStream(
                    inputStream = stream,
                    totalBytes = acquired.apkFile.length(),
                    remotePath = REMOTE_TEMP_LAUNCHER_APK,
                    onProgress = { pct ->
                        onProgress("Uploading APK (${(pct * 100).toInt()}%)...", 0.12f + pct * 0.36f)
                    }
                )
            }
            if (pushRes.isFailure) {
                val err = pushRes.exceptionOrNull()?.message ?: "ADB sync push failed"
                onLog("adb push $REMOTE_TEMP_LAUNCHER_APK", err, true, -1)
                return@withContext LauncherInstallPipelineResult(
                    success = false,
                    packageName = targetPkg,
                    resolvedComponent = null,
                    sourceKind = acquired.sourceKind,
                    verifiedInstalled = false,
                    verifiedForeground = false,
                    foregroundActivityAfterLaunch = "",
                    stockLauncherDisabled = null,
                    detectedStockLauncher = null,
                    message = "Failed to push launcher APK to TV: $err",
                    exitCode = -1
                )
            }
            onLog("adb push $REMOTE_TEMP_LAUNCHER_APK", "Uploaded ${acquired.apkFile.length() / 1024} KB", false, 0)

            // 2. Install via `pm install -r -d /data/local/tmp/cleanyourtv_launcher.apk`
            onProgress("Installing $targetPkg on Android TV...", 0.54f)
            var installRes = adbClient.shellWithExitCode("pm install -r -d $REMOTE_TEMP_LAUNCHER_APK")
            onLog(
                "pm install -r -d $REMOTE_TEMP_LAUNCHER_APK",
                installRes.output.ifBlank { installRes.errorMessage ?: "No output" },
                !installRes.success || !installRes.output.contains("Success", ignoreCase = true),
                installRes.exitCode
            )

            // Auto-fix low storage ONLY if specifically reported by pm install
            if (installRes.output.contains("INSUFFICIENT_STORAGE", ignoreCase = true)) {
                onLog("Auto-Fix Storage", "INSUFFICIENT_STORAGE detected — trimming TV caches and retrying install...", false, null)
                adbClient.shellWithExitCode("pm trim-caches 999G")
                installRes = adbClient.shellWithExitCode("pm install -r -d $REMOTE_TEMP_LAUNCHER_APK")
                onLog("pm install retry", installRes.output.ifBlank { "No output" }, !installRes.success, installRes.exitCode)
            }

            // 3. Always remove temp APK from /data/local/tmp/
            val cleanupRes = adbClient.shellWithExitCode("rm -f $REMOTE_TEMP_LAUNCHER_APK")
            onLog("rm -f $REMOTE_TEMP_LAUNCHER_APK", if (cleanupRes.success) "Cleaned temp APK" else cleanupRes.output, !cleanupRes.success, cleanupRes.exitCode)

            val installSucceeded = installRes.exitCode == 0 && installRes.output.contains("Success", ignoreCase = true)
            if (!installSucceeded) {
                val errDetail = installRes.output.ifBlank { installRes.errorMessage ?: "pm install returned exit code ${installRes.exitCode}" }
                return@withContext LauncherInstallPipelineResult(
                    success = false,
                    packageName = targetPkg,
                    resolvedComponent = null,
                    sourceKind = acquired.sourceKind,
                    verifiedInstalled = false,
                    verifiedForeground = false,
                    foregroundActivityAfterLaunch = "",
                    stockLauncherDisabled = null,
                    detectedStockLauncher = null,
                    message = "APK installation failed (exit ${installRes.exitCode}): $errDetail",
                    exitCode = installRes.exitCode
                )
            }

            // 4. Confirm package is actually installed via `pm list packages` BEFORE touching any other launcher!
            onProgress("Verifying $targetPkg in TV package manager...", 0.68f)
            val listRes = adbClient.shellWithExitCode("pm list packages $targetPkg")
            val packageInstalled = listRes.output.lineSequence()
                .map { it.trim().removePrefix("package:") }
                .any { it == targetPkg }
            onLog(
                "pm list packages $targetPkg",
                if (packageInstalled) "Confirmed installed: package:$targetPkg" else "NOT FOUND in pm list packages! Output: ${listRes.output}",
                !packageInstalled,
                listRes.exitCode
            )
            if (!packageInstalled) {
                return@withContext LauncherInstallPipelineResult(
                    success = false,
                    packageName = targetPkg,
                    resolvedComponent = null,
                    sourceKind = acquired.sourceKind,
                    verifiedInstalled = false,
                    verifiedForeground = false,
                    foregroundActivityAfterLaunch = "",
                    stockLauncherDisabled = null,
                    detectedStockLauncher = null,
                    message = "Package $targetPkg was not found after pm install — aborting before modifying stock launcher.",
                    exitCode = 1
                )
            }

            // Sync built-in launcher config if using built-in launcher
            if (isBuiltIn) {
                debloatEngine.syncConfigToTv(config) { cmd, out, isErr ->
                    onLog(cmd, out, isErr, if (isErr) 1 else 0)
                }
            }

            // 5. Resolve real HOME / LEANBACK component and set default Home
            onProgress("Setting $targetPkg as default Home launcher...", 0.78f)
            val resolvedHome = resolveHomeComponentForPackage(targetPkg)
                ?: if (isBuiltIn) SafeDebloatEngine.MYTV_LAUNCHER_COMPONENT else null

            if (resolvedHome != null) {
                val setHomeRes = adbClient.shellWithExitCode("cmd package set-home-activity $resolvedHome")
                onLog(
                    "cmd package set-home-activity $resolvedHome",
                    setHomeRes.output.ifBlank { if (setHomeRes.success) "Default Home set" else "Failed" },
                    !setHomeRes.success,
                    setHomeRes.exitCode
                )
            } else {
                onLog(
                    "Resolve Home Activity",
                    "No CATEGORY_HOME activity found in $targetPkg — will launch via LEANBACK_LAUNCHER intent.",
                    false,
                    null
                )
            }

            // 6. Launch cleanly (avoiding stale singleTask "Warning: Activity not started"!) and verify foreground changed!
            onProgress("Launching $targetPkg & verifying TV foreground...", 0.86f)
            val launchCmd = when {
                isBuiltIn && resolvedHome != null ->
                    // `-W -S` cleanly stops any stale top-most instance so TvLauncherActivity genuinely renders fresh!
                    "am start -W -S -a android.intent.action.MAIN -c android.intent.category.HOME -n $resolvedHome --es look_id \"${config.launcherLookId}\""
                else ->
                    "monkey -p $targetPkg -c android.intent.category.LEANBACK_LAUNCHER 1"
            }
            var launchRes = adbClient.shellWithExitCode(launchCmd)
            onLog(launchCmd, launchRes.output.ifBlank { "Exit ${launchRes.exitCode}" }, !launchRes.success, launchRes.exitCode)

            // Fallback launch if monkey returned non-zero or no events injected
            if (!launchRes.success || launchRes.output.contains("No activities found", ignoreCase = true)) {
                val fallbackCmd = if (resolvedHome != null) {
                    "am start -W -S -a android.intent.action.MAIN -c android.intent.category.HOME -n $resolvedHome"
                } else {
                    "monkey -p $targetPkg 1"
                }
                launchRes = adbClient.shellWithExitCode(fallbackCmd)
                onLog("Fallback Launch: $fallbackCmd", launchRes.output.ifBlank { "Exit ${launchRes.exitCode}" }, !launchRes.success, launchRes.exitCode)
            }

            delay(1100L)
            val foregroundNow = readCurrentForegroundActivity()
            val verifiedForeground = foregroundNow.contains(targetPkg, ignoreCase = true)
            onLog(
                "Foreground Activity Check",
                if (verifiedForeground) "Verified LIVE in foreground: $foregroundNow" else "Foreground is still: ${foregroundNow.ifBlank { "unknown" }} (expected $targetPkg)",
                !verifiedForeground,
                if (verifiedForeground) 0 else 1
            )

            // Detect enabled stock launcher
            val enabledPkgs = adbClient.shellWithExitCode("pm list packages -e").output
                .lineSequence()
                .map { it.trim().removePrefix("package:") }
                .filter { it.isNotBlank() }
                .toSet()
            val detectedStock = DebloatCatalog.STOCK_LAUNCHER_PACKAGES
                .firstOrNull { it in enabledPkgs && !it.equals(targetPkg, ignoreCase = true) }

            // 7. Safely disable stock launcher ONLY AFTER package + foreground verification succeeded!
            var disabledStock: String? = null
            if (disableStockAfterVerify && verifiedForeground && detectedStock != null) {
                onProgress("Switching Home permanently (disabling stock $detectedStock)...", 0.94f)
                val disRes = adbClient.shellWithExitCode("pm disable-user --user 0 $detectedStock")
                val disOk = disRes.exitCode == 0 && (
                    disRes.output.contains("disabled-user", ignoreCase = true) ||
                        disRes.output.contains("new state", ignoreCase = true)
                    )
                onLog(
                    "pm disable-user --user 0 $detectedStock",
                    disRes.output.ifBlank { disRes.errorMessage ?: "Exit ${disRes.exitCode}" },
                    !disOk,
                    disRes.exitCode
                )
                if (disOk) {
                    disabledStock = detectedStock
                    if (resolvedHome != null) {
                        adbClient.shellWithExitCode("cmd package set-home-activity $resolvedHome")
                    }
                }
            } else if (disableStockAfterVerify && !verifiedForeground && detectedStock != null) {
                onLog(
                    "Safety Guard",
                    "Skipped disabling stock launcher ($detectedStock) because $targetPkg was not verified in TV foreground.",
                    true,
                    1
                )
            }

            onProgress(
                if (verifiedForeground) "${acquired.displayLabel} is live on your TV!" else "Installed $targetPkg (check TV screen)",
                1f
            )

            LauncherInstallPipelineResult(
                success = verifiedForeground || (packageInstalled && launchRes.exitCode == 0),
                packageName = targetPkg,
                resolvedComponent = resolvedHome,
                sourceKind = acquired.sourceKind,
                verifiedInstalled = true,
                verifiedForeground = verifiedForeground,
                foregroundActivityAfterLaunch = foregroundNow,
                stockLauncherDisabled = disabledStock,
                detectedStockLauncher = detectedStock,
                message = when {
                    verifiedForeground && disabledStock != null ->
                        "${acquired.displayLabel} ($targetPkg) installed, verified active on TV, and set as default Home!"
                    verifiedForeground ->
                        "${acquired.displayLabel} ($targetPkg) installed and verified active on your TV!"
                    else ->
                        "Installed $targetPkg, but foreground activity reported \"$foregroundNow\". Press Home on TV or check logs."
                },
                exitCode = if (verifiedForeground) 0 else launchRes.exitCode
            )
        } finally {
            if (acquired.isTemporaryCacheFile) {
                runCatching { acquired.apkFile.delete() }
            }
        }
    }

    /**
     * Reads the REAL active foreground top-resumed / focused activity on Android TV
     * (never matching background/stopped tasks in dumpsys!).
     */
    suspend fun readCurrentForegroundActivity(): String {
        val topRes = adbClient.shellWithExitCode("dumpsys activity activities | grep -E 'topResumedActivity|mResumedActivity|ResumedActivity' | head -n 3")
        val regex = Regex("([a-zA-Z0-9_]+(?:\\.[a-zA-Z0-9_]+)+/[a-zA-Z0-9_.\\$]+)")
        val fromActivities = regex.find(topRes.output)?.groupValues?.getOrNull(1)
        if (!fromActivities.isNullOrBlank()) return fromActivities

        val winRes = adbClient.shellWithExitCode("dumpsys window | grep -E 'mCurrentFocus|mFocusedApp' | head -n 3")
        return regex.find(winRes.output)?.groupValues?.getOrNull(1) ?: ""
    }

    suspend fun resolveHomeComponentForPackage(packageName: String): String? {
        val res = adbClient.shellWithExitCode("cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME $packageName")
        val comp = res.output.lineSequence()
            .map { it.trim() }
            .lastOrNull { it.contains("/") && it.startsWith(packageName) }
        if (comp != null) return comp

        val lbRes = adbClient.shellWithExitCode("cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.LEANBACK_LAUNCHER $packageName")
        return lbRes.output.lineSequence()
            .map { it.trim() }
            .lastOrNull { it.contains("/") && it.startsWith(packageName) }
    }

    /**
     * Queries all installed CATEGORY_HOME launchers on the connected Android TV.
     */
    suspend fun listInstalledLaunchers(
        onLog: (String, String, Boolean, Int?) -> Unit
    ): List<InstalledLauncherInfo> = withContext(Dispatchers.IO) {
        val defaultRes = adbClient.shellWithExitCode("cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME")
        val defaultComp = defaultRes.output.lineSequence().map { it.trim() }.lastOrNull { it.contains("/") }.orEmpty()

        val queryRes = adbClient.shellWithExitCode("cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME")
        val comps = queryRes.output.lineSequence()
            .map { it.trim() }
            .filter { it.contains("/") && !it.startsWith("priority=") }
            .distinct()
            .toList()

        onLog("Query TV Launchers", "Found ${comps.size} Home launcher(s) • Default: ${defaultComp.ifBlank { "unknown" }}", !queryRes.success, queryRes.exitCode)

        comps.map { comp ->
            val pkg = comp.substringBefore("/")
            val label = when {
                pkg == SafeDebloatEngine.MYTV_PACKAGE_NAME -> "My TV Home"
                pkg.contains("projectivy", true) -> "Projectivy Launcher"
                pkg.contains("wolf", true) -> "Wolf Launcher"
                pkg.contains("flauncher", true) -> "FLauncher"
                pkg.contains("cleanyourtv", true) -> "CleanYourTV Launcher"
                pkg.contains("launcherx", true) -> "Google TV Stock Home"
                pkg.contains("tvlauncher", true) -> "Android TV Stock Home"
                pkg.contains("mitv.tvhome", true) -> "Xiaomi PatchWall Home"
                else -> pkg.substringAfterLast(".").replaceFirstChar { it.uppercase() }
            }
            InstalledLauncherInfo(
                packageName = pkg,
                componentName = comp,
                label = label,
                isDefaultHome = comp.equals(defaultComp, ignoreCase = true) || defaultComp.startsWith("$pkg/"),
                isStockLauncher = pkg in DebloatCatalog.STOCK_LAUNCHER_PACKAGES
            )
        }
    }

    /**
     * Switches the active TV Home screen to any already-installed launcher and verifies foreground change.
     */
    suspend fun switchToInstalledLauncher(
        launcher: InstalledLauncherInfo,
        onLog: (String, String, Boolean, Int?) -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        if (launcher.isStockLauncher) {
            adbClient.shellWithExitCode("pm enable ${launcher.packageName}")
        }
        val setRes = adbClient.shellWithExitCode("cmd package set-home-activity ${launcher.componentName}")
        onLog("cmd package set-home-activity ${launcher.componentName}", setRes.output.ifBlank { "OK" }, !setRes.success, setRes.exitCode)

        val startCmd = "am start -W -S -a android.intent.action.MAIN -c android.intent.category.HOME -n ${launcher.componentName}"
        val startRes = adbClient.shellWithExitCode(startCmd)
        onLog(startCmd, startRes.output.ifBlank { "Exit ${startRes.exitCode}" }, !startRes.success, startRes.exitCode)

        delay(900L)
        val fg = readCurrentForegroundActivity()
        val ok = fg.contains(launcher.packageName, ignoreCase = true)
        onLog("Verify Switched Launcher", if (ok) "Foreground now: $fg" else "Foreground reported: $fg", !ok, if (ok) 0 else 1)
        ok
    }

    @Suppress("DEPRECATION")
    private fun verifyApkFile(apkFile: File): Triple<String, String?, String?>? {
        return runCatching {
            val pm = context.packageManager
            val info = pm.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.GET_ACTIVITIES) ?: return null
            val pkg = info.packageName?.takeIf { it.isNotBlank() } ?: return null
            val appLabel = info.applicationInfo?.let { ai ->
                ai.sourceDir = apkFile.absolutePath
                ai.publicSourceDir = apkFile.absolutePath
                runCatching { pm.getApplicationLabel(ai)?.toString() }.getOrNull()
            }
            Triple(pkg, info.versionName, appLabel)
        }.getOrNull()
    }

    private fun fetchRawText(owner: String, repo: String, path: String, branches: List<String>): String? {
        for (branch in branches.distinct()) {
            val res = runCatching {
                val conn = (URL("https://raw.githubusercontent.com/$owner/$repo/$branch/$path").openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5000
                    readTimeout = 6000
                    requestMethod = "GET"
                    setRequestProperty("User-Agent", "MyTV-Launcher-Installer/5.0")
                }
                if (conn.responseCode in 200..299) {
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    conn.disconnect()
                    body
                } else {
                    conn.disconnect()
                    null
                }
            }.getOrNull()
            if (!res.isNullOrBlank()) return res
        }
        return null
    }
}
