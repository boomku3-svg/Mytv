package com.example.ai

import android.content.Context
import android.util.Log
import com.example.adb.CleanYourTvEngine
import com.example.data.model.AdbCommandRiskLevel
import com.example.ui.theme.ThemeCatalog
import com.example.ui.theme.WallpaperCatalog
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private const val TAG = "AiTvAutoPilot"
private const val PRIMARY_TIMEOUT_MS = 22_000L
private const val FALLBACK_TIMEOUT_MS = 28_000L
private const val PREFS_GEMINI_CACHE = "mytv_gemini_model_cache"
private const val KEY_CACHED_WORKING_MODEL = "cached_working_gemini_model"

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val MODEL_NOT_FOUND_REGEX = Regex("\\b404\\b|not_found|no longer available|not found|unsupported model|does not exist", RegexOption.IGNORE_CASE)
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class AiTvAction(
    val type: String,
    val value: String,
    val extra: String = ""
)

data class AiAutoPilotPlan(
    val reply: String,
    val actions: List<AiTvAction>,
    val providerLabel: String = "Firebase AI",
    val autoFixExplanation: String? = null
)

/**
 * Tiered AI TV Auto-Pilot Engine with 5-Model Fallback & AI Self-Healing (Problem 7 & Problem 8):
 * 1. Exact 5-model fallback order:
 *    - "gemini-3.1-flash-lite"
 *    - "gemini-3.5-flash-lite"
 *    - "gemini-2.5-flash"
 *    - "gemini-2.0-flash"
 *    - "gemini-flash-latest"
 *    (plus Firebase AI Logic primary model support).
 * 2. Automatic HTTP 404 / NOT_FOUND self-healing: advances to the next model in the list,
 *    caches the working model in SharedPreferences for future requests, and if all 5 listed
 *    models return 404 when a user API key is set, queries `/v1beta/models` to auto-discover
 *    available `generateContent` models.
 * 3. Plain-English AI error explainer via `AiAutoFixEngine` and deterministic offline fallback.
 */
class AiTvAutoPilot {

    companion object {
        /**
         * Problem 8: Exact 5-model fallback order required for Gemini client calls.
         */
        val GEMINI_MODEL_FALLBACK_ORDER = listOf(
            "gemini-3.1-flash-lite",
            "gemini-3.5-flash-lite",
            "gemini-2.5-flash",
            "gemini-2.0-flash",
            "gemini-flash-latest"
        )

        /**
         * Classifies any raw ADB shell command into SAFE, REVERSIBLE (with automatic 1-tap undo command),
         * or GUARDED (requires explicit user confirmation before executing on the TV).
         */
        fun classifyAdbCommandSafety(rawCmd: String): Pair<AdbCommandRiskLevel, String?> {
            val trimmed = rawCmd.trim().removePrefix("adb shell ").trim()
            val lower = trimmed.lowercase()

            // Destructive / high-impact operations require explicit approval
            val guardedTokens = listOf(
                "rm -rf",
                "rm -r ",
                "pm uninstall",
                "cmd package uninstall",
                "reboot",
                "recovery",
                "bootloader",
                "factory_reset",
                "master_clear",
                "dd if=",
                "mkfs",
                "format "
            )
            if (guardedTokens.any { it in lower }) {
                return AdbCommandRiskLevel.GUARDED to null
            }

            // Reversible operations with automatic 1-tap undo commands
            if (lower.startsWith("pm disable-user") || lower.startsWith("pm disable ")) {
                val pkg = trimmed.substringAfterLast(" ").trim()
                if (pkg.isNotEmpty() && !pkg.startsWith("-")) {
                    return AdbCommandRiskLevel.REVERSIBLE to "pm enable $pkg"
                }
            }
            if (lower.startsWith("am force-stop ")) {
                val pkg = trimmed.removePrefix("am force-stop ").trim()
                if (pkg.isNotEmpty()) {
                    return AdbCommandRiskLevel.REVERSIBLE to "monkey -p $pkg -c android.intent.category.LEANBACK_LAUNCHER 1"
                }
            }
            if ("private_dns_mode" in lower) {
                return AdbCommandRiskLevel.REVERSIBLE to "settings put global private_dns_mode off"
            }
            if ("window_animation_scale" in lower || "transition_animation_scale" in lower || "animator_duration_scale" in lower) {
                return AdbCommandRiskLevel.REVERSIBLE to
                    "settings put global window_animation_scale 1.0; settings put global transition_animation_scale 1.0; settings put global animator_duration_scale 1.0"
            }
            if (lower.startsWith("wm density") && "reset" !in lower) {
                return AdbCommandRiskLevel.REVERSIBLE to "wm density reset"
            }
            if (lower.startsWith("svc wifi disable")) {
                return AdbCommandRiskLevel.REVERSIBLE to "svc wifi enable"
            }
            if ("set-home-activity" in lower) {
                return AdbCommandRiskLevel.REVERSIBLE to "cmd package set-home-activity com.google.android.tvlauncher/com.google.android.tvlauncher.MainActivity"
            }

            return AdbCommandRiskLevel.SAFE to null
        }
    }

    @Volatile
    private var inMemoryWorkingModel: String? = null

    fun setPreferredModel(context: Context, modelName: String) {
        if (modelName in GEMINI_MODEL_FALLBACK_ORDER) {
            saveWorkingModel(context, modelName)
        }
    }

    private fun buildOrderedModelList(context: Context): List<String> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_GEMINI_CACHE, Context.MODE_PRIVATE)
        val cached = (inMemoryWorkingModel ?: prefs.getString(KEY_CACHED_WORKING_MODEL, null))
            ?.takeIf { it in GEMINI_MODEL_FALLBACK_ORDER }
        return if (!cached.isNullOrBlank()) {
            (listOf(cached) + GEMINI_MODEL_FALLBACK_ORDER).distinct()
        } else {
            GEMINI_MODEL_FALLBACK_ORDER
        }
    }

    private fun saveWorkingModel(context: Context, modelName: String) {
        inMemoryWorkingModel = modelName
        context.applicationContext
            .getSharedPreferences(PREFS_GEMINI_CACHE, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CACHED_WORKING_MODEL, modelName)
            .apply()
    }

    private val actionPlanSchema = Schema.obj(
        properties = mapOf(
            "reply" to Schema.string(
                description = "Friendly, concise confirmation message explaining what will be executed (reply in the same language as the user: English or Hinglish/Hindi). Do not use text emojis."
            ),
            "actions" to Schema.array(
                description = "Ordered list of executable actions to perform automatically on the phone and connected Android TV.",
                items = Schema.obj(
                    properties = mapOf(
                        "type" to Schema.enumeration(
                            values = listOf(
                                "RUN_GITHUB_REPO",
                                "INSTALL_MODE_CLEANYOURTV",
                                "INSTALL_MODE_RESCUE_MYTV",
                                "INSTALL_MODE_COMBO",
                                "SWITCH_TO_DEFAULT_STOCK_HOME",
                                "RUN_ADB_COMMAND",
                                "FORCE_STOP_APP",
                                "RESTORE_DEBLOATED_APPS",
                                "WIFI_SCAN_NETWORKS",
                                "WIFI_TOGGLE_POWER",
                                "WIFI_CONNECT_SSID",
                                "WIFI_CHECK_DIAGNOSTICS",
                                "WIFI_RESET_STACK",
                                "ADB_RECONNECT_AND_HEAL",
                                "INSTALL_WALLPAPER",
                                "SET_THEME",
                                "TOGGLE_CARTOON_UI",
                                "SET_LAUNCHER_STYLE",
                                "INSTALL_MYTV_LAUNCHER",
                                "DEBLOAT_TV",
                                "TRIM_CACHE",
                                "CLEAN_ORPHAN_APKS",
                                "SET_PRIVATE_DNS",
                                "SET_ANIMATION_SPEED",
                                "SET_APPS_ONLY_MODE",
                                "SET_DPI",
                                "OPEN_APP",
                                "OPEN_URL",
                                "REMOTE_KEY",
                                "RUN_MACRO",
                                "TOGGLE_KIDS_MODE",
                                "TAKE_SCREENSHOT",
                                "REFRESH_TELEMETRY",
                                "SCAN_AND_CONNECT_TV"
                            ),
                            description = "Action identifier"
                        ),
                        "value" to Schema.string(
                            description = "Primary parameter (e.g. GitHub repo URL, raw ADB shell command for RUN_ADB_COMMAND, Wi-Fi SSID or ON/OFF, wallpaper name/id, theme name/id, true/false, aurora/classic/glass/scenes/hero/grid/focus/sidebar, adguard/cloudflare/quad9/nextdns/off, 0.0/0.25/0.5/1.0, app name like YouTube/Netflix/Prime/Hotstar, URL, HOME/BACK/VOL_UP/VOL_DOWN/MUTE/POWER/PLAY_PAUSE/HDMI_1/HDMI_2, or macro id turbo_clean/movie_night/gaming_mode/bedtime)"
                        ),
                        "extra" to Schema.string(
                            description = "Optional extra value such as Wi-Fi password for WIFI_CONNECT_SSID, 4-digit parental PIN for TOGGLE_KIDS_MODE, or human-readable title for RUN_ADB_COMMAND"
                        )
                    ),
                    optionalProperties = listOf("extra")
                )
            )
        )
    )

    private val systemPromptText: String by lazy {
        val sampleWallpapers = WallpaperCatalog.ALL_WALLPAPERS.joinToString(", ") { "${it.id} (${it.name})" }
        val sampleThemes = ThemeCatalog.ALL_THEMES.joinToString(", ") { "${it.id} (${it.name})" }
        """
        You are Rescue AI (Rescue MyTV Auto-Pilot), an intelligent Android TV & Wi-Fi automation and ADB agent built inside the Rescue MyTV application.
        You understand English, Hindi, and Hinglish naturally and have full authority to execute real ADB shell commands, Wi-Fi & Network actions, ADB self-healing actions, and safe non-destructive TV Launcher switching:
        1. SWITCH_TO_DEFAULT_STOCK_HOME: Safely switches the TV right back to its original Default/Stock TV home screen at any time.
        2. INSTALL_MODE_CLEANYOURTV: Official Ad-Free Minimalist CleanYourTV style from https://github.com/Gathin23/cleanyourtv.git + safe ADB debloat.
        3. INSTALL_MODE_RESCUE_MYTV: Original Rescue MyTV Home Launcher without disabling or deleting the default/stock home screen.
        4. INSTALL_MODE_COMBO: Combo install (CleanYourTV debloat + AdGuard DNS + speed boost + Rescue MyTV Home, keeping stock home safe).
        5. RUN_ADB_COMMAND: Runs any real ADB shell command on the connected TV (e.g. "dumpsys meminfo", "pm list packages -3", "wm size", "getprop ro.product.model", "df -h", "settings get global private_dns_mode"). Guarded destructive commands automatically prompt the user for confirmation.
        6. FORCE_STOP_APP: Force-stops a misbehaving TV app (value = app name or package name, e.g. "YouTube", "Netflix", "Prime Video").
        7. Wi-Fi & Network Control: WIFI_SCAN_NETWORKS, WIFI_TOGGLE_POWER (value="on" or "off"), WIFI_CONNECT_SSID (value=SSID, extra=password), WIFI_CHECK_DIAGNOSTICS, WIFI_RESET_STACK, SET_PRIVATE_DNS (value="adguard"/"cloudflare"/"quad9"/"off").
        8. ADB & Self-Healing: SCAN_AND_CONNECT_TV, ADB_RECONNECT_AND_HEAL, RESTORE_DEBLOATED_APPS.
        If the user asks you to explain an error or fix a problem, explain the cause and exact steps in clear, simple language matching the user's language (English, Hindi, or Hinglish).
        Do NOT include Unicode emojis in your response text.

        Available Wallpaper IDs (54 total): $sampleWallpapers
        Available Theme IDs (55 total): $sampleThemes

        Rules:
        - NEVER disable or delete the user's Default/Stock TV Home screen.
        - For "Default home" / "Stock home" / "Original home" / "Purana home wapas lagao", emit SWITCH_TO_DEFAULT_STOCK_HOME (value="true").
        - For raw ADB shell commands or diagnostics ("run adb shell ...", "check dumpsys meminfo", "list installed packages", "show TV storage df -h", "check TV model/resolution"), emit RUN_ADB_COMMAND (value="<shell command without adb shell prefix>").
        - For closing/killing/force-stopping an app ("force stop YouTube", "Netflix band karo", "kill Prime Video"), emit FORCE_STOP_APP (value="<app name>").
        - For "Install CleanYourTV" / official minimalist ad-free style or GitHub repo https://github.com/Gathin23/cleanyourtv.git, emit INSTALL_MODE_CLEANYOURTV (value="${CleanYourTvEngine.DEFAULT_GITHUB_REPO_URL}").
        - For "Install Rescue MyTV Launcher" / 3D Ultra Studio only, emit INSTALL_MODE_RESCUE_MYTV (value="true").
        - For "Install Combo" / "CleanYourTV + Rescue MyTV Launcher", emit INSTALL_MODE_COMBO (value="${CleanYourTvEngine.DEFAULT_GITHUB_REPO_URL}").
        - For restoring or undoing debloated apps, emit RESTORE_DEBLOATED_APPS (value="true").
        - For Wi-Fi commands ("scan wifi", "turn on wifi", "connect wifi", "check wifi signal/ip/speed", "reset wifi network"), emit WIFI_SCAN_NETWORKS, WIFI_TOGGLE_POWER, WIFI_CONNECT_SSID, WIFI_CHECK_DIAGNOSTICS, or WIFI_RESET_STACK.
        - For ADB connection troubleshooting ("fix adb", "reconnect tv", "pair tv"), emit ADB_RECONNECT_AND_HEAL or SCAN_AND_CONNECT_TV.
        - For wallpaper requests, emit INSTALL_WALLPAPER with the best matching wallpaper id.
        - For theme requests, emit SET_THEME with the best matching theme id (and TOGGLE_CARTOON_UI=true if cartoon requested).
        - For speed/clean requests ("make TV faster", "clean my TV", "turn on AdGuard DNS"), emit DEBLOAT_TV, TRIM_CACHE, SET_PRIVATE_DNS (value="adguard"), and/or SET_ANIMATION_SPEED (value="0.25" or "0.5").
        - If the user asks a general TV question or greets you ("hi", "hello", "namaste"), answer helpfully in `reply` with an empty actions list.
        """.trimIndent()
    }

    private fun buildFirebaseModel(modelName: String): GenerativeModel {
        val useThinking = modelName.startsWith("gemini-3")
        return Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content { text(systemPromptText) },
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = actionPlanSchema
                maxOutputTokens = 4096
                if (useThinking) {
                    thinkingConfig = thinkingConfig {
                        thinkingLevel = ThinkingLevel.MINIMAL
                    }
                }
            }
        )
    }

    private fun isRetryableOrModelNotFound(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        val msg = e.message.orEmpty()
        if (MODEL_NOT_FOUND_REGEX.containsMatchIn(msg)) return true
        if (e is ServerException) {
            val lower = msg.lowercase()
            if ("app check" in lower) return false
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(lower) ||
                MODEL_NOT_FOUND_REGEX.containsMatchIn(lower) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in lower }
        }
        return false
    }

    /**
     * Executes tiered AI planning with 5-Model Fallback + `/v1beta/models` Auto-Discovery:
     * 1) If user configured a Gemini API key in Settings, runs the 5-model fallback order directly
     *    (and `/v1beta/models` discovery if all 5 return 404).
     * 2) Otherwise runs Firebase AI Logic across the fallback chain (`gemini-3.1-flash-lite` ->
     *    `gemini-3.5-flash-lite` -> `gemini-2.5-flash` -> `gemini-2.0-flash` -> `gemini-flash-latest` -> `gemini-4-hydrogen`).
     * 3) Falls back to the fast local English/Hinglish TV Command Engine + plain-English `AiAutoFixEngine` diagnostic.
     */
    suspend fun planActions(
        context: Context,
        userPrompt: String,
        tvStatusSummary: String,
        customApiKey: String = "",
        customEndpoint: String = "",
        onStreamProgress: (String) -> Unit = {}
    ): AiAutoPilotPlan {
        val contextualPrompt = """
            Current TV Status: $tvStatusSummary
            User Request: $userPrompt
        """.trimIndent()

        val cleanKey = customApiKey.trim()
        val orderedModels = buildOrderedModelList(context)
        val autoFixNotes = mutableListOf<String>()
        var lastErrorText: String? = null

        // --- TIER 1: Direct Gemini API with User Settings API Key + 5-Model Fallback + /v1beta/models Auto-Discovery ---
        if (cleanKey.isNotEmpty()) {
            val customUrl = customEndpoint.trim()
            val candidateModels = if (customUrl.isNotEmpty() && "/models/" in customUrl) {
                val extracted = customUrl.substringAfter("/models/").substringBefore(":").trim()
                if (extracted.isNotEmpty()) (listOf(extracted) + orderedModels).distinct() else orderedModels
            } else {
                orderedModels
            }

            for ((idx, modelName) in candidateModels.withIndex()) {
                try {
                    onStreamProgress("Trying Gemini model ${idx + 1}/${candidateModels.size}: $modelName...")
                    val directJson = callDirectGeminiModel(
                        apiKey = cleanKey,
                        modelName = modelName,
                        contextualPrompt = contextualPrompt
                    )
                    if (directJson.isNotBlank()) {
                        saveWorkingModel(context, modelName)
                        val healNote = if (autoFixNotes.isNotEmpty()) {
                            "AI Auto-Fix: Earlier model returned 404; automatically switched to $modelName and cached it."
                        } else null
                        return parsePlanJson(
                            rawJson = directJson,
                            providerLabel = "Gemini API ($modelName)",
                            autoFixExplanation = healNote
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    val msg = e.localizedMessage ?: e.javaClass.simpleName
                    lastErrorText = msg
                    val is404 = MODEL_NOT_FOUND_REGEX.containsMatchIn(msg)
                    if (is404) {
                        val nextModel = candidateModels.getOrNull(idx + 1) ?: "/v1beta/models auto-discovery"
                        val fixMsg = "Model '$modelName' returned HTTP 404 (not available). Auto-switching to $nextModel..."
                        autoFixNotes.add(fixMsg)
                        onStreamProgress("AI Auto-Fix: $fixMsg")
                        Log.w(TAG, fixMsg)
                        continue
                    } else {
                        autoFixNotes.add("Model '$modelName' error: $msg")
                    }
                }
            }

            // If all 5 listed models failed, query /v1beta/models to auto-discover available generateContent models
            try {
                onStreamProgress("AI Auto-Fix: Querying /v1beta/models to discover available Gemini models...")
                val discoveredModel = discoverAvailableGeminiModel(cleanKey, excluded = candidateModels.toSet())
                if (!discoveredModel.isNullOrBlank()) {
                    onStreamProgress("AI Auto-Fix: Discovered '$discoveredModel' via /v1beta/models — retrying...")
                    val directJson = callDirectGeminiModel(
                        apiKey = cleanKey,
                        modelName = discoveredModel,
                        contextualPrompt = contextualPrompt
                    )
                    if (directJson.isNotBlank()) {
                        saveWorkingModel(context, discoveredModel)
                        return parsePlanJson(
                            rawJson = directJson,
                            providerLabel = "Gemini API ($discoveredModel • Auto-Discovered)",
                            autoFixExplanation = "AI Auto-Fix: Standard models returned 404. Queried /v1beta/models, discovered '$discoveredModel', and cached it for future requests."
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastErrorText = e.localizedMessage ?: e.javaClass.simpleName
                Log.w(TAG, "/v1beta/models auto-discovery failed: $lastErrorText", e)
            }
        }

        // --- TIER 2: Firebase AI Logic with Strict 5-Model Fallback Chain ---
        if (ensureFirebaseInitialized(context)) {
            val firebaseModels = orderedModels
            for ((idx, modelName) in firebaseModels.withIndex()) {
                try {
                    onStreamProgress("Connecting to Firebase AI ($modelName)...")
                    val model = buildFirebaseModel(modelName)
                    val timeout = if (idx == 0) PRIMARY_TIMEOUT_MS else FALLBACK_TIMEOUT_MS
                    val rawJson = withTimeout(timeout) {
                        val buffer = StringBuilder()
                        model.generateContentStream(contextualPrompt).collect { chunk ->
                            val delta = chunk.text
                            if (!delta.isNullOrEmpty()) {
                                buffer.append(delta)
                                onStreamProgress("Firebase AI ($modelName) is preparing TV actions...")
                            }
                        }
                        buffer.toString()
                    }
                    if (rawJson.isNotBlank()) {
                        saveWorkingModel(context, modelName)
                        val healNote = if (autoFixNotes.isNotEmpty()) {
                            "AI Auto-Fix: Switched to working model '$modelName' after earlier model fallback."
                        } else null
                        return parsePlanJson(
                            rawJson = rawJson,
                            providerLabel = "Firebase AI ($modelName)",
                            autoFixExplanation = healNote
                        )
                    }
                } catch (e: TimeoutCancellationException) {
                    currentCoroutineContext().ensureActive()
                    autoFixNotes.add("Model '$modelName' timed out; falling back to next model.")
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    val msg = e.localizedMessage ?: e.javaClass.simpleName
                    lastErrorText = msg
                    if (isRetryableOrModelNotFound(e)) {
                        autoFixNotes.add("Model '$modelName' unavailable ($msg); trying next fallback model.")
                        continue
                    } else {
                        break
                    }
                }
            }
        } else if (lastErrorText == null) {
            lastErrorText = "Firebase AI not initialized on this APK"
        }

        // --- TIER 3: Instant On-Device Hinglish & English TV Command Engine + AI Auto-Fix Explainer ---
        onStreamProgress("AI Auto-Fix: Running Local TV Command Engine...")
        val diagnosis = if (!lastErrorText.isNullOrBlank()) {
            AiAutoFixEngine.diagnoseError(lastErrorText)
        } else null
        return buildLocalFallbackPlan(
            userPrompt = userPrompt,
            cloudDiagnostic = diagnosis?.let { "${it.plainEnglishExplanation} Auto-Fix: ${it.autoFixApplied}" } ?: lastErrorText
        )
    }

    private suspend fun callDirectGeminiModel(
        apiKey: String,
        modelName: String,
        contextualPrompt: String
    ): String = withContext(Dispatchers.IO) {
        val cleanModel = modelName.removePrefix("models/").trim()
        val targetUrl = "https://generativelanguage.googleapis.com/v1beta/models/$cleanModel:generateContent?key=$apiKey"
        val conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 14_000
            readTimeout = 25_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
        }

        val payload = JSONObject().apply {
            put("systemInstruction", JSONObject().apply {
                put("parts", JSONArray().put(JSONObject().put("text", systemPromptText)))
            })
            put("contents", JSONArray().put(JSONObject().apply {
                put("role", "user")
                put("parts", JSONArray().put(JSONObject().put("text", contextualPrompt)))
            }))
            put("generationConfig", JSONObject().apply {
                put("responseMimeType", "application/json")
                put("maxOutputTokens", 2048)
            })
        }

        try {
            conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code ($cleanModel): ${body.take(180)}")
            }
            val root = JSONObject(body)
            val candidates = root.optJSONArray("candidates") ?: return@withContext ""
            if (candidates.length() == 0) return@withContext ""
            val parts = candidates.getJSONObject(0)
                .optJSONObject("content")
                ?.optJSONArray("parts") ?: return@withContext ""
            val sb = StringBuilder()
            for (i in 0 until parts.length()) {
                sb.append(parts.getJSONObject(i).optString("text", ""))
            }
            sb.toString().trim()
        } finally {
            conn.disconnect()
        }
    }

    /**
     * Problem 8: Queries `GET /v1beta/models` when all 5 fallback models fail so the app
     * automatically discovers an available `generateContent` model for the user's API key.
     */
    private suspend fun discoverAvailableGeminiModel(
        apiKey: String,
        excluded: Set<String>
    ): String? = withContext(Dispatchers.IO) {
        val url = "https://generativelanguage.googleapis.com/v1beta/models?key=$apiKey"
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 15_000
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) return@withContext null
            val body = conn.inputStream?.bufferedReader()?.use { it.readText() }.orEmpty()
            val root = JSONObject(body)
            val models = root.optJSONArray("models") ?: return@withContext null
            val candidates = mutableListOf<String>()
            for (i in 0 until models.length()) {
                val m = models.optJSONObject(i) ?: continue
                val rawName = m.optString("name", "").removePrefix("models/").trim()
                if (rawName.isBlank() || rawName in excluded) continue
                val methods = m.optJSONArray("supportedGenerationMethods")
                var supportsGenerate = false
                if (methods != null) {
                    for (j in 0 until methods.length()) {
                        if (methods.optString(j) == "generateContent") {
                            supportsGenerate = true
                            break
                        }
                    }
                }
                if (supportsGenerate && "gemini" in rawName.lowercase() && "vision" !in rawName.lowercase() && "embedding" !in rawName.lowercase()) {
                    candidates.add(rawName)
                }
            }
            candidates.firstOrNull { "flash" in it } ?: candidates.firstOrNull()
        } finally {
            conn.disconnect()
        }
    }

    private fun parsePlanJson(
        rawJson: String,
        providerLabel: String,
        autoFixExplanation: String? = null
    ): AiAutoPilotPlan {
        val cleaned = rawJson.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        val jsonBody = if (start >= 0 && end > start) cleaned.substring(start, end + 1) else cleaned

        val json = JSONObject(jsonBody)
        val rawReply = json.optString("reply", "Done!")
        val reply = if (!autoFixExplanation.isNullOrBlank()) {
            "$rawReply\n($autoFixExplanation)"
        } else {
            rawReply
        }
        val actionsArray = json.optJSONArray("actions")
        val actions = buildList {
            if (actionsArray != null) {
                for (i in 0 until actionsArray.length()) {
                    val obj = actionsArray.optJSONObject(i) ?: continue
                    val type = obj.optString("type", "").trim()
                    val value = obj.optString("value", "").trim()
                    val extra = obj.optString("extra", "").trim()
                    if (type.isNotEmpty()) {
                        add(AiTvAction(type = type, value = value, extra = extra))
                    }
                }
            }
        }
        return AiAutoPilotPlan(
            reply = reply,
            actions = actions,
            providerLabel = providerLabel,
            autoFixExplanation = autoFixExplanation
        )
    }

    /**
     * Deterministic English & Hinglish command parser ensuring TV automation works
     * immediately even when offline or when cloud AI credentials are unavailable.
     */
    private fun buildLocalFallbackPlan(
        userPrompt: String,
        cloudDiagnostic: String?
    ): AiAutoPilotPlan {
        val lower = userPrompt.lowercase()
        val isHinglish = listOf("karo", "lagao", "mera", "mere", "hatao", "chalu", "band", "kholo", "tv me", "krdo", "kar do").any { it in lower }
        val actions = mutableListOf<AiTvAction>()

        // 0. Wi-Fi & Network Control commands
        when {
            ("wifi" in lower || "wi-fi" in lower) && ("scan" in lower || "list" in lower || "available" in lower || "networks" in lower) -> {
                actions.add(AiTvAction("WIFI_SCAN_NETWORKS", "true"))
            }
            ("wifi" in lower || "wi-fi" in lower) && ("turn off" in lower || "disable" in lower || "band karo" in lower) -> {
                actions.add(AiTvAction("WIFI_TOGGLE_POWER", "off"))
            }
            ("wifi" in lower || "wi-fi" in lower) && ("turn on" in lower || "enable" in lower || "chalu karo" in lower) -> {
                actions.add(AiTvAction("WIFI_TOGGLE_POWER", "on"))
            }
            ("wifi" in lower || "wi-fi" in lower || "network" in lower) && ("reset" in lower || "flush" in lower || "fix wifi" in lower) -> {
                actions.add(AiTvAction("WIFI_RESET_STACK", "true"))
            }
            ("wifi" in lower || "wi-fi" in lower) && ("status" in lower || "signal" in lower || "speed" in lower || "ip" in lower || "ping" in lower || "check" in lower || "diagnos" in lower) -> {
                actions.add(AiTvAction("WIFI_CHECK_DIAGNOSTICS", "true"))
            }
            ("wifi" in lower || "wi-fi" in lower) && "connect" in lower -> {
                val ssidMatch = Regex("(?:connect(?:\\s+to)?\\s+(?:wifi|wi-fi)?\\s*)([A-Za-z0-9_.-]+)", RegexOption.IGNORE_CASE)
                    .find(userPrompt)?.groupValues?.getOrNull(1)?.trim().orEmpty()
                val passMatch = Regex("(?:password|pass|pwd)[:=\\s]+([^\\s]+)", RegexOption.IGNORE_CASE)
                    .find(userPrompt)?.groupValues?.getOrNull(1)?.trim().orEmpty()
                if (ssidMatch.isNotEmpty() && !ssidMatch.equals("wifi", true) && !ssidMatch.equals("tv", true)) {
                    actions.add(AiTvAction("WIFI_CONNECT_SSID", ssidMatch, passMatch))
                } else {
                    actions.add(AiTvAction("WIFI_SCAN_NETWORKS", "true"))
                }
            }
        }

        // 0a. Direct raw ADB shell command detection (e.g. "adb shell dumpsys meminfo", "run pm list packages -3", "getprop ro.product.model")
        val adbShellRegex = Regex("(?:run\\s+)?adb\\s+shell\\s+(.+)", RegexOption.IGNORE_CASE)
        val rawAdbMatch = adbShellRegex.find(userPrompt.trim())
        val directShellPrefixes = listOf(
            "dumpsys ", "getprop", "pm list", "pm enable", "pm disable", "pm uninstall",
            "wm size", "wm density", "settings get ", "settings put ", "df -h", "logcat ",
            "cmd ", "svc ", "input ", "am force-stop ", "ping ", "reboot"
        )
        when {
            rawAdbMatch != null -> {
                val cmd = rawAdbMatch.groupValues[1].trim()
                if (cmd.isNotEmpty()) {
                    actions.add(AiTvAction("RUN_ADB_COMMAND", cmd, "AI ADB Shell"))
                }
            }
            directShellPrefixes.any { lower.trim().startsWith(it) } -> {
                actions.add(AiTvAction("RUN_ADB_COMMAND", userPrompt.trim(), "AI ADB Shell"))
            }
        }

        // 0b. Safe Switcher: Default/Stock TV Home (never deletes stock home)
        val wantsDefaultStockHome = listOf(
            "default home", "stock home", "original home", "old launcher",
            "stock launcher", "default launcher", "purana home", "original launcher"
        ).any { it in lower }
        if (wantsDefaultStockHome) {
            actions.add(AiTvAction("SWITCH_TO_DEFAULT_STOCK_HOME", "true"))
        }

        // 0c. ADB Reconnect & Auto-Heal / Restore Debloated Apps
        if (("adb" in lower || "connection" in lower || "offline" in lower || "unauthorized" in lower) &&
            ("fix" in lower || "heal" in lower || "reconnect" in lower || "repair" in lower)
        ) {
            actions.add(AiTvAction("ADB_RECONNECT_AND_HEAL", "true"))
        }
        if (("undo" in lower || "restore" in lower || "re-enable" in lower || "wapas" in lower) &&
            ("app" in lower || "debloat" in lower || "bloat" in lower || "everything" in lower)
        ) {
            actions.add(AiTvAction("RESTORE_DEBLOATED_APPS", "true"))
        }

        // 1. 3 Distinct Launcher Modes (CleanYourTV Official Minimalist vs Rescue MyTV Home vs Combo)
        val githubUrlRegex = Regex("https?://github\\.com/[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+(?:\\.git)?")
        val detectedRepoUrl = githubUrlRegex.find(userPrompt)?.value
        val wantsCombo = ("combo" in lower) || (("cleanyourtv" in lower || "clean your tv" in lower) && ("rescue" in lower || "mytv" in lower || "my tv" in lower || "3d" in lower))
        val wantsCleanYourTv = detectedRepoUrl != null || "github" in lower || "cleanyourtv" in lower || "clean your tv" in lower || "all clean" in lower
        val wantsRescueMyTv = !wantsDefaultStockHome &&
            ("rescue mytv" in lower || "mytv launcher" in lower || "3d ultra" in lower || "install launcher" in lower || "home screen install" in lower)
        when {
            wantsCombo -> {
                actions.add(AiTvAction("INSTALL_MODE_COMBO", detectedRepoUrl ?: CleanYourTvEngine.DEFAULT_GITHUB_REPO_URL))
            }
            wantsCleanYourTv -> {
                actions.add(AiTvAction("INSTALL_MODE_CLEANYOURTV", detectedRepoUrl ?: CleanYourTvEngine.DEFAULT_GITHUB_REPO_URL))
            }
            wantsRescueMyTv -> {
                actions.add(AiTvAction("INSTALL_MODE_RESCUE_MYTV", "true"))
            }
        }

        // 2. Wallpaper commands
        if ("wallpaper" in lower || "background" in lower || "photo" in lower) {
            val wp = WallpaperCatalog.findBestMatch(userPrompt)
            actions.add(AiTvAction("INSTALL_WALLPAPER", wp.id))
        }

        // 3. Theme & Cartoon UI commands
        if ("theme" in lower || "bubblegum" in lower || "cartoon" in lower || "oled" in lower || "cyberpunk" in lower || "daylight" in lower) {
            if ("cartoon" in lower || "bubblegum" in lower) {
                actions.add(AiTvAction("TOGGLE_CARTOON_UI", "true"))
            }
            val theme = ThemeCatalog.findBestMatch(userPrompt)
            actions.add(AiTvAction("SET_THEME", theme.id))
        }

        // 4. Launcher look / CleanYourTV home screen
        when {
            "classic" in lower && ("look" in lower || "home" in lower || "launcher" in lower) ->
                actions.add(AiTvAction("SET_LAUNCHER_STYLE", "classic"))
            "glass" in lower && ("look" in lower || "home" in lower || "launcher" in lower) ->
                actions.add(AiTvAction("SET_LAUNCHER_STYLE", "glass"))
            "scenes" in lower && ("look" in lower || "home" in lower || "launcher" in lower) ->
                actions.add(AiTvAction("SET_LAUNCHER_STYLE", "scenes"))
            ("aurora" in lower || "apple tv" in lower) && ("look" in lower || "home" in lower || "launcher" in lower) ->
                actions.add(AiTvAction("SET_LAUNCHER_STYLE", "aurora"))
        }

        // 5. Ads / Bloat / DNS / Cache / Speed
        if (("clean" in lower || "debloat" in lower || "ads" in lower || "bloat" in lower || "hatao" in lower) &&
            actions.none { it.type.startsWith("INSTALL_MODE_") || it.type == "RUN_GITHUB_REPO" }
        ) {
            actions.add(AiTvAction("DEBLOAT_TV", "true"))
            actions.add(AiTvAction("TRIM_CACHE", "true"))
        }
        if ("adguard" in lower || "dns" in lower || "adblock" in lower || "ad block" in lower) {
            val dns = when {
                "cloudflare" in lower -> "cloudflare"
                "quad9" in lower -> "quad9"
                "nextdns" in lower -> "nextdns"
                "off" in lower || "band" in lower -> "off"
                else -> "adguard"
            }
            actions.add(AiTvAction("SET_PRIVATE_DNS", dns))
        }
        if ("speed" in lower || "fast" in lower || "0.25" in lower || "0.5" in lower || "animation" in lower || "boost" in lower) {
            val scale = when {
                "0.0" in lower || "off" in lower -> "0.0"
                "0.25" in lower -> "0.25"
                "0.5" in lower -> "0.5"
                "1.0" in lower || "normal" in lower -> "1.0"
                else -> "0.25"
            }
            actions.add(AiTvAction("SET_ANIMATION_SPEED", scale))
            if (actions.none { it.type == "TRIM_CACHE" }) actions.add(AiTvAction("TRIM_CACHE", "true"))
        }

        // 6. Macros
        when {
            "movie night" in lower -> actions.add(AiTvAction("RUN_MACRO", "movie_night"))
            "gaming" in lower && "mode" in lower -> actions.add(AiTvAction("RUN_MACRO", "gaming_mode"))
            "bedtime" in lower -> actions.add(AiTvAction("RUN_MACRO", "bedtime"))
            "turbo" in lower -> actions.add(AiTvAction("RUN_MACRO", "turbo_clean"))
        }

        // 7. Kids mode
        if ("kids" in lower && "mode" in lower) {
            val pin = Regex("\\b(\\d{4})\\b").find(userPrompt)?.groupValues?.getOrNull(1) ?: "1234"
            val enable = !("off" in lower || "disable" in lower || "band" in lower)
            actions.add(AiTvAction("TOGGLE_KIDS_MODE", enable.toString(), pin))
        }

        // 8. Open or Force-Stop app
        val knownApps = listOf(
            "youtube" to "YouTube",
            "netflix" to "Netflix",
            "prime" to "Prime Video",
            "hotstar" to "JioHotstar",
            "jiohotstar" to "JioHotstar",
            "spotify" to "Spotify",
            "play store" to "Play Store",
            "settings" to "Settings",
            "kodi" to "Kodi",
            "plex" to "Plex"
        )
        val matchedApp = knownApps.firstOrNull { (k, _) -> k in lower }
        if (matchedApp != null) {
            when {
                "force stop" in lower || "force-stop" in lower || "kill" in lower || "close" in lower || "band karo" in lower || "band krdo" in lower -> {
                    actions.add(AiTvAction("FORCE_STOP_APP", matchedApp.second))
                }
                "open" in lower || "launch" in lower || "kholo" in lower || "chalu" in lower -> {
                    actions.add(AiTvAction("OPEN_APP", matchedApp.second))
                }
            }
        }

        // 9. Remote keys & screenshot
        when {
            "screenshot" in lower || "screen capture" in lower -> actions.add(AiTvAction("TAKE_SCREENSHOT", "true"))
            "mute" in lower -> actions.add(AiTvAction("REMOTE_KEY", "MUTE"))
            "volume up" in lower || "awaaz badhao" in lower -> actions.add(AiTvAction("REMOTE_KEY", "VOL_UP"))
            "volume down" in lower || "awaaz kam" in lower -> actions.add(AiTvAction("REMOTE_KEY", "VOL_DOWN"))
            "hdmi 1" in lower -> actions.add(AiTvAction("REMOTE_KEY", "HDMI_1"))
            "hdmi 2" in lower -> actions.add(AiTvAction("REMOTE_KEY", "HDMI_2"))
            "scan" in lower && "tv" in lower -> actions.add(AiTvAction("SCAN_AND_CONNECT_TV", "true"))
        }

        if (actions.isNotEmpty()) {
            val baseReply = if (isHinglish) {
                "Rescue AI: Aapke TV aur Wi-Fi par ${actions.size} action(s) turant execute kar raha hoon — live progress aur Stop & undo active hai."
            } else {
                "Rescue AI: Executing ${actions.size} action(s) on your TV and Wi-Fi right now with live progress and Stop & undo ready."
            }
            return AiAutoPilotPlan(
                reply = if (!cloudDiagnostic.isNullOrBlank()) "$baseReply\n($cloudDiagnostic)" else baseReply,
                actions = actions,
                providerLabel = "Rescue AI Local Engine + Auto-Fix",
                autoFixExplanation = cloudDiagnostic
            )
        }

        // Friendly conversational greeting / help response when no TV action matched
        val greeting = listOf("hi", "hii", "hello", "hey", "namaste", "help").any { lower.trim() == it || lower.startsWith("$it ") }
        val reply = if (greeting) {
            if (isHinglish) {
                "Namaste! Main Rescue AI (Rescue MyTV Auto-Pilot) hoon. Aap bol sakte hain: \"Install CleanYourTV official ad-free mode\", \"Install Rescue MyTV 3D Ultra Launcher\", \"Install Combo\", \"Scan Wi-Fi networks\", \"Check Wi-Fi signal & speed\", ya \"Clean ads & turn on AdGuard DNS\"."
            } else {
                "Hi! I'm Rescue AI (Rescue MyTV Auto-Pilot). Ask me to \"Install CleanYourTV official ad-free mode\", \"Install Rescue MyTV 3D Ultra Launcher\", \"Install Combo\", \"Scan Wi-Fi networks\", \"Check Wi-Fi signal & speed\", or \"Clean ads & turn on AdGuard DNS\" — and I'll execute it live."
            }
        } else {
            buildString {
                append("Rescue AI is ready! Try commands like \"Install CleanYourTV official ad-free style\", \"Install Rescue MyTV 3D Ultra Launcher\", \"Install Combo\", \"Check Wi-Fi signal & speed\", or \"Clean ads & turn on AdGuard DNS\".")
                if (!cloudDiagnostic.isNullOrBlank()) {
                    append("\n(Rescue AI Auto-Fix: $cloudDiagnostic)")
                }
            }
        }
        return AiAutoPilotPlan(
            reply = reply,
            actions = emptyList(),
            providerLabel = "Rescue AI Local Engine + Auto-Fix",
            autoFixExplanation = cloudDiagnostic
        )
    }
}
