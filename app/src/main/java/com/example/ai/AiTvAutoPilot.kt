package com.example.ai

import android.util.Log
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
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiTvAutoPilot"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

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
    val actions: List<AiTvAction>
)

/**
 * Gemini AI TV Auto-Pilot powered by Firebase AI Logic (`Firebase.ai`) + App Check.
 * Translates natural English or Hindi/Hinglish voice/text requests into structured,
 * executable TV & theme actions (installing wallpapers, switching themes, running macros,
 * enabling AdGuard DNS, cleaning ads, opening apps/URLs, remote keys, kids mode, etc.).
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
                            description = "Primary parameter (e.g. wallpaper name/id, theme name/id, true/false, hero/grid/focus/sidebar, adguard/cloudflare/quad9/nextdns/off, 0.25/0.5/1.0, app name like YouTube/Netflix, URL, HOME/BACK/VOL_UP/VOL_DOWN/MUTE/POWER/PLAY_PAUSE/HDMI_1/HDMI_2, or macro id turbo_clean/movie_night/gaming_mode/bedtime)"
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
        When the user asks to install a wallpaper, change theme, enable cartoon style, clean ads/bloat, speed up the TV, block ads with Private DNS, open apps or URLs, take a screenshot, run macros, enable Kids Mode, or control the TV, ALWAYS emit concrete executable actions in the `actions` array so the app executes them automatically right away.
        Respond in the same language the user used (English or Hindi/Hinglish). Keep `reply` warm, clear, and concise (1-2 sentences).

        Available Wallpaper IDs (54 total): $sampleWallpapers
        Available Theme IDs (54 total): $sampleThemes

        Rules:
        - For wallpaper requests (e.g. "install aurora wallpaper", "set cartoon sky wallpaper on my TV", "wallpaper lagao"), emit INSTALL_WALLPAPER with the best matching wallpaper id.
        - For theme requests (e.g. "bubblegum cartoon theme", "cyberpunk theme", "dark neon theme"), emit SET_THEME with the best matching theme id (and TOGGLE_CARTOON_UI=true if cartoon requested).
        - For speed/clean requests (e.g. "make TV faster", "clean my TV", "ads hatao"), emit DEBLOAT_TV, TRIM_CACHE, SET_PRIVATE_DNS (value="adguard"), and/or SET_ANIMATION_SPEED (value="0.25").
        - For "install my tv launcher on TV", emit INSTALL_MYTV_LAUNCHER (value="true").
        - For opening apps (YouTube, Netflix, Prime Video, Hotstar, Spotify, Settings, Kodi, Plex), emit OPEN_APP with the app name or package.
        - For remote commands, emit REMOTE_KEY with HOME, BACK, VOL_UP, VOL_DOWN, MUTE, POWER, PLAY_PAUSE, HDMI_1, HDMI_2, HDMI_3.
        - If the user asks a general TV question without needing an action, return an empty actions list and answer clearly in `reply`.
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
     * Streams structured JSON response from Gemini with split-timeout failover and parses directly.
     */
    suspend fun planActions(
        userPrompt: String,
        tvStatusSummary: String,
        onStreamProgress: (String) -> Unit = {}
    ): AiAutoPilotPlan {
        val contextualPrompt = """
            Current TV Status: $tvStatusSummary
            User Request: $userPrompt
        """.trimIndent()

        val rawJson = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(contextualPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onStreamProgress("AI is preparing TV actions...")
                }
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response. Please try again.")
        }

        val json = JSONObject(rawJson)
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
        return AiAutoPilotPlan(reply = reply, actions = actions)
    }
}
