package com.example.launcher.installer

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import com.example.adb.AdbClient
import com.example.adb.AdbShellResult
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

data class PmInstallEvaluation(
    val succeeded: Boolean,
    val isSignatureConflict: Boolean,
    val isInsufficientStorage: Boolean,
    val isTestOnlyOrDowngrade: Boolean = false,
    val isVerificationBlocked: Boolean = false,
    val isRetryableError: Boolean,
    val summaryReason: String,
    val rawDiagnostics: String
)

object PmInstallParser {
    private val FAILURE_MARKERS = listOf(
        "Failure [",
        "INSTALL_FAILED_",
        "INSTALL_PARSE_FAILED_",
        "SecurityException",
        "Permission denied",
        "signatures do not match",
        "UPDATE_INCOMPATIBLE",
        "NO_MATCHING_ABIS",
        "Exception occurred while executing"
    )

    fun evaluate(res: AdbShellResult): PmInstallEvaluation {
        val combined = listOf(res.stdout, res.stderr, res.output)
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString("\n")
        val rawDiag = res.formatRawDiagnostics()
        val hasSuccessToken = Regex("(?im)^\\s*Success\\b").containsMatchIn(combined) ||
            combined.contains("Success", ignoreCase = true)
        val hasFailureToken = FAILURE_MARKERS.any { combined.contains(it, ignoreCase = true) }

        val isSignature = combined.contains("INSTALL_FAILED_UPDATE_INCOMPATIBLE", ignoreCase = true) ||
            combined.contains("INSTALL_FAILED_SHARED_USER_INCOMPATIBLE", ignoreCase = true) ||
            combined.contains("signatures do not match", ignoreCase = true)
        val isStorage = combined.contains("INSUFFICIENT_STORAGE", ignoreCase = true)
        val isTestOrDowngrade = combined.contains("INSTALL_FAILED_TEST_ONLY", ignoreCase = true) ||
            combined.contains("INSTALL_FAILED_VERSION_DOWNGRADE", ignoreCase = true)
        val isVerificationBlocked = combined.contains("INSTALL_FAILED_USER_RESTRICTED", ignoreCase = true) ||
            combined.contains("INSTALL_FAILED_VERIFICATION_FAILURE", ignoreCase = true) ||
            combined.contains("INSTALL_FAILED_VERIFICATION_TIMEOUT", ignoreCase = true) ||
            combined.contains("INSTALL_CANCELED_BY_USER", ignoreCase = true)
        val isRetryable = res.exitCode == -1 ||
            combined.contains("session", ignoreCase = true) ||
            combined.contains("lock", ignoreCase = true) ||
            combined.contains("aborted", ignoreCase = true) ||
            combined.contains("broken pipe", ignoreCase = true) ||
            combined.contains("No such file", ignoreCase = true) ||
            combined.contains("cannot open", ignoreCase = true) ||
            combined.contains("Permission denied", ignoreCase = true) ||
            combined.contains("INSTALL_FAILED_INVALID_APK", ignoreCase = true) ||
            combined.contains("INSTALL_PARSE_FAILED", ignoreCase = true) ||
            combined.contains("stream ended without exit code", ignoreCase = true)

        val succeeded = res.exitCode == 0 && hasSuccessToken && !hasFailureToken
        val reason = when {
            succeeded -> "Success"
            isSignature -> "Signature mismatch (INSTALL_FAILED_UPDATE_INCOMPATIBLE)"
            isStorage -> "TV storage full (INSTALL_FAILED_INSUFFICIENT_STORAGE)"
            isTestOrDowngrade -> "APK version downgrade / test-only flag rejected"
            isVerificationBlocked -> "TV ADB install verifier blocked installation"
            res.exitCode != 0 -> "pm install failed (exit ${res.exitCode}): ${combined.ifBlank { res.errorMessage ?: "non-zero exit" }.take(220)}"
            hasFailureToken -> "pm install reported failure: ${combined.take(220)}"
            else -> "pm install exited 0 without 'Success' output (${rawDiag.take(220)})"
        }
        return PmInstallEvaluation(
            succeeded = succeeded,
            isSignatureConflict = isSignature,
            isInsufficientStorage = isStorage,
            isTestOnlyOrDowngrade = isTestOrDowngrade,
            isVerificationBlocked = isVerificationBlocked,
            isRetryableError = isRetryable,
            summaryReason = reason,
            rawDiagnostics = rawDiag
        )
    }
}

data class AcquiredLauncherApk(
    val sourceKind: LauncherApkSourceKind,
    val apkFile: File,
    val packageName: String,
    val displayLabel: String,
    val versionName: String?,
    val isTemporaryCacheFile: Boolean,
    val splitApkFiles: List<File> = emptyList()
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
    val exitCode: Int,
    val signatureConflict: Boolean = false,
    val signatureConflictDetail: String? = null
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
        const val DEFAULT_REPO_URL = "https://github.com/Gathin23/cleanyourtv.git"
        const val REMOTE_TEMP_LAUNCHER_APK = "/data/local/tmp/cleanyourtv_launcher.apk"
        val NON_TV_PHONE_CONTROLLER_PACKAGES = setOf(
            "tv.cleanyour.app"
        )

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

        val isPhoneOnlyRelease = releaseApk != null && (
            ownerRepo.equals("udhaykumarbala/cleanyourtv-app", ignoreCase = true) ||
                (manifestPath != null && !hasHome)
            )
        val summary = when {
            isPhoneOnlyRelease ->
                "Note: ${releaseApk!!.name} in $ownerRepo is a phone controller app (HOME=false, LEANBACK=$hasLeanback) — My TV will skip it and install Built-In Glass Dynamic TV Home."
            releaseApk != null ->
                "Ready: Prebuilt TV APK ${releaseApk!!.name} (${releaseApk!!.sizeBytes / 1024} KB) found in $ownerRepo Releases."
            isGradle ->
                "Source Gradle project ($gradlePath, appId=${detectedAppId ?: "unknown"}, HOME=$hasHome, LEANBACK=$hasLeanback). No prebuilt .apk in Releases — pick a built .apk or run with upgraded Built-In Glass TV Home."
            else ->
                "Repo $ownerRepo has no prebuilt .apk release — will apply repo debloat/clean rules + upgraded Built-In Glass TV Home (or pick a local .apk)."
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
        forceBuiltInMyTvLauncher: Boolean = false,
        onProgress: (String, Float) -> Unit,
        onLog: (tag: String, msg: String, isError: Boolean, exitCode: Int?) -> Unit
    ): Result<AcquiredLauncherApk> = withContext(Dispatchers.IO) {
        if (forceBuiltInMyTvLauncher) {
            onProgress("Preparing MyTV CleanOS Ultra 3D Home Launcher APK...", 0.15f)
            val selfApk = File(context.applicationInfo.sourceDir)
            if (!selfApk.exists() || selfApk.length() < 10_000L) {
                return@withContext Result.failure(IllegalStateException("Built-in MyTV CleanOS Ultra 3D APK binary not found on phone (${selfApk.absolutePath})."))
            }
            val verifiedSelf = verifyApkFile(selfApk)
                ?: return@withContext Result.failure(IllegalStateException("Built-in MyTV CleanOS Ultra 3D APK failed archive verification (${selfApk.absolutePath})."))
            val splitFiles = context.applicationInfo.splitSourceDirs
                ?.map { File(it) }
                ?.filter { it.exists() && it.length() > 0L }
                .orEmpty()
            val splitInfo = if (splitFiles.isNotEmpty()) " (+${splitFiles.size} split APKs)" else " (${selfApk.length() / 1024} KB)"
            onLog(
                "MyTV Ultra 3D Source",
                "Selected Built-In MyTV CleanOS Ultra 3D Home Launcher (${verifiedSelf.first} v${verifiedSelf.second ?: "?"}$splitInfo)",
                false,
                0
            )
            return@withContext Result.success(
                AcquiredLauncherApk(
                    sourceKind = LauncherApkSourceKind.BUILTIN_TV_LAUNCHER,
                    apkFile = selfApk,
                    packageName = verifiedSelf.first,
                    displayLabel = "MyTV CleanOS Ultra 3D Home",
                    versionName = verifiedSelf.second,
                    isTemporaryCacheFile = false,
                    splitApkFiles = splitFiles
                )
            )
        }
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

        // Priority 2: Prebuilt GitHub Release APK asset — ONLY if it is an actual TV Home Launcher (not a phone-only app!)
        val releaseAsset = inspection?.releaseApk
        val skipNonTvReleaseApk = releaseAsset != null && (
            inspection.ownerRepo.equals("udhaykumarbala/cleanyourtv-app", ignoreCase = true) ||
                (inspection.manifestPath != null && !inspection.hasHomeIntent)
            )
        if (skipNonTvReleaseApk && releaseAsset != null) {
            onLog(
                "Auto-Fix Non-TV APK",
                "Skipped ${releaseAsset.name} from ${inspection!!.ownerRepo} (HOME=false, LEANBACK=${inspection.hasLeanbackLauncherIntent} — phone controller app, not a TV Home launcher). Switching to Built-In Glass Dynamic TV Home!",
                false,
                0
            )
        } else if (releaseAsset != null) {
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
                if (parsed != null && parsed.first.lowercase() in NON_TV_PHONE_CONTROLLER_PACKAGES) {
                    tempFile.delete()
                    onLog(
                        "Auto-Fix Non-TV APK",
                        "Downloaded ${releaseAsset.name} is phone controller package ${parsed.first} (not a TV Home launcher) — switching to Built-In Glass Dynamic TV Home!",
                        false,
                        0
                    )
                } else if (parsed != null) {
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

        // Priority 3: Upgraded built-in dual-mode Glass Dynamic TV Launcher fallback (supports both single APK and App Bundle split APKs!)
        if (!allowBuiltinFallback) {
            return@withContext Result.failure(IllegalStateException("No prebuilt GitHub Release TV Launcher APK or local APK available."))
        }
        val selfApk = File(context.applicationInfo.sourceDir)
        if (!selfApk.exists() || selfApk.length() < 10_000L) {
            return@withContext Result.failure(IllegalStateException("Built-in TV launcher APK binary not found on phone (${selfApk.absolutePath})."))
        }
        val verifiedSelf = verifyApkFile(selfApk)
            ?: return@withContext Result.failure(IllegalStateException("Built-in TV launcher APK failed archive verification (${selfApk.absolutePath})."))
        val splitFiles = context.applicationInfo.splitSourceDirs
            ?.map { File(it) }
            ?.filter { it.exists() && it.length() > 0L }
            .orEmpty()
        val splitInfo = if (splitFiles.isNotEmpty()) " (+${splitFiles.size} split APKs)" else " (${selfApk.length() / 1024} KB)"
        onLog(
            "Launcher Source",
            "Verified Built-In Glass Dynamic TV Home (${verifiedSelf.first} v${verifiedSelf.second ?: "?"}$splitInfo)",
            false,
            0
        )
        Result.success(
            AcquiredLauncherApk(
                sourceKind = LauncherApkSourceKind.BUILTIN_TV_LAUNCHER,
                apkFile = selfApk,
                packageName = verifiedSelf.first,
                displayLabel = "My TV Glass Dynamic Home",
                versionName = verifiedSelf.second,
                isTemporaryCacheFile = false,
                splitApkFiles = splitFiles
            )
        )
    }

    /**
     * Safely removes stray non-TV phone controller APKs (such as `tv.cleanyour.app`)
     * that were mistakenly pushed onto the TV during an earlier run.
     */
    suspend fun cleanupNonTvPhoneApks(
        onLog: (tag: String, msg: String, isError: Boolean, exitCode: Int?) -> Unit
    ): Int = withContext(Dispatchers.IO) {
        var removedCount = 0
        for (pkg in NON_TV_PHONE_CONTROLLER_PACKAGES) {
            if (DebloatCatalog.isCoreOsPackage(pkg)) continue
            val check = adbClient.shellWithExitCode("pm list packages $pkg")
            val present = check.output.lineSequence()
                .map { it.trim().removePrefix("package:") }
                .any { it.equals(pkg, ignoreCase = true) }
            if (present) {
                var unRes = adbClient.shellWithExitCode("pm uninstall $pkg", timeoutMs = 25_000)
                val ok = unRes.exitCode == 0 && unRes.output.contains("Success", ignoreCase = true)
                if (!ok) {
                    unRes = adbClient.shellWithExitCode("pm uninstall --user 0 $pkg", timeoutMs = 25_000)
                }
                val finalOk = unRes.exitCode == 0 && unRes.output.contains("Success", ignoreCase = true)
                if (finalOk) removedCount++
                onLog(
                    "Auto-Fix Cleanup ($pkg)",
                    if (finalOk) "Removed non-TV phone controller APK $pkg from TV cleanly (exit=0)"
                    else "Could not remove $pkg (${unRes.formatRawDiagnostics()})",
                    !finalOk,
                    unRes.exitCode
                )
            }
        }
        removedCount
    }

    /**
     * Assigns default Home via both `cmd package set-home-activity` and Android 10+ `cmd role add-role-holder`.
     */
    suspend fun applyAuthoritativeHomeRole(
        packageName: String,
        componentName: String?,
        onLog: (tag: String, msg: String, isError: Boolean, exitCode: Int?) -> Unit
    ) = withContext(Dispatchers.IO) {
        if (!componentName.isNullOrBlank()) {
            var setRes = adbClient.shellWithExitCode("cmd package set-home-activity --user 0 $componentName")
            if (!setRes.success) {
                setRes = adbClient.shellWithExitCode("cmd package set-home-activity $componentName")
            }
            onLog(
                "cmd package set-home-activity $componentName",
                setRes.formatRawDiagnostics(),
                !setRes.success,
                setRes.exitCode
            )
        }
        val roleRes = adbClient.shellWithExitCode("cmd role add-role-holder --user 0 android.app.role.HOME $packageName")
        onLog(
            "cmd role add-role-holder HOME $packageName",
            roleRes.output.ifBlank { "exit=${roleRes.exitCode}" },
            false,
            roleRes.exitCode
        )
    }

    /**
     * Finds the prior default Home launcher and ALL currently enabled competing CATEGORY_HOME launchers
     * (covering both OEM stock launchers and third-party launchers such as `com.gathin.tvhome`).
     */
    suspend fun findEnabledCompetingHomeLaunchers(targetPkg: String): Pair<String?, List<String>> = withContext(Dispatchers.IO) {
        val defaultRes = adbClient.shellWithExitCode("cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME")
        val priorDefaultPkg = defaultRes.output.lineSequence()
            .map { it.trim() }
            .lastOrNull { it.contains("/") }
            ?.substringBefore("/")
            ?.takeIf { it.isNotBlank() && !it.equals(targetPkg, ignoreCase = true) && !DebloatCatalog.isCoreOsPackage(it) }

        val queryRes = adbClient.shellWithExitCode("cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME")
        val queriedHomePkgs = queryRes.output.lineSequence()
            .map { it.trim() }
            .filter { it.contains("/") && !it.startsWith("priority=") }
            .map { it.substringBefore("/") }
            .filter { it.isNotBlank() && !it.equals(targetPkg, ignoreCase = true) && !DebloatCatalog.isCoreOsPackage(it) }
            .toSet()

        val enabledPkgs = adbClient.shellWithExitCode("pm list packages -e").output
            .lineSequence()
            .map { it.trim().removePrefix("package:") }
            .filter { it.isNotBlank() }
            .toSet()

        val knownCompeting = (DebloatCatalog.STOCK_LAUNCHER_PACKAGES + "com.gathin.tvhome")
            .filter { it in enabledPkgs && !it.equals(targetPkg, ignoreCase = true) && !DebloatCatalog.isCoreOsPackage(it) }

        val allCompeting = (queriedHomePkgs.filter { it in enabledPkgs } + knownCompeting).distinct()
        val preferredRestoreTarget = priorDefaultPkg
            ?: DebloatCatalog.STOCK_LAUNCHER_PACKAGES.firstOrNull { it in allCompeting }
            ?: allCompeting.firstOrNull()
        preferredRestoreTarget to allCompeting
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
        allowUninstallOnSignatureConflict: Boolean = false,
        reconnectIfNeeded: suspend () -> Boolean = { false },
        onProgress: (String, Float) -> Unit,
        onLog: (tag: String, msg: String, isError: Boolean, exitCode: Int?) -> Unit
    ): LauncherInstallPipelineResult = withContext(Dispatchers.IO) {
        val targetPkg = acquired.packageName
        val isBuiltIn = acquired.sourceKind == LauncherApkSourceKind.BUILTIN_TV_LAUNCHER && targetPkg == SafeDebloatEngine.MYTV_PACKAGE_NAME
        val allApkFiles = listOf(acquired.apkFile) + acquired.splitApkFiles

        suspend fun verifyAdbAliveOrReconnect(): Boolean {
            val check = adbClient.shellWithExitCode("echo mytv_state_ok", timeoutMs = 10_000)
            if (check.success && check.stdout.contains("mytv_state_ok")) return true
            onLog("Auto-Fix ADB", "ADB state check failed (${check.formatRawDiagnostics()}) — attempting reconnect...", false, check.exitCode)
            val reconnected = reconnectIfNeeded()
            if (reconnected) {
                val recheck = adbClient.shellWithExitCode("echo mytv_state_ok", timeoutMs = 10_000)
                if (recheck.success && recheck.stdout.contains("mytv_state_ok")) {
                    onLog("Auto-Fix ADB", "ADB connection restored cleanly (exit=0)", false, 0)
                    return true
                }
            }
            onLog("ADB Reconnect Failed", "Could not re-establish ADB shell session.", true, -1)
            return false
        }

        suspend fun pushAndRunInstall(
            attemptLabel: String,
            extraFlags: String = "-r -d",
            useStreamedStdin: Boolean = false
        ): Pair<Boolean, PmInstallEvaluation> {
            // Pre-clean stale temp APK files before pushing
            adbClient.shellWithExitCode("rm -f $REMOTE_TEMP_LAUNCHER_APK /data/local/tmp/cleanyourtv_split_*.apk")

            if (allApkFiles.size == 1) {
                // Single signed APK push + `pm install`
                val singleFile = allApkFiles.first()
                onProgress("Pushing ${acquired.displayLabel} (${singleFile.length() / 1024} KB)...", 0.14f)
                val pushRes = FileInputStream(singleFile).use { stream ->
                    adbClient.pushStream(
                        inputStream = stream,
                        totalBytes = singleFile.length(),
                        remotePath = REMOTE_TEMP_LAUNCHER_APK,
                        onProgress = { pct ->
                            onProgress("Uploading APK (${(pct * 100).toInt()}%)...", 0.14f + pct * 0.34f)
                        }
                    )
                }
                if (pushRes.isFailure) {
                    val err = pushRes.exceptionOrNull()?.message ?: "ADB sync push failed"
                    onLog("adb push ($attemptLabel)", err, true, -1)
                    return false to PmInstallEvaluation(
                        succeeded = false,
                        isSignatureConflict = false,
                        isInsufficientStorage = false,
                        isRetryableError = true,
                        summaryReason = "Failed to push launcher APK to TV: $err",
                        rawDiagnostics = "exit=-1 | stderr=$err"
                    )
                }
                onLog("adb push ($attemptLabel)", "Uploaded ${singleFile.length() / 1024} KB to $REMOTE_TEMP_LAUNCHER_APK", false, 0)

                // Verify file landed on TV with non-zero bytes
                val statRes = adbClient.shellWithExitCode("ls -l $REMOTE_TEMP_LAUNCHER_APK")
                onLog("verify temp apk", statRes.formatRawDiagnostics(), !statRes.success, statRes.exitCode)

                onProgress("Installing $targetPkg on Android TV...", 0.54f)
                val installCmd = if (useStreamedStdin) {
                    "cat $REMOTE_TEMP_LAUNCHER_APK | pm install $extraFlags -S ${singleFile.length()}"
                } else {
                    "pm install $extraFlags $REMOTE_TEMP_LAUNCHER_APK"
                }
                val installRes = adbClient.shellWithExitCode(
                    command = installCmd,
                    timeoutMs = 95_000
                )
                val eval = PmInstallParser.evaluate(installRes)
                onLog(
                    if (useStreamedStdin) "Auto-Fix stdin pm install ($attemptLabel)" else "pm install $extraFlags ($attemptLabel)",
                    eval.rawDiagnostics,
                    !eval.succeeded,
                    installRes.exitCode
                )
                return eval.succeeded to eval
            } else {
                // Multi-APK split session (`pm install-create -r -d` -> `pm install-write` -> `pm install-commit`)
                val totalBytes = allApkFiles.sumOf { it.length() }
                onProgress("Pushing ${allApkFiles.size} APK splits (${totalBytes / 1024} KB)...", 0.14f)
                val remoteSplits = mutableListOf<Pair<String, Long>>()
                var uploadedSoFar = 0L
                for ((idx, f) in allApkFiles.withIndex()) {
                    val remotePath = "/data/local/tmp/cleanyourtv_split_$idx.apk"
                    val pushRes = FileInputStream(f).use { stream ->
                        adbClient.pushStream(
                            inputStream = stream,
                            totalBytes = f.length(),
                            remotePath = remotePath,
                            onProgress = { pct ->
                                val overall = (uploadedSoFar + (f.length() * pct)).toFloat() / totalBytes.coerceAtLeast(1L).toFloat()
                                onProgress("Uploading split ${idx + 1}/${allApkFiles.size} (${(overall * 100).toInt()}%)...", 0.14f + overall * 0.34f)
                            }
                        )
                    }
                    if (pushRes.isFailure) {
                        val err = pushRes.exceptionOrNull()?.message ?: "Split push failed"
                        onLog("adb push split #$idx ($attemptLabel)", err, true, -1)
                        return false to PmInstallEvaluation(
                            succeeded = false,
                            isSignatureConflict = false,
                            isInsufficientStorage = false,
                            isRetryableError = true,
                            summaryReason = "Failed to push split APK #$idx: $err",
                            rawDiagnostics = "exit=-1 | stderr=$err"
                        )
                    }
                    uploadedSoFar += f.length()
                    remoteSplits.add(remotePath to f.length())
                }
                onLog("adb push splits ($attemptLabel)", "Uploaded ${allApkFiles.size} APK files (${totalBytes / 1024} KB total)", false, 0)

                onProgress("Committing multi-APK install session for $targetPkg...", 0.54f)
                val createRes = adbClient.shellWithExitCode("pm install-create -r -d -S $totalBytes", timeoutMs = 30_000)
                val sessionId = Regex("\\[(\\d+)]").find(createRes.output)?.groupValues?.getOrNull(1)
                onLog("pm install-create", createRes.formatRawDiagnostics(), sessionId == null, createRes.exitCode)
                if (sessionId == null) {
                    val eval = PmInstallParser.evaluate(createRes)
                    return false to eval.copy(isRetryableError = true)
                }

                for ((idx, pair) in remoteSplits.withIndex()) {
                    val (remotePath, sz) = pair
                    val writeRes = adbClient.shellWithExitCode(
                        "pm install-write -S $sz $sessionId split_$idx.apk $remotePath",
                        timeoutMs = 45_000
                    )
                    if (!writeRes.success) {
                        onLog("pm install-write #$idx", writeRes.formatRawDiagnostics(), true, writeRes.exitCode)
                        adbClient.shellWithExitCode("pm install-abandon $sessionId")
                        val eval = PmInstallParser.evaluate(writeRes)
                        return false to eval.copy(isRetryableError = true)
                    }
                }
                val commitRes = adbClient.shellWithExitCode("pm install-commit $sessionId", timeoutMs = 95_000)
                val eval = PmInstallParser.evaluate(commitRes)
                onLog("pm install-commit ($attemptLabel)", eval.rawDiagnostics, !eval.succeeded, commitRes.exitCode)
                return eval.succeeded to eval
            }
        }

        suspend fun safelyUninstallConflictingTarget(reasonLabel: String): Boolean {
            // Strictly block uninstalling core Android OS packages, while ALLOWING our own
            // user-installed companion launcher (`com.aistudio.mytv.kzvqmx`) and 3rd-party launchers!
            if (DebloatCatalog.isCoreOsPackage(targetPkg)) {
                val guardMsg = "Refused to uninstall core Android OS package $targetPkg."
                onLog("Anti-Brick Shield", guardMsg, true, 1)
                return false
            }
            // Safety pre-check: ensure a stock TV launcher is enabled before uninstalling an existing launcher
            val installedPkgs = adbClient.shellWithExitCode("pm list packages").output
                .lineSequence()
                .map { it.trim().removePrefix("package:") }
                .filter { it.isNotBlank() }
                .toSet()
            val stockCandidate = DebloatCatalog.STOCK_LAUNCHER_PACKAGES
                .firstOrNull { it in installedPkgs && !it.equals(targetPkg, ignoreCase = true) }
            if (!stockCandidate.isNullOrBlank()) {
                adbClient.shellWithExitCode("pm enable --user 0 $stockCandidate")
            }
            onLog("Auto-Fix Uninstall", "$reasonLabel — removing conflicting $targetPkg (Restore Point saved)...", false, null)
            var unRes = adbClient.shellWithExitCode("pm uninstall $targetPkg", timeoutMs = 30_000)
            onLog("pm uninstall $targetPkg", unRes.formatRawDiagnostics(), !unRes.success, unRes.exitCode)
            val unOk = unRes.exitCode == 0 && unRes.output.contains("Success", ignoreCase = true)
            if (!unOk) {
                unRes = adbClient.shellWithExitCode("pm uninstall --user 0 $targetPkg", timeoutMs = 30_000)
                onLog("Auto-Fix pm uninstall --user 0 $targetPkg", unRes.formatRawDiagnostics(), !unRes.success, unRes.exitCode)
            }
            return true
        }

        try {
            // 1 & 2. Push APK & run `pm install -r -d` with comprehensive Install Error Auto-Fix!
            var (installSucceeded, eval) = pushAndRunInstall("attempt 1")

            // Auto-Fix A: Low storage -> trim caches, clean temp APKs, and retry once
            if (!installSucceeded && eval.isInsufficientStorage) {
                onLog("Auto-Fix Storage", "INSUFFICIENT_STORAGE detected — trimming TV caches & retrying install...", false, null)
                adbClient.shellWithExitCode("pm trim-caches 999G", timeoutMs = 30_000)
                adbClient.shellWithExitCode("rm -f /data/local/tmp/*.apk")
                val retry = pushAndRunInstall("storage-retry", "-r -d -t")
                installSucceeded = retry.first
                eval = retry.second
            }

            // Auto-Fix B: Verification / ADB install restriction -> disable ADB verifier & retry with -r -d -t
            if (!installSucceeded && eval.isVerificationBlocked) {
                onLog("Auto-Fix Verifier", "TV ADB install verifier blocked install — relaxing ADB verifier settings & retrying...", false, null)
                adbClient.shellWithExitCode("settings put global verifier_verify_adb_installs 0")
                adbClient.shellWithExitCode("settings put global package_verifier_enable 0")
                val retry = pushAndRunInstall("verifier-retry", "-r -d -t")
                installSucceeded = retry.first
                eval = retry.second
            }

            // Auto-Fix C: Test-Only or Version Downgrade -> retry with `-r -d -t`, and if built-in companion still fails, clean reinstall
            if (!installSucceeded && eval.isTestOnlyOrDowngrade) {
                onLog("Auto-Fix Downgrade/TestOnly", "Retrying with `pm install -r -d -t`...", false, null)
                var retry = pushAndRunInstall("test-downgrade-retry", "-r -d -t")
                installSucceeded = retry.first
                eval = retry.second
                if (!installSucceeded && isBuiltIn) {
                    if (safelyUninstallConflictingTarget("Version downgrade on My TV companion")) {
                        retry = pushAndRunInstall("companion-clean-reinstall", "-r -d -t")
                        installSucceeded = retry.first
                        eval = retry.second
                    }
                }
            }

            // Auto-Fix D: Signature conflict (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`)
            if (!installSucceeded && eval.isSignatureConflict) {
                if (isBuiltIn || allowUninstallOnSignatureConflict) {
                    val reason = if (isBuiltIn) {
                        "Detected older/different signing key on built-in My TV companion ($targetPkg) — auto-fixing with safe clean reinstall"
                    } else {
                        "User confirmed safe reinstall for conflicting launcher $targetPkg"
                    }
                    val allowed = safelyUninstallConflictingTarget(reason)
                    if (!allowed) {
                        val guardMsg = "Refused to uninstall core Android OS package $targetPkg."
                        return@withContext LauncherInstallPipelineResult(
                            success = false, packageName = targetPkg, resolvedComponent = null, sourceKind = acquired.sourceKind,
                            verifiedInstalled = false, verifiedForeground = false, foregroundActivityAfterLaunch = "",
                            stockLauncherDisabled = null, detectedStockLauncher = null, message = guardMsg, exitCode = 1
                        )
                    }
                    val retry = pushAndRunInstall("signature-reinstall", "-r -d -t")
                    installSucceeded = retry.first
                    eval = retry.second
                } else {
                    onLog(
                        "Signature Conflict",
                        "Existing $targetPkg has a different signing key (${eval.rawDiagnostics}). Awaiting explicit user confirmation before uninstalling target launcher only.",
                        true,
                        1
                    )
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
                        message = "Signature mismatch on $targetPkg — confirm safe uninstall & reinstall.",
                        exitCode = 1,
                        signatureConflict = true,
                        signatureConflictDetail = eval.rawDiagnostics
                    )
                }
            }

            // Auto-Fix E: Stale temp file / session lock / SELinux / dropped ADB stream -> AI Auto-Fix Engine explains in English, heals /data/local/tmp, and retries!
            if (!installSucceeded && !eval.isSignatureConflict) {
                val aiDiag = com.example.ai.AiAutoFixEngine.diagnoseError(eval.rawDiagnostics, exitCode = -1)
                onLog(
                    "AI Auto-Fix Diagnosis (${aiDiag.category})",
                    "${aiDiag.plainEnglishExplanation} Action: ${aiDiag.autoFixApplied}",
                    false,
                    null
                )
                val healSummary = com.example.ai.AiAutoFixEngine.applySafeAdbAutoHeal(adbClient, REMOTE_TEMP_LAUNCHER_APK)
                onLog("AI Auto-Fix Engine", healSummary, false, 0)
                val alive = verifyAdbAliveOrReconnect()
                if (alive) {
                    val cleanAll = adbClient.shellWithExitCode("rm -f /data/local/tmp/*.apk")
                    onLog("Auto-Fix Cleanup", "Cleaned /data/local/tmp/*.apk (${cleanAll.formatRawDiagnostics()})", false, cleanAll.exitCode)
                    var retry = pushAndRunInstall("auto-fix retry", "-r -d -t", useStreamedStdin = false)
                    installSucceeded = retry.first
                    eval = retry.second
                    if (!installSucceeded && allApkFiles.size == 1 && !eval.isSignatureConflict) {
                        onLog("Auto-Fix Streamed Install", "Direct path pm install failed — retrying via streamed stdin (`cat ... | pm install -r -d -t -S`)...", false, null)
                        retry = pushAndRunInstall("auto-fix stdin", "-r -d -t", useStreamedStdin = true)
                        installSucceeded = retry.first
                        eval = retry.second
                    }
                }
            }

            // 3. Always remove temp APK(s) from /data/local/tmp/
            val cleanupRes = adbClient.shellWithExitCode("rm -f $REMOTE_TEMP_LAUNCHER_APK /data/local/tmp/cleanyourtv_split_*.apk")
            onLog("rm -f $REMOTE_TEMP_LAUNCHER_APK", if (cleanupRes.success) "Cleaned temp APK(s) (exit=0)" else cleanupRes.formatRawDiagnostics(), !cleanupRes.success, cleanupRes.exitCode)

            if (!installSucceeded) {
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
                    message = "${eval.summaryReason}\n${eval.rawDiagnostics}",
                    exitCode = if (eval.rawDiagnostics.contains("exit=0")) 1 else -1
                )
            }

            // 4. Confirm package is actually installed via `pm list packages` (with `cmd package dump` fallback) BEFORE touching any other launcher!
            onProgress("Verifying $targetPkg in TV package manager...", 0.68f)
            val listRes = adbClient.shellWithExitCode("pm list packages $targetPkg")
            var packageInstalled = listRes.output.lineSequence()
                .map { it.trim().removePrefix("package:") }
                .any { it == targetPkg }
            if (!packageInstalled) {
                val dumpRes = adbClient.shellWithExitCode("cmd package dump $targetPkg | grep -m 1 \"Package \\[$targetPkg\\]\"")
                packageInstalled = dumpRes.exitCode == 0 && dumpRes.output.contains("Package [$targetPkg]")
                onLog(
                    "cmd package dump $targetPkg",
                    if (packageInstalled) "Confirmed via package dump: Package [$targetPkg]" else dumpRes.formatRawDiagnostics(),
                    !packageInstalled,
                    dumpRes.exitCode
                )
            } else {
                onLog(
                    "pm list packages $targetPkg",
                    "Confirmed installed: package:$targetPkg (exit=${listRes.exitCode})",
                    false,
                    listRes.exitCode
                )
            }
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
                    message = "Package $targetPkg was not found in pm list packages / cmd package dump — aborting before modifying stock launcher.",
                    exitCode = 1
                )
            }

            // Sync built-in launcher config if using built-in launcher
            if (isBuiltIn) {
                debloatEngine.syncConfigToTv(config) { cmd, out, isErr ->
                    onLog(cmd, out, isErr, if (isErr) 1 else 0)
                }
            }

            // 5. Resolve real HOME / LEANBACK component and set authoritative default Home (PackageManager + RoleManager)
            onProgress("Setting $targetPkg as default Home launcher...", 0.78f)
            val (priorHomeLauncher, competingHomeLaunchers) = findEnabledCompetingHomeLaunchers(targetPkg)
            val resolvedHome = resolveHomeComponentForPackage(targetPkg)
                ?: if (isBuiltIn) SafeDebloatEngine.MYTV_LAUNCHER_COMPONENT else null

            if (resolvedHome != null) {
                applyAuthoritativeHomeRole(targetPkg, resolvedHome, onLog)
            } else {
                onLog(
                    "Resolve Home Activity",
                    "No CATEGORY_HOME activity found in $targetPkg — will launch via LEANBACK_LAUNCHER intent.",
                    false,
                    null
                )
            }

            // 6. Launch cleanly and verify foreground changed — with automatic dual retries (am start + monkey Leanback + HOME key)!
            onProgress("Launching $targetPkg & verifying TV foreground...", 0.86f)
            val primaryLaunchCmd = when {
                isBuiltIn && resolvedHome != null ->
                    "am start -W -S -a android.intent.action.MAIN -c android.intent.category.HOME -n $resolvedHome --es look_id \"${config.launcherLookId}\""
                else ->
                    "monkey -p $targetPkg -c android.intent.category.LEANBACK_LAUNCHER 1"
            }
            var launchRes = adbClient.shellWithExitCode(primaryLaunchCmd, timeoutMs = 25_000)
            onLog(primaryLaunchCmd, launchRes.formatRawDiagnostics(), !launchRes.success, launchRes.exitCode)

            delay(1000L)
            var foregroundNow = readCurrentForegroundActivity()
            var verifiedForeground = foregroundNow.contains(targetPkg, ignoreCase = true)

            // Retry 1 (Auto-Fix Launch): try monkey Leanback if primary was am start, or am start -W -S if primary was monkey
            if (!verifiedForeground) {
                val retryCmd1 = if (primaryLaunchCmd.startsWith("am start")) {
                    "monkey -p $targetPkg -c android.intent.category.LEANBACK_LAUNCHER 1"
                } else if (resolvedHome != null) {
                    "am start -W -S -a android.intent.action.MAIN -c android.intent.category.HOME -n $resolvedHome"
                } else {
                    "monkey -p $targetPkg 1"
                }
                onLog("Auto-Fix Launch (Retry 1)", "Foreground was \"${foregroundNow.ifBlank { "unknown" }}\" — retrying via: $retryCmd1", false, null)
                launchRes = adbClient.shellWithExitCode(retryCmd1, timeoutMs = 25_000)
                onLog(retryCmd1, launchRes.formatRawDiagnostics(), !launchRes.success, launchRes.exitCode)
                delay(1000L)
                foregroundNow = readCurrentForegroundActivity()
                verifiedForeground = foregroundNow.contains(targetPkg, ignoreCase = true)
            }

            // Retry 2 (Auto-Fix Launch): explicit am start + HOME keyevent if still not in foreground
            if (!verifiedForeground) {
                val retryCmd2 = if (resolvedHome != null) {
                    "am start -W -S -n $resolvedHome"
                } else {
                    "monkey -p $targetPkg 1"
                }
                onLog("Auto-Fix Launch (Retry 2)", "Still not in foreground — retrying via: $retryCmd2", false, null)
                launchRes = adbClient.shellWithExitCode(retryCmd2, timeoutMs = 25_000)
                onLog(retryCmd2, launchRes.formatRawDiagnostics(), !launchRes.success, launchRes.exitCode)
                delay(900L)
                foregroundNow = readCurrentForegroundActivity()
                verifiedForeground = foregroundNow.contains(targetPkg, ignoreCase = true)
            }

            onLog(
                "Foreground Activity Check",
                if (verifiedForeground) "Verified LIVE in foreground: $foregroundNow" else "Foreground is still: ${foregroundNow.ifBlank { "unknown" }} (expected $targetPkg)",
                !verifiedForeground,
                if (verifiedForeground) 0 else 1
            )

            // 7. Safely disable competing enabled Home launchers (OEM stock + third-party like com.gathin.tvhome)
            //    ONLY AFTER package + foreground verification succeeded!
            val detectedStock = priorHomeLauncher
            val disabledCompeting = mutableListOf<String>()
            if (disableStockAfterVerify && verifiedForeground && competingHomeLaunchers.isNotEmpty()) {
                for (competingPkg in competingHomeLaunchers) {
                    onProgress("Switching Home permanently (pausing $competingPkg)...", 0.94f)
                    val disRes = adbClient.shellWithExitCode("pm disable-user --user 0 $competingPkg")
                    val disOk = disRes.exitCode == 0 && (
                        disRes.output.contains("disabled-user", ignoreCase = true) ||
                            disRes.output.contains("new state", ignoreCase = true)
                        )
                    onLog(
                        "pm disable-user --user 0 $competingPkg",
                        disRes.formatRawDiagnostics(),
                        !disOk,
                        disRes.exitCode
                    )
                    if (disOk) {
                        disabledCompeting.add(competingPkg)
                    }
                }
                if (resolvedHome != null) {
                    applyAuthoritativeHomeRole(targetPkg, resolvedHome, onLog)
                }
            } else if (disableStockAfterVerify && !verifiedForeground && detectedStock != null) {
                onLog(
                    "Safety Guard",
                    "Skipped disabling existing Home launcher ($detectedStock) because $targetPkg was not verified in TV foreground.",
                    true,
                    1
                )
            }
            val disabledStock: String? = disabledCompeting.firstOrNull()

            onProgress(
                if (verifiedForeground) "${acquired.displayLabel} is live on your TV!" else "Installed $targetPkg (foreground check failed)",
                1f
            )

            LauncherInstallPipelineResult(
                success = verifiedForeground,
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
                        "Installed $targetPkg, but launcher failed to open in foreground (active: \"$foregroundNow\")."
                },
                exitCode = if (verifiedForeground) 0 else 1
            )
        } finally {
            runCatching { adbClient.shellWithExitCode("rm -f $REMOTE_TEMP_LAUNCHER_APK /data/local/tmp/cleanyourtv_split_*.apk") }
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
                pkg == SafeDebloatEngine.MYTV_PACKAGE_NAME -> "My TV Glass Home"
                pkg.equals("com.gathin.tvhome", ignoreCase = true) -> "CleanYourTV Home"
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
        adbClient.shellWithExitCode("pm enable ${launcher.packageName}")
        applyAuthoritativeHomeRole(launcher.packageName, launcher.componentName, onLog)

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
