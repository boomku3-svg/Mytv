package com.example.tv

import android.content.Context
import android.media.AudioManager
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import org.json.JSONObject
import java.io.File

@Immutable
data class CleanOsThemePreset(
    val id: String,
    val name: String,
    val swatch: Color,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val isPureOled: Boolean = false
)

@Immutable
data class CleanOsOptionPreset(
    val id: String,
    val name: String
)

typealias CleanOsOptionItem = CleanOsOptionPreset

@Immutable
data class CleanOsUltraState(
    val allAnimationsOff: Boolean = false,
    val glassStyle: String = "default",
    val animSpeed: Float = 1.0f,
    val showGlassLens: Boolean = true,
    val glassOnPills: Boolean = true,
    val uiSounds: Boolean = true,
    val focusAnim: String = "anim-elastic",
    val mode3d: Boolean = true,
    val perspective3d: String = "perspective-flat",
    val depth3d: Int = 26,
    val glassBlur: Int = 14,
    val glassOpacity: Int = 18,
    val glassBorder: Int = 68,
    val glassSpecular: Int = 48,
    val cardRadius: Int = 16,
    val auraIntensity: Int = 58,
    val cleanOsTheme: String = "theme-walnut-studio",
    val pattern: String = "pattern-dots",
    val accentColorHex: String = "#38BDF8",
    val dynamicAura: Boolean = true,
    val blueLight: Boolean = false,
    val dockStyle: String = "default",
    val heroCount: Int = 4,
    val gridCols: Int = 4,
    val labelMode: String = "always",
    val iconScale: Int = 100,
    val showClock: Boolean = true,
    val use24Hour: Boolean = false,
    val showSeconds: Boolean = false,
    val showDate: Boolean = true,
    val showFocusedBanner: Boolean = true,
    val showWeather: Boolean = false,
    val showTelemetry: Boolean = false,
    val showFooter: Boolean = false,
    val kaliZen: Boolean = false,
    val autoUpdate: Boolean = true,
    val osVersion: String = "v4.9.0 Ultra",
    val activeInputLabel: String = "Inputs",
    val launcherProfileMode: String = "RESCUE_MYTV_3D_ULTRA"
)

object CleanOsUltraCatalog {

    val THEMES: List<CleanOsThemePreset> = listOf(
        CleanOsThemePreset(
            id = "theme-walnut-studio",
            name = "Walnut Studio (Ref)",
            swatch = Color(0xFF3D281A),
            bgTop = Color(0xFF2B1D14),
            bgMid = Color(0xFF120C08),
            bgBottom = Color(0xFF070504)
        ),
        CleanOsThemePreset(
            id = "theme-oled-kali",
            name = "Kali Pure OLED Black",
            swatch = Color(0xFF020203),
            bgTop = Color(0xFF020203),
            bgMid = Color(0xFF020203),
            bgBottom = Color(0xFF020203),
            isPureOled = true
        ),
        CleanOsThemePreset(
            id = "theme-midnight-obsidian",
            name = "Midnight Obsidian",
            swatch = Color(0xFF141926),
            bgTop = Color(0xFF171C2B),
            bgMid = Color(0xFF090B10),
            bgBottom = Color(0xFF040508)
        ),
        CleanOsThemePreset(
            id = "theme-deep-sapphire",
            name = "Deep Sapphire",
            swatch = Color(0xFF0C2D4D),
            bgTop = Color(0xFF0C2D4D),
            bgMid = Color(0xFF061324),
            bgBottom = Color(0xFF030811)
        ),
        CleanOsThemePreset(
            id = "theme-emerald-matrix",
            name = "Emerald Matrix",
            swatch = Color(0xFF083326),
            bgTop = Color(0xFF083326),
            bgMid = Color(0xFF041712),
            bgBottom = Color(0xFF020A08)
        ),
        CleanOsThemePreset(
            id = "theme-crimson-cinema",
            name = "Crimson Cinema",
            swatch = Color(0xFF3B0D14),
            bgTop = Color(0xFF3B0D14),
            bgMid = Color(0xFF170508),
            bgBottom = Color(0xFF080203)
        ),
        CleanOsThemePreset(
            id = "theme-cyberpunk-violet",
            name = "Cyberpunk Violet",
            swatch = Color(0xFF240928),
            bgTop = Color(0xFF1B0B33),
            bgMid = Color(0xFF0D1326),
            bgBottom = Color(0xFF240928)
        ),
        CleanOsThemePreset(
            id = "theme-arctic-frost",
            name = "Arctic Slate Frost",
            swatch = Color(0xFF1E293B),
            bgTop = Color(0xFF1E293B),
            bgMid = Color(0xFF0F172A),
            bgBottom = Color(0xFF020617)
        ),
        CleanOsThemePreset(
            id = "theme-gold-luxury",
            name = "Gold Luxury",
            swatch = Color(0xFF2E2410),
            bgTop = Color(0xFF2E2410),
            bgMid = Color(0xFF120E06),
            bgBottom = Color(0xFF060502)
        ),
        CleanOsThemePreset(
            id = "theme-sunset-amber",
            name = "Sunset Amber",
            swatch = Color(0xFF33160C),
            bgTop = Color(0xFF33160C),
            bgMid = Color(0xFF170A08),
            bgBottom = Color(0xFF080404)
        ),
        CleanOsThemePreset(
            id = "theme-aurora-borealis",
            name = "Aurora Borealis",
            swatch = Color(0xFF0D3B3E),
            bgTop = Color(0xFF0D3B3E),
            bgMid = Color(0xFF141936),
            bgBottom = Color(0xFF070914)
        ),
        CleanOsThemePreset(
            id = "theme-carbon-graphite",
            name = "Carbon Graphite",
            swatch = Color(0xFF181C22),
            bgTop = Color(0xFF14181F),
            bgMid = Color(0xFF0D0F12),
            bgBottom = Color(0xFF08090C)
        )
    )

    val GLASS_STYLES: List<CleanOsOptionPreset> = listOf(
        CleanOsOptionPreset("default", "Liquid Crystal (Ref)"),
        CleanOsOptionPreset("glass-prismatic", "Prismatic Edge"),
        CleanOsOptionPreset("glass-neon", "Neon Accent Rim"),
        CleanOsOptionPreset("glass-vapor", "Frosted Vapor"),
        CleanOsOptionPreset("glass-holographic", "Holographic Foil"),
        CleanOsOptionPreset("glass-minimal", "Crisp Outline")
    )

    val PERSPECTIVES_3D: List<CleanOsOptionPreset> = listOf(
        CleanOsOptionPreset("perspective-flat", "Spatial Float (Default)"),
        CleanOsOptionPreset("perspective-curved", "IMAX Curved Wall"),
        CleanOsOptionPreset("perspective-coverflow", "3D Coverflow Stage"),
        CleanOsOptionPreset("perspective-isometric", "Isometric Tilt")
    )

    val FOCUS_ANIMATIONS: List<CleanOsOptionPreset> = listOf(
        CleanOsOptionPreset("anim-elastic", "Elastic Spring"),
        CleanOsOptionPreset("anim-magnetic", "Magnetic Levitate"),
        CleanOsOptionPreset("anim-levitate", "Breathing Float"),
        CleanOsOptionPreset("anim-pulse", "Heartbeat Pulse"),
        CleanOsOptionPreset("anim-tilt-left", "Dynamic Tilt Left"),
        CleanOsOptionPreset("anim-tilt-right", "Dynamic Tilt Right"),
        CleanOsOptionPreset("anim-zoom-deep", "IMAX Deep Zoom"),
        CleanOsOptionPreset("anim-subtle", "Minimalist Crisp"),
        CleanOsOptionPreset("anim-dim-others", "Theater Spotlight"),
        CleanOsOptionPreset("anim-blur-others", "Depth-of-Field Dim"),
        CleanOsOptionPreset("anim-pop-shadow", "3D Elevation Shadow"),
        CleanOsOptionPreset("anim-wobble", "Playful Micro-Wobble")
    )

    val DOCK_STYLES: List<CleanOsOptionPreset> = listOf(
        CleanOsOptionPreset("default", "Frosted Pill (Ref)"),
        CleanOsOptionPreset("dock-elevated", "Elevated Glass"),
        CleanOsOptionPreset("dock-neon", "Accent Border"),
        CleanOsOptionPreset("dock-transparent", "Floating Clean")
    )

    val PATTERNS: List<CleanOsOptionPreset> = listOf(
        CleanOsOptionPreset("none", "None"),
        CleanOsOptionPreset("pattern-dots", "Dots"),
        CleanOsOptionPreset("pattern-grid", "Grid"),
        CleanOsOptionPreset("pattern-aurora", "Aurora")
    )

    val ACCENT_SWATCHES: List<Pair<String, Color>> = listOf(
        "#38BDF8" to Color(0xFF38BDF8),
        "#10B981" to Color(0xFF10B981),
        "#A855F7" to Color(0xFFA855F7),
        "#F43F5E" to Color(0xFFF43F5E),
        "#F59E0B" to Color(0xFFF59E0B),
        "#EC4899" to Color(0xFFEC4899)
    )

    fun themeById(id: String): CleanOsThemePreset =
        THEMES.firstOrNull { it.id == id } ?: THEMES.first()

    fun parseAccentColor(hex: String): Color {
        return runCatching {
            Color(android.graphics.Color.parseColor(hex))
        }.getOrDefault(Color(0xFF38BDF8))
    }
}

object CleanOsUltraStore {
    private const val PREFS_NAME = "cleanos_tv_ultra_3d_prefs"
    private const val KEY_JSON = "cleanos_state_json"
    private const val EXTERNAL_PATH = "/sdcard/Download/MyTV/cleanos_ultra_3d.json"

    fun load(context: Context): CleanOsUltraState {
        val externalFile = File(EXTERNAL_PATH)
        val localPrefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = if (externalFile.exists() && externalFile.canRead() && externalFile.length() > 10L) {
            runCatching { externalFile.readText() }.getOrNull()
        } else {
            localPrefs.getString(KEY_JSON, null)
        }
        if (raw.isNullOrBlank()) return CleanOsUltraState()
        return parseJson(raw)
    }

    fun save(context: Context, state: CleanOsUltraState) {
        val json = toJson(state)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_JSON, json)
            .apply()
        runCatching {
            val dir = File("/sdcard/Download/MyTV")
            if (dir.exists() || dir.mkdirs()) {
                File(dir, "cleanos_ultra_3d.json").writeText(json)
            }
        }
    }

    fun resetDefaults(context: Context): CleanOsUltraState {
        val def = CleanOsUltraState()
        save(context, def)
        return def
    }

    /**
     * Mode 1 (`INSTALL_MODE_CLEANYOURTV`):
     * Configures the TV Home screen into the Official Zero-Ad Minimalist CleanYourTV layout
     * (flat 2D glass, zero heavy 3D stage, pure OLED/Midnight backdrop, clean 3-pill top bar,
     * fast D-pad focus cards).
     */
    fun applyCleanYourTvMinimalPreset(context: Context): CleanOsUltraState {
        val current = load(context)
        val minimal = current.copy(
            launcherProfileMode = "CLEANYOURTV_OFFICIAL_MINIMAL",
            mode3d = false,
            showGlassLens = false,
            glassOnPills = false,
            cleanOsTheme = "theme-oled-kali",
            pattern = "none",
            auraIntensity = 18,
            dynamicAura = false,
            focusAnim = "anim-subtle",
            showWeather = false,
            showTelemetry = false,
            showFooter = false,
            heroCount = 4,
            gridCols = 4
        )
        save(context, minimal)
        return minimal
    }

    /**
     * Mode 2 & 3 (`INSTALL_MODE_RESCUE_MYTV` / `INSTALL_MODE_COMBO`):
     * Configures the TV Home screen into the full Rescue MyTV 3D Ultra Studio layout
     * (3D spatial stage, liquid sliding glass focus lens, dynamic app-synced aura, and 12 studio themes).
     */
    fun applyRescueMyTv3dUltraPreset(context: Context): CleanOsUltraState {
        val current = load(context)
        val ultra = current.copy(
            launcherProfileMode = "RESCUE_MYTV_3D_ULTRA",
            mode3d = true,
            showGlassLens = true,
            glassOnPills = true,
            cleanOsTheme = current.cleanOsTheme.takeIf { it != "theme-oled-kali" } ?: "theme-walnut-studio",
            pattern = "pattern-dots",
            auraIntensity = 58,
            dynamicAura = true,
            focusAnim = "anim-elastic",
            showFooter = false
        )
        save(context, ultra)
        return ultra
    }

    fun playSubtleClick(context: Context, enabled: Boolean) {
        if (!enabled) return
        runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            am?.playSoundEffect(AudioManager.FX_FOCUS_NAVIGATION_UP, 0.35f)
        }
    }

    fun toJson(s: CleanOsUltraState): String = JSONObject().apply {
        put("allAnimationsOff", s.allAnimationsOff)
        put("glassStyle", s.glassStyle)
        put("animSpeed", s.animSpeed.toDouble())
        put("showGlassLens", s.showGlassLens)
        put("glassOnPills", s.glassOnPills)
        put("uiSounds", s.uiSounds)
        put("focusAnim", s.focusAnim)
        put("mode3d", s.mode3d)
        put("perspective3d", s.perspective3d)
        put("depth3d", s.depth3d)
        put("glassBlur", s.glassBlur)
        put("glassOpacity", s.glassOpacity)
        put("glassBorder", s.glassBorder)
        put("glassSpecular", s.glassSpecular)
        put("cardRadius", s.cardRadius)
        put("auraIntensity", s.auraIntensity)
        put("cleanOsTheme", s.cleanOsTheme)
        put("pattern", s.pattern)
        put("accentColorHex", s.accentColorHex)
        put("dynamicAura", s.dynamicAura)
        put("blueLight", s.blueLight)
        put("dockStyle", s.dockStyle)
        put("heroCount", s.heroCount)
        put("gridCols", s.gridCols)
        put("labelMode", s.labelMode)
        put("iconScale", s.iconScale)
        put("showClock", s.showClock)
        put("use24Hour", s.use24Hour)
        put("showSeconds", s.showSeconds)
        put("showDate", s.showDate)
        put("showFocusedBanner", s.showFocusedBanner)
        put("showWeather", s.showWeather)
        put("showTelemetry", s.showTelemetry)
        put("showFooter", s.showFooter)
        put("kaliZen", s.kaliZen)
        put("autoUpdate", s.autoUpdate)
        put("osVersion", s.osVersion)
        put("activeInputLabel", s.activeInputLabel)
        put("launcherProfileMode", s.launcherProfileMode)
    }.toString(2)

    private fun parseJson(raw: String): CleanOsUltraState = runCatching {
        val o = JSONObject(raw)
        val d = CleanOsUltraState()
        CleanOsUltraState(
            allAnimationsOff = o.optBoolean("allAnimationsOff", d.allAnimationsOff),
            glassStyle = o.optString("glassStyle", d.glassStyle),
            animSpeed = o.optDouble("animSpeed", d.animSpeed.toDouble()).toFloat().coerceIn(0.4f, 2.2f),
            showGlassLens = o.optBoolean("showGlassLens", d.showGlassLens),
            glassOnPills = o.optBoolean("glassOnPills", d.glassOnPills),
            uiSounds = o.optBoolean("uiSounds", d.uiSounds),
            focusAnim = o.optString("focusAnim", d.focusAnim),
            mode3d = o.optBoolean("mode3d", d.mode3d),
            perspective3d = o.optString("perspective3d", d.perspective3d),
            depth3d = o.optInt("depth3d", d.depth3d).coerceIn(0, 60),
            glassBlur = o.optInt("glassBlur", d.glassBlur).coerceIn(0, 32),
            glassOpacity = o.optInt("glassOpacity", d.glassOpacity).coerceIn(0, 45),
            glassBorder = o.optInt("glassBorder", d.glassBorder).coerceIn(10, 100),
            glassSpecular = o.optInt("glassSpecular", d.glassSpecular).coerceIn(0, 100),
            cardRadius = o.optInt("cardRadius", d.cardRadius).coerceIn(4, 30),
            auraIntensity = o.optInt("auraIntensity", d.auraIntensity).coerceIn(0, 100),
            cleanOsTheme = o.optString("cleanOsTheme", d.cleanOsTheme),
            pattern = o.optString("pattern", d.pattern),
            accentColorHex = o.optString("accentColorHex", d.accentColorHex),
            dynamicAura = o.optBoolean("dynamicAura", d.dynamicAura),
            blueLight = o.optBoolean("blueLight", d.blueLight),
            dockStyle = o.optString("dockStyle", d.dockStyle),
            heroCount = o.optInt("heroCount", d.heroCount).coerceIn(3, 5),
            gridCols = o.optInt("gridCols", d.gridCols).coerceIn(3, 6),
            labelMode = o.optString("labelMode", d.labelMode),
            iconScale = o.optInt("iconScale", d.iconScale).coerceIn(75, 130),
            showClock = o.optBoolean("showClock", d.showClock),
            use24Hour = o.optBoolean("use24Hour", d.use24Hour),
            showSeconds = o.optBoolean("showSeconds", d.showSeconds),
            showDate = o.optBoolean("showDate", d.showDate),
            showFocusedBanner = o.optBoolean("showFocusedBanner", d.showFocusedBanner),
            showWeather = o.optBoolean("showWeather", d.showWeather),
            showTelemetry = o.optBoolean("showTelemetry", d.showTelemetry),
            showFooter = o.optBoolean("showFooter", d.showFooter),
            kaliZen = o.optBoolean("kaliZen", d.kaliZen),
            autoUpdate = o.optBoolean("autoUpdate", d.autoUpdate),
            osVersion = o.optString("osVersion", d.osVersion),
            activeInputLabel = o.optString("activeInputLabel", d.activeInputLabel),
            launcherProfileMode = o.optString("launcherProfileMode", d.launcherProfileMode)
        )
    }.getOrDefault(CleanOsUltraState())
}
