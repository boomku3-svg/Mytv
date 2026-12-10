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
    REALME("realme", "Realme Smart TV", "Realme"),
    ONEPLUS("oneplus", "OnePlus TV", "OnePlus"),
    VU("vu", "Vu Android / GloLED TV", "Vu"),
    KODAK("kodak", "Kodak Smart TV", "Kodak"),
    NVIDIA_SHIELD("shield", "NVIDIA Shield TV", "Shield"),
    AMAZON_FIRE("fire_tv", "Amazon Fire TV", "Fire TV");

    companion object {
        fun fromId(id: String): TvBrand = entries.firstOrNull { it.id == id } ?: GOOGLE_TV

        fun detectFromManufacturer(rawManufacturer: String, rawModel: String = ""): TvBrand {
            val combined = "$rawManufacturer $rawModel".lowercase()
            return when {
                "sony" in combined || "bravia" in combined -> SONY_BRAVIA
                "tcl" in combined -> TCL
                "xiaomi" in combined || "mitv" in combined || "redmi" in combined -> XIAOMI
                "hisense" in combined -> HISENSE
                "philips" in combined || "tpv" in combined -> PHILIPS
                "realme" in combined -> REALME
                "oneplus" in combined -> ONEPLUS
                "vu" in combined -> VU
                "kodak" in combined -> KODAK
                "nvidia" in combined || "shield" in combined -> NVIDIA_SHIELD
                "amazon" in combined || "aft" in combined -> AMAZON_FIRE
                else -> GOOGLE_TV
            }
        }
    }
}

enum class RiskLevel(val label: String) {
    SAFE_GREEN("Safe"),
    OPTIONAL_YELLOW("Optional"),
    CRITICAL_RED("Protected")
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
        subtitle = "Home screen promos, sponsored rows, retail demos & ad engines",
        defaultEnabled = true
    ),
    TELEMETRY(
        id = "telemetry",
        title = "Telemetry & Tracking",
        subtitle = "OEM usage diagnostics, ACR analytics daemons & crash loggers",
        defaultEnabled = true
    ),
    PRELOADED_BLOAT(
        id = "bloat",
        title = "Preloaded Bloatware",
        subtitle = "Unused OEM stores, regional trial apps & screensaver promos",
        defaultEnabled = true
    ),
    OPTIONAL_SYSTEM(
        id = "optional",
        title = "Optional System Toggles",
        subtitle = "Voice assistant, built-in Cast receiver, setup wizard & OTA updater",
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
    val riskLevel: RiskLevel = RiskLevel.SAFE_GREEN,
    val isWifiSetupTrap: Boolean = false,
    val isStockLauncher: Boolean = false
)

enum class SurfaceMode(
    val id: String,
    val label: String
) {
    OLED_MIDNIGHT("oled", "OLED Dark"),
    CARTOON_POP("cartoon", "Cartoon Pop"),
    DAYLIGHT("light", "Daylight"),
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
        description = "Pure OLED dark app grid with zero banners for max speed"
    ),
    FOCUS_MODE(
        id = "focus",
        label = "Focus Row",
        description = "Single calm centered row of 4–7 pinned favorite apps"
    ),
    SIDEBAR_RAIL(
        id = "sidebar",
        label = "Sidebar Rail",
        description = "Left category rail (Streaming, Live TV, Games, Kids, Tools)"
    );

    companion object {
        fun fromId(id: String): TvLauncherStyle = entries.firstOrNull { it.id == id } ?: APPLE_TV_HERO
    }
}

enum class BootTarget(
    val id: String,
    val label: String,
    val adbActionHint: String
) {
    MY_TV_HOME("home", "My TV Home", "Opens My TV 60fps launcher on power-on"),
    HDMI_1("hdmi1", "HDMI 1", "Jumps directly to HDMI 1 input source"),
    LIVE_TV("live_tv", "Live TV", "Launches TV tuner / Live Channels on boot"),
    FAVORITE_APP("fav_app", "Favorite App", "Launches your pinned favorite streaming app");

    companion object {
        fun fromId(id: String): BootTarget = entries.firstOrNull { it.id == id } ?: MY_TV_HOME
    }
}

enum class PrivateDnsPreset(
    val id: String,
    val label: String,
    val hostname: String,
    val description: String
) {
    OFF("off", "Off (Default)", "", "Use router ISP DNS"),
    ADGUARD("adguard", "AdGuard Ad-Block", "dns.adguard-dns.com", "Blocks in-app ads & trackers TV-wide"),
    CLOUDFLARE("cloudflare", "Cloudflare 1.1.1.1", "1dot1dot1dot1.cloudflare-dns.com", "Ultra-fast low-latency DNS"),
    QUAD9("quad9", "Quad9 Security", "dns.quad9.net", "Blocks malware & phishing domains"),
    NEXTDNS("nextdns", "NextDNS", "dns.nextdns.io", "Privacy-focused encrypted DoT DNS");

    companion object {
        fun fromId(id: String): PrivateDnsPreset = entries.firstOrNull { it.id == id } ?: OFF
    }
}

@Immutable
data class MacroPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val emoji: String
)

@Immutable
data class TvHardwareTelemetry(
    val freeRamMb: Int = 0,
    val totalRamMb: Int = 0,
    val cpuTempC: Float = 0f,
    val storageFreeText: String = "--",
    val storageUsedPercent: Int = 0,
    val wifiRssiDbm: Int = 0,
    val wifiLinkMbps: Int = 0,
    val wifiBand: String = "--",
    val uptimeText: String = "--",
    val activeDnsMode: String = "Default",
    val androidVersion: String = "--",
    val sdkInt: Int = 0,
    val foregroundActivity: String = "--",
    val bluetoothDevices: List<String> = emptyList(),
    val lowBatteryAlert: String? = null,
    val healthScore: Int = 72,
    val lastUpdatedAt: String = ""
)

enum class RemoteButtonSlot(
    val keyCode: Int,
    val label: String,
    val hint: String
) {
    PROG_RED(183, "Red Button", "Color key on TV remote"),
    PROG_GREEN(184, "Green Button", "Color key on TV remote"),
    PROG_YELLOW(185, "Yellow Button", "Color key on TV remote"),
    PROG_BLUE(186, "Blue Button", "Color key on TV remote"),
    APP_BUTTON_1(188, "Netflix / App Key 1", "OEM streaming shortcut key"),
    APP_BUTTON_2(189, "Prime / App Key 2", "OEM streaming shortcut key"),
    TV_GUIDE(172, "Live Guide Key", "TV Guide / EPG hardware key")
}

enum class TvAppSortOrder(val id: String, val label: String) {
    PINNED("pinned", "Pinned First"),
    AZ("az", "A to Z"),
    STREAMING_FIRST("streaming", "Streaming First");

    companion object {
        fun fromId(id: String): TvAppSortOrder = entries.firstOrNull { it.id == id } ?: PINNED
    }
}

@Immutable
data class BoostSessionRecord(
    val id: Long,
    val timestamp: String,
    val tvName: String,
    val beforeFreeRamMb: Int,
    val afterFreeRamMb: Int,
    val totalRamMb: Int,
    val disabledCount: Int,
    val cacheTrimmed: Boolean,
    val animationScale: Float
) {
    val freedRamMb: Int get() = (afterFreeRamMb - beforeFreeRamMb).coerceAtLeast(0)
}

@Immutable
data class ThemeAndLauncherConfig(
    val themeId: String = "obsidian_gold",
    val surfaceMode: SurfaceMode = SurfaceMode.OLED_MIDNIGHT,
    val cartoonUiEnabled: Boolean = false,
    val tvLauncherStyle: TvLauncherStyle = TvLauncherStyle.APPLE_TV_HERO,
    val launcherLookId: String = "glass_dynamic",
    val appLanguage: String = "en",
    val wallpaperId: String = "aurora_horizon",
    val customWallpaperPath: String = "",
    val dockCount: Int = 4,
    val pinnedPackages: List<String> = emptyList(),
    val hiddenPackages: List<String> = emptyList(),
    val lockedPackages: List<String> = emptyList(),
    val appRenames: Map<String, String> = emptyMap(),
    val appSortOrder: TvAppSortOrder = TvAppSortOrder.PINNED,
    val showClockOnTv: Boolean = true,
    val showWeatherOnTv: Boolean = true,
    val showRamOnTv: Boolean = false,
    val showHdmiStripOnTv: Boolean = false,
    val dynamicAppGlowEnabled: Boolean = true,
    val glassIntensity: Float = 0.85f,
    val enabledAddonIds: Set<String> = com.example.addons.AddonRegistry.DEFAULT_ENABLED_IDS,
    val photoAlbumCount: Int = 0,
    val bootTarget: BootTarget = BootTarget.MY_TV_HOME,
    val autoConnectEnabled: Boolean = true,
    val autoMaintainOnConnect: Boolean = false,
    val liveMirrorAutoEnabled: Boolean = true,
    val leftHandedRemote: Boolean = false,
    val oledPixelShiftEnabled: Boolean = true,
    val kidsModeEnabled: Boolean = false,
    val parentalPin: String = "1234",
    val homeKeyInterceptorEnabled: Boolean = false,
    val buttonRemaps: Map<Int, String> = emptyMap(),
    val githubRepoUrl: String = "https://github.com/gathin23/cleanyourtv",
    val customGeminiApiKey: String = "",
    val customGeminiEndpoint: String = ""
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
    val isError: Boolean = false,
    val exitCode: Int? = null,
    val isAutoFix: Boolean = false
)

enum class NetworkPosture(val label: String) {
    WIFI("Same Wi-Fi"),
    HOTSPOT("Phone Hotspot"),
    OFFLINE("Disconnected")
}

@Immutable
data class InstalledLauncherInfo(
    val packageName: String,
    val componentName: String,
    val label: String,
    val isDefaultHome: Boolean = false,
    val isStockLauncher: Boolean = false
)

@Immutable
data class TvHealthSnapshot(
    val timestamp: String,
    val tvIp: String,
    val freeRamMb: Int,
    val totalRamMb: Int,
    val storageFreeText: String,
    val storageUsedPercent: Int,
    val androidVersion: String,
    val sdkInt: Int,
    val foregroundActivity: String,
    val healthScore: Int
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

enum class AdbCommandRiskLevel(val badge: String) {
    SAFE("SAFE"),
    REVERSIBLE("REVERSIBLE • UNDO READY"),
    GUARDED("SAFETY GUARDRAIL")
}

@Immutable
data class ExecutedAdbCommandCard(
    val id: Long,
    val title: String,
    val commandString: String,
    val riskLevel: AdbCommandRiskLevel = AdbCommandRiskLevel.SAFE,
    val statusText: String = "Completed",
    val outputPreview: String = "",
    val exitCode: Int = 0,
    val undoCommand: String? = null,
    val isPendingApproval: Boolean = false,
    val isUndone: Boolean = false
)

@Immutable
data class AiChatMessage(
    val id: Long,
    val isUser: Boolean,
    val text: String,
    val executedActions: List<String> = emptyList(),
    val adbCommands: List<ExecutedAdbCommandCard> = emptyList(),
    val isError: Boolean = false,
    val providerLabel: String = ""
)
