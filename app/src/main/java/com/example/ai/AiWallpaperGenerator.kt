package com.example.ai

import android.graphics.Bitmap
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
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout

private const val TAG = "AiWallpaperGenerator"
private const val IMAGE_GEN_TIMEOUT_MS = 60_000L

sealed interface AiWallpaperUiState {
    data object Idle : AiWallpaperUiState
    data class Loading(val prompt: String) : AiWallpaperUiState
    data class Success(val bitmap: Bitmap, val prompt: String) : AiWallpaperUiState
    data class Error(val message: String) : AiWallpaperUiState
}

/**
 * Runtime 16:9 TV Wallpaper Generator powered by Firebase AI Logic (`gemini-nano-banana-2.1`).
 * Never uses mock fallback drawings; always surfaces real errors visibly to UI state.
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

    suspend fun generateWidescreenWallpaper(userPrompt: String): Bitmap {
        val enhancedPrompt =
            "Ultra-crisp 16:9 widescreen smart TV home screen wallpaper, clean calm composition with dark lower dock area, no text, no watermarks: $userPrompt"

        try {
            val bitmap = withTimeout(IMAGE_GEN_TIMEOUT_MS) {
                val response = imageModel.generateContent(enhancedPrompt)
                response.candidates.firstOrNull()
                    ?.content?.parts?.filterIsInstance<ImagePart>()
                    ?.firstOrNull()?.image
            }
            return bitmap ?: throw IllegalStateException("Gemini did not return an image for that prompt. Try describing a different scene.")
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI wallpaper generation timed out after 60s", e)
            throw IllegalStateException("Wallpaper generation timed out after 60 seconds. Please try again.")
        } catch (e: QuotaExceededException) {
            Log.e(TAG, "AI wallpaper quota exceeded", e)
            throw IllegalStateException("AI image generation quota reached (Blaze plan may be required for Gemini image models).")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI wallpaper generation failed", e)
            throw e
        }
    }
}
