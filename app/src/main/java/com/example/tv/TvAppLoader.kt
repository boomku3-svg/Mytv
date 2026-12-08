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

/**
 * Loads installed Leanback & standard launcher apps off the main thread and caches
 * hardware-friendly bitmaps in an LruCache so scrolling remains locked at 60fps on low-RAM TVs.
 */
object TvAppLoader {

    private val iconCache = object : LruCache<String, ImageBitmap>(48) {}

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
            compareByDescending<TvLaunchableApp> { it.isLeanback }
                .thenBy { it.label.lowercase() }
        )
    }

    suspend fun loadCachedIcon(context: Context, packageName: String): ImageBitmap? =
        withContext(Dispatchers.IO) {
            iconCache.get(packageName)?.let { return@withContext it }
            val pm = context.packageManager
            val drawable = runCatching {
                pm.getApplicationBanner(packageName) ?: pm.getApplicationIcon(packageName)
            }.getOrNull() ?: return@withContext null

            val bitmap = drawableToBitmap(drawable, maxWidth = 320, maxHeight = 180)
            val imageBitmap = bitmap.asImageBitmap()
            iconCache.put(packageName, imageBitmap)
            imageBitmap
        }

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
            if (bmp.width <= maxWidth && bmp.height <= maxHeight) {
                return bmp
            }
        }
        val rawW = drawable.intrinsicWidth.takeIf { it > 0 } ?: 128
        val rawH = drawable.intrinsicHeight.takeIf { it > 0 } ?: 128
        val scale = minOf(maxWidth.toFloat() / rawW, maxHeight.toFloat() / rawH, 1f)
        val width = (rawW * scale).toInt().coerceAtLeast(48)
        val height = (rawH * scale).toInt().coerceAtLeast(48)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, width, height)
        drawable.draw(canvas)
        return bitmap
    }
}
