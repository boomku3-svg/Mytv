package com.example.ui.i18n

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

@Immutable
data class AppStrings(
    val languageCode: String,
    val tabHome: String,
    val tabClean: String,
    val tabLooks: String,
    val tabRemote: String,
    val tabTools: String,
    val settingsTitle: String,
    val languageLabel: String,
    val savedTvsLabel: String,
    val setupGuideLabel: String,
    val autoScanTv: String,
    val scanning: String,
    val disconnect: String,
    val pairCode: String,
    val makeItClean: String,
    val boostAndClean: String,
    val checkTv: String,
    val undoEverything: String,
    val restoreAnimations: String,
    val useThisLook: String,
    val looksTitle: String,
    val customizeTvHome: String,
    val appsOnYourTv: String,
    val remoteTitle: String,
    val noTvConnected: String,
    val pickATv: String,
    val quickControlHub: String,
    val beforeLabel: String,
    val afterLabel: String
)

object AppStringsCatalog {
    val ENGLISH = AppStrings(
        languageCode = "en",
        tabHome = "Home",
        tabClean = "Clean",
        tabLooks = "Looks",
        tabRemote = "Remote",
        tabTools = "Tools",
        settingsTitle = "Quick Settings",
        languageLabel = "App Language",
        savedTvsLabel = "Saved TVs",
        setupGuideLabel = "ADB Setup Guide",
        autoScanTv = "Auto-Scan TV",
        scanning = "Scanning...",
        disconnect = "Disconnect",
        pairCode = "6-Digit Pair",
        makeItClean = "Make it clean",
        boostAndClean = "Boost & Clean TV",
        checkTv = "Check TV",
        undoEverything = "Undo everything",
        restoreAnimations = "Restore animations",
        useThisLook = "Use this look",
        looksTitle = "29 TV Launcher Looks",
        customizeTvHome = "Customize the TV's home screen",
        appsOnYourTv = "Apps on your TV",
        remoteTitle = "Remote",
        noTvConnected = "No TV connected",
        pickATv = "Pick a TV",
        quickControlHub = "Quick Control Hub",
        beforeLabel = "Before",
        afterLabel = "After"
    )

    val HINDI = AppStrings(
        languageCode = "hi",
        tabHome = "होम",
        tabClean = "क्लीन",
        tabLooks = "लॉन्चर",
        tabRemote = "रिमोट",
        tabTools = "टूल्स",
        settingsTitle = "क्विक सेटिंग्स",
        languageLabel = "ऐप की भाषा",
        savedTvsLabel = "सेव किए गए TV",
        setupGuideLabel = "ADB सेटअप गाइड",
        autoScanTv = "TV स्कैन करें",
        scanning = "स्कैन हो रहा है...",
        disconnect = "डिस्कनेक्ट",
        pairCode = "6-अंक पेयर",
        makeItClean = "TV क्लीन करें",
        boostAndClean = "बूस्ट और क्लीन करें",
        checkTv = "TV जांचें",
        undoEverything = "सब वापस पहले जैसा करें",
        restoreAnimations = "एनिमेशन रीस्टोर करें",
        useThisLook = "यह लुक लगाएं",
        looksTitle = "29 TV लॉन्चर लुक्स",
        customizeTvHome = "TV होम स्क्रीन कस्टमाइज़ करें",
        appsOnYourTv = "आपके TV के ऐप्स",
        remoteTitle = "रिमोट",
        noTvConnected = "कोई TV कनेक्ट नहीं है",
        pickATv = "TV चुनें",
        quickControlHub = "क्विक कंट्रोल हब",
        beforeLabel = "पहले",
        afterLabel = "बाद में"
    )

    fun forCode(code: String): AppStrings = if (code.equals("hi", ignoreCase = true)) HINDI else ENGLISH
}

val LocalAppStrings = staticCompositionLocalOf { AppStringsCatalog.ENGLISH }
