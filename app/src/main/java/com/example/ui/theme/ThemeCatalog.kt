package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class CustomThemePreset(
    val id: String,
    val name: String,
    val category: String,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val darkBg: Color = Color(0xFF06080F),
    val darkSurface: Color = Color(0xFF101624),
    val lightBg: Color = Color(0xFFF6F9FF),
    val lightSurface: Color = Color(0xFFFFFFFF),
    val comicAccent: Color = primary
)

/**
 * 55 handcrafted themes across 7 styles: Cartoon Pop, OLED Neon, Cinema Classics,
 * Nature & Sky, Retro Arcade, Pastel Candy, and Minimal Pro (including CleanOS Walnut 3D).
 */
object ThemeCatalog {

    val CATEGORIES: List<String> = listOf(
        "All",
        "Cartoon Pop",
        "OLED Neon",
        "Cinema Classics",
        "Nature & Sky",
        "Retro Arcade",
        "Pastel Candy",
        "Minimal Pro"
    )

    val ALL_THEMES: List<CustomThemePreset> = listOf(
        // --- FLAGSHIP DEFAULTS ---
        CustomThemePreset("obsidian_gold", "Obsidian Gold", "Minimal Pro", Color(0xFFFFA726), Color(0xFFFFD54F), Color(0xFF10E89B), Color(0xFF080A0F), Color(0xFF131722), Color(0xFFFFFBF2), Color(0xFFFFFFFF)),
        CustomThemePreset("cleanos_walnut_3d", "CleanOS Walnut 3D", "Cinema Classics", Color(0xFFE5B975), Color(0xFFFF8A50), Color(0xFFFFD699), Color(0xFF140D09), Color(0xFF241811), Color(0xFFFFF8F0), Color(0xFFFFFFFF)),
        // --- CARTOON POP (10) ---
        CustomThemePreset("cartoon_bubblegum", "Bubblegum Comic", "Cartoon Pop", Color(0xFFFF4DA6), Color(0xFF00E5FF), Color(0xFFFFD600), Color(0xFF160B24), Color(0xFF241438), Color(0xFFFFF0F7), Color(0xFFFFFFFF)),
        CustomThemePreset("cartoon_sunny", "Sunny Toon", "Cartoon Pop", Color(0xFFFFB703), Color(0xFFFF595E), Color(0xFF1982C4), Color(0xFF15120A), Color(0xFF231D11), Color(0xFFFFFBEB), Color(0xFFFFFFFF)),
        CustomThemePreset("cartoon_slime", "Slime Splash", "Cartoon Pop", Color(0xFF39FF14), Color(0xFFFF2E93), Color(0xFF00E5FF), Color(0xFF0A160B), Color(0xFF122614), Color(0xFFF0FFF1), Color(0xFFFFFFFF)),
        CustomThemePreset("cartoon_sky", "Cloud Hopper", "Cartoon Pop", Color(0xFF2EC4B6), Color(0xFFFF9F1C), Color(0xFFE71D36), Color(0xFF0A181F), Color(0xFF132934), Color(0xFFEDF9FF), Color(0xFFFFFFFF)),
        CustomThemePreset("cartoon_hero", "Comic Hero", "Cartoon Pop", Color(0xFFFF2A54), Color(0xFF2563EB), Color(0xFFFACC15), Color(0xFF0E1024), Color(0xFF191D3A), Color(0xFFF5F7FF), Color(0xFFFFFFFF)),
        CustomThemePreset("cartoon_mango", "Mango Fizz", "Cartoon Pop", Color(0xFFFF7B00), Color(0xFF00BBF9), Color(0xFFFEE440), Color(0xFF1A1008), Color(0xFF2B1A0D), Color(0xFFFFF5EB), Color(0xFFFFFFFF)),
        CustomThemePreset("cartoon_berry", "Berry Bounce", "Cartoon Pop", Color(0xFF9B5DE5), Color(0xFFF15BB5), Color(0xFF00F5D4), Color(0xFF140B24), Color(0xFF22143B), Color(0xFFF8F0FF), Color(0xFFFFFFFF)),
        CustomThemePreset("cartoon_dino", "Dino Mint", "Cartoon Pop", Color(0xFF06D6A0), Color(0xFFFFD166), Color(0xFFEF476F), Color(0xFF081A15), Color(0xFF112C24), Color(0xFFEDFFF9), Color(0xFFFFFFFF)),
        CustomThemePreset("cartoon_soda", "Cola Pop", "Cartoon Pop", Color(0xFFFF4D4D), Color(0xFF00D4FF), Color(0xFFFFE66D), Color(0xFF190A0D), Color(0xFF291217), Color(0xFFFFF2F2), Color(0xFFFFFFFF)),
        CustomThemePreset("cartoon_ducky", "Pixel Ducky", "Cartoon Pop", Color(0xFFFDE047), Color(0xFF38BDF8), Color(0xFFFB7185), Color(0xFF141309), Color(0xFF242111), Color(0xFFFEFCE8), Color(0xFFFFFFFF)),

        // --- OLED NEON (10) ---
        CustomThemePreset("electric_cyan", "Electric Cyan", "OLED Neon", Color(0xFF00D4FF), Color(0xFF00F5D4), Color(0xFF38BDF8), Color(0xFF05070B), Color(0xFF0D121B)),
        CustomThemePreset("aurora_emerald", "Aurora Emerald", "OLED Neon", Color(0xFF10E89B), Color(0xFF38BDF8), Color(0xFF34D399), Color(0xFF050A09), Color(0xFF0C1814)),
        CustomThemePreset("cyber_magenta", "Cyber Magenta", "OLED Neon", Color(0xFFFF00A8), Color(0xFF00F0FF), Color(0xFFA855F7), Color(0xFF08050D), Color(0xFF140D1F)),
        CustomThemePreset("laser_lime", "Laser Lime", "OLED Neon", Color(0xFFA3E635), Color(0xFF22D3EE), Color(0xFF4ADE80), Color(0xFF060A05), Color(0xFF10190D)),
        CustomThemePreset("hyper_cobalt", "Hyper Cobalt", "OLED Neon", Color(0xFF3B82F6), Color(0xFF60A5FA), Color(0xFF2DD4BF), Color(0xFF050812), Color(0xFF0D1528)),
        CustomThemePreset("volt_amber", "Volt Amber", "OLED Neon", Color(0xFFFFB703), Color(0xFFFB8500), Color(0xFFFCD34D), Color(0xFF0B0804), Color(0xFF1A140B)),
        CustomThemePreset("plasma_violet", "Plasma Violet", "OLED Neon", Color(0xFFA78BFA), Color(0xFFF472B6), Color(0xFF38BDF8), Color(0xFF07050E), Color(0xFF130E24)),
        CustomThemePreset("neon_coral", "Neon Coral", "OLED Neon", Color(0xFFFF6B6B), Color(0xFFFFD93D), Color(0xFF6BCB77), Color(0xFF0C0607), Color(0xFF1D1012)),
        CustomThemePreset("aqua_pulse", "Aqua Pulse", "OLED Neon", Color(0xFF00F5D4), Color(0xFF00BBF9), Color(0xFF9B5DE5), Color(0xFF040B0C), Color(0xFF0B1C1E)),
        CustomThemePreset("ultraviolet_ice", "UV Ice", "OLED Neon", Color(0xFF818CF8), Color(0xFF38BDF8), Color(0xFFE879F9), Color(0xFF050610), Color(0xFF0F1226)),

        // --- CINEMA CLASSICS (8) ---
        CustomThemePreset("cinema_crimson", "Cinema Crimson", "Cinema Classics", Color(0xFFFF4D6D), Color(0xFFFF9E64), Color(0xFFFB7185), Color(0xFF090507), Color(0xFF180D11)),
        CustomThemePreset("imax_gold", "IMAX Gold", "Cinema Classics", Color(0xFFEAB308), Color(0xFFF59E0B), Color(0xFFFDE047), Color(0xFF090804), Color(0xFF17140B)),
        CustomThemePreset("noir_silver", "Film Noir Silver", "Cinema Classics", Color(0xFFE2E8F0), Color(0xFF94A3B8), Color(0xFF38BDF8), Color(0xFF050608), Color(0xFF11141A)),
        CustomThemePreset("velvet_burgundy", "Velvet Theater", "Cinema Classics", Color(0xFFE11D48), Color(0xFFFB7185), Color(0xFFF59E0B), Color(0xFF0C0407), Color(0xFF1D0B12)),
        CustomThemePreset("midnight_sapphire", "Midnight Sapphire", "Cinema Classics", Color(0xFF2563EB), Color(0xFF38BDF8), Color(0xFF818CF8), Color(0xFF040710), Color(0xFF0C1426)),
        CustomThemePreset("copper_lounge", "Copper Lounge", "Cinema Classics", Color(0xFFEA580C), Color(0xFFFB923C), Color(0xFFFACC15), Color(0xFF0B0604), Color(0xFF1A100B)),
        CustomThemePreset("emerald_curtain", "Emerald Curtain", "Cinema Classics", Color(0xFF059669), Color(0xFF34D399), Color(0xFFFBBF24), Color(0xFF040B08), Color(0xFF0C1D16)),
        CustomThemePreset("champagne_dusk", "Champagne Dusk", "Cinema Classics", Color(0xFFFDE68A), Color(0xFFFCA5A5), Color(0xFFC4B5FD), Color(0xFF0A0807), Color(0xFF1A1614)),

        // --- NATURE & SKY (8) ---
        CustomThemePreset("sakura_bloom", "Sakura Bloom", "Nature & Sky", Color(0xFFF472B6), Color(0xFFFBCFE8), Color(0xFF38BDF8), Color(0xFF10070D), Color(0xFF1F101A), Color(0xFFFFF1F7)),
        CustomThemePreset("ocean_abyss", "Ocean Abyss", "Nature & Sky", Color(0xFF0EA5E9), Color(0xFF2DD4BF), Color(0xFF6366F1), Color(0xFF040B12), Color(0xFF0B1A29)),
        CustomThemePreset("forest_moss", "Forest Moss", "Nature & Sky", Color(0xFF22C55E), Color(0xFF86EFAC), Color(0xFFFACC15), Color(0xFF050C07), Color(0xFF0E1E13)),
        CustomThemePreset("desert_sunset", "Desert Sunset", "Nature & Sky", Color(0xFFF97316), Color(0xFFEC4899), Color(0xFFFACC15), Color(0xFF110805), Color(0xFF24120C)),
        CustomThemePreset("arctic_glacier", "Arctic Glacier", "Nature & Sky", Color(0xFF67E8F9), Color(0xFFBAE6FD), Color(0xFFA5B4FC), Color(0xFF050B0F), Color(0xFF0D1B24)),
        CustomThemePreset("volcano_lava", "Volcano Lava", "Nature & Sky", Color(0xFFEF4444), Color(0xFFF97316), Color(0xFFFDE047), Color(0xFF110505), Color(0xFF240C0C)),
        CustomThemePreset("bamboo_zen", "Bamboo Zen", "Nature & Sky", Color(0xFF84CC16), Color(0xFF4ADE80), Color(0xFF2DD4BF), Color(0xFF070C05), Color(0xFF121D0E)),
        CustomThemePreset("twilight_fjord", "Twilight Fjord", "Nature & Sky", Color(0xFF6366F1), Color(0xFF22D3EE), Color(0xFFF472B6), Color(0xFF060714), Color(0xFF10132A)),

        // --- RETRO ARCADE (6) ---
        CustomThemePreset("synthwave_84", "Synthwave '84", "Retro Arcade", Color(0xFFFF2E93), Color(0xFF00F0FF), Color(0xFFFEE440), Color(0xFF0E051D), Color(0xFF1C0D36)),
        CustomThemePreset("gameboy_olive", "Pocket Pixel", "Retro Arcade", Color(0xFF8BAC0F), Color(0xFF9BBC0F), Color(0xFFD9F99D), Color(0xFF0F1909), Color(0xFF1C2E12)),
        CustomThemePreset("arcade_turbo", "Turbo Coin-Op", "Retro Arcade", Color(0xFFEF4444), Color(0xFF3B82F6), Color(0xFFFACC15), Color(0xFF0B0A14), Color(0xFF181629)),
        CustomThemePreset("vapor_dream", "Vapor Dream", "Retro Arcade", Color(0xFF5EEAD4), Color(0xFFF472B6), Color(0xFFC084FC), Color(0xFF0D0819), Color(0xFF1B1230)),
        CustomThemePreset("crt_phosphor", "CRT Phosphor", "Retro Arcade", Color(0xFF22C55E), Color(0xFF10B981), Color(0xFF86EFAC), Color(0xFF030A05), Color(0xFF0A190E)),
        CustomThemePreset("amber_terminal", "Retro Amber CRT", "Retro Arcade", Color(0xFFF59E0B), Color(0xFFFBBF24), Color(0xFFFB923C), Color(0xFF0C0803), Color(0xFF1B1308)),

        // --- PASTEL CANDY (6) ---
        CustomThemePreset("cotton_candy", "Cotton Candy", "Pastel Candy", Color(0xFFF9A8D4), Color(0xFF93C5FD), Color(0xFFFDE68A), Color(0xFF130D1A), Color(0xFF22182E), Color(0xFFFFF5FA)),
        CustomThemePreset("mint_gelato", "Mint Gelato", "Pastel Candy", Color(0xFF6EE7B7), Color(0xFF7DD3FC), Color(0xFFFDA4AF), Color(0xFF0A1614), Color(0xFF142925), Color(0xFFF0FDF9)),
        CustomThemePreset("peach_sorbet", "Peach Sorbet", "Pastel Candy", Color(0xFFFDBA74), Color(0xFFFDA4AF), Color(0xFFFDE047), Color(0xFF170F0C), Color(0xFF291B16), Color(0xFFFFF7ED)),
        CustomThemePreset("lavender_cloud", "Lavender Cloud", "Pastel Candy", Color(0xFFC4B5FD), Color(0xFFF9A8D4), Color(0xFF7DD3FC), Color(0xFF100D1D), Color(0xFF1E1833), Color(0xFFF5F3FF)),
        CustomThemePreset("lemon_cream", "Lemon Cream", "Pastel Candy", Color(0xFFFDE047), Color(0xFF86EFAC), Color(0xFF93C5FD), Color(0xFF14130A), Color(0xFF242213), Color(0xFFFEFCE8)),
        CustomThemePreset("sky_marshmallow", "Sky Marshmallow", "Pastel Candy", Color(0xFF7DD3FC), Color(0xFFC4B5FD), Color(0xFF6EE7B7), Color(0xFF0A121C), Color(0xFF142233), Color(0xFFF0F9FF)),

        // --- MINIMAL PRO (6) ---
        CustomThemePreset("graphite_pro", "Graphite Pro", "Minimal Pro", Color(0xFF38BDF8), Color(0xFF94A3B8), Color(0xFFE2E8F0), Color(0xFF090B10), Color(0xFF141821)),
        CustomThemePreset("obsidian_mono", "Obsidian Mono", "Minimal Pro", Color(0xFFF8FAFC), Color(0xFFCBD5E1), Color(0xFF94A3B8), Color(0xFF000000), Color(0xFF111111)),
        CustomThemePreset("titanium_slate", "Titanium Slate", "Minimal Pro", Color(0xFF64748B), Color(0xFF38BDF8), Color(0xFFCBD5E1), Color(0xFF0A0D12), Color(0xFF151B24)),
        CustomThemePreset("nordic_frost", "Nordic Frost", "Minimal Pro", Color(0xFF88C0D0), Color(0xFF81A1C1), Color(0xFFA3BE8C), Color(0xFF0B0E14), Color(0xFF161C26)),
        CustomThemePreset("mocha_espresso", "Mocha Espresso", "Minimal Pro", Color(0xFFD6A87C), Color(0xFFE7C4A2), Color(0xFF9CA3AF), Color(0xFF0D0907), Color(0xFF1B1410)),
        CustomThemePreset("steel_teal", "Steel Teal", "Minimal Pro", Color(0xFF14B8A6), Color(0xFF2DD4BF), Color(0xFF64748B), Color(0xFF060B0C), Color(0xFF101C1E))
    )

    fun byId(id: String): CustomThemePreset {
        return ALL_THEMES.firstOrNull { it.id.equals(id, ignoreCase = true) }
            ?: ALL_THEMES.firstOrNull { it.name.contains(id, ignoreCase = true) }
            ?: ALL_THEMES.first { it.id == "electric_cyan" }
    }

    fun findBestMatch(query: String): CustomThemePreset {
        val q = query.trim().lowercase()
        return ALL_THEMES.firstOrNull { it.id == q || it.name.lowercase() == q }
            ?: ALL_THEMES.firstOrNull { it.name.lowercase().contains(q) || it.category.lowercase().contains(q) }
            ?: ALL_THEMES.firstOrNull { q.split(" ").any { w -> w.length > 2 && it.name.lowercase().contains(w) } }
            ?: ALL_THEMES.first { it.id == "cartoon_bubblegum" }
    }
}
