package com.example.ai

import android.content.Context
import android.util.Log
import com.example.adb.CleanYourTvEngine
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
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val DEFAULT_DIRECT_GEMINI_ENDPOINT =
    "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent"

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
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
    val providerLabel: String = "Firebase AI"
)

/**
 * Tiered AI TV Auto-Pilot Engine:
 * 1. Primary: Firebase AI Logic (`Firebase.ai` with `gemini-4-hydrogen` LOW + `gemini-3.5-flash-lite` MINIMAL failover).
 * 2. Secondary: Optional end-user Gemini API key / custom endpoint configured in Quick Settings.
 * 3. Tertiary: Fast deterministic English & Hinglish TV Command Engine when offline or unconfigured.
 */
class AiTvAutoPilot {

    private val actionPlanSchema = Schema.obj(
        properties = mapOf(
            "reply" to Schema.string(
                description = "Friendly, concise confirmation message explaining what will be executed (reply in the same language as the user: English or Hinglish/Hindi)."
            ),
            "actions" to Schema.array(
                description = "Ordered list of executable actions to perform automatically on the phone and connected Android TV.",
                items = Schema.obj(
                    properties = mapOf(
                        "type" to Schema.enumeration(
                            values = listOf(
                                "RUN_GITHUB_REPO",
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
                            description = "Primary parameter (e.g. GitHub repo URL, wallpaper name/id, theme name/id, true/false, aurora/classic/glass/scenes/hero/grid/focus/sidebar, adguard/cloudflare/quad9/nextdns/off, 0.25/0.5/1.0, app name like YouTube/Netflix/Prime/Hotstar, URL, HOME/BACK/VOL_UP/VOL_DOWN/MUTE/POWER/PLAY_PAUSE/HDMI_1/HDMI_2, or macro id turbo_clean/movie_night/gaming_mode/bedtime)"
                        ),
                        "extra" to Schema.string(
                            description = "Optional extra value such as a 4-digit parental PIN for TOGGLE_KIDS_MODE"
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
        You are My TV AI Auto-Pilot, an intelligent Android TV automation assistant built inside the My TV controller app.
        When the user asks to install a GitHub repo on their TV, install a wallpaper, change theme, enable cartoon style, switch TV home look (Aurora, Classic, Glass, Scenes, Apple TV), clean ads/bloat, speed up the TV, block ads with Private DNS, open apps or URLs, take a screenshot, run macros, enable Kids Mode, or control the TV, ALWAYS emit concrete executable actions in the `actions` array so the app executes them immediately over ADB.
        Respond in the same language the user used (English or Hindi/Hinglish). Keep `reply` warm, clear, and concise (1-2 sentences).

        Available Wallpaper IDs (54 total): $sampleWallpapers
        Available Theme IDs (54 total): $sampleThemes

        Rules:
        - For GitHub repo or CleanYourTV install requests (e.g. "Mere phone me GitHub repo install karo aur TV me ADB se auto install kar do", "install cleanyourtv repo", "run github repo on tv"), emit RUN_GITHUB_REPO with the GitHub URL (default "${CleanYourTvEngine.DEFAULT_GITHUB_REPO_URL}").
        - For wallpaper requests (e.g. "install aurora wallpaper", "Cloud Kingdom wallpaper on my TV", "wallpaper lagao"), emit INSTALL_WALLPAPER with the best matching wallpaper id.
        - For theme requests (e.g. "Cartoon Bubblegum theme", "cyberpunk theme", "dark neon theme"), emit SET_THEME with the best matching theme id (and TOGGLE_CARTOON_UI=true if cartoon requested).
        - For CleanYourTV home look requests (e.g. "Aurora home screen", "Classic look", "Glass look", "Scenes look"), emit SET_LAUNCHER_STYLE with aurora/classic/glass/scenes/hero/grid/focus/sidebar.
        - For speed/clean requests (e.g. "make TV faster", "clean my TV", "Clean ads & turn on AdGuard DNS", "ads hatao"), emit DEBLOAT_TV, TRIM_CACHE, SET_PRIVATE_DNS (value="adguard"), and/or SET_ANIMATION_SPEED (value="0.25").
        - For "install my tv launcher on TV", emit INSTALL_MYTV_LAUNCHER (value="true").
        - For opening apps (YouTube, Netflix, Prime Video, JioHotstar, Hotstar, Spotify, Settings, Play Store, Kodi, Plex), emit OPEN_APP with the app name or package.
        - For remote commands, emit REMOTE_KEY with HOME, BACK, VOL_UP, VOL_DOWN, MUTE, POWER, PLAY_PAUSE, HDMI_1, HDMI_2, HDMI_3.
        - If the user asks a general TV question or greets you ("hi", "hello"), answer helpfully in `reply` with an empty actions list.
        """.trimIndent()
    }

    private fun buildModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content { text(systemPromptText) },
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = actionPlanSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen rejects MINIMAL with HTTP 400; LOW minimizes latency safely.
        buildModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        buildModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    /**
     * Executes tiered AI planning:
     * 1) Firebase AI Logic (`Firebase.ai`)
     * 2) Optional user-configured Gemini API key & endpoint (from Quick Settings)
     * 3) Fast local Hinglish/English TV Command Engine so TV automation never blocks offline/unconfigured.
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

        var firebaseFailureNote: String? = null

        // --- TIER 1: Firebase AI Logic (Primary) ---
        if (ensureFirebaseInitialized(context)) {
            try {
                onStreamProgress("Connecting to Firebase AI...")
                val rawJson = runWithFallback { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(contextualPrompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            onStreamProgress("Firebase AI is preparing TV actions...")
                        }
                    }
                    buffer.toString()
                }
                if (rawJson.isNotBlank()) {
                    return parsePlanJson(rawJson, providerLabel = "Firebase AI")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                firebaseFailureNote = e.localizedMessage ?: e.javaClass.simpleName
                Log.w(TAG, "Firebase AI unavailable ($firebaseFailureNote); checking fallback tiers", e)
            }
        } else {
            firebaseFailureNote = "Firebase AI not initialized on this APK"
        }

        // --- TIER 2: Optional User Gemini API Key / Endpoint (Settings) ---
        val cleanKey = customApiKey.trim()
        if (cleanKey.isNotEmpty()) {
            try {
                onStreamProgress("Auto-Fix: Switching to Direct Gemini API...")
                val directJson = callDirectGeminiApi(
                    apiKey = cleanKey,
                    customEndpoint = customEndpoint.trim(),
                    contextualPrompt = contextualPrompt
                )
                if (directJson.isNotBlank()) {
                    return parsePlanJson(directJson, providerLabel = "Direct Gemini API")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Direct Gemini API fallback failed: ${e.localizedMessage}", e)
                firebaseFailureNote = "Direct Gemini API failed: ${e.localizedMessage ?: e.javaClass.simpleName}"
            }
        }

        // --- TIER 3: Instant On-Device Hinglish & English TV Command Engine ---
        onStreamProgress("Auto-Fix: Running Local TV Command Engine...")
        return buildLocalFallbackPlan(
            userPrompt = userPrompt,
            cloudDiagnostic = firebaseFailureNote
        )
    }

    private suspend fun callDirectGeminiApi(
        apiKey: String,
        customEndpoint: String,
        contextualPrompt: String
    ): String = withContext(Dispatchers.IO) {
        val base = customEndpoint.ifBlank { DEFAULT_DIRECT_GEMINI_ENDPOINT }
        val targetUrl = if ("key=" in base) base else {
            val sep = if ("?" in base) "&" else "?"
            "$base${sep}key=$apiKey"
        }
        val conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 30_000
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
                throw IllegalStateException("HTTP $code: ${body.take(180)}")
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

    private fun parsePlanJson(rawJson: String, providerLabel: String): AiAutoPilotPlan {
        val cleaned = rawJson.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        val jsonBody = if (start >= 0 && end > start) cleaned.substring(start, end + 1) else cleaned

        val json = JSONObject(jsonBody)
        val reply = json.optString("reply", "Done!")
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
        return AiAutoPilotPlan(reply = reply, actions = actions, providerLabel = providerLabel)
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

        // 1. GitHub Repo / CleanYourTV full ADB install
        val githubUrlRegex = Regex("https?://github\\.com/[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+(?:\\.git)?")
        val detectedRepoUrl = githubUrlRegex.find(userPrompt)?.value
        if (detectedRepoUrl != null || "github" in lower || "cleanyourtv" in lower || "clean your tv" in lower || "all clean" in lower) {
            val targetRepo = detectedRepoUrl ?: CleanYourTvEngine.DEFAULT_GITHUB_REPO_URL
            actions.add(AiTvAction("RUN_GITHUB_REPO", targetRepo))
        }

        // 2. Wallpaper commands ("Install Cloud Kingdom wallpaper on my TV", "Aurora wallpaper lagao")
        if ("wallpaper" in lower || "background" in lower || "photo" in lower) {
            val wp = WallpaperCatalog.findBestMatch(userPrompt)
            actions.add(AiTvAction("INSTALL_WALLPAPER", wp.id))
        }

        // 3. Theme & Cartoon UI commands ("Switch to Cartoon Bubblegum theme")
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
            "install launcher" in lower || "home screen install" in lower ->
                actions.add(AiTvAction("INSTALL_MYTV_LAUNCHER", "true"))
        }

        // 5. Ads / Bloat / DNS / Cache / Speed
        if (("clean" in lower || "debloat" in lower || "ads" in lower || "bloat" in lower || "hatao" in lower) && actions.none { it.type == "RUN_GITHUB_REPO" }) {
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

        // 8. Open app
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
        if ("open" in lower || "launch" in lower || "kholo" in lower || "chalu" in lower) {
            val matchedApp = knownApps.firstOrNull { (k, _) -> k in lower }
            if (matchedApp != null) {
                actions.add(AiTvAction("OPEN_APP", matchedApp.second))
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
            val reply = if (isHinglish) {
                "Bilkul! Aapke TV par ${actions.size} action(s) turant execute kar raha hoon — live progress aur Stop & undo active hai."
            } else {
                "On it! Executing ${actions.size} action(s) on your TV right now with live progress and Stop & undo ready."
            }
            return AiAutoPilotPlan(
                reply = reply,
                actions = actions,
                providerLabel = "Local TV Engine"
            )
        }

        // Friendly conversational greeting / help response when no TV action matched
        val greeting = listOf("hi", "hii", "hello", "hey", "namaste", "help").any { lower.trim() == it || lower.startsWith("$it ") }
        val reply = if (greeting) {
            if (isHinglish) {
                "Namaste! Main aapka My TV Auto-Pilot hoon. Aap bol ya likh sakte hain: \"Mere phone me GitHub repo install karo aur TV me ADB se auto install kar do\", \"Install Cloud Kingdom wallpaper on my TV\", \"Switch to Cartoon Bubblegum theme\", ya \"Clean ads & turn on AdGuard DNS\"."
            } else {
                "Hi! I'm your My TV Auto-Pilot. Try asking me to \"Install Cloud Kingdom wallpaper on my TV\", \"Switch to Cartoon Bubblegum theme\", \"Clean ads & turn on AdGuard DNS\", or \"Run GitHub repo cleanyourtv on my TV\" — and I'll execute it live over ADB."
            }
        } else {
            buildString {
                append("Ready to automate your TV! Try a direct command like \"Install Cloud Kingdom wallpaper\", \"Switch to Cartoon Bubblegum theme\", \"Clean ads & turn on AdGuard DNS\", or \"Run GitHub repo on my TV\".")
                if (!cloudDiagnostic.isNullOrBlank()) {
                    append("\n(Cloud AI note: $cloudDiagnostic — you can also add a Gemini API key in Settings.)")
                }
            }
        }
        return AiAutoPilotPlan(
            reply = reply,
            actions = emptyList(),
            providerLabel = "Local TV Engine"
        )
    }
}
