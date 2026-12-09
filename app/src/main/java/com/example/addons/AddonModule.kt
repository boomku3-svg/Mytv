package com.example.addons

import androidx.compose.runtime.Immutable

enum class AddonCategory(val label: String) {
    PRIVACY_NETWORK("Network & DNS"),
    PERFORMANCE("Speed & RAM"),
    TV_LAUNCHER("TV Home"),
    VISUALS("Themes & Art"),
    REMOTE_TOOLS("Remote & Input")
}

/**
 * Extensible plugin descriptor for modular My TV & Glass TV Launcher add-ons.
 * Registering a new [AddonModule] automatically exposes it in both the Phone Settings & Add-Ons Hub
 * and the TV Slide-Out Settings -> Personalize -> Add-Ons panel without rewriting UI screens.
 */
@Immutable
data class AddonModule(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: AddonCategory,
    val badge: String,
    val defaultEnabled: Boolean = true,
    val requiresAdb: Boolean = false,
    val tvVisible: Boolean = true,
    val quickActionLabel: String? = null
)

object AddonRegistry {
    const val ID_ADGUARD_DNS = "adguard_dns"
    const val ID_RAM_CACHE_CLEANER = "ram_cache_cleaner"
    const val ID_QUICK_INPUTS = "quick_inputs_switcher"
    const val ID_PHOTO_SCREENSAVER = "photo_screensaver"
    const val ID_APP_SHORTCUTS_DOCK = "app_shortcuts_dock"
    const val ID_WALLPAPER_THEME_PACK = "wallpaper_theme_pack"
    const val ID_ADB_REMOTE_TEXT = "adb_remote_text_helper"

    private val modules = mutableListOf(
        AddonModule(
            id = ID_ADGUARD_DNS,
            title = "AdGuard Private DNS",
            subtitle = "Blocks sponsored TV ads & tracker domains system-wide over DoT DNS.",
            category = AddonCategory.PRIVACY_NETWORK,
            badge = "Ad-Block",
            defaultEnabled = true,
            requiresAdb = true,
            tvVisible = true,
            quickActionLabel = "Apply DNS"
        ),
        AddonModule(
            id = ID_RAM_CACHE_CLEANER,
            title = "Cache & RAM Cleaner",
            subtitle = "Deep-trims app caches, cleans orphan APKs, and boosts UI responsiveness.",
            category = AddonCategory.PERFORMANCE,
            badge = "Turbo",
            defaultEnabled = true,
            requiresAdb = true,
            tvVisible = true,
            quickActionLabel = "Clean RAM"
        ),
        AddonModule(
            id = ID_QUICK_INPUTS,
            title = "Quick Inputs Switcher",
            subtitle = "Anchored frosted-glass HDMI 1/2/3, Composite & Live TV menu on TV Home.",
            category = AddonCategory.TV_LAUNCHER,
            badge = "HDMI",
            defaultEnabled = true,
            requiresAdb = false,
            tvVisible = true
        ),
        AddonModule(
            id = ID_PHOTO_SCREENSAVER,
            title = "Photo Screensaver & Frame",
            subtitle = "Ambient 16:9 gallery slideshow mode with OLED burn-in pixel shift.",
            category = AddonCategory.VISUALS,
            badge = "Ambient",
            defaultEnabled = true,
            requiresAdb = false,
            tvVisible = true
        ),
        AddonModule(
            id = ID_APP_SHORTCUTS_DOCK,
            title = "App Shortcuts & Quick Dock",
            subtitle = "Floating 4-card liquid glass dock with instant focus glow & pinning.",
            category = AddonCategory.TV_LAUNCHER,
            badge = "Dock",
            defaultEnabled = true,
            requiresAdb = false,
            tvVisible = true
        ),
        AddonModule(
            id = ID_WALLPAPER_THEME_PACK,
            title = "Wallpaper & Theme Pack",
            subtitle = "Unlocks Glass Dynamic, Glass Aurora, Nature Calm, OLED Cinema & 16:9 art.",
            category = AddonCategory.VISUALS,
            badge = "55+ Looks",
            defaultEnabled = true,
            requiresAdb = false,
            tvVisible = true
        ),
        AddonModule(
            id = ID_ADB_REMOTE_TEXT,
            title = "ADB Remote & Text Helper",
            subtitle = "Send phone keyboard text, clipboard pastes & D-pad shortcuts straight to TV.",
            category = AddonCategory.REMOTE_TOOLS,
            badge = "Keyboard",
            defaultEnabled = true,
            requiresAdb = true,
            tvVisible = true
        )
    )

    val DEFAULT_ENABLED_IDS: Set<String>
        get() = modules.filter { it.defaultEnabled }.map { it.id }.toSet()

    fun all(): List<AddonModule> = modules.toList()

    fun tvVisibleModules(): List<AddonModule> = modules.filter { it.tvVisible }

    fun byId(id: String): AddonModule? = modules.firstOrNull { it.id == id }

    fun registerAddon(module: AddonModule) {
        if (modules.none { it.id == module.id }) {
            modules.add(module)
        }
    }
}
