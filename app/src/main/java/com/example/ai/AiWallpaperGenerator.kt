package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private const val TAG = "AiWallpaperGenerator"
private const val IMAGE_GEN_TIMEOUT_MS = 60_000L
private const val DEFAULT_DIRECT_IMAGE_ENDPOINT =
    "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash-image-preview:generateContent"

sealed interface AiWallpaperUiState {
    data object Idle : AiWallpaperUiState
    data class Loading(val prompt: String) : AiWallpaperUiState
    data class Success(val bitmap: Bitmap, val prompt: String) : AiWallpaperUiState
    data class Error(val message: String) : AiWallpaperUiState
}

/**
 * Runtime 16:9 TV Wallpaper Generator powered primarily by Firebase AI Logic (`gemini-nano-banana-2.1`),
 * with automatic failover to an optional user-configured Gemini API key in Settings.
 * Never uses fake/mock canvas drawings; always surfaces authentic errors transparently.
 */
class AiWallpaperGenerator {

    private val imageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(AspectRatio.LANDSCAPE_16x9)
                    .setImageSize(ImageSize.SIZE_1K)
                    .build()
            }
        )
    }

    suspend fun generateWidescreenWallpaper(
        context: Context,
        userPrompt: String,
        customApiKey: String = ""
    ): Bitmap {
        val enhancedPrompt =
            "Ultra-crisp 16:9 widescreen smart TV home screen wallpaper, clean calm composition with dark lower dock area, no text, no watermarks: $userPrompt"

        var primaryError: Exception? = null

        // Tier 1: Firebase AI Logic (`gemini-nano-banana-2.1`)
        if (ensureFirebaseInitialized(context)) {
            try {
                val bitmap = withTimeout(IMAGE_GEN_TIMEOUT_MS) {
                    val response = imageModel.generateContent(enhancedPrompt)
                    response.candidates.firstOrNull()
                        ?.content?.parts?.filterIsInstance<ImagePart>()
                        ?.firstOrNull()?.image
                }
                if (bitmap != null) return bitmap
                primaryError = IllegalStateException("Gemini did not return an image for that prompt.")
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI wallpaper generation timed out after 60s", e)
                primaryError = IllegalStateException("Wallpaper generation timed out after 60 seconds. Please try again.")
            } catch (e: QuotaExceededException) {
                Log.e(TAG, "AI wallpaper quota exceeded", e)
                primaryError = IllegalStateException("AI image generation quota reached (Firebase Blaze plan or custom API key in Settings may be needed).")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Firebase AI wallpaper generation failed", e)
                primaryError = e
            }
        } else {
            primaryError = IllegalStateException("Firebase AI is unavailable on this APK. Add a Gemini API key in Quick Settings (top-right gear) or reinstall the full build.")
        }

        // Tier 2: Optional User Gemini API Key configured in Settings
        val cleanKey = customApiKey.trim()
        if (cleanKey.isNotEmpty()) {
            try {
                val bitmap = withTimeout(IMAGE_GEN_TIMEOUT_MS) {
                    callDirectGeminiImageApi(cleanKey, enhancedPrompt)
                }
                if (bitmap != null) return bitmap
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Direct Gemini image API fallback failed", e)
                throw IllegalStateException("Direct Gemini image generation failed: ${e.localizedMessage ?: e.javaClass.simpleName}")
            }
        }

        throw primaryError ?: IllegalStateException("Could not generate AI wallpaper. Check internet connection or add a Gemini API key in Settings.")
    }

    private suspend fun callDirectGeminiImageApi(apiKey: String, prompt: String): Bitmap? =
        withContext(Dispatchers.IO) {
            val url = "$DEFAULT_DIRECT_IMAGE_ENDPOINT?key=$apiKey"
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 55_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
            val payload = JSONObject().apply {
                put("contents", JSONArray().put(JSONObject().apply {
                    put("role", "user")
                    put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                }))
                put("generationConfig", JSONObject().apply {
                    put("responseModalities", JSONArray().put("IMAGE"))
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
                val candidates = root.optJSONArray("candidates") ?: return@withContext null
                for (c in 0 until candidates.length()) {
                    val parts = candidates.getJSONObject(c)
                        .optJSONObject("content")
                        ?.optJSONArray("parts") ?: continue
                    for (p in 0 until parts.length()) {
                        val inlineData = parts.getJSONObject(p).optJSONObject("inlineData") ?: continue
                        val b64 = inlineData.optString("data", "")
                        if (b64.isNotBlank()) {
                            val bytes = Base64.decode(b64, Base64.DEFAULT)
                            return@withContext BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        }
                    }
                }
                null
            } finally {
                conn.disconnect()
            }
        }
}
