package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppThemeAccent
import com.example.data.model.BootTarget
import com.example.data.model.SurfaceMode
import com.example.data.model.ThemeAndLauncherConfig
import com.example.data.model.TvLauncherStyle
import com.example.data.model.TvWallpaperPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

private val Context.myTvDataStore: DataStore<Preferences> by preferencesDataStore(name = "mytv_preferences")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val ACCENT = stringPreferencesKey("theme_accent")
        val SURFACE_MODE = stringPreferencesKey("surface_mode")
        val TV_LAYOUT = stringPreferencesKey("tv_layout_style")
        val WALLPAPER_PRESET = stringPreferencesKey("wallpaper_preset")
        val CUSTOM_WALLPAPER_PATH = stringPreferencesKey("custom_wallpaper_path")
        val DOCK_COUNT = intPreferencesKey("dock_count")
        val PINNED_PACKAGES = stringPreferencesKey("pinned_packages_csv")
        val HIDDEN_PACKAGES = stringPreferencesKey("hidden_packages_csv")
        val BOOT_TARGET = stringPreferencesKey("boot_target")
        val HOME_KEY_INTERCEPTOR = booleanPreferencesKey("home_key_interceptor")
        val SELECTED_BRAND = stringPreferencesKey("selected_tv_brand")
    }

    val configFlow: Flow<ThemeAndLauncherConfig> = context.myTvDataStore.data.map { prefs ->
        ThemeAndLauncherConfig(
            accent = AppThemeAccent.fromId(prefs[Keys.ACCENT] ?: AppThemeAccent.ELECTRIC_CYAN.id),
            surfaceMode = SurfaceMode.fromId(prefs[Keys.SURFACE_MODE] ?: SurfaceMode.OLED_MIDNIGHT.id),
            tvLauncherStyle = TvLauncherStyle.fromId(prefs[Keys.TV_LAYOUT] ?: TvLauncherStyle.APPLE_TV_HERO.id),
            wallpaperPreset = TvWallpaperPreset.fromId(prefs[Keys.WALLPAPER_PRESET] ?: TvWallpaperPreset.AURORA.id),
            customWallpaperPath = prefs[Keys.CUSTOM_WALLPAPER_PATH] ?: "",
            dockCount = (prefs[Keys.DOCK_COUNT] ?: 6).coerceIn(4, 7),
            pinnedPackages = decodeCsv(prefs[Keys.PINNED_PACKAGES]),
            hiddenPackages = decodeCsv(prefs[Keys.HIDDEN_PACKAGES]),
            bootTarget = BootTarget.fromId(prefs[Keys.BOOT_TARGET] ?: BootTarget.MY_TV_HOME.id),
            homeKeyInterceptorEnabled = prefs[Keys.HOME_KEY_INTERCEPTOR] ?: false
        )
    }

    val selectedBrandFlow: Flow<String> = context.myTvDataStore.data.map { prefs ->
        prefs[Keys.SELECTED_BRAND] ?: "google_tv"
    }

    suspend fun setAccent(accent: AppThemeAccent) {
        context.myTvDataStore.edit { it[Keys.ACCENT] = accent.id }
    }

    suspend fun setSurfaceMode(mode: SurfaceMode) {
        context.myTvDataStore.edit { it[Keys.SURFACE_MODE] = mode.id }
    }

    suspend fun setTvLauncherStyle(style: TvLauncherStyle) {
        context.myTvDataStore.edit { it[Keys.TV_LAYOUT] = style.id }
    }

    suspend fun setWallpaperPreset(preset: TvWallpaperPreset, customPath: String? = null) {
        context.myTvDataStore.edit {
            it[Keys.WALLPAPER_PRESET] = preset.id
            if (customPath != null) {
                it[Keys.CUSTOM_WALLPAPER_PATH] = customPath
            }
        }
    }

    suspend fun setDockCount(count: Int) {
        context.myTvDataStore.edit { it[Keys.DOCK_COUNT] = count.coerceIn(4, 7) }
    }

    suspend fun setPinnedPackages(packages: List<String>) {
        context.myTvDataStore.edit { it[Keys.PINNED_PACKAGES] = packages.distinct().joinToString(",") }
    }

    suspend fun setHiddenPackages(packages: List<String>) {
        context.myTvDataStore.edit { it[Keys.HIDDEN_PACKAGES] = packages.distinct().joinToString(",") }
    }

    suspend fun setBootTarget(target: BootTarget) {
        context.myTvDataStore.edit { it[Keys.BOOT_TARGET] = target.id }
    }

    suspend fun setHomeKeyInterceptor(enabled: Boolean) {
        context.myTvDataStore.edit { it[Keys.HOME_KEY_INTERCEPTOR] = enabled }
    }

    suspend fun setSelectedBrand(brandId: String) {
        context.myTvDataStore.edit { it[Keys.SELECTED_BRAND] = brandId }
    }

    /**
     * Builds the portable JSON configuration pushed to `/sdcard/Download/MyTV/config.json`
     * on the Android TV so the TV Launcher updates themes & dock remotely without rebuilding.
     */
    fun serializeConfigToJson(config: ThemeAndLauncherConfig): String {
        val root = JSONObject().apply {
            put("accent", config.accent.id)
            put("surfaceMode", config.surfaceMode.id)
            put("tvLauncherStyle", config.tvLauncherStyle.id)
            put("wallpaperPreset", config.wallpaperPreset.id)
            put("customWallpaperPath", config.customWallpaperPath)
            put("dockCount", config.dockCount)
            put("bootTarget", config.bootTarget.id)
            put("pinnedPackages", JSONArray(config.pinnedPackages))
            put("hiddenPackages", JSONArray(config.hiddenPackages))
        }
        return root.toString(2)
    }

    /**
     * Reads remote config pushed via ADB to `/sdcard/Download/MyTV/config.json` when running in TV mode.
     */
    suspend fun syncFromExternalTvConfigIfPresent(): Boolean {
        val externalConfigFile = File("/sdcard/Download/MyTV/config.json")
        if (!externalConfigFile.exists() || !externalConfigFile.canRead()) return false
        return runCatching {
            val json = JSONObject(externalConfigFile.readText())
            context.myTvDataStore.edit { prefs ->
                if (json.has("accent")) prefs[Keys.ACCENT] = json.getString("accent")
                if (json.has("surfaceMode")) prefs[Keys.SURFACE_MODE] = json.getString("surfaceMode")
                if (json.has("tvLauncherStyle")) prefs[Keys.TV_LAYOUT] = json.getString("tvLauncherStyle")
                if (json.has("wallpaperPreset")) prefs[Keys.WALLPAPER_PRESET] = json.getString("wallpaperPreset")
                if (json.has("dockCount")) prefs[Keys.DOCK_COUNT] = json.getInt("dockCount").coerceIn(4, 7)
                if (json.has("bootTarget")) prefs[Keys.BOOT_TARGET] = json.getString("bootTarget")
                if (json.has("pinnedPackages")) {
                    val arr = json.getJSONArray("pinnedPackages")
                    val list = List(arr.length()) { arr.getString(it) }
                    prefs[Keys.PINNED_PACKAGES] = list.joinToString(",")
                }
                if (json.has("hiddenPackages")) {
                    val arr = json.getJSONArray("hiddenPackages")
                    val list = List(arr.length()) { arr.getString(it) }
                    prefs[Keys.HIDDEN_PACKAGES] = list.joinToString(",")
                }
            }
            true
        }.getOrDefault(false)
    }

    private fun decodeCsv(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    }
}
