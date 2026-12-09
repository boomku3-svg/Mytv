package com.example.data.catalog

import com.example.data.model.BrandSetupGuide
import com.example.data.model.DebloatCategory
import com.example.data.model.DebloatPackageRule
import com.example.data.model.SetupGuideStep
import com.example.data.model.TvBrand

object DebloatCatalog {

    /**
     * Hardcoded Anti-Brick Shield:
     * Packages that MUST NEVER be disabled by My TV under any circumstances.
     */
    val PROTECTED_EXACT_PACKAGES: Set<String> = setOf(
        "android",
        "com.android.settings",
        "com.android.tv.settings",
        "com.android.systemui",
        "com.android.vending",
        "com.google.android.gms",
        "com.google.android.gsf",
        "com.android.providers.settings",
        "com.android.providers.media",
        "com.android.providers.downloads",
        "com.android.bluetooth",
        "com.android.bluetoothmidiservice",
        "com.android.networkstack",
        "com.google.android.networkstack",
        "com.android.wifi.resources",
        "com.android.server.telecom",
        "com.android.inputmethod.latin",
        "com.google.android.inputmethod.latin",
        "com.android.packageinstaller",
        "com.google.android.packageinstaller",
        "com.android.permissioncontroller",
        "com.google.android.permissioncontroller",
        "com.android.tv",
        "com.android.tv.provision",
        "com.google.android.tv.remote.service",
        "com.sony.dtv.tvx",
        "com.sony.dtv.inputswitcher",
        "com.tcl.tv",
        "com.tcl.input",
        "com.aistudio.mytv.kzvqmx"
    )

    private val PROTECTED_KEYWORDS: List<String> = listOf(
        ".hdmi",
        "inputswitcher",
        "tvinput",
        "bluetooth",
        "wifi",
        "networkstack",
        "systemui",
        "keyguard",
        "remotecontrol",
        "webview"
    )

    val STOCK_LAUNCHER_PACKAGES: Set<String> = setOf(
        "com.google.android.tvlauncher",
        "com.google.android.apps.tv.launcherx",
        "com.mitv.tvhome",
        "com.amazon.tv.launcher",
        "com.tcl.home"
    )

    val WIFI_SETUP_TRAP_PACKAGES: Set<String> = setOf(
        "com.google.android.tungsten.setupwraith",
        "com.google.android.tv.setup",
        "com.android.tv.setup"
    )

    fun isProtectedPackage(packageName: String, activeLauncherPkg: String? = null): Boolean {
        val normalized = packageName.trim().lowercase()
        if (normalized.isBlank()) return true
        if (!activeLauncherPkg.isNullOrBlank() && normalized == activeLauncherPkg.trim().lowercase()) return true
        if (normalized in PROTECTED_EXACT_PACKAGES) return true
        return PROTECTED_KEYWORDS.any { normalized.contains(it) }
    }

    /**
     * Checks whether a package is a core Android OS / OEM system component that must NEVER be
     * uninstalled even during a signature-conflict reinstall. Excludes our own user-installed
     * companion launcher (`com.aistudio.mytv.kzvqmx`) so it can safely be uninstalled & reinstalled
     * when its signing key changes across builds.
     */
    fun isCoreOsPackage(packageName: String): Boolean {
        val normalized = packageName.trim().lowercase()
        if (normalized.isBlank()) return true
        if (normalized == "com.aistudio.mytv.kzvqmx") return false
        if (normalized in PROTECTED_EXACT_PACKAGES) return true
        return PROTECTED_KEYWORDS.any { normalized.contains(it) }
    }

    fun isWifiSetupTrap(packageName: String): Boolean {
        return packageName.trim().lowercase() in WIFI_SETUP_TRAP_PACKAGES
    }

    private val ALL_ANDROID_TV = setOf(
        TvBrand.GOOGLE_TV,
        TvBrand.SONY_BRAVIA,
        TvBrand.TCL,
        TvBrand.XIAOMI,
        TvBrand.HISENSE,
        TvBrand.PHILIPS,
        TvBrand.REALME,
        TvBrand.ONEPLUS,
        TvBrand.VU,
        TvBrand.KODAK,
        TvBrand.NVIDIA_SHIELD
    )

    val MACRO_PRESETS: List<com.example.data.model.MacroPreset> = listOf(
        com.example.data.model.MacroPreset("turbo_clean", "Turbo Clean + Ad-Block", "Trim cache + AdGuard DNS + 0.25x speed", "⚡"),
        com.example.data.model.MacroPreset("movie_night", "Movie Night", "Wake TV + HDMI 1 + Smooth 0.25x UI", "🎬"),
        com.example.data.model.MacroPreset("gaming_mode", "Gaming Mode", "HDMI 2 + Limit BG RAM + Trim Cache", "🎮"),
        com.example.data.model.MacroPreset("bedtime", "Bedtime Sleep", "15m Timer + Mute + Sleep TV", "🌙")
    )

    val ALL_RULES: List<DebloatPackageRule> = listOf(
        // --- SPONSORED ADS & RECOMMENDATIONS ---
        DebloatPackageRule(
            packageName = "com.google.android.tvrecommendations",
            displayName = "Android TV Home Recommendations",
            description = "Powers sponsored rows, promotional banners, and ad carousels on Android TV.",
            category = DebloatCategory.SPONSORED_ADS,
            brands = ALL_ANDROID_TV,
            estimatedRamMb = 68,
            riskLevel = com.example.data.model.RiskLevel.SAFE_GREEN
        ),
        DebloatPackageRule(
            packageName = "com.google.android.apps.tv.dreamx",
            displayName = "Google TV Ambient Promos",
            description = "Displays promotional cards and sponsored content in Ambient Mode.",
            category = DebloatCategory.SPONSORED_ADS,
            brands = ALL_ANDROID_TV,
            estimatedRamMb = 42,
            riskLevel = com.example.data.model.RiskLevel.SAFE_GREEN
        ),
        DebloatPackageRule(
            packageName = "com.oneplus.tv.oxygenplay",
            displayName = "OnePlus OxygenPlay Promos",
            description = "OEM sponsored content aggregator on OnePlus Smart TVs.",
            category = DebloatCategory.SPONSORED_ADS,
            brands = setOf(TvBrand.ONEPLUS),
            estimatedRamMb = 64,
            riskLevel = com.example.data.model.RiskLevel.SAFE_GREEN
        ),
        DebloatPackageRule(
            packageName = "com.realme.tv.launcher.promos",
            displayName = "Realme TV Sponsored Spotlight",
            description = "Promotional recommendations & partner ad banners on Realme TV.",
            category = DebloatCategory.SPONSORED_ADS,
            brands = setOf(TvBrand.REALME),
            estimatedRamMb = 48,
            riskLevel = com.example.data.model.RiskLevel.SAFE_GREEN
        ),
        DebloatPackageRule(
            packageName = "com.vu.tv.promoservice",
            displayName = "Vu / Kodak Partner Promos",
            description = "OEM content spotlight banner engine on Vu and Kodak Smart TVs.",
            category = DebloatCategory.SPONSORED_ADS,
            brands = setOf(TvBrand.VU, TvBrand.KODAK),
            estimatedRamMb = 40,
            riskLevel = com.example.data.model.RiskLevel.SAFE_GREEN
        ),
        DebloatPackageRule(
            packageName = "com.google.android.videos",
            displayName = "Google TV Shop & Movie Promos",
            description = "Preloaded storefront app that pushes paid movie recommendations.",
            category = DebloatCategory.SPONSORED_ADS,
            brands = ALL_ANDROID_TV,
            estimatedRamMb = 54
        ),
        DebloatPackageRule(
            packageName = "com.tcl.tbrowser",
            displayName = "TCL Promo Browser & Ad Feed",
            description = "Preloaded TCL portal that injects sponsored content widgets.",
            category = DebloatCategory.SPONSORED_ADS,
            brands = setOf(TvBrand.TCL),
            estimatedRamMb = 48
        ),
        DebloatPackageRule(
            packageName = "com.tcl.partnercustomizer",
            displayName = "TCL Partner Sponsored Rows",
            description = "Injects partner promotional tiles onto the TCL home screen.",
            category = DebloatCategory.SPONSORED_ADS,
            brands = setOf(TvBrand.TCL),
            estimatedRamMb = 36
        ),
        DebloatPackageRule(
            packageName = "com.sony.dtv.recommendationservice",
            displayName = "Sony Bravia Sponsored Suggestions",
            description = "Sony recommendation daemon feeding branded promotions to home.",
            category = DebloatCategory.SPONSORED_ADS,
            brands = setOf(TvBrand.SONY_BRAVIA),
            estimatedRamMb = 45
        ),
        DebloatPackageRule(
            packageName = "com.mitv.tvhome.rec",
            displayName = "Xiaomi PatchWall Recommendations",
            description = "Background ad and content promo service for Mi TV.",
            category = DebloatCategory.SPONSORED_ADS,
            brands = setOf(TvBrand.XIAOMI),
            estimatedRamMb = 62
        ),
        DebloatPackageRule(
            packageName = "com.hisense.adservice",
            displayName = "Hisense Ad Delivery Engine",
            description = "Serves promotional banners and spotlight tiles on Hisense TVs.",
            category = DebloatCategory.SPONSORED_ADS,
            brands = setOf(TvBrand.HISENSE),
            estimatedRamMb = 44
        ),
        DebloatPackageRule(
            packageName = "com.amazon.device.sale.service",
            displayName = "Fire TV Sponsored Deals Banner",
            description = "Delivers home-screen shopping banners and promotional offers.",
            category = DebloatCategory.SPONSORED_ADS,
            brands = setOf(TvBrand.AMAZON_FIRE),
            estimatedRamMb = 52
        ),

        // --- TELEMETRY & TRACKING ---
        DebloatPackageRule(
            packageName = "com.google.android.feedback",
            displayName = "Google Feedback Reporter",
            description = "Background diagnostic log collector and crash upload agent.",
            category = DebloatCategory.TELEMETRY,
            brands = ALL_ANDROID_TV,
            estimatedRamMb = 24
        ),
        DebloatPackageRule(
            packageName = "com.google.android.partnersetup",
            displayName = "Google Partner Telemetry",
            description = "OEM partner configuration and background reporting agent.",
            category = DebloatCategory.TELEMETRY,
            brands = ALL_ANDROID_TV,
            estimatedRamMb = 28
        ),
        DebloatPackageRule(
            packageName = "com.sony.dtv.demomode",
            displayName = "Sony Retail Demo & Telemetry",
            description = "In-store retail demonstration loop and usage logger.",
            category = DebloatCategory.TELEMETRY,
            brands = setOf(TvBrand.SONY_BRAVIA),
            estimatedRamMb = 38
        ),
        DebloatPackageRule(
            packageName = "com.sony.dtv.interactivetvutil",
            displayName = "Sony Samba / Interactive TV Tracker",
            description = "ACR content recognition and viewing analytics helper.",
            category = DebloatCategory.TELEMETRY,
            brands = setOf(TvBrand.SONY_BRAVIA),
            estimatedRamMb = 46
        ),
        DebloatPackageRule(
            packageName = "com.tcl.bi",
            displayName = "TCL Business Intelligence Analytics",
            description = "Collects app usage metrics and sends periodic OEM telemetry.",
            category = DebloatCategory.TELEMETRY,
            brands = setOf(TvBrand.TCL),
            estimatedRamMb = 34
        ),
        DebloatPackageRule(
            packageName = "com.xiaomi.joyose",
            displayName = "Xiaomi Telemetry & Analytics",
            description = "Background Xiaomi metrics collector and remote config sync.",
            category = DebloatCategory.TELEMETRY,
            brands = setOf(TvBrand.XIAOMI),
            estimatedRamMb = 40
        ),
        DebloatPackageRule(
            packageName = "com.hisense.analytics",
            displayName = "Hisense Usage Diagnostics",
            description = "Periodic background viewing diagnostics service.",
            category = DebloatCategory.TELEMETRY,
            brands = setOf(TvBrand.HISENSE),
            estimatedRamMb = 32
        ),
        DebloatPackageRule(
            packageName = "org.droidtv.nettvregistration",
            displayName = "Philips Smart TV Analytics",
            description = "Philips OEM registration and telemetry check-in service.",
            category = DebloatCategory.TELEMETRY,
            brands = setOf(TvBrand.PHILIPS),
            estimatedRamMb = 30
        ),
        DebloatPackageRule(
            packageName = "com.nvidia.stats",
            displayName = "NVIDIA Telemetry Reporter",
            description = "Background hardware usage and diagnostic reporting service.",
            category = DebloatCategory.TELEMETRY,
            brands = setOf(TvBrand.NVIDIA_SHIELD),
            estimatedRamMb = 35
        ),
        DebloatPackageRule(
            packageName = "com.amazon.device.metrics",
            displayName = "Amazon Device Metrics Collector",
            description = "Background Fire OS usage metrics and event telemetry.",
            category = DebloatCategory.TELEMETRY,
            brands = setOf(TvBrand.AMAZON_FIRE),
            estimatedRamMb = 44
        ),

        // --- PRELOADED BLOATWARE ---
        DebloatPackageRule(
            packageName = "com.google.android.play.games",
            displayName = "Google Play Games",
            description = "Preloaded game profile service running background syncs.",
            category = DebloatCategory.PRELOADED_BLOAT,
            brands = ALL_ANDROID_TV,
            estimatedRamMb = 48
        ),
        DebloatPackageRule(
            packageName = "com.google.android.music",
            displayName = "Legacy Play Music Stub",
            description = "Unused legacy music stub package on older Android TV builds.",
            category = DebloatCategory.PRELOADED_BLOAT,
            brands = ALL_ANDROID_TV,
            estimatedRamMb = 22
        ),
        DebloatPackageRule(
            packageName = "com.sony.dtv.bravialifehack",
            displayName = "Sony Bravia Tips & Living Decor",
            description = "Preloaded OEM showcase and promotional screensaver pack.",
            category = DebloatCategory.PRELOADED_BLOAT,
            brands = setOf(TvBrand.SONY_BRAVIA),
            estimatedRamMb = 56
        ),
        DebloatPackageRule(
            packageName = "com.tcl.appcenter",
            displayName = "TCL OEM App Store",
            description = "Duplicate OEM app store running background update checks.",
            category = DebloatCategory.PRELOADED_BLOAT,
            brands = setOf(TvBrand.TCL),
            estimatedRamMb = 58
        ),
        DebloatPackageRule(
            packageName = "com.tcl.guard",
            displayName = "TCL Safety Guard Cleaner",
            description = "Heavy OEM resident background scanner that consumes RAM.",
            category = DebloatCategory.PRELOADED_BLOAT,
            brands = setOf(TvBrand.TCL),
            estimatedRamMb = 64
        ),
        DebloatPackageRule(
            packageName = "com.xiaomi.mitv.appstore",
            displayName = "Mi TV OEM App Store",
            description = "Regional Xiaomi app store duplicating Google Play.",
            category = DebloatCategory.PRELOADED_BLOAT,
            brands = setOf(TvBrand.XIAOMI),
            estimatedRamMb = 52
        ),
        DebloatPackageRule(
            packageName = "org.droidtv.playtv.demo",
            displayName = "Philips Retail Demo & Showcase",
            description = "Preloaded store demo videos and showcase utilities.",
            category = DebloatCategory.PRELOADED_BLOAT,
            brands = setOf(TvBrand.PHILIPS),
            estimatedRamMb = 40
        ),
        DebloatPackageRule(
            packageName = "com.amazon.imdb.tv.android.app",
            displayName = "Fire TV Preloaded Freevee Stub",
            description = "Preloaded ad-supported streaming channel launcher.",
            category = DebloatCategory.PRELOADED_BLOAT,
            brands = setOf(TvBrand.AMAZON_FIRE),
            estimatedRamMb = 50
        ),

        // --- OPTIONAL SYSTEM TOGGLES ---
        DebloatPackageRule(
            packageName = "com.google.android.katniss",
            displayName = "Google Assistant / Voice Search",
            description = "Frees significant RAM on 1GB–2GB TVs if you don't use remote voice search.",
            category = DebloatCategory.OPTIONAL_SYSTEM,
            brands = ALL_ANDROID_TV,
            estimatedRamMb = 115
        ),
        DebloatPackageRule(
            packageName = "com.google.android.apps.mediashell",
            displayName = "Chromecast Built-In Receiver",
            description = "Disable only if you never cast videos from phones to this TV.",
            category = DebloatCategory.OPTIONAL_SYSTEM,
            brands = ALL_ANDROID_TV,
            estimatedRamMb = 72
        ),
        DebloatPackageRule(
            packageName = "com.google.android.tungsten.setupwraith",
            displayName = "Google TV Setup Wizard",
            description = "Wi-Fi Setup Trap guarded! Only disable after re-saving Wi-Fi in Settings.",
            category = DebloatCategory.OPTIONAL_SYSTEM,
            brands = setOf(TvBrand.GOOGLE_TV, TvBrand.SONY_BRAVIA, TvBrand.TCL, TvBrand.HISENSE),
            estimatedRamMb = 36,
            isWifiSetupTrap = true
        ),
        DebloatPackageRule(
            packageName = "com.google.android.tv.bugreportsender",
            displayName = "System Bug Report Sender",
            description = "Optional background utility for packaging system bug reports.",
            category = DebloatCategory.OPTIONAL_SYSTEM,
            brands = ALL_ANDROID_TV,
            estimatedRamMb = 20
        ),
        DebloatPackageRule(
            packageName = "com.amazon.device.software.ota",
            displayName = "Fire TV System OTA Updater",
            description = "Prevents automatic Fire OS updates from re-enabling stock launcher.",
            category = DebloatCategory.OPTIONAL_SYSTEM,
            brands = setOf(TvBrand.AMAZON_FIRE),
            estimatedRamMb = 38
        )
    )

    fun rulesForBrand(brand: TvBrand): List<DebloatPackageRule> {
        return ALL_RULES.filter { brand in it.brands && !isProtectedPackage(it.packageName) }
    }

    /**
     * Brand-specific Setup & Connect Guides (Google TV, Sony, and TCL highlighted first).
     */
    val SETUP_GUIDES: List<BrandSetupGuide> = listOf(
        BrandSetupGuide(
            id = "google_sony_tcl",
            title = "Google TV, Sony Bravia & TCL",
            subtitle = "Recommended • Covers Chromecast with Google TV, Sony Bravia XR/X-Series, and TCL QM/C/S Series",
            defaultPort = 5555,
            supportsWirelessPairing = true,
            steps = listOf(
                SetupGuideStep(
                    number = 1,
                    title = "Connect Phone & TV to the Same Wi-Fi",
                    detail = "Make sure your Android phone and your Google TV / Sony / TCL TV are on the same home Wi-Fi router (2.4 GHz or 5 GHz on the same subnet, not a guest network).",
                    tip = "Avoid Guest Wi-Fi or AP Isolation, which blocks local device discovery."
                ),
                SetupGuideStep(
                    number = 2,
                    title = "Enable Developer Options on Your TV",
                    detail = "On your TV, open Settings → System → About → scroll down to Android TV OS build and press OK on your remote 7 times until you see \"You are now a developer!\"",
                    tip = "On Sony Bravia: Settings → System → About → Android TV OS build."
                ),
                SetupGuideStep(
                    number = 3,
                    title = "Turn On USB / Network Debugging",
                    detail = "Go back to Settings → System → Developer options → enable USB debugging (on Google TV / Android 11+ TVs, also check Wireless debugging if available).",
                    tip = "USB Port Power Warning: On some Sony & TCL boards, USB debugging temporarily disables power to USB flash drives/DACs. You can switch it off in one tap inside My TV once setup finishes."
                ),
                SetupGuideStep(
                    number = 4,
                    title = "Find Your TV IP Address (or Auto-Scan)",
                    detail = "Tap \"Scan Wi-Fi\" on the My TV Dashboard to auto-discover your TV. Or check your TV's IP under Settings → Network & Internet → your Wi-Fi network (e.g. 192.168.1.42) and enter it manually on port 5555.",
                    tip = "If using Android 11+ Wireless Debugging, tap \"Pair device with pairing code\" on TV and enter the IP, port, and 6-digit code in My TV."
                ),
                SetupGuideStep(
                    number = 5,
                    title = "Approve the RSA Authorization Prompt on TV",
                    detail = "When My TV connects for the first time, look at your television screen: check \"Always allow from this computer\" and press OK. Your phone stores its unique RSA-2048 key so you only approve once."
                ),
                SetupGuideStep(
                    number = 6,
                    title = "One-Tap Install My TV Launcher on Your TV",
                    detail = "Because My TV is a Dual-Mode APK, go to the Launcher tab and tap \"Push & Install My TV on TV\". My TV copies itself over Wi-Fi ADB, sets itself as your ad-free 60fps Home Launcher, and verifies activation before touching the stock home screen!"
                )
            )
        ),
        BrandSetupGuide(
            id = "xiaomi",
            title = "Xiaomi / Mi TV & Android TV Boxes",
            subtitle = "Mi TV, Mi Box S, Redmi TV, Onn 4K, and Mecool / generic Android TV boxes",
            defaultPort = 5555,
            supportsWirelessPairing = true,
            steps = listOf(
                SetupGuideStep(
                    number = 1,
                    title = "Enable Developer Options",
                    detail = "Open TV Settings → Device Preferences → About → click Build 7 times until Developer Mode activates."
                ),
                SetupGuideStep(
                    number = 2,
                    title = "Enable USB Debugging & Network ADB",
                    detail = "Open Device Preferences → Developer options → enable USB debugging. On Mi Box / Mi TV, also enable \"Network debugging\" if shown."
                ),
                SetupGuideStep(
                    number = 3,
                    title = "Discover & Pair in My TV",
                    detail = "Return to the My TV Dashboard, tap Scan Wi-Fi, select your Xiaomi TV, and click \"Always allow\" on the TV screen."
                ),
                SetupGuideStep(
                    number = 4,
                    title = "Optimize PatchWall & Install My TV Home",
                    detail = "Select the Xiaomi / Mi TV profile in Debloat to create a pre-flight backup, silence PatchWall promos, and push My TV as your clean 60fps launcher."
                )
            )
        ),
        BrandSetupGuide(
            id = "hisense_philips",
            title = "Hisense & Philips Android TV",
            subtitle = "Hisense U-Series / A-Series Android TV and Philips Ambilight Android TV",
            defaultPort = 5555,
            supportsWirelessPairing = false,
            steps = listOf(
                SetupGuideStep(
                    number = 1,
                    title = "Unlock Developer Menu",
                    detail = "Navigate to Settings → Device Preferences (or Android Settings) → About → tap Build 7 times."
                ),
                SetupGuideStep(
                    number = 2,
                    title = "Enable ADB Debugging",
                    detail = "Go to Developer options → toggle USB debugging ON. Restart the TV once if port 5555 does not open immediately."
                ),
                SetupGuideStep(
                    number = 3,
                    title = "Connect Over Wi-Fi & Push My TV",
                    detail = "Use Scan Wi-Fi or enter your TV's IP address on port 5555. Approve the on-TV dialog and install My TV Home in one tap."
                )
            )
        ),
        BrandSetupGuide(
            id = "fire_tv",
            title = "Amazon Fire TV / Fire Stick",
            subtitle = "Fire TV Stick 4K, Fire TV Cube, and Fire TV Edition smart TVs",
            defaultPort = 5555,
            supportsWirelessPairing = false,
            steps = listOf(
                SetupGuideStep(
                    number = 1,
                    title = "Reveal Developer Options on Fire OS",
                    detail = "Go to Settings → My Fire TV → About → highlight your Fire TV device name and press Select 7 times."
                ),
                SetupGuideStep(
                    number = 2,
                    title = "Enable ADB Debugging & Unknown Apps",
                    detail = "Back out to My Fire TV → Developer Options → turn ADB Debugging ON and enable Apps from Unknown Sources."
                ),
                SetupGuideStep(
                    number = 3,
                    title = "Connect Using Your Fire TV IP",
                    detail = "Check Settings → My Fire TV → About → Network to view the IP address, connect in My TV on port 5555, and check \"Always allow\" on screen.",
                    tip = "On newer Fire OS builds where Amazon restricts set-home-activity, enable My TV's Home Key Guard accessibility service on the TV."
                )
            )
        )
    )
}
