package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.data.model.TvLauncherStyle

enum class LauncherLayoutKind {
    HERO_DOCK,
    PROJECTIVY_ROWS,
    SIX_COLUMNS,
    BIG_CARDS,
    BIG_SHELF,
    APP_STRIP,
    APP_GRID,
    SIDEBAR_RAIL,
    DASHBOARD_TELEMETRY,
    QUICK_FIND,
    PHOTO_FRAME,
    FOCUS_ZEN
}

@Immutable
data class TvLauncherLook(
    val id: String,
    val name: String,
    val category: String,
    val tagline: String,
    val layoutKind: LauncherLayoutKind,
    val fallbackStyle: TvLauncherStyle,
    val accent: Color,
    val bgTop: Color,
    val bgBottom: Color,
    val cardColor: Color,
    val isFrostedGlass: Boolean = false,
    val isPureOled: Boolean = false,
    val showWeatherCard: Boolean = false,
    val showSearchPill: Boolean = false,
    val wallpaperId: String = "aurora_horizon"
)

/**
 * 29 unlocked TV Launcher Looks inspired by Apple TV, Projectivy, ClearTV & TVCleanzer.
 * Apple TV Hero and Projectivy Clean are featured first per user preference.
 */
object LauncherLookCatalog {

    val CATEGORIES: List<String> = listOf(
        "All",
        "Flagship",
        "Cinema",
        "Minimal",
        "Scenic",
        "Grid & Rows",
        "Widgets"
    )

    val ALL_LOOKS: List<TvLauncherLook> = listOf(
        // --- CLEAN YOUR TV GLASS & ANIMATED SIGNATURE LOOKS FIRST ---
        TvLauncherLook(
            id = "glass_dynamic",
            name = "Glass Dynamic",
            category = "Flagship",
            tagline = "App-reactive ambient glow + liquid frosted glass 4-card dock",
            layoutKind = LauncherLayoutKind.HERO_DOCK,
            fallbackStyle = TvLauncherStyle.APPLE_TV_HERO,
            accent = Color(0xFF38BDF8),
            bgTop = Color(0xFF1A1024),
            bgBottom = Color(0xFF05070B),
            cardColor = Color(0xCC111622),
            isFrostedGlass = true,
            wallpaperId = "aurora_horizon"
        ),
        TvLauncherLook(
            id = "aurora_look",
            name = "Glass Aurora",
            category = "Flagship",
            tagline = "Aurora cyan-violet mist with frosted 4-card full-bleed dock",
            layoutKind = LauncherLayoutKind.HERO_DOCK,
            fallbackStyle = TvLauncherStyle.APPLE_TV_HERO,
            accent = Color(0xFF10E89B),
            bgTop = Color(0xFF0A3230),
            bgBottom = Color(0xFF05070B),
            cardColor = Color(0xCC0E2226),
            isFrostedGlass = true,
            wallpaperId = "aurora_horizon"
        ),
        TvLauncherLook(
            id = "cinema_lounge",
            name = "OLED Cinema",
            category = "Flagship",
            tagline = "Deep crimson spotlight with spacious 4-card cinema dock",
            layoutKind = LauncherLayoutKind.HERO_DOCK,
            fallbackStyle = TvLauncherStyle.APPLE_TV_HERO,
            accent = Color(0xFFFF4D6D),
            bgTop = Color(0xFF3E0B17),
            bgBottom = Color(0xFF070507),
            cardColor = Color(0xDD1D0D13),
            wallpaperId = "crimson_velvet"
        ),
        TvLauncherLook(
            id = "nature_calm",
            name = "Nature Calm",
            category = "Flagship",
            tagline = "Serene emerald misty forest light with gentle glass cards",
            layoutKind = LauncherLayoutKind.HERO_DOCK,
            fallbackStyle = TvLauncherStyle.APPLE_TV_HERO,
            accent = Color(0xFF34D399),
            bgTop = Color(0xFF0D2E25),
            bgBottom = Color(0xFF050B09),
            cardColor = Color(0xB80E221D),
            isFrostedGlass = true,
            wallpaperId = "forest_canopy"
        ),
        TvLauncherLook(
            id = "frosted_glass",
            name = "Glass",
            category = "Flagship",
            tagline = "Emerald-jade frosted glass glow with luminous dock",
            layoutKind = LauncherLayoutKind.HERO_DOCK,
            fallbackStyle = TvLauncherStyle.APPLE_TV_HERO,
            accent = Color(0xFF34D399),
            bgTop = Color(0xFF0E3E3B),
            bgBottom = Color(0xFF05090C),
            cardColor = Color(0x99132E2D),
            isFrostedGlass = true,
            wallpaperId = "glass_prism"
        ),
        TvLauncherLook(
            id = "scenery_vista",
            name = "Scenes",
            category = "Flagship",
            tagline = "Twilight mountain silhouette canvas with clean 4-card dock",
            layoutKind = LauncherLayoutKind.HERO_DOCK,
            fallbackStyle = TvLauncherStyle.APPLE_TV_HERO,
            accent = Color(0xFFFB923C),
            bgTop = Color(0xFF312244),
            bgBottom = Color(0xFF080A10),
            cardColor = Color(0xB8171324),
            isFrostedGlass = true,
            wallpaperId = "emerald_peaks"
        ),
        TvLauncherLook(
            id = "apple_tv_hero",
            name = "Apple TV Dock",
            category = "Flagship",
            tagline = "Edge-to-edge cinema hero with floating top dock",
            layoutKind = LauncherLayoutKind.HERO_DOCK,
            fallbackStyle = TvLauncherStyle.APPLE_TV_HERO,
            accent = Color(0xFFFFA726),
            bgTop = Color(0xFF10203A),
            bgBottom = Color(0xFF07090F),
            cardColor = Color(0xCC162033),
            isFrostedGlass = true,
            wallpaperId = "aurora_horizon"
        ),
        TvLauncherLook(
            id = "cartoon_pop_look",
            name = "Cartoon Pop",
            category = "Flagship",
            tagline = "Playful candy-violet & coral glow with bouncy oversized focus",
            layoutKind = LauncherLayoutKind.HERO_DOCK,
            fallbackStyle = TvLauncherStyle.APPLE_TV_HERO,
            accent = Color(0xFFFF6B9D),
            bgTop = Color(0xFF3B1554),
            bgBottom = Color(0xFF10071B),
            cardColor = Color(0xCC28123D),
            isFrostedGlass = true,
            wallpaperId = "pastel_clouds"
        ),
        TvLauncherLook(
            id = "daylight_glass",
            name = "Daylight",
            category = "Minimal",
            tagline = "Bright frost-sky airy glass mode for sunny living rooms",
            layoutKind = LauncherLayoutKind.HERO_DOCK,
            fallbackStyle = TvLauncherStyle.APPLE_TV_HERO,
            accent = Color(0xFF0EA5E9),
            bgTop = Color(0xFF2B4C7E),
            bgBottom = Color(0xFF0F1B2E),
            cardColor = Color(0xB81E314E),
            isFrostedGlass = true,
            wallpaperId = "arctic_mist"
        ),
        TvLauncherLook(
            id = "projectivy_clean",
            name = "Projectivy",
            category = "Flagship",
            tagline = "Clean categorized horizontal rows with zero clutter",
            layoutKind = LauncherLayoutKind.PROJECTIVY_ROWS,
            fallbackStyle = TvLauncherStyle.SIDEBAR_RAIL,
            accent = Color(0xFF38BDF8),
            bgTop = Color(0xFF0D1422),
            bgBottom = Color(0xFF06090F),
            cardColor = Color(0xDD151E2E),
            wallpaperId = "obsidian_wave"
        ),
        TvLauncherLook(
            id = "midnight_pro",
            name = "Midnight",
            category = "Minimal",
            tagline = "Deep sapphire night deck with crisp clock header",
            layoutKind = LauncherLayoutKind.APP_GRID,
            fallbackStyle = TvLauncherStyle.MINIMALIST_GRID,
            accent = Color(0xFF60A5FA),
            bgTop = Color(0xFF0B132B),
            bgBottom = Color(0xFF050811),
            cardColor = Color(0xDD121B33),
            wallpaperId = "midnight_cobalt"
        ),
        TvLauncherLook(
            id = "oled_black",
            name = "OLED Black",
            category = "Minimal",
            tagline = "True #000000 zero-glow mode for max speed & contrast",
            layoutKind = LauncherLayoutKind.APP_GRID,
            fallbackStyle = TvLauncherStyle.MINIMALIST_GRID,
            accent = Color(0xFFFFA726),
            bgTop = Color(0xFF000000),
            bgBottom = Color(0xFF000000),
            cardColor = Color(0xFF101218),
            isPureOled = true,
            wallpaperId = "oled_void"
        ),
        TvLauncherLook(
            id = "forecast_weather",
            name = "Forecast",
            category = "Widgets",
            tagline = "Ambient weather & clock hero card above app dock",
            layoutKind = LauncherLayoutKind.DASHBOARD_TELEMETRY,
            fallbackStyle = TvLauncherStyle.APPLE_TV_HERO,
            accent = Color(0xFF38BDF8),
            bgTop = Color(0xFF123052),
            bgBottom = Color(0xFF091322),
            cardColor = Color(0xCC13263E),
            isFrostedGlass = true,
            showWeatherCard = true,
            wallpaperId = "arctic_mist"
        ),
        TvLauncherLook(
            id = "quick_find",
            name = "Quick Find",
            category = "Widgets",
            tagline = "Instant app search bar pinned above compact tiles",
            layoutKind = LauncherLayoutKind.QUICK_FIND,
            fallbackStyle = TvLauncherStyle.MINIMALIST_GRID,
            accent = Color(0xFFFFD54F),
            bgTop = Color(0xFF151923),
            bgBottom = Color(0xFF0A0D12),
            cardColor = Color(0xDD1B2130),
            showSearchPill = true,
            wallpaperId = "graphite_grid"
        ),
        TvLauncherLook(
            id = "dussehra_festive",
            name = "Dussehra",
            category = "Scenic",
            tagline = "Warm golden festive glow with celebratory amber dock",
            layoutKind = LauncherLayoutKind.HERO_DOCK,
            fallbackStyle = TvLauncherStyle.APPLE_TV_HERO,
            accent = Color(0xFFFFB703),
            bgTop = Color(0xFF431E08),
            bgBottom = Color(0xFF120804),
            cardColor = Color(0xCC2A150A),
            wallpaperId = "golden_horizon"
        ),
        TvLauncherLook(
            id = "nordic_autumn",
            name = "Nordic Autumn",
            category = "Scenic",
            tagline = "Cozy copper & pine dusk palette with warm app rows",
            layoutKind = LauncherLayoutKind.PROJECTIVY_ROWS,
            fallbackStyle = TvLauncherStyle.SIDEBAR_RAIL,
            accent = Color(0xFFFB923C),
            bgTop = Color(0xFF3A1D12),
            bgBottom = Color(0xFF100A09),
            cardColor = Color(0xCC241510),
            wallpaperId = "amber_dunes"
        ),
        TvLauncherLook(
            id = "six_columns",
            name = "Six Columns",
            category = "Grid & Rows",
            tagline = "High-density 6-column power-user launcher grid",
            layoutKind = LauncherLayoutKind.SIX_COLUMNS,
            fallbackStyle = TvLauncherStyle.MINIMALIST_GRID,
            accent = Color(0xFF22D3EE),
            bgTop = Color(0xFF101826),
            bgBottom = Color(0xFF080C14),
            cardColor = Color(0xDD172235),
            wallpaperId = "obsidian_wave"
        ),
        TvLauncherLook(
            id = "sunset_glow",
            name = "Sunset",
            category = "Scenic",
            tagline = "Coral-violet twilight horizon with glowing focus rings",
            layoutKind = LauncherLayoutKind.HERO_DOCK,
            fallbackStyle = TvLauncherStyle.APPLE_TV_HERO,
            accent = Color(0xFFFB7185),
            bgTop = Color(0xFF4C1633),
            bgBottom = Color(0xFF150817),
            cardColor = Color(0xCC2B1225),
            wallpaperId = "sunset_coral"
        ),
        TvLauncherLook(
            id = "ocean_deep",
            name = "Ocean",
            category = "Scenic",
            tagline = "Deep sea cyan currents with crisp white typography",
            layoutKind = LauncherLayoutKind.BIG_SHELF,
            fallbackStyle = TvLauncherStyle.APPLE_TV_HERO,
            accent = Color(0xFF00D4FF),
            bgTop = Color(0xFF062C43),
            bgBottom = Color(0xFF040D17),
            cardColor = Color(0xCC0A2233),
            wallpaperId = "deep_ocean"
        ),
        TvLauncherLook(
            id = "deep_forest",
            name = "Deep Forest",
            category = "Scenic",
            tagline = "Calm pine canopy tones for glare-free evening viewing",
            layoutKind = LauncherLayoutKind.PROJECTIVY_ROWS,
            fallbackStyle = TvLauncherStyle.SIDEBAR_RAIL,
            accent = Color(0xFF4ADE80),
            bgTop = Color(0xFF0C2B1A),
            bgBottom = Color(0xFF06110B),
            cardColor = Color(0xCC11261B),
            wallpaperId = "forest_canopy"
        ),
        TvLauncherLook(
            id = "pastel_dream",
            name = "Pastel",
            category = "Scenic",
            tagline = "Soft lavender & peach playful tiles for family rooms",
            layoutKind = LauncherLayoutKind.BIG_CARDS,
            fallbackStyle = TvLauncherStyle.APPLE_TV_HERO,
            accent = Color(0xFFF9A8D4),
            bgTop = Color(0xFF2C1B3D),
            bgBottom = Color(0xFF130D1E),
            cardColor = Color(0xCC291D3A),
            wallpaperId = "pastel_clouds"
        ),
        TvLauncherLook(
            id = "minimal_grey",
            name = "Minimal Grey",
            category = "Minimal",
            tagline = "Architectural matte graphite with ultra-clean grid",
            layoutKind = LauncherLayoutKind.APP_GRID,
            fallbackStyle = TvLauncherStyle.MINIMALIST_GRID,
            accent = Color(0xFFE2E8F0),
            bgTop = Color(0xFF1C2029),
            bgBottom = Color(0xFF10131A),
            cardColor = Color(0xDD252B36),
            wallpaperId = "graphite_grid"
        ),
        TvLauncherLook(
            id = "app_strip",
            name = "App Strip",
            category = "Grid & Rows",
            tagline = "Single sleek bottom app strip leaving 80% wallpaper open",
            layoutKind = LauncherLayoutKind.APP_STRIP,
            fallbackStyle = TvLauncherStyle.FOCUS_MODE,
            accent = Color(0xFFFFA726),
            bgTop = Color(0xFF182236),
            bgBottom = Color(0xFF090D16),
            cardColor = Color(0xCC141B29),
            isFrostedGlass = true,
            wallpaperId = "aurora_horizon"
        ),
        TvLauncherLook(
            id = "app_grid_pro",
            name = "App Grid",
            category = "Grid & Rows",
            tagline = "Balanced 4-column tile grid with instant D-Pad focus",
            layoutKind = LauncherLayoutKind.APP_GRID,
            fallbackStyle = TvLauncherStyle.MINIMALIST_GRID,
            accent = Color(0xFF10E89B),
            bgTop = Color(0xFF0C1418),
            bgBottom = Color(0xFF06090C),
            cardColor = Color(0xDD132026),
            wallpaperId = "obsidian_wave"
        ),
        TvLauncherLook(
            id = "big_cards",
            name = "Big Cards",
            category = "Cinema",
            tagline = "Oversized 16:9 poster cards easy to read across the room",
            layoutKind = LauncherLayoutKind.BIG_CARDS,
            fallbackStyle = TvLauncherStyle.APPLE_TV_HERO,
            accent = Color(0xFFF59E0B),
            bgTop = Color(0xFF21170B),
            bgBottom = Color(0xFF0A0805),
            cardColor = Color(0xDD1F1810),
            wallpaperId = "golden_horizon"
        ),
        TvLauncherLook(
            id = "dashboard_telemetry",
            name = "Dashboard",
            category = "Widgets",
            tagline = "Live clock, RAM health, Wi-Fi & HDMI deck above apps",
            layoutKind = LauncherLayoutKind.DASHBOARD_TELEMETRY,
            fallbackStyle = TvLauncherStyle.APPLE_TV_HERO,
            accent = Color(0xFF00E5FF),
            bgTop = Color(0xFF0A1B2E),
            bgBottom = Color(0xFF050A12),
            cardColor = Color(0xDD102136),
            showWeatherCard = true,
            wallpaperId = "cyber_grid"
        ),
        TvLauncherLook(
            id = "big_shelf",
            name = "Big Shelf",
            category = "Cinema",
            tagline = "Featured hero spotlight + bold streaming shelf below",
            layoutKind = LauncherLayoutKind.BIG_SHELF,
            fallbackStyle = TvLauncherStyle.APPLE_TV_HERO,
            accent = Color(0xFFA78BFA),
            bgTop = Color(0xFF1F1238),
            bgBottom = Color(0xFF0A0714),
            cardColor = Color(0xCC1E1633),
            wallpaperId = "nebula_violet"
        ),
        TvLauncherLook(
            id = "theme_rows",
            name = "Theme Rows",
            category = "Grid & Rows",
            tagline = "Auto-grouped Streaming, Games & Tools rows on TV",
            layoutKind = LauncherLayoutKind.PROJECTIVY_ROWS,
            fallbackStyle = TvLauncherStyle.SIDEBAR_RAIL,
            accent = Color(0xFF2DD4BF),
            bgTop = Color(0xFF0B2528),
            bgBottom = Color(0xFF060E12),
            cardColor = Color(0xDD11282C),
            wallpaperId = "deep_ocean"
        ),
        TvLauncherLook(
            id = "arena_gaming",
            name = "Arena",
            category = "Cinema",
            tagline = "Bold console-style gaming bay with HDMI quick switch",
            layoutKind = LauncherLayoutKind.SIDEBAR_RAIL,
            fallbackStyle = TvLauncherStyle.SIDEBAR_RAIL,
            accent = Color(0xFFEF4444),
            bgTop = Color(0xFF2B0B10),
            bgBottom = Color(0xFF090507),
            cardColor = Color(0xDD1F1015),
            wallpaperId = "crimson_velvet"
        ),
        TvLauncherLook(
            id = "photo_frame",
            name = "Photo Frame",
            category = "Widgets",
            tagline = "Gallery slideshow ambient look with discreet dock",
            layoutKind = LauncherLayoutKind.PHOTO_FRAME,
            fallbackStyle = TvLauncherStyle.FOCUS_MODE,
            accent = Color(0xFFFDE047),
            bgTop = Color(0xFF1F242D),
            bgBottom = Color(0xFF0B0E14),
            cardColor = Color(0x99121620),
            isFrostedGlass = true,
            wallpaperId = "golden_horizon"
        ),
        TvLauncherLook(
            id = "tonal_studio",
            name = "Tonal",
            category = "Minimal",
            tagline = "Soft Material tonal layers with zero visual noise",
            layoutKind = LauncherLayoutKind.BIG_CARDS,
            fallbackStyle = TvLauncherStyle.MINIMALIST_GRID,
            accent = Color(0xFFC4B5FD),
            bgTop = Color(0xFF1A162B),
            bgBottom = Color(0xFF0D0B16),
            cardColor = Color(0xDD25203B),
            wallpaperId = "nebula_violet"
        ),
        TvLauncherLook(
            id = "zen_calm",
            name = "Zen",
            category = "Minimal",
            tagline = "Ultra-calm 5-app focus row with oversized clock",
            layoutKind = LauncherLayoutKind.FOCUS_ZEN,
            fallbackStyle = TvLauncherStyle.FOCUS_MODE,
            accent = Color(0xFF86EFAC),
            bgTop = Color(0xFF0F211B),
            bgBottom = Color(0xFF060E0B),
            cardColor = Color(0xB812241E),
            isFrostedGlass = true,
            wallpaperId = "forest_canopy"
        ),
        TvLauncherLook(
            id = "retro_neon",
            name = "Retro Neon",
            category = "Cinema",
            tagline = "80s Synthwave magenta & cyan neon arcade launcher",
            layoutKind = LauncherLayoutKind.HERO_DOCK,
            fallbackStyle = TvLauncherStyle.APPLE_TV_HERO,
            accent = Color(0xFFFF2E93),
            bgTop = Color(0xFF280B3B),
            bgBottom = Color(0xFF0B0414),
            cardColor = Color(0xCC230E36),
            wallpaperId = "synthwave_grid"
        )
    )

    fun byId(id: String): TvLauncherLook {
        return ALL_LOOKS.firstOrNull { it.id.equals(id, ignoreCase = true) }
            ?: ALL_LOOKS.first()
    }

    fun findBestMatch(query: String): TvLauncherLook {
        val q = query.trim().lowercase()
        when {
            "dynamic" in q -> return byId("glass_dynamic")
            "nature" in q || "calm" in q -> return byId("nature_calm")
            "cartoon" in q || "pop" in q -> return byId("cartoon_pop_look")
            "daylight" in q || "light" in q -> return byId("daylight_glass")
            "classic" in q || "cinema" in q || "oled cinema" in q -> return byId("cinema_lounge")
            "glass aurora" in q || "aurora" in q -> return byId("aurora_look")
            "glass" in q || "frosted" in q -> return byId("frosted_glass")
            "scene" in q || "scenery" in q || "mountain" in q -> return byId("scenery_vista")
            "minimal grid" in q -> return byId("app_grid_pro")
        }
        return ALL_LOOKS.firstOrNull { it.id == q || it.name.lowercase() == q }
            ?: ALL_LOOKS.firstOrNull { it.name.lowercase().contains(q) || it.tagline.lowercase().contains(q) }
            ?: ALL_LOOKS.first()
    }
}
