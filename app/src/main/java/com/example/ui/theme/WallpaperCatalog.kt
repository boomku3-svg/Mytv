package com.example.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import java.io.ByteArrayOutputStream
import kotlin.math.cos
import kotlin.math.sin

enum class WallpaperPattern {
    DRAWABLE_RES,
    CARTOON_CLOUDS,
    COMIC_HALFTONE,
    CARTOON_HILLS,
    AURORA_RIBBONS,
    SYNTHWAVE_GRID,
    COSMIC_PLANETS,
    NEON_WAVES,
    SAKURA_PETALS,
    GEOMETRIC_PRISM,
    MINIMAL_GLOW
}

@Immutable
data class WallpaperItem(
    val id: String,
    val name: String,
    val category: String,
    val pattern: WallpaperPattern,
    val colorA: Color,
    val colorB: Color,
    val colorC: Color,
    val drawableRes: Int? = null
)

/**
 * 54 HD TV Wallpapers: 3 photorealistic pre-bundled artworks + 51 lightweight 60fps procedural
 * Cartoon, Neon, Cosmic, Nature, Pastel, and OLED wallpapers—all exportable as 1920x1080 JPEG to TV!
 */
object WallpaperCatalog {

    val CATEGORIES: List<String> = listOf(
        "All",
        "Hero Cinema",
        "Cartoon World",
        "Neon & Cyber",
        "Nature & Cosmos",
        "Cozy & Pastel",
        "OLED Pure"
    )

    val ALL_WALLPAPERS: List<WallpaperItem> = listOf(
        // --- HERO CINEMA (6) ---
        WallpaperItem("aurora_horizon", "Aurora Horizon", "Hero Cinema", WallpaperPattern.DRAWABLE_RES, Color(0xFF05070B), Color(0xFF10E89B), Color(0xFF00D4FF), R.drawable.img_wallpaper_aurora_1796751698221),
        WallpaperItem("obsidian_glass", "Obsidian Glass", "Hero Cinema", WallpaperPattern.DRAWABLE_RES, Color(0xFF05070B), Color(0xFF00D4FF), Color(0xFFA78BFA), R.drawable.img_wallpaper_glass_1796751698394),
        WallpaperItem("midnight_horizon", "Midnight Horizon", "Hero Cinema", WallpaperPattern.DRAWABLE_RES, Color(0xFF05070B), Color(0xFFFFB703), Color(0xFFFF4D6D), R.drawable.img_wallpaper_midnight_1796751699535),
        WallpaperItem("cinema_velvet", "Cinema Velvet Glow", "Hero Cinema", WallpaperPattern.MINIMAL_GLOW, Color(0xFF14040A), Color(0xFF9F1239), Color(0xFFFB7185)),
        WallpaperItem("imax_gold_wave", "IMAX Gold Ribbon", "Hero Cinema", WallpaperPattern.AURORA_RIBBONS, Color(0xFF0B0904), Color(0xFFD97706), Color(0xFFFDE047)),
        WallpaperItem("sapphire_theater", "Sapphire Stage", "Hero Cinema", WallpaperPattern.GEOMETRIC_PRISM, Color(0xFF04091A), Color(0xFF1D4ED8), Color(0xFF38BDF8)),

        // --- CARTOON WORLD (12) ---
        WallpaperItem("cartoon_cloud_kingdom", "Cloud Kingdom", "Cartoon World", WallpaperPattern.CARTOON_CLOUDS, Color(0xFF38BDF8), Color(0xFF818CF8), Color(0xFFFFF7ED)),
        WallpaperItem("cartoon_candy_hills", "Candy Hills", "Cartoon World", WallpaperPattern.CARTOON_HILLS, Color(0xFFFF75B5), Color(0xFFFFD166), Color(0xFF06D6A0)),
        WallpaperItem("cartoon_comic_boom", "Comic Pop Dots", "Cartoon World", WallpaperPattern.COMIC_HALFTONE, Color(0xFF1E1B4B), Color(0xFFFF2E93), Color(0xFFFACC15)),
        WallpaperItem("cartoon_sunny_meadow", "Sunny Toon Meadow", "Cartoon World", WallpaperPattern.CARTOON_HILLS, Color(0xFF0EA5E9), Color(0xFF38BDF8), Color(0xFF4ADE80)),
        WallpaperItem("cartoon_berry_sky", "Berry Cotton Sky", "Cartoon World", WallpaperPattern.CARTOON_CLOUDS, Color(0xFF9333EA), Color(0xFFEC4899), Color(0xFFFDE68A)),
        WallpaperItem("cartoon_mango_pop", "Mango Halftone", "Cartoon World", WallpaperPattern.COMIC_HALFTONE, Color(0xFF2B1206), Color(0xFFFF7B00), Color(0xFF00E5FF)),
        WallpaperItem("cartoon_dino_valley", "Dino Mint Valley", "Cartoon World", WallpaperPattern.CARTOON_HILLS, Color(0xFF0F766E), Color(0xFF2DD4BF), Color(0xFFFDE047)),
        WallpaperItem("cartoon_space_toon", "Toon Planet Party", "Cartoon World", WallpaperPattern.COSMIC_PLANETS, Color(0xFF1E1042), Color(0xFFFF4DA6), Color(0xFF00F5D4)),
        WallpaperItem("cartoon_ocean_bubbles", "Aqua Bubble Pop", "Cartoon World", WallpaperPattern.COMIC_HALFTONE, Color(0xFF082F49), Color(0xFF00D4FF), Color(0xFF34D399)),
        WallpaperItem("cartoon_sunset_clouds", "Peach Toon Clouds", "Cartoon World", WallpaperPattern.CARTOON_CLOUDS, Color(0xFFFB7185), Color(0xFFFDBA74), Color(0xFFFEF08A)),
        WallpaperItem("cartoon_super_star", "Hero Comic Burst", "Cartoon World", WallpaperPattern.COMIC_HALFTONE, Color(0xFF172554), Color(0xFFEF4444), Color(0xFFFACC15)),
        WallpaperItem("cartoon_sakura_toon", "Anime Sakura Park", "Cartoon World", WallpaperPattern.SAKURA_PETALS, Color(0xFF3B0764), Color(0xFFF472B6), Color(0xFFFBCFE8)),

        // --- NEON & CYBER (10) ---
        WallpaperItem("synthwave_sunset", "Synthwave Sunset", "Neon & Cyber", WallpaperPattern.SYNTHWAVE_GRID, Color(0xFF120428), Color(0xFFFF2E93), Color(0xFF00F0FF)),
        WallpaperItem("cyber_cyan_grid", "Cyber Grid Cyan", "Neon & Cyber", WallpaperPattern.SYNTHWAVE_GRID, Color(0xFF040D19), Color(0xFF00D4FF), Color(0xFF00F5D4)),
        WallpaperItem("neon_plasma_waves", "Plasma Waveflow", "Neon & Cyber", WallpaperPattern.NEON_WAVES, Color(0xFF090418), Color(0xFFA855F7), Color(0xFFEC4899)),
        WallpaperItem("laser_matrix", "Laser Emerald Grid", "Neon & Cyber", WallpaperPattern.SYNTHWAVE_GRID, Color(0xFF031008), Color(0xFF22C55E), Color(0xFFA3E635)),
        WallpaperItem("tokyo_midnight", "Tokyo Neon Rain", "Neon & Cyber", WallpaperPattern.GEOMETRIC_PRISM, Color(0xFF0A0618), Color(0xFFFF007F), Color(0xFF38BDF8)),
        WallpaperItem("volt_prism", "Volt Electric Prism", "Neon & Cyber", WallpaperPattern.GEOMETRIC_PRISM, Color(0xFF090804), Color(0xFFFFB703), Color(0xFFFB8500)),
        WallpaperItem("hyper_aqua_flow", "Hyper Aqua Ribbon", "Neon & Cyber", WallpaperPattern.NEON_WAVES, Color(0xFF030B14), Color(0xFF00F5D4), Color(0xFF3B82F6)),
        WallpaperItem("crimson_laser", "Crimson Overdrive", "Neon & Cyber", WallpaperPattern.SYNTHWAVE_GRID, Color(0xFF140409), Color(0xFFFF2A54), Color(0xFFFF9E64)),
        WallpaperItem("uv_spectrum", "Ultraviolet Pulse", "Neon & Cyber", WallpaperPattern.AURORA_RIBBONS, Color(0xFF060414), Color(0xFF6366F1), Color(0xFFE879F9)),
        WallpaperItem("arcade_neon", "Arcade Turbo Glow", "Neon & Cyber", WallpaperPattern.NEON_WAVES, Color(0xFF0D0820), Color(0xFF38BDF8), Color(0xFFFACC15)),

        // --- NATURE & COSMOS (10) ---
        WallpaperItem("deep_galaxy", "Andromeda Nebula", "Nature & Cosmos", WallpaperPattern.COSMIC_PLANETS, Color(0xFF040614), Color(0xFF4F46E5), Color(0xFF38BDF8)),
        WallpaperItem("saturn_rings", "Saturn Dusk", "Nature & Cosmos", WallpaperPattern.COSMIC_PLANETS, Color(0xFF0C0910), Color(0xFFD97706), Color(0xFFFDE68A)),
        WallpaperItem("northern_emerald", "Emerald Borealis", "Nature & Cosmos", WallpaperPattern.AURORA_RIBBONS, Color(0xFF030C0A), Color(0xFF10B981), Color(0xFF38BDF8)),
        WallpaperItem("alpine_twilight", "Alpine Twilight", "Nature & Cosmos", WallpaperPattern.CARTOON_HILLS, Color(0xFF090D1F), Color(0xFF3B82F6), Color(0xFF1E293B)),
        WallpaperItem("sakura_night", "Midnight Sakura", "Nature & Cosmos", WallpaperPattern.SAKURA_PETALS, Color(0xFF0F0714), Color(0xFFEC4899), Color(0xFFFCE7F3)),
        WallpaperItem("bioluminescent_sea", "Bioluminescent Tide", "Nature & Cosmos", WallpaperPattern.NEON_WAVES, Color(0xFF030B16), Color(0xFF06B6D4), Color(0xFF2DD4BF)),
        WallpaperItem("desert_dunes", "Golden Sahara", "Nature & Cosmos", WallpaperPattern.CARTOON_HILLS, Color(0xFF1F0E07), Color(0xFFEA580C), Color(0xFFFBBF24)),
        WallpaperItem("moonlit_forest", "Moonlit Pine", "Nature & Cosmos", WallpaperPattern.CARTOON_HILLS, Color(0xFF050F0D), Color(0xFF0F766E), Color(0xFF67E8F9)),
        WallpaperItem("solar_eclipse", "Solar Eclipse", "Nature & Cosmos", WallpaperPattern.COSMIC_PLANETS, Color(0xFF050508), Color(0xFFF97316), Color(0xFFFDE047)),
        WallpaperItem("crimson_mars", "Red Planet Horizon", "Nature & Cosmos", WallpaperPattern.COSMIC_PLANETS, Color(0xFF140606), Color(0xFFDC2626), Color(0xFFFB923C)),

        // --- COZY & PASTEL (8) ---
        WallpaperItem("pastel_cotton", "Cotton Dream", "Cozy & Pastel", WallpaperPattern.CARTOON_CLOUDS, Color(0xFF3B2452), Color(0xFFF9A8D4), Color(0xFF93C5FD)),
        WallpaperItem("pastel_mint_breeze", "Mint Breeze", "Cozy & Pastel", WallpaperPattern.NEON_WAVES, Color(0xFF0D2824), Color(0xFF6EE7B7), Color(0xFF7DD3FC)),
        WallpaperItem("pastel_peach_glow", "Peach Sunrise", "Cozy & Pastel", WallpaperPattern.MINIMAL_GLOW, Color(0xFF2B1410), Color(0xFFFDBA74), Color(0xFFFDA4AF)),
        WallpaperItem("pastel_lavender", "Lavender Mist", "Cozy & Pastel", WallpaperPattern.AURORA_RIBBONS, Color(0xFF17112B), Color(0xFFC4B5FD), Color(0xFFF9A8D4)),
        WallpaperItem("cozy_fireplace", "Warm Hearth Glow", "Cozy & Pastel", WallpaperPattern.MINIMAL_GLOW, Color(0xFF140905), Color(0xFFEA580C), Color(0xFFFDE047)),
        WallpaperItem("pastel_lemon_sky", "Lemon Sorbet Sky", "Cozy & Pastel", WallpaperPattern.CARTOON_CLOUDS, Color(0xFF1E3A5F), Color(0xFF7DD3FC), Color(0xFFFEF08A)),
        WallpaperItem("rose_quartz", "Rose Quartz Silk", "Cozy & Pastel", WallpaperPattern.NEON_WAVES, Color(0xFF210E19), Color(0xFFF472B6), Color(0xFFFDE68A)),
        WallpaperItem("mocha_calm", "Mocha Lounge", "Cozy & Pastel", WallpaperPattern.MINIMAL_GLOW, Color(0xFF140E0A), Color(0xFFB45309), Color(0xFFD6A87C)),

        // --- OLED PURE (8) ---
        WallpaperItem("oled_pure_black", "Pure AMOLED Black", "OLED Pure", WallpaperPattern.MINIMAL_GLOW, Color(0xFF000000), Color(0xFF070A12), Color(0xFF00D4FF)),
        WallpaperItem("oled_cyan_halo", "OLED Cyan Rim", "OLED Pure", WallpaperPattern.MINIMAL_GLOW, Color(0xFF000000), Color(0xFF00D4FF), Color(0xFF00F5D4)),
        WallpaperItem("oled_emerald_edge", "OLED Emerald Edge", "OLED Pure", WallpaperPattern.MINIMAL_GLOW, Color(0xFF000000), Color(0xFF10E89B), Color(0xFF065F46)),
        WallpaperItem("oled_crimson_core", "OLED Crimson Core", "OLED Pure", WallpaperPattern.MINIMAL_GLOW, Color(0xFF000000), Color(0xFFFF4D6D), Color(0xFF881337)),
        WallpaperItem("oled_violet_mist", "OLED Violet Mist", "OLED Pure", WallpaperPattern.MINIMAL_GLOW, Color(0xFF000000), Color(0xFFA78BFA), Color(0xFF4C1D95)),
        WallpaperItem("oled_amber_spark", "OLED Amber Spark", "OLED Pure", WallpaperPattern.MINIMAL_GLOW, Color(0xFF000000), Color(0xFFFFB703), Color(0xFF78350F)),
        WallpaperItem("oled_silver_frost", "OLED Silver Frost", "OLED Pure", WallpaperPattern.GEOMETRIC_PRISM, Color(0xFF000000), Color(0xFF64748B), Color(0xFFE2E8F0)),
        WallpaperItem("oled_cobalt_wave", "OLED Cobalt Wave", "OLED Pure", WallpaperPattern.AURORA_RIBBONS, Color(0xFF000000), Color(0xFF2563EB), Color(0xFF38BDF8))
    )

    fun byId(id: String): WallpaperItem {
        return ALL_WALLPAPERS.firstOrNull { it.id.equals(id, ignoreCase = true) }
            ?: ALL_WALLPAPERS.firstOrNull { it.name.contains(id, ignoreCase = true) }
            ?: ALL_WALLPAPERS.first()
    }

    fun findBestMatch(query: String): WallpaperItem {
        val q = query.trim().lowercase()
        return ALL_WALLPAPERS.firstOrNull { it.id == q || it.name.lowercase() == q }
            ?: ALL_WALLPAPERS.firstOrNull { it.name.lowercase().contains(q) || it.category.lowercase().contains(q) }
            ?: ALL_WALLPAPERS.firstOrNull { q.split(" ").any { w -> w.length > 2 && it.name.lowercase().contains(w) } }
            ?: ALL_WALLPAPERS.first()
    }

    /**
     * Exports ANY of the 54 wallpapers as a crisp 1920x1080 JPEG byte array ready to push to the TV via ADB.
     */
    fun renderToJpegBytes(context: Context, item: WallpaperItem, width: Int = 1920, height: Int = 1080): ByteArray {
        if (item.drawableRes != null) {
            val bmp = BitmapFactory.decodeResource(context.resources, item.drawableRes)
            if (bmp != null) {
                val out = ByteArrayOutputStream()
                bmp.compress(Bitmap.CompressFormat.JPEG, 90, out)
                return out.toByteArray()
            }
        }

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Base vertical gradient
        paint.shader = LinearGradient(
            0f, 0f, width.toFloat(), height.toFloat(),
            intArrayOf(item.colorA.toArgb(), item.colorB.copy(alpha = 0.7f).toArgb(), item.colorA.toArgb()),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        paint.shader = null

        when (item.pattern) {
            WallpaperPattern.CARTOON_CLOUDS -> {
                paint.color = item.colorC.copy(alpha = 0.85f).toArgb()
                val clouds = listOf(
                    Triple(0.18f, 0.32f, 110f), Triple(0.26f, 0.28f, 145f), Triple(0.35f, 0.33f, 105f),
                    Triple(0.68f, 0.24f, 120f), Triple(0.77f, 0.20f, 160f), Triple(0.86f, 0.26f, 115f)
                )
                clouds.forEach { (fx, fy, r) ->
                    canvas.drawCircle(width * fx, height * fy, r, paint)
                }
                paint.color = item.colorB.copy(alpha = 0.5f).toArgb()
                canvas.drawCircle(width * 0.5f, height * 1.15f, height * 0.65f, paint)
            }
            WallpaperPattern.CARTOON_HILLS -> {
                val p1 = Path().apply {
                    moveTo(0f, height * 0.68f)
                    quadTo(width * 0.28f, height * 0.42f, width * 0.58f, height * 0.66f)
                    quadTo(width * 0.82f, height * 0.82f, width.toFloat(), height * 0.56f)
                    lineTo(width.toFloat(), height.toFloat())
                    lineTo(0f, height.toFloat())
                    close()
                }
                paint.color = item.colorB.toArgb()
                canvas.drawPath(p1, paint)

                val p2 = Path().apply {
                    moveTo(0f, height * 0.82f)
                    quadTo(width * 0.35f, height * 0.60f, width * 0.72f, height * 0.78f)
                    quadTo(width * 0.9f, height * 0.86f, width.toFloat(), height * 0.74f)
                    lineTo(width.toFloat(), height.toFloat())
                    lineTo(0f, height.toFloat())
                    close()
                }
                paint.color = item.colorC.copy(alpha = 0.85f).toArgb()
                canvas.drawPath(p2, paint)

                // Sun
                paint.color = item.colorC.toArgb()
                canvas.drawCircle(width * 0.78f, height * 0.25f, 115f, paint)
            }
            WallpaperPattern.COMIC_HALFTONE -> {
                paint.color = item.colorC.copy(alpha = 0.26f).toArgb()
                val step = 64f
                var y = 32f
                while (y < height) {
                    var x = 32f
                    while (x < width) {
                        val radius = 10f + (1f - y / height) * 14f
                        canvas.drawCircle(x, y, radius, paint)
                        x += step
                    }
                    y += step
                }
                paint.shader = RadialGradient(
                    width * 0.5f, height * 0.45f, width * 0.45f,
                    item.colorB.copy(alpha = 0.75f).toArgb(), Color.Transparent.toArgb(),
                    Shader.TileMode.CLAMP
                )
                canvas.drawCircle(width * 0.5f, height * 0.45f, width * 0.45f, paint)
            }
            WallpaperPattern.SYNTHWAVE_GRID -> {
                paint.shader = RadialGradient(
                    width * 0.5f, height * 0.45f, 260f,
                    item.colorC.toArgb(), item.colorB.toArgb(), Shader.TileMode.CLAMP
                )
                canvas.drawCircle(width * 0.5f, height * 0.45f, 250f, paint)
                paint.shader = null
                paint.color = item.colorC.copy(alpha = 0.65f).toArgb()
                paint.strokeWidth = 4f
                val horizonY = height * 0.58f
                for (i in 0..8) {
                    val yPos = horizonY + (i * i) * 7.5f
                    canvas.drawLine(0f, yPos, width.toFloat(), yPos, paint)
                }
                for (i in -8..8) {
                    canvas.drawLine(width * 0.5f + i * 75f, horizonY, width * 0.5f + i * 260f, height.toFloat(), paint)
                }
            }
            WallpaperPattern.COSMIC_PLANETS -> {
                paint.color = Color.White.copy(alpha = 0.75f).toArgb()
                for (i in 0 until 75) {
                    val sx = ((i * 197) % width).toFloat()
                    val sy = ((i * 113) % height).toFloat()
                    canvas.drawCircle(sx, sy, (i % 4 + 2).toFloat(), paint)
                }
                paint.shader = RadialGradient(
                    width * 0.65f, height * 0.38f, 220f,
                    item.colorC.toArgb(), item.colorB.toArgb(), Shader.TileMode.CLAMP
                )
                canvas.drawCircle(width * 0.65f, height * 0.38f, 190f, paint)
            }
            else -> {
                paint.shader = RadialGradient(
                    width * 0.3f, height * 0.35f, width * 0.5f,
                    item.colorB.copy(alpha = 0.65f).toArgb(), Color.Transparent.toArgb(),
                    Shader.TileMode.CLAMP
                )
                canvas.drawCircle(width * 0.3f, height * 0.35f, width * 0.5f, paint)
                paint.shader = RadialGradient(
                    width * 0.75f, height * 0.65f, width * 0.45f,
                    item.colorC.copy(alpha = 0.55f).toArgb(), Color.Transparent.toArgb(),
                    Shader.TileMode.CLAMP
                )
                canvas.drawCircle(width * 0.75f, height * 0.65f, width * 0.45f, paint)
            }
        }

        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
        bitmap.recycle()
        return out.toByteArray()
    }
}

@Composable
fun WallpaperBackdrop(
    wallpaper: WallpaperItem,
    modifier: Modifier = Modifier
) {
    if (wallpaper.drawableRes != null) {
        Image(
            painter = painterResource(id = wallpaper.drawableRes),
            contentDescription = wallpaper.name,
            contentScale = ContentScale.Crop,
            modifier = modifier.fillMaxSize()
        )
    } else {
        Canvas(modifier = modifier.fillMaxSize()) {
            drawProceduralWallpaper(wallpaper)
        }
    }
}

private fun DrawScope.drawProceduralWallpaper(item: WallpaperItem) {
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(item.colorA, item.colorB.copy(alpha = 0.55f), item.colorA),
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        )
    )

    when (item.pattern) {
        WallpaperPattern.CARTOON_CLOUDS -> {
            val cColor = item.colorC.copy(alpha = 0.85f)
            drawCircle(cColor, size.minDimension * 0.16f, Offset(size.width * 0.20f, size.height * 0.34f))
            drawCircle(cColor, size.minDimension * 0.21f, Offset(size.width * 0.29f, size.height * 0.28f))
            drawCircle(cColor, size.minDimension * 0.15f, Offset(size.width * 0.39f, size.height * 0.34f))

            drawCircle(cColor, size.minDimension * 0.17f, Offset(size.width * 0.68f, size.height * 0.26f))
            drawCircle(cColor, size.minDimension * 0.23f, Offset(size.width * 0.78f, size.height * 0.22f))
            drawCircle(cColor, size.minDimension * 0.15f, Offset(size.width * 0.87f, size.height * 0.28f))

            drawCircle(
                color = item.colorB.copy(alpha = 0.45f),
                radius = size.width * 0.55f,
                center = Offset(size.width * 0.5f, size.height * 1.15f)
            )
        }
        WallpaperPattern.CARTOON_HILLS -> {
            drawCircle(item.colorC, size.minDimension * 0.16f, Offset(size.width * 0.78f, size.height * 0.26f))
            val hill1 = androidx.compose.ui.graphics.Path().apply {
                moveTo(0f, size.height * 0.70f)
                quadraticTo(size.width * 0.30f, size.height * 0.42f, size.width * 0.62f, size.height * 0.68f)
                quadraticTo(size.width * 0.85f, size.height * 0.84f, size.width, size.height * 0.58f)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(hill1, color = item.colorB)
            val hill2 = androidx.compose.ui.graphics.Path().apply {
                moveTo(0f, size.height * 0.84f)
                quadraticTo(size.width * 0.38f, size.height * 0.60f, size.width * 0.74f, size.height * 0.80f)
                lineTo(size.width, size.height * 0.72f)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(hill2, color = item.colorC.copy(alpha = 0.88f))
        }
        WallpaperPattern.COMIC_HALFTONE -> {
            val cols = 14
            val rows = 8
            val dx = size.width / cols
            val dy = size.height / rows
            for (r in 0..rows) {
                for (c in 0..cols) {
                    val rad = (size.minDimension * 0.016f) * (1.25f - r.toFloat() / rows)
                    drawCircle(
                        color = item.colorC.copy(alpha = 0.25f),
                        radius = rad.coerceAtLeast(1.5f),
                        center = Offset(c * dx + dx * 0.5f, r * dy + dy * 0.5f)
                    )
                }
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(item.colorB.copy(alpha = 0.7f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.45f),
                    radius = size.minDimension * 0.65f
                )
            )
        }
        WallpaperPattern.SYNTHWAVE_GRID -> {
            drawCircle(
                brush = Brush.verticalGradient(listOf(item.colorC, item.colorB)),
                radius = size.minDimension * 0.26f,
                center = Offset(size.width * 0.5f, size.height * 0.44f)
            )
            val horizon = size.height * 0.58f
            for (i in 0..6) {
                val y = horizon + (i * i) * (size.height * 0.012f)
                drawLine(item.colorC.copy(alpha = 0.55f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1.6f)
            }
            for (i in -6..6) {
                drawLine(
                    item.colorB.copy(alpha = 0.55f),
                    Offset(size.width * 0.5f + i * size.width * 0.06f, horizon),
                    Offset(size.width * 0.5f + i * size.width * 0.22f, size.height),
                    strokeWidth = 1.5f
                )
            }
        }
        WallpaperPattern.COSMIC_PLANETS -> {
            for (i in 0..34) {
                val px = ((i * 73) % 100) / 100f * size.width
                val py = ((i * 41) % 100) / 100f * size.height
                drawCircle(Color.White.copy(alpha = 0.65f), radius = (i % 3 + 1.2f), center = Offset(px, py))
            }
            drawCircle(
                brush = Brush.linearGradient(listOf(item.colorC, item.colorB)),
                radius = size.minDimension * 0.24f,
                center = Offset(size.width * 0.68f, size.height * 0.36f)
            )
            drawCircle(
                color = item.colorB.copy(alpha = 0.35f),
                radius = size.minDimension * 0.11f,
                center = Offset(size.width * 0.24f, size.height * 0.68f)
            )
        }
        WallpaperPattern.SAKURA_PETALS -> {
            for (i in 0..22) {
                val angle = i * 0.7f
                val px = ((i * 59) % 100) / 100f * size.width
                val py = ((i * 37) % 100) / 100f * size.height
                drawCircle(
                    color = item.colorC.copy(alpha = 0.55f),
                    radius = size.minDimension * 0.025f,
                    center = Offset(px + cos(angle) * 6f, py + sin(angle) * 6f)
                )
            }
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(item.colorB.copy(alpha = 0.55f), Color.Transparent),
                    center = Offset(size.width * 0.75f, size.height * 0.3f),
                    radius = size.minDimension * 0.6f
                )
            )
        }
        else -> {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(item.colorB.copy(alpha = 0.62f), Color.Transparent),
                    center = Offset(size.width * 0.28f, size.height * 0.32f),
                    radius = size.width * 0.55f
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(item.colorC.copy(alpha = 0.50f), Color.Transparent),
                    center = Offset(size.width * 0.76f, size.height * 0.72f),
                    radius = size.width * 0.48f
                )
            )
        }
    }
}
