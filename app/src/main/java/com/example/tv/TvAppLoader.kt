package com.example.tv

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Immutable
data class TvLaunchableApp(
    val packageName: String,
    val label: String,
    val isLeanback: Boolean
)

@Immutable
data class TvAppArtwork(
    val bitmap: ImageBitmap,
    val isBanner: Boolean
)

/**
 * Loads installed Leanback & standard launcher apps off the main thread and caches
 * hardware-friendly banners & icons in an LruCache so scrolling remains locked at 60fps on TVs.
 */
object TvAppLoader {

    private val artworkCache = object : LruCache<String, TvAppArtwork>(64) {}

    private val PRIORITY_STREAMING_KEYWORDS = listOf(
        "netflix",
        "youtube",
        "prime",
        "amazonvideo",
        "hotstar",
        "disney",
        "jio",
        "appletv",
        "plex",
        "kodi",
        "spotify",
        "vending"
    )

    suspend fun loadApps(context: Context): List<TvLaunchableApp> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val seen = LinkedHashMap<String, TvLaunchableApp>()

        // 1. Prioritize Android TV Leanback apps
        val leanbackIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        }
        pm.queryIntentActivities(leanbackIntent, 0).forEach { resolveInfo ->
            val pkg = resolveInfo.activityInfo?.packageName ?: return@forEach
            if (pkg == context.packageName) return@forEach
            val label = resolveInfo.loadLabel(pm)?.toString().orEmpty().ifBlank { pkg }
            seen[pkg] = TvLaunchableApp(pkg, label, isLeanback = true)
        }

        // 2. Include standard Launcher apps (sideloaded apps & phone preview mode)
        val standardIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        pm.queryIntentActivities(standardIntent, 0).forEach { resolveInfo ->
            val pkg = resolveInfo.activityInfo?.packageName ?: return@forEach
            if (pkg == context.packageName || seen.containsKey(pkg)) return@forEach
            val label = resolveInfo.loadLabel(pm)?.toString().orEmpty().ifBlank { pkg }
            seen[pkg] = TvLaunchableApp(pkg, label, isLeanback = false)
        }

        seen.values.sortedWith(
            compareBy<TvLaunchableApp> { priorityRank(it) }
                .thenByDescending { it.isLeanback }
                .thenBy { it.label.lowercase() }
        )
    }

    private fun priorityRank(app: TvLaunchableApp): Int {
        val haystack = "${app.packageName} ${app.label}".lowercase()
        val idx = PRIORITY_STREAMING_KEYWORDS.indexOfFirst { haystack.contains(it) }
        return if (idx >= 0) idx else PRIORITY_STREAMING_KEYWORDS.size
    }

    suspend fun loadCachedArtwork(context: Context, packageName: String): TvAppArtwork? =
        withContext(Dispatchers.IO) {
            artworkCache.get(packageName)?.let { return@withContext it }
            val pm = context.packageManager

            // Try widescreen Android TV Leanback banner first (application or activity banner)
            val bannerDrawable = runCatching {
                pm.getApplicationBanner(packageName) ?: run {
                    val leanbackIntent = pm.getLeanbackLaunchIntentForPackage(packageName)
                    val resolve = leanbackIntent?.let { pm.resolveActivity(it, 0) }
                    resolve?.activityInfo?.loadBanner(pm)
                }
            }.getOrNull()

            if (bannerDrawable != null) {
                val bmp = drawableToBitmap(bannerDrawable, maxWidth = 480, maxHeight = 270)
                val isWide = bmp.width >= (bmp.height * 1.25f)
                val art = TvAppArtwork(bmp.asImageBitmap(), isBanner = isWide)
                artworkCache.put(packageName, art)
                return@withContext art
            }

            // Fallback to crisp standard app icon (rendered inside full-bleed brand card)
            val iconDrawable = runCatching { pm.getApplicationIcon(packageName) }.getOrNull()
                ?: return@withContext null
            val bmp = drawableToBitmap(iconDrawable, maxWidth = 192, maxHeight = 192)
            val art = TvAppArtwork(bmp.asImageBitmap(), isBanner = false)
            artworkCache.put(packageName, art)
            art
        }

    suspend fun loadCachedIcon(context: Context, packageName: String): ImageBitmap? =
        loadCachedArtwork(context, packageName)?.bitmap

    fun launchApp(context: Context, packageName: String): Boolean {
        val pm: PackageManager = context.packageManager
        val intent = pm.getLeanbackLaunchIntentForPackage(packageName)
            ?: pm.getLaunchIntentForPackage(packageName)
            ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun drawableToBitmap(drawable: Drawable, maxWidth: Int, maxHeight: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val bmp = drawable.bitmap
            if (bmp.width in 1..maxWidth && bmp.height in 1..maxHeight) {
                return bmp
            }
        }
        val rawW = drawable.intrinsicWidth.takeIf { it > 0 } ?: 160
        val rawH = drawable.intrinsicHeight.takeIf { it > 0 } ?: 160
        val scale = minOf(maxWidth.toFloat() / rawW, maxHeight.toFloat() / rawH, 1f)
        val width = (rawW * scale).toInt().coerceAtLeast(64)
        val height = (rawH * scale).toInt().coerceAtLeast(64)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, width, height)
        drawable.draw(canvas)
        return bitmap
    }
}
