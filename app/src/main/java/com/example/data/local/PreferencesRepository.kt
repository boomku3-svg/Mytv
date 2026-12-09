package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.addons.AddonRegistry
import com.example.data.model.BootTarget
import com.example.data.model.SurfaceMode
import com.example.data.model.ThemeAndLauncherConfig
import com.example.data.model.TvAppSortOrder
import com.example.data.model.TvLauncherStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

private val Context.myTvDataStore: DataStore<Preferences> by preferencesDataStore(name = "mytv_preferences")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_ID = stringPreferencesKey("theme_preset_id")
        val SURFACE_MODE = stringPreferencesKey("surface_mode")
        val CARTOON_UI = booleanPreferencesKey("cartoon_ui_enabled")
        val TV_LAYOUT = stringPreferencesKey("tv_layout_style")
        val LAUNCHER_LOOK_ID = stringPreferencesKey("launcher_look_id")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val WALLPAPER_ID = stringPreferencesKey("wallpaper_id")
        val CUSTOM_WALLPAPER_PATH = stringPreferencesKey("custom_wallpaper_path")
        val DOCK_COUNT = intPreferencesKey("dock_count")
        val PINNED_PACKAGES = stringPreferencesKey("pinned_packages_csv")
        val HIDDEN_PACKAGES = stringPreferencesKey("hidden_packages_csv")
        val LOCKED_PACKAGES = stringPreferencesKey("locked_packages_csv")
        val APP_RENAMES = stringPreferencesKey("app_renames_json")
        val APP_SORT_ORDER = stringPreferencesKey("app_sort_order")
        val SHOW_CLOCK_ON_TV = booleanPreferencesKey("show_clock_on_tv")
        val SHOW_WEATHER_ON_TV = booleanPreferencesKey("show_weather_on_tv")
        val SHOW_RAM_ON_TV = booleanPreferencesKey("show_ram_on_tv")
        val SHOW_HDMI_STRIP_ON_TV = booleanPreferencesKey("show_hdmi_strip_on_tv")
        val PHOTO_ALBUM_COUNT = intPreferencesKey("photo_album_count")
        val BOOT_TARGET = stringPreferencesKey("boot_target")
        val AUTO_CONNECT = booleanPreferencesKey("auto_connect_enabled")
        val AUTO_MAINTAIN = booleanPreferencesKey("auto_maintain_on_connect")
        val LIVE_MIRROR_AUTO = booleanPreferencesKey("live_mirror_auto_enabled")
        val LEFT_HANDED = booleanPreferencesKey("left_handed_remote")
        val OLED_PIXEL_SHIFT = booleanPreferencesKey("oled_pixel_shift")
        val KIDS_MODE = booleanPreferencesKey("kids_mode_enabled")
        val PARENTAL_PIN = stringPreferencesKey("parental_pin")
        val HOME_KEY_INTERCEPTOR = booleanPreferencesKey("home_key_interceptor")
        val BUTTON_REMAPS = stringPreferencesKey("button_remaps_json")
        val SELECTED_BRAND = stringPreferencesKey("selected_tv_brand")
        val GITHUB_REPO_URL = stringPreferencesKey("github_repo_url")
        val CUSTOM_GEMINI_API_KEY = stringPreferencesKey("custom_gemini_api_key")
        val CUSTOM_GEMINI_ENDPOINT = stringPreferencesKey("custom_gemini_endpoint")
        val DYNAMIC_APP_GLOW = booleanPreferencesKey("dynamic_app_glow_enabled")
        val GLASS_INTENSITY = floatPreferencesKey("glass_intensity")
        val ENABLED_ADDON_IDS = stringPreferencesKey("enabled_addon_ids_csv")
    }

    val configFlow: Flow<ThemeAndLauncherConfig> = context.myTvDataStore.data.map { prefs ->
        val savedAddonsRaw = prefs[Keys.ENABLED_ADDON_IDS]
        val enabledAddons = if (savedAddonsRaw == null) {
            AddonRegistry.DEFAULT_ENABLED_IDS
        } else {
            decodeCsv(savedAddonsRaw).toSet()
        }
        ThemeAndLauncherConfig(
            themeId = prefs[Keys.THEME_ID] ?: "obsidian_gold",
            surfaceMode = SurfaceMode.fromId(prefs[Keys.SURFACE_MODE] ?: SurfaceMode.OLED_MIDNIGHT.id),
            cartoonUiEnabled = prefs[Keys.CARTOON_UI] ?: false,
            tvLauncherStyle = TvLauncherStyle.fromId(prefs[Keys.TV_LAYOUT] ?: TvLauncherStyle.APPLE_TV_HERO.id),
            launcherLookId = prefs[Keys.LAUNCHER_LOOK_ID] ?: "glass_dynamic",
            appLanguage = prefs[Keys.APP_LANGUAGE] ?: "en",
            wallpaperId = prefs[Keys.WALLPAPER_ID] ?: "aurora_horizon",
            customWallpaperPath = prefs[Keys.CUSTOM_WALLPAPER_PATH] ?: "",
            dockCount = (prefs[Keys.DOCK_COUNT] ?: 4).coerceIn(4, 7),
            pinnedPackages = decodeCsv(prefs[Keys.PINNED_PACKAGES]),
            hiddenPackages = decodeCsv(prefs[Keys.HIDDEN_PACKAGES]),
            lockedPackages = decodeCsv(prefs[Keys.LOCKED_PACKAGES]),
            appRenames = decodeStringMap(prefs[Keys.APP_RENAMES]),
            appSortOrder = TvAppSortOrder.fromId(prefs[Keys.APP_SORT_ORDER] ?: TvAppSortOrder.PINNED.id),
            showClockOnTv = prefs[Keys.SHOW_CLOCK_ON_TV] ?: true,
            showWeatherOnTv = prefs[Keys.SHOW_WEATHER_ON_TV] ?: true,
            showRamOnTv = prefs[Keys.SHOW_RAM_ON_TV] ?: false,
            showHdmiStripOnTv = prefs[Keys.SHOW_HDMI_STRIP_ON_TV] ?: false,
            dynamicAppGlowEnabled = prefs[Keys.DYNAMIC_APP_GLOW] ?: true,
            glassIntensity = (prefs[Keys.GLASS_INTENSITY] ?: 0.85f).coerceIn(0.3f, 1.0f),
            enabledAddonIds = enabledAddons,
            photoAlbumCount = prefs[Keys.PHOTO_ALBUM_COUNT] ?: 0,
            bootTarget = BootTarget.fromId(prefs[Keys.BOOT_TARGET] ?: BootTarget.MY_TV_HOME.id),
            autoConnectEnabled = prefs[Keys.AUTO_CONNECT] ?: true,
            autoMaintainOnConnect = prefs[Keys.AUTO_MAINTAIN] ?: false,
            liveMirrorAutoEnabled = prefs[Keys.LIVE_MIRROR_AUTO] ?: true,
            leftHandedRemote = prefs[Keys.LEFT_HANDED] ?: false,
            oledPixelShiftEnabled = prefs[Keys.OLED_PIXEL_SHIFT] ?: true,
            kidsModeEnabled = prefs[Keys.KIDS_MODE] ?: false,
            parentalPin = prefs[Keys.PARENTAL_PIN] ?: "1234",
            homeKeyInterceptorEnabled = prefs[Keys.HOME_KEY_INTERCEPTOR] ?: false,
            buttonRemaps = decodeRemaps(prefs[Keys.BUTTON_REMAPS]),
            githubRepoUrl = prefs[Keys.GITHUB_REPO_URL] ?: "https://github.com/gathin23/cleanyourtv",
            customGeminiApiKey = prefs[Keys.CUSTOM_GEMINI_API_KEY] ?: "",
            customGeminiEndpoint = prefs[Keys.CUSTOM_GEMINI_ENDPOINT] ?: ""
        )
    }

    val selectedBrandFlow: Flow<String> = context.myTvDataStore.data.map { prefs ->
        prefs[Keys.SELECTED_BRAND] ?: "google_tv"
    }

    suspend fun setThemeId(themeId: String) {
        context.myTvDataStore.edit { it[Keys.THEME_ID] = themeId }
    }

    suspend fun setSurfaceMode(mode: SurfaceMode) {
        context.myTvDataStore.edit {
            it[Keys.SURFACE_MODE] = mode.id
            it[Keys.CARTOON_UI] = (mode == SurfaceMode.CARTOON_POP)
        }
    }

    suspend fun setCartoonUiEnabled(enabled: Boolean) {
        context.myTvDataStore.edit {
            it[Keys.CARTOON_UI] = enabled
            it[Keys.SURFACE_MODE] = if (enabled) SurfaceMode.CARTOON_POP.id else SurfaceMode.OLED_MIDNIGHT.id
        }
    }

    suspend fun setTvLauncherStyle(style: TvLauncherStyle) {
        context.myTvDataStore.edit { it[Keys.TV_LAYOUT] = style.id }
    }

    suspend fun setLauncherLook(lookId: String, fallbackStyle: TvLauncherStyle, wallpaperId: String? = null) {
        context.myTvDataStore.edit {
            it[Keys.LAUNCHER_LOOK_ID] = lookId
            it[Keys.TV_LAYOUT] = fallbackStyle.id
            if (!wallpaperId.isNullOrBlank()) {
                it[Keys.WALLPAPER_ID] = wallpaperId
            }
        }
    }

    suspend fun setAppLanguage(languageCode: String) {
        context.myTvDataStore.edit { it[Keys.APP_LANGUAGE] = languageCode }
    }

    suspend fun setGithubRepoUrl(url: String) {
        val cleaned = url.trim().ifBlank { "https://github.com/gathin23/cleanyourtv" }
        context.myTvDataStore.edit { it[Keys.GITHUB_REPO_URL] = cleaned }
    }

    suspend fun setCustomGeminiConfig(apiKey: String, endpoint: String) {
        context.myTvDataStore.edit {
            it[Keys.CUSTOM_GEMINI_API_KEY] = apiKey.trim()
            it[Keys.CUSTOM_GEMINI_ENDPOINT] = endpoint.trim()
        }
    }

    suspend fun setDynamicAppGlow(enabled: Boolean) {
        context.myTvDataStore.edit { it[Keys.DYNAMIC_APP_GLOW] = enabled }
    }

    suspend fun setGlassIntensity(intensity: Float) {
        context.myTvDataStore.edit { it[Keys.GLASS_INTENSITY] = intensity.coerceIn(0.3f, 1.0f) }
    }

    suspend fun setAddonEnabled(addonId: String, enabled: Boolean) {
        context.myTvDataStore.edit { prefs ->
            val current = prefs[Keys.ENABLED_ADDON_IDS]?.let { decodeCsv(it).toMutableSet() }
                ?: AddonRegistry.DEFAULT_ENABLED_IDS.toMutableSet()
            if (enabled) current.add(addonId) else current.remove(addonId)
            prefs[Keys.ENABLED_ADDON_IDS] = current.joinToString(",")
        }
    }

    suspend fun setEnabledAddons(ids: Set<String>) {
        context.myTvDataStore.edit { it[Keys.ENABLED_ADDON_IDS] = ids.joinToString(",") }
    }

    suspend fun setTvInfoWidgets(
        showClock: Boolean? = null,
        showWeather: Boolean? = null,
        showRam: Boolean? = null,
        showHdmiStrip: Boolean? = null
    ) {
        context.myTvDataStore.edit { prefs ->
            showClock?.let { prefs[Keys.SHOW_CLOCK_ON_TV] = it }
            showWeather?.let { prefs[Keys.SHOW_WEATHER_ON_TV] = it }
            showRam?.let { prefs[Keys.SHOW_RAM_ON_TV] = it }
            showHdmiStrip?.let { prefs[Keys.SHOW_HDMI_STRIP_ON_TV] = it }
        }
    }

    suspend fun setAppSortOrder(order: TvAppSortOrder) {
        context.myTvDataStore.edit { it[Keys.APP_SORT_ORDER] = order.id }
    }

    suspend fun setAppRename(packageName: String, customLabel: String?) {
        context.myTvDataStore.edit { prefs ->
            val map = decodeStringMap(prefs[Keys.APP_RENAMES]).toMutableMap()
            if (customLabel.isNullOrBlank()) map.remove(packageName) else map[packageName] = customLabel.trim()
            prefs[Keys.APP_RENAMES] = encodeStringMap(map)
        }
    }

    suspend fun setPhotoAlbumCount(count: Int) {
        context.myTvDataStore.edit { it[Keys.PHOTO_ALBUM_COUNT] = count.coerceAtLeast(0) }
    }

    suspend fun setWallpaperId(wallpaperId: String, customPath: String? = null) {
        context.myTvDataStore.edit {
            it[Keys.WALLPAPER_ID] = wallpaperId
            if (customPath != null) it[Keys.CUSTOM_WALLPAPER_PATH] = customPath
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

    suspend fun setLockedPackages(packages: List<String>) {
        context.myTvDataStore.edit { it[Keys.LOCKED_PACKAGES] = packages.distinct().joinToString(",") }
    }

    suspend fun setBootTarget(target: BootTarget) {
        context.myTvDataStore.edit { it[Keys.BOOT_TARGET] = target.id }
    }

    suspend fun setAutoConnect(enabled: Boolean) {
        context.myTvDataStore.edit { it[Keys.AUTO_CONNECT] = enabled }
    }

    suspend fun setAutoMaintain(enabled: Boolean) {
        context.myTvDataStore.edit { it[Keys.AUTO_MAINTAIN] = enabled }
    }

    suspend fun setLiveMirrorAuto(enabled: Boolean) {
        context.myTvDataStore.edit { it[Keys.LIVE_MIRROR_AUTO] = enabled }
    }

    suspend fun setLeftHandedRemote(enabled: Boolean) {
        context.myTvDataStore.edit { it[Keys.LEFT_HANDED] = enabled }
    }

    suspend fun setOledPixelShift(enabled: Boolean) {
        context.myTvDataStore.edit { it[Keys.OLED_PIXEL_SHIFT] = enabled }
    }

    suspend fun setKidsMode(enabled: Boolean, pin: String? = null) {
        context.myTvDataStore.edit {
            it[Keys.KIDS_MODE] = enabled
            if (!pin.isNullOrBlank() && pin.length == 4) {
                it[Keys.PARENTAL_PIN] = pin
            }
        }
    }

    suspend fun setButtonRemap(keyCode: Int, targetAction: String?) {
        context.myTvDataStore.edit { prefs ->
            val map = decodeRemaps(prefs[Keys.BUTTON_REMAPS]).toMutableMap()
            if (targetAction.isNullOrBlank()) map.remove(keyCode) else map[keyCode] = targetAction
            prefs[Keys.BUTTON_REMAPS] = encodeRemaps(map)
        }
    }

    suspend fun setSelectedBrand(brandId: String) {
        context.myTvDataStore.edit { it[Keys.SELECTED_BRAND] = brandId }
    }

    fun serializeConfigToJson(config: ThemeAndLauncherConfig): String {
        return JSONObject().apply {
            put("themeId", config.themeId)
            put("surfaceMode", config.surfaceMode.id)
            put("cartoonUiEnabled", config.cartoonUiEnabled)
            put("tvLauncherStyle", config.tvLauncherStyle.id)
            put("launcherLookId", config.launcherLookId)
            put("appLanguage", config.appLanguage)
            put("wallpaperId", config.wallpaperId)
            put("customWallpaperPath", config.customWallpaperPath)
            put("dockCount", config.dockCount)
            put("appSortOrder", config.appSortOrder.id)
            put("showClockOnTv", config.showClockOnTv)
            put("showWeatherOnTv", config.showWeatherOnTv)
            put("showRamOnTv", config.showRamOnTv)
            put("showHdmiStripOnTv", config.showHdmiStripOnTv)
            put("dynamicAppGlowEnabled", config.dynamicAppGlowEnabled)
            put("glassIntensity", config.glassIntensity.toDouble())
            put("enabledAddonIds", JSONArray(config.enabledAddonIds.toList()))
            put("photoAlbumCount", config.photoAlbumCount)
            put("bootTarget", config.bootTarget.id)
            put("oledPixelShiftEnabled", config.oledPixelShiftEnabled)
            put("kidsModeEnabled", config.kidsModeEnabled)
            put("parentalPin", config.parentalPin)
            put("pinnedPackages", JSONArray(config.pinnedPackages))
            put("hiddenPackages", JSONArray(config.hiddenPackages))
            put("lockedPackages", JSONArray(config.lockedPackages))
            val renamesObj = JSONObject()
            config.appRenames.forEach { (k, v) -> renamesObj.put(k, v) }
            put("appRenames", renamesObj)
            val remapsObj = JSONObject()
            config.buttonRemaps.forEach { (k, v) -> remapsObj.put(k.toString(), v) }
            put("buttonRemaps", remapsObj)
        }.toString(2)
    }

    fun resolveNewestExternalConfigFile(): File? {
        val candidates = listOfNotNull(
            context.getExternalFilesDir(null)?.let { File(it, "config.json") },
            File("/sdcard/Download/MyTV/config.json")
        ).filter { it.exists() && it.canRead() && it.length() > 2L }
        return candidates.maxByOrNull { it.lastModified() }
    }

    /**
     * 2-Way Live Sync: writes any on-TV remote changes (theme, look, pinned apps, add-ons)
     * back to the shared external config.json so the phone app can pull live TV changes.
     */
    fun persistExternalTvConfigSnapshot(config: ThemeAndLauncherConfig) {
        val rawJson = serializeConfigToJson(config)
        runCatching {
            context.getExternalFilesDir(null)?.let { dir ->
                dir.mkdirs()
                File(dir, "config.json").writeText(rawJson)
            }
        }
        runCatching {
            val sharedDir = File("/sdcard/Download/MyTV")
            if (sharedDir.exists() || sharedDir.mkdirs()) {
                File(sharedDir, "config.json").writeText(rawJson)
            }
        }
    }

    suspend fun syncFromExternalTvConfigIfPresent(): Boolean {
        val externalConfigFile = resolveNewestExternalConfigFile() ?: return false
        return runCatching {
            val json = JSONObject(externalConfigFile.readText())
            context.myTvDataStore.edit { prefs ->
                if (json.has("themeId")) prefs[Keys.THEME_ID] = json.getString("themeId")
                if (json.has("surfaceMode")) prefs[Keys.SURFACE_MODE] = json.getString("surfaceMode")
                if (json.has("cartoonUiEnabled")) prefs[Keys.CARTOON_UI] = json.getBoolean("cartoonUiEnabled")
                if (json.has("tvLauncherStyle")) prefs[Keys.TV_LAYOUT] = json.getString("tvLauncherStyle")
                if (json.has("launcherLookId")) prefs[Keys.LAUNCHER_LOOK_ID] = json.getString("launcherLookId")
                if (json.has("appLanguage")) prefs[Keys.APP_LANGUAGE] = json.getString("appLanguage")
                if (json.has("wallpaperId")) prefs[Keys.WALLPAPER_ID] = json.getString("wallpaperId")
                if (json.has("customWallpaperPath")) prefs[Keys.CUSTOM_WALLPAPER_PATH] = json.getString("customWallpaperPath")
                if (json.has("dockCount")) prefs[Keys.DOCK_COUNT] = json.getInt("dockCount").coerceIn(4, 7)
                if (json.has("appSortOrder")) prefs[Keys.APP_SORT_ORDER] = json.getString("appSortOrder")
                if (json.has("showClockOnTv")) prefs[Keys.SHOW_CLOCK_ON_TV] = json.getBoolean("showClockOnTv")
                if (json.has("showWeatherOnTv")) prefs[Keys.SHOW_WEATHER_ON_TV] = json.getBoolean("showWeatherOnTv")
                if (json.has("showRamOnTv")) prefs[Keys.SHOW_RAM_ON_TV] = json.getBoolean("showRamOnTv")
                if (json.has("showHdmiStripOnTv")) prefs[Keys.SHOW_HDMI_STRIP_ON_TV] = json.getBoolean("showHdmiStripOnTv")
                if (json.has("dynamicAppGlowEnabled")) prefs[Keys.DYNAMIC_APP_GLOW] = json.getBoolean("dynamicAppGlowEnabled")
                if (json.has("glassIntensity")) prefs[Keys.GLASS_INTENSITY] = json.getDouble("glassIntensity").toFloat().coerceIn(0.3f, 1.0f)
                if (json.has("enabledAddonIds")) {
                    val arr = json.getJSONArray("enabledAddonIds")
                    prefs[Keys.ENABLED_ADDON_IDS] = List(arr.length()) { arr.getString(it) }.joinToString(",")
                }
                if (json.has("photoAlbumCount")) prefs[Keys.PHOTO_ALBUM_COUNT] = json.getInt("photoAlbumCount")
                if (json.has("bootTarget")) prefs[Keys.BOOT_TARGET] = json.getString("bootTarget")
                if (json.has("oledPixelShiftEnabled")) prefs[Keys.OLED_PIXEL_SHIFT] = json.getBoolean("oledPixelShiftEnabled")
                if (json.has("kidsModeEnabled")) prefs[Keys.KIDS_MODE] = json.getBoolean("kidsModeEnabled")
                if (json.has("parentalPin")) prefs[Keys.PARENTAL_PIN] = json.getString("parentalPin")
                if (json.has("pinnedPackages")) {
                    val arr = json.getJSONArray("pinnedPackages")
                    prefs[Keys.PINNED_PACKAGES] = List(arr.length()) { arr.getString(it) }.joinToString(",")
                }
                if (json.has("hiddenPackages")) {
                    val arr = json.getJSONArray("hiddenPackages")
                    prefs[Keys.HIDDEN_PACKAGES] = List(arr.length()) { arr.getString(it) }.joinToString(",")
                }
                if (json.has("lockedPackages")) {
                    val arr = json.getJSONArray("lockedPackages")
                    prefs[Keys.LOCKED_PACKAGES] = List(arr.length()) { arr.getString(it) }.joinToString(",")
                }
                if (json.has("appRenames")) {
                    prefs[Keys.APP_RENAMES] = json.getJSONObject("appRenames").toString()
                }
                if (json.has("buttonRemaps")) {
                    prefs[Keys.BUTTON_REMAPS] = json.getJSONObject("buttonRemaps").toString()
                }
            }
            true
        }.getOrDefault(false)
    }

    private fun decodeCsv(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    }

    private fun decodeStringMap(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val map = mutableMapOf<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k] = obj.getString(k)
            }
            map
        }.getOrDefault(emptyMap())
    }

    private fun encodeStringMap(map: Map<String, String>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    private fun decodeRemaps(raw: String?): Map<Int, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val map = mutableMapOf<Int, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val code = k.toIntOrNull()
                if (code != null) map[code] = obj.getString(k)
            }
            map
        }.getOrDefault(emptyMap())
    }

    private fun encodeRemaps(map: Map<Int, String>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k.toString(), v) }
        return obj.toString()
    }
}
