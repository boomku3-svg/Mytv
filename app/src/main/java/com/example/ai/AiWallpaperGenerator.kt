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
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

private const val TAG = "AiWallpaperGenerator"
private const val IMAGE_GEN_TIMEOUT_MS = 60_000L

sealed interface AiWallpaperUiState {
    data object Idle : AiWallpaperUiState
    data class Loading(val prompt: String, val modelName: String = AiWallpaperGenerator.EXACT_5_WALLPAPER_MODELS.first()) : AiWallpaperUiState
    data class Success(
        val bitmap: Bitmap,
        val prompt: String,
        val modelUsed: String = AiWallpaperGenerator.EXACT_5_WALLPAPER_MODELS.first(),
        val savedLocalPath: String = ""
    ) : AiWallpaperUiState
    data class Error(val message: String) : AiWallpaperUiState
}

/**
 * Runtime 16:9 / 4K-ready TV Wallpaper Generator supporting the exact 5 selectable Gemini models:
 * - gemini-3.1-flash-lite
 * - gemini-3.5-flash-lite
 * - gemini-2.5-flash
 * - gemini-2.0-flash
 * - gemini-flash-latest
 * Uses Firebase AI Logic (`Firebase.ai`) as primary with automatic image-capable model fallback
 * and optional direct user Gemini API key fallback, saving generated artwork to `filesDir/ai_wallpaper_latest.png`.
 */
class AiWallpaperGenerator {

    companion object {
        val EXACT_5_WALLPAPER_MODELS: List<String> = listOf(
            "gemini-3.1-flash-lite",
            "gemini-3.5-flash-lite",
            "gemini-2.5-flash",
            "gemini-2.0-flash",
            "gemini-flash-latest"
        )
    }

    private fun buildFirebaseImageModel(modelName: String) = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
            imageConfig = ImageConfig.builder()
                .setAspectRatio(AspectRatio.LANDSCAPE_16x9)
                .setImageSize(ImageSize.SIZE_1K)
                .build()
        }
    )

    suspend fun generateWidescreenWallpaper(
        context: Context,
        userPrompt: String,
        selectedModel: String = EXACT_5_WALLPAPER_MODELS.first(),
        customApiKey: String = ""
    ): Bitmap {
        val chosen = if (selectedModel in EXACT_5_WALLPAPER_MODELS) selectedModel else EXACT_5_WALLPAPER_MODELS.first()
        val enhancedPrompt =
            "Ultra-crisp 16:9 4K widescreen smart TV home screen wallpaper, clean calm composition with dark lower dock area, no text, no watermarks: $userPrompt"

        var primaryError: Exception? = null

        // Tier 1: Firebase AI Logic using selected model + image-capable fallback chain
        if (ensureFirebaseInitialized(context)) {
            val firebaseCandidates = (listOf(chosen) + EXACT_5_WALLPAPER_MODELS + listOf("gemini-2.5-flash-image-preview", "gemini-nano-banana-2.1")).distinct()
            for (modelName in firebaseCandidates) {
                try {
                    val bitmap = withTimeout(IMAGE_GEN_TIMEOUT_MS) {
                        val response = buildFirebaseImageModel(modelName).generateContent(enhancedPrompt)
                        response.candidates.firstOrNull()
                            ?.content?.parts?.filterIsInstance<ImagePart>()
                            ?.firstOrNull()?.image
                    }
                    if (bitmap != null) {
                        saveBitmapLocally(context, bitmap)
                        return bitmap
                    }
                    primaryError = IllegalStateException("Model '$modelName' did not return an image for that prompt.")
                } catch (e: TimeoutCancellationException) {
                    Log.e(TAG, "AI wallpaper generation timed out on $modelName", e)
                    primaryError = IllegalStateException("Wallpaper generation timed out after 60 seconds. Please try again.")
                } catch (e: QuotaExceededException) {
                    Log.e(TAG, "AI wallpaper quota exceeded on $modelName", e)
                    primaryError = IllegalStateException("AI image generation quota reached on $modelName.")
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Firebase AI wallpaper attempt on $modelName failed: ${e.message}")
                    primaryError = e
                }
            }
        } else {
            primaryError = IllegalStateException("Firebase AI is unavailable on this APK. Add a Gemini API key in Quick Settings or reinstall the full build.")
        }

        // Tier 2: Optional User Gemini API Key configured in Settings (tries selected model first, then image-capable fallback)
        val cleanKey = customApiKey.trim()
        if (cleanKey.isNotEmpty()) {
            val directCandidates = (listOf(chosen) + EXACT_5_WALLPAPER_MODELS + listOf("gemini-2.5-flash-image-preview", "gemini-2.0-flash-exp-image-generation")).distinct()
            var lastDirectError: Exception? = null
            for (modelName in directCandidates) {
                try {
                    val bitmap = withTimeout(IMAGE_GEN_TIMEOUT_MS) {
                        callDirectGeminiImageApi(cleanKey, modelName, enhancedPrompt)
                    }
                    if (bitmap != null) {
                        saveBitmapLocally(context, bitmap)
                        return bitmap
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Direct Gemini image attempt on $modelName failed: ${e.message}")
                    lastDirectError = e
                }
            }
            if (lastDirectError != null) {
                throw IllegalStateException("Direct Gemini image generation failed: ${lastDirectError.localizedMessage ?: lastDirectError.javaClass.simpleName}")
            }
        }

        throw primaryError ?: IllegalStateException("Could not generate AI wallpaper. Check internet connection or add a Gemini API key in Settings.")
    }

    private suspend fun saveBitmapLocally(context: Context, bitmap: Bitmap) = withContext(Dispatchers.IO) {
        runCatching {
            val outFile = File(context.applicationContext.filesDir, "ai_wallpaper_latest.png")
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
            }
        }
    }

    private suspend fun callDirectGeminiImageApi(apiKey: String, modelName: String, prompt: String): Bitmap? =
        withContext(Dispatchers.IO) {
            val cleanModel = modelName.removePrefix("models/").trim()
            val url = "https://generativelanguage.googleapis.com/v1beta/models/$cleanModel:generateContent?key=$apiKey"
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
                    throw IllegalStateException("HTTP $code ($cleanModel): ${body.take(180)}")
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
