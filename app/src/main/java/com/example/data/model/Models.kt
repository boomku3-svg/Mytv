package com.example.data.model

import androidx.compose.runtime.Immutable

enum class TvBrand(
    val id: String,
    val displayName: String,
    val shortName: String,
    val isPriority: Boolean = false
) {
    GOOGLE_TV("google_tv", "Google TV / Chromecast", "Google TV", true),
    SONY_BRAVIA("sony", "Sony Bravia", "Sony", true),
    TCL("tcl", "TCL Android / Google TV", "TCL", true),
    XIAOMI("xiaomi", "Xiaomi / Mi TV", "Xiaomi"),
    HISENSE("hisense", "Hisense Android TV", "Hisense"),
    PHILIPS("philips", "Philips Android TV", "Philips"),
    NVIDIA_SHIELD("shield", "NVIDIA Shield TV", "Shield"),
    AMAZON_FIRE("fire_tv", "Amazon Fire TV", "Fire TV");

    companion object {
        fun fromId(id: String): TvBrand = entries.firstOrNull { it.id == id } ?: GOOGLE_TV
    }
}

enum class DebloatCategory(
    val id: String,
    val title: String,
    val subtitle: String,
    val defaultEnabled: Boolean
) {
    SPONSORED_ADS(
        id = "ads",
        title = "Sponsored Ads & Recommendations",
        subtitle = "Home screen content promos, sponsored rows, and ad engines",
        defaultEnabled = true
    ),
    TELEMETRY(
        id = "telemetry",
        title = "Telemetry & Tracking",
        subtitle = "OEM usage diagnostics, analytics daemons, and crash loggers",
        defaultEnabled = true
    ),
    PRELOADED_BLOAT(
        id = "bloat",
        title = "Preloaded Bloatware",
        subtitle = "Unused OEM stores, regional trial apps, and screensaver promos",
        defaultEnabled = true
    ),
    OPTIONAL_SYSTEM(
        id = "optional",
        title = "Optional System Toggles",
        subtitle = "Voice assistant, built-in Cast receiver, and OTA updater",
        defaultEnabled = false
    )
}

@Immutable
data class DebloatPackageRule(
    val packageName: String,
    val displayName: String,
    val description: String,
    val category: DebloatCategory,
    val brands: Set<TvBrand>,
    val estimatedRamMb: Int,
    val isWifiSetupTrap: Boolean = false,
    val isStockLauncher: Boolean = false
)

enum class AppThemeAccent(
    val id: String,
    val label: String,
    val subtitle: String
) {
    ELECTRIC_CYAN("cyan", "Electric Cyan", "Luminous OLED cyan & aqua"),
    AURORA_EMERALD("emerald", "Aurora Emerald", "Northern lights green & sky"),
    CINEMA_CRIMSON("crimson", "Cinema Crimson", "Theater ruby & warm coral"),
    SOLAR_AMBER("amber", "Solar Amber", "Golden OLED amber & copper"),
    ROYAL_VIOLET("violet", "Royal Violet", "Deep amethyst & magenta glow");

    companion object {
        fun fromId(id: String): AppThemeAccent = entries.firstOrNull { it.id == id } ?: ELECTRIC_CYAN
    }
}

enum class SurfaceMode(
    val id: String,
    val label: String
) {
    OLED_MIDNIGHT("oled", "OLED Midnight"),
    DAYLIGHT("light", "Clean Daylight"),
    DYNAMIC_MATERIAL_YOU("dynamic", "Material You");

    companion object {
        fun fromId(id: String): SurfaceMode = entries.firstOrNull { it.id == id } ?: OLED_MIDNIGHT
    }
}

enum class TvLauncherStyle(
    val id: String,
    val label: String,
    val description: String
) {
    APPLE_TV_HERO(
        id = "hero",
        label = "Apple TV Hero",
        description = "Edge-to-edge wallpaper hero banner with floating translucent dock"
    ),
    MINIMALIST_GRID(
        id = "grid",
        label = "Minimalist Grid",
        description = "Pure OLED dark app grid with zero banners or distractions"
    ),
    FOCUS_MODE(
        id = "focus",
        label = "Focus Mode",
        description = "Single calm row of 4–7 pinned favorite apps"
    );

    companion object {
        fun fromId(id: String): TvLauncherStyle = entries.firstOrNull { it.id == id } ?: APPLE_TV_HERO
    }
}

enum class TvWallpaperPreset(
    val id: String,
    val label: String
) {
    AURORA("aurora", "Aurora Horizon"),
    GLASS("glass", "Obsidian Glass"),
    MIDNIGHT("midnight", "Midnight Horizon"),
    CUSTOM_PHOTO("custom", "Custom Photo");

    companion object {
        fun fromId(id: String): TvWallpaperPreset = entries.firstOrNull { it.id == id } ?: AURORA
    }
}

enum class BootTarget(
    val id: String,
    val label: String,
    val adbActionHint: String
) {
    MY_TV_HOME("home", "My TV Clean Home", "Opens My TV 60fps launcher on power-on"),
    HDMI_1("hdmi1", "Boot to HDMI 1", "Jumps directly to HDMI 1 input source"),
    LIVE_TV("live_tv", "Boot to Live TV", "Launches TV tuner / Live Channels on boot");

    companion object {
        fun fromId(id: String): BootTarget = entries.firstOrNull { it.id == id } ?: MY_TV_HOME
    }
}

@Immutable
data class ThemeAndLauncherConfig(
    val accent: AppThemeAccent = AppThemeAccent.ELECTRIC_CYAN,
    val surfaceMode: SurfaceMode = SurfaceMode.OLED_MIDNIGHT,
    val tvLauncherStyle: TvLauncherStyle = TvLauncherStyle.APPLE_TV_HERO,
    val wallpaperPreset: TvWallpaperPreset = TvWallpaperPreset.AURORA,
    val customWallpaperPath: String = "",
    val dockCount: Int = 6,
    val pinnedPackages: List<String> = emptyList(),
    val hiddenPackages: List<String> = emptyList(),
    val bootTarget: BootTarget = BootTarget.MY_TV_HOME,
    val homeKeyInterceptorEnabled: Boolean = false
)

@Immutable
data class DiscoveredTv(
    val ipAddress: String,
    val port: Int = 5555,
    val name: String,
    val discoverySource: String,
    val isTls: Boolean = false
)

@Immutable
data class InstalledTvApp(
    val packageName: String,
    val label: String,
    val isSystem: Boolean = false,
    val isEnabled: Boolean = true,
    val isLauncher: Boolean = false
)

@Immutable
data class AuditFinding(
    val packageName: String,
    val displayName: String,
    val categoryTitle: String,
    val reason: String,
    val severity: String
)

@Immutable
data class AdbLogEntry(
    val id: Long,
    val timestamp: String,
    val command: String,
    val output: String,
    val isError: Boolean = false
)

@Immutable
data class SetupGuideStep(
    val number: Int,
    val title: String,
    val detail: String,
    val tip: String? = null
)

@Immutable
data class BrandSetupGuide(
    val id: String,
    val title: String,
    val subtitle: String,
    val defaultPort: Int,
    val supportsWirelessPairing: Boolean,
    val steps: List<SetupGuideStep>
)
