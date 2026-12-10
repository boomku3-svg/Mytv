package com.example.cleanyourtv

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Local persistent draft store for CleanYourTV 0.5.0-beta1 customization & settings (Bugs #7 & #8).
 * Enforces strict max-4 dock deduplication and stores an "earlier look" rollback snapshot.
 */
class CleanYourTvDraftStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "cleanyourtv_050_draft_store"
        private const val KEY_DRAFT_JSON = "draft_json"
        private const val KEY_PREVIOUS_LOOK_JSON = "previous_look_json"
    }

    fun loadDraft(): CleanTvDraftConfig {
        val raw = prefs.getString(KEY_DRAFT_JSON, null) ?: return CleanTvDraftConfig()
        return runCatching { fromJson(JSONObject(raw)) }.getOrElse { CleanTvDraftConfig() }
    }

    fun saveDraft(config: CleanTvDraftConfig) {
        val sanitized = sanitize(config)
        prefs.edit().putString(KEY_DRAFT_JSON, toJson(sanitized).toString()).apply()
    }

    fun saveEarlierLookSnapshot(config: CleanTvDraftConfig) {
        prefs.edit().putString(KEY_PREVIOUS_LOOK_JSON, toJson(sanitize(config)).toString()).apply()
    }

    fun hasEarlierLookSnapshot(): Boolean = !prefs.getString(KEY_PREVIOUS_LOOK_JSON, null).isNullOrBlank()

    fun loadEarlierLookSnapshot(): CleanTvDraftConfig? {
        val raw = prefs.getString(KEY_PREVIOUS_LOOK_JSON, null) ?: return null
        return runCatching { fromJson(JSONObject(raw)) }.getOrNull()
    }

    fun clearAll() {
        prefs.edit().clear().apply()
    }

    fun sanitize(config: CleanTvDraftConfig): CleanTvDraftConfig {
        val dedupedDock = config.dockPackages
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(CleanTvDraftConfig.MAX_DOCK_APPS)
        val clampedCols = config.appsInRow.coerceIn(4, 8)
        val mergedModules = CleanTvDraftConfig.DEFAULT_MODULES.toMutableMap().apply {
            putAll(config.enabledModules)
        }
        return config.copy(
            dockPackages = dedupedDock,
            appsInRow = clampedCols,
            enabledModules = mergedModules
        )
    }

    fun buildThemeConfigJsonForTv(config: CleanTvDraftConfig): String {
        val safe = sanitize(config)
        return JSONObject().apply {
            put("schemaVersion", "0.5.0-beta1")
            put("wallpaperPreset", safe.wallpaperPreset.id)
            put("customPhotoUri", safe.customPhotoUri ?: "")
            put("style", safe.stylePreset.id)
            put("appsInRow", safe.appsInRow)
            put("everyAppInOneRow", safe.everyAppInOneRow)
            put("namesUnderEveryApp", safe.namesUnderEveryApp)
            put("livelyMovement", safe.livelyMovement)
            put("plusGlow", safe.plusGlow)
            put("showDockAndButtons", safe.showDockAndButtons)
            put("showGreeting", safe.showGreeting)
            put("greetingMode", safe.greetingMode.id)
            put("greetingUserName", safe.greetingUserName)
            put("dateUnderClock", safe.dateUnderClock)
            put("brighterDate", safe.brighterDate)
            put("timeFormat", safe.timeFormat.id)
            put("startMode", safe.startMode.id)
            put("startAppPackage", safe.startAppPackage)
            put("liveTvTileEnabled", safe.liveTvTileEnabled)
            put("screensaverMode", safe.screensaverMode.id)
            put("moveAppsWithRemote", safe.moveAppsWithRemote)
            put("appLibraryEnabled", safe.appLibraryEnabled)
            put("activeHomeMode", safe.activeHomeMode.id)
            put("dock", JSONArray(safe.dockPackages))
            put("hiddenApps", JSONArray(safe.hiddenPackages.toList()))
            put("customNames", JSONObject().apply {
                safe.customAppNames.forEach { (k, v) -> if (v.isNotBlank()) put(k, v) }
            })
            put("modules", JSONObject().apply {
                safe.enabledModules.forEach { (k, v) -> put(k, v) }
            })
        }.toString(2)
    }

    private fun toJson(cfg: CleanTvDraftConfig): JSONObject = JSONObject().apply {
        put("wallpaperPreset", cfg.wallpaperPreset.id)
        put("customPhotoUri", cfg.customPhotoUri ?: "")
        put("stylePreset", cfg.stylePreset.id)
        put("appsInRow", cfg.appsInRow)
        put("everyAppInOneRow", cfg.everyAppInOneRow)
        put("namesUnderEveryApp", cfg.namesUnderEveryApp)
        put("livelyMovement", cfg.livelyMovement)
        put("plusGlow", cfg.plusGlow)
        put("showDockAndButtons", cfg.showDockAndButtons)
        put("showGreeting", cfg.showGreeting)
        put("greetingMode", cfg.greetingMode.id)
        put("greetingUserName", cfg.greetingUserName)
        put("dateUnderClock", cfg.dateUnderClock)
        put("brighterDate", cfg.brighterDate)
        put("timeFormat", cfg.timeFormat.id)
        put("startMode", cfg.startMode.id)
        put("startAppPackage", cfg.startAppPackage)
        put("liveTvTileEnabled", cfg.liveTvTileEnabled)
        put("screensaverMode", cfg.screensaverMode.id)
        put("dockPackages", JSONArray(cfg.dockPackages))
        put("moveAppsWithRemote", cfg.moveAppsWithRemote)
        put("appLibraryEnabled", cfg.appLibraryEnabled)
        put("hiddenPackages", JSONArray(cfg.hiddenPackages.toList()))
        put("customAppNames", JSONObject().apply {
            cfg.customAppNames.forEach { (k, v) -> put(k, v) }
        })
        put("activeHomeMode", cfg.activeHomeMode.id)
        put("showProgressOnTv", cfg.showProgressOnTv)
        put("homeButtonHelper", cfg.homeButtonHelper)
        put("keepDebuggingOn", cfg.keepDebuggingOn)
        put("largeTextFollowsSystem", cfg.largeTextFollowsSystem)
        put("hapticsEnabled", cfg.hapticsEnabled)
        put("enabledModules", JSONObject().apply {
            cfg.enabledModules.forEach { (k, v) -> put(k, v) }
        })
        put("hasUnsavedChanges", cfg.hasUnsavedChanges)
        put("lastSyncedEpochMs", cfg.lastSyncedEpochMs)
        put("lastCheckedEpochMs", cfg.lastCheckedEpochMs)
    }

    private fun fromJson(obj: JSONObject): CleanTvDraftConfig {
        val dockArr = obj.optJSONArray("dockPackages")
        val dockList = if (dockArr != null) {
            (0 until dockArr.length()).mapNotNull { dockArr.optString(it).takeIf { s -> s.isNotBlank() } }
                .distinct()
                .take(CleanTvDraftConfig.MAX_DOCK_APPS)
        } else {
            CleanTvDraftConfig.DEFAULT_DOCK_PACKAGES
        }

        val hiddenArr = obj.optJSONArray("hiddenPackages")
        val hiddenSet = if (hiddenArr != null) {
            (0 until hiddenArr.length()).mapNotNull { hiddenArr.optString(it).takeIf { s -> s.isNotBlank() } }.toSet()
        } else {
            emptySet()
        }

        val namesObj = obj.optJSONObject("customAppNames")
        val namesMap = mutableMapOf<String, String>()
        if (namesObj != null) {
            val keys = namesObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = namesObj.optString(k)
                if (v.isNotBlank()) namesMap[k] = v
            }
        }

        val modulesObj = obj.optJSONObject("enabledModules")
        val modulesMap = CleanTvDraftConfig.DEFAULT_MODULES.toMutableMap()
        if (modulesObj != null) {
            val keys = modulesObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                modulesMap[k] = modulesObj.optBoolean(k, true)
            }
        }

        return sanitize(
            CleanTvDraftConfig(
                wallpaperPreset = CleanTvWallpaperPreset.fromId(obj.optString("wallpaperPreset", "no_picture")),
                customPhotoUri = obj.optString("customPhotoUri", "").takeIf { it.isNotBlank() },
                stylePreset = CleanTvStylePreset.fromId(obj.optString("stylePreset", "spotlight")),
                appsInRow = obj.optInt("appsInRow", 4),
                everyAppInOneRow = obj.optBoolean("everyAppInOneRow", false),
                namesUnderEveryApp = obj.optBoolean("namesUnderEveryApp", false),
                livelyMovement = obj.optBoolean("livelyMovement", true),
                plusGlow = obj.optBoolean("plusGlow", true),
                showDockAndButtons = obj.optBoolean("showDockAndButtons", true),
                showGreeting = obj.optBoolean("showGreeting", true),
                greetingMode = CleanTvGreetingMode.fromId(obj.optString("greetingMode", "plain")),
                greetingUserName = obj.optString("greetingUserName", ""),
                dateUnderClock = obj.optBoolean("dateUnderClock", true),
                brighterDate = obj.optBoolean("brighterDate", false),
                timeFormat = CleanTvTimeFormat.fromId(obj.optString("timeFormat", "12h")),
                startMode = CleanTvStartMode.fromId(obj.optString("startMode", "home")),
                startAppPackage = obj.optString("startAppPackage", "com.google.android.youtube.tv"),
                liveTvTileEnabled = obj.optBoolean("liveTvTileEnabled", true),
                screensaverMode = CleanTvScreensaverMode.fromId(obj.optString("screensaverMode", "tv_own")),
                dockPackages = dockList,
                moveAppsWithRemote = obj.optBoolean("moveAppsWithRemote", true),
                appLibraryEnabled = obj.optBoolean("appLibraryEnabled", true),
                hiddenPackages = hiddenSet,
                customAppNames = namesMap,
                activeHomeMode = CleanTvActiveHomeMode.fromId(obj.optString("activeHomeMode", "custom")),
                showProgressOnTv = obj.optBoolean("showProgressOnTv", true),
                homeButtonHelper = obj.optBoolean("homeButtonHelper", true),
                keepDebuggingOn = obj.optBoolean("keepDebuggingOn", true),
                largeTextFollowsSystem = obj.optBoolean("largeTextFollowsSystem", true),
                hapticsEnabled = obj.optBoolean("hapticsEnabled", true),
                enabledModules = modulesMap,
                hasUnsavedChanges = obj.optBoolean("hasUnsavedChanges", false),
                lastSyncedEpochMs = obj.optLong("lastSyncedEpochMs", 0L),
                lastCheckedEpochMs = obj.optLong("lastCheckedEpochMs", 0L)
            )
        )
    }
}
