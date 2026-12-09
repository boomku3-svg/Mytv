package com.example.profiles.export

import com.example.data.catalog.DebloatCatalog
import com.example.data.model.PrivateDnsPreset
import com.example.data.model.SurfaceMode
import com.example.data.model.ThemeAndLauncherConfig
import com.example.data.model.TvBrand
import com.example.data.model.TvLauncherStyle
import org.json.JSONArray
import org.json.JSONObject

data class UnifiedTvProfile(
    val brand: TvBrand,
    val selectedDebloatPackages: Set<String>,
    val privateDns: PrivateDnsPreset,
    val launcherLookId: String,
    val tvLauncherStyle: TvLauncherStyle,
    val themeId: String,
    val surfaceMode: SurfaceMode,
    val wallpaperId: String,
    val githubRepoUrl: String
)

/**
 * Modular Unified Profile Export / Import Service (`profiles/export`).
 * Bundles launcher look, theme, wallpaper, GitHub repo URL, Private DNS, and safe debloat rules
 * into one portable JSON format (backward-compatible with older v3 debloat JSON exports).
 */
class TvProfileExportService {

    fun exportUnifiedProfileJson(
        brand: TvBrand,
        selectedDebloatPackages: Set<String>,
        dnsPreset: PrivateDnsPreset,
        config: ThemeAndLauncherConfig
    ): String {
        val safePackages = selectedDebloatPackages
            .filterNot { DebloatCatalog.isProtectedPackage(it) }
            .sorted()
        return JSONObject().apply {
            put("app", "My TV")
            put("schemaVersion", 5)
            put("exportedAt", System.currentTimeMillis())
            put("brandId", brand.id)
            put("brandName", brand.displayName)
            put("privateDns", dnsPreset.id)
            put("packages", JSONArray(safePackages))
            put(
                "appearance",
                JSONObject().apply {
                    put("launcherLookId", config.launcherLookId)
                    put("tvLauncherStyle", config.tvLauncherStyle.id)
                    put("themeId", config.themeId)
                    put("surfaceMode", config.surfaceMode.id)
                    put("wallpaperId", config.wallpaperId)
                    put("githubRepoUrl", config.githubRepoUrl)
                }
            )
        }.toString(2)
    }

    fun parseUnifiedProfileJson(rawJson: String, fallbackConfig: ThemeAndLauncherConfig): UnifiedTvProfile {
        val obj = JSONObject(rawJson)
        val brand = TvBrand.fromId(obj.optString("brandId", TvBrand.GOOGLE_TV.id))
        val dns = PrivateDnsPreset.fromId(obj.optString("privateDns", PrivateDnsPreset.OFF.id))
        val arr = obj.optJSONArray("packages")
        val pkgs = buildSet {
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val pkg = arr.optString(i).trim()
                    if (pkg.isNotEmpty() && !DebloatCatalog.isProtectedPackage(pkg)) {
                        add(pkg)
                    }
                }
            }
        }
        val appObj = obj.optJSONObject("appearance")
        return UnifiedTvProfile(
            brand = brand,
            selectedDebloatPackages = pkgs,
            privateDns = dns,
            launcherLookId = appObj?.optString("launcherLookId", fallbackConfig.launcherLookId)
                ?.ifBlank { fallbackConfig.launcherLookId } ?: fallbackConfig.launcherLookId,
            tvLauncherStyle = TvLauncherStyle.fromId(
                appObj?.optString("tvLauncherStyle", fallbackConfig.tvLauncherStyle.id) ?: fallbackConfig.tvLauncherStyle.id
            ),
            themeId = appObj?.optString("themeId", fallbackConfig.themeId)
                ?.ifBlank { fallbackConfig.themeId } ?: fallbackConfig.themeId,
            surfaceMode = SurfaceMode.fromId(
                appObj?.optString("surfaceMode", fallbackConfig.surfaceMode.id) ?: fallbackConfig.surfaceMode.id
            ),
            wallpaperId = appObj?.optString("wallpaperId", fallbackConfig.wallpaperId)
                ?.ifBlank { fallbackConfig.wallpaperId } ?: fallbackConfig.wallpaperId,
            githubRepoUrl = appObj?.optString("githubRepoUrl", fallbackConfig.githubRepoUrl)
                ?.ifBlank { fallbackConfig.githubRepoUrl } ?: fallbackConfig.githubRepoUrl
        )
    }
}
