package com.example.cleanyourtv

/**
 * Unified real-time ADB connection & execution state machine (Bug #1 Fix).
 * Guarantees that the top status pill, Overview card, and Making it clean screen
 * never show contradictory states (such as "Debugging off" while Connected or Working).
 */
enum class AdbUnifiedState(val label: String) {
    DISCONNECTED("Disconnected"),
    CONNECTING("Connecting..."),
    DEBUGGING_OFF("Debugging off"),
    AWAITING_TV_APPROVAL("Tap Allow on TV"),
    CONNECTED_READY("Connected"),
    WORKING_INSTALLING("Working")
}

enum class CleanTvWallpaperPreset(val id: String, val label: String) {
    CHOOSE_PHOTO("choose_photo", "Choose a photo"),
    NO_PICTURE("no_picture", "No picture"),
    AURORA("aurora", "Aurora"),
    MOUNTAINS("mountains", "Mountains"),
    LAMP_LIGHT("lamp_light", "Lamp light"),
    NEON("neon", "Neon"),
    COBALT("cobalt", "Cobalt");

    companion object {
        fun fromId(id: String): CleanTvWallpaperPreset =
            entries.firstOrNull { it.id == id } ?: NO_PICTURE
    }
}

enum class CleanTvStylePreset(val id: String, val label: String, val description: String) {
    CLASSIC("classic", "Classic", "Classic. Clean cards and a familiar dark top bar."),
    GLASS("glass", "Glass", "Glass. Translucent dock cards with a subtle frost border."),
    SPOTLIGHT("spotlight", "Spotlight", "Spotlight. A big banner of the app you are on, like newer smart TVs."),
    ALL_APPS("all_apps", "All apps", "All apps. Straight to your full app grid with minimal chrome."),
    CALM("calm", "Calm", "Calm. Quiet ambient tones and ultra-minimal distractions.");

    companion object {
        fun fromId(id: String): CleanTvStylePreset =
            entries.firstOrNull { it.id == id } ?: SPOTLIGHT
    }
}

enum class CleanTvGreetingMode(val id: String, val label: String) {
    PLAIN("plain", "Plain"),
    WITH_NAME("with_name", "With your name");

    companion object {
        fun fromId(id: String): CleanTvGreetingMode =
            entries.firstOrNull { it.id == id } ?: PLAIN
    }
}

enum class CleanTvTimeFormat(val id: String, val label: String) {
    LIKE_TV("like_tv", "Like the TV"),
    HOUR_12("12h", "12 hours"),
    HOUR_24("24h", "24 hours");

    companion object {
        fun fromId(id: String): CleanTvTimeFormat =
            entries.firstOrNull { it.id == id } ?: HOUR_12
    }
}

enum class CleanTvStartMode(val id: String, val label: String) {
    HOME("home", "Home"),
    AN_APP("an_app", "An app");

    companion object {
        fun fromId(id: String): CleanTvStartMode =
            entries.firstOrNull { it.id == id } ?: HOME
    }
}

enum class CleanTvScreensaverMode(val id: String, val label: String) {
    TV_OWN("tv_own", "The TV's own"),
    CLOCK("clock", "Clock");

    companion object {
        fun fromId(id: String): CleanTvScreensaverMode =
            entries.firstOrNull { it.id == id } ?: TV_OWN
    }
}

enum class CleanTvActiveHomeMode(val id: String, val label: String) {
    CUSTOM_LAUNCHER("custom", "Make it yours"),
    STOCK_TV_HOME("stock", "Use the TV's own home screen");

    companion object {
        fun fromId(id: String): CleanTvActiveHomeMode =
            entries.firstOrNull { it.id == id } ?: CUSTOM_LAUNCHER
    }
}

enum class CleanTvStepStatus {
    PENDING,
    RUNNING,
    DONE,
    AUTO_FIXED,
    FAILED
}

data class CleanTvInstallStep(
    val index: Int, // 0..16 (17 sequential steps)
    val title: String,
    val status: CleanTvStepStatus = CleanTvStepStatus.PENDING,
    val detail: String = ""
)

enum class CleanTvCommandStatus {
    PENDING,
    RUNNING,
    SUCCESS,
    FALLBACK_OK,
    ERROR
}

data class CleanTvCommandEntry(
    val index: Int,
    val command: String,
    val status: CleanTvCommandStatus = CleanTvCommandStatus.PENDING,
    val exitCode: Int? = null,
    val output: String = ""
)

data class CleanTvLeftoverItem(
    val pathOrPackage: String,
    val kind: String,
    val detail: String
)

data class CleanTvDisabledAppItem(
    val packageName: String,
    val label: String
)

data class CleanTvModuleToggle(
    val id: String,
    val title: String,
    val subtitle: String,
    val enabled: Boolean
)

/**
 * Persistent local draft configuration for CleanYourTV (Bug #7 & #8 Fix).
 * Saved immediately on every edit so switching tabs or navigating back never loses work.
 */
data class CleanTvDraftConfig(
    val wallpaperPreset: CleanTvWallpaperPreset = CleanTvWallpaperPreset.NO_PICTURE,
    val customPhotoUri: String? = null,
    val stylePreset: CleanTvStylePreset = CleanTvStylePreset.SPOTLIGHT,
    val appsInRow: Int = 4, // 4..8
    val everyAppInOneRow: Boolean = false,
    val namesUnderEveryApp: Boolean = false,
    val livelyMovement: Boolean = true,
    val plusGlow: Boolean = true,
    val showDockAndButtons: Boolean = true,
    val showGreeting: Boolean = true,
    val greetingMode: CleanTvGreetingMode = CleanTvGreetingMode.PLAIN,
    val greetingUserName: String = "",
    val dateUnderClock: Boolean = true,
    val brighterDate: Boolean = false,
    val timeFormat: CleanTvTimeFormat = CleanTvTimeFormat.HOUR_12,
    val startMode: CleanTvStartMode = CleanTvStartMode.HOME,
    val startAppPackage: String = "com.google.android.youtube.tv",
    val liveTvTileEnabled: Boolean = true,
    val screensaverMode: CleanTvScreensaverMode = CleanTvScreensaverMode.TV_OWN,
    val dockPackages: List<String> = DEFAULT_DOCK_PACKAGES,
    val moveAppsWithRemote: Boolean = true,
    val appLibraryEnabled: Boolean = true,
    val hiddenPackages: Set<String> = emptySet(),
    val customAppNames: Map<String, String> = emptyMap(),
    val activeHomeMode: CleanTvActiveHomeMode = CleanTvActiveHomeMode.CUSTOM_LAUNCHER,
    val showProgressOnTv: Boolean = true,
    val homeButtonHelper: Boolean = true,
    val keepDebuggingOn: Boolean = true,
    val largeTextFollowsSystem: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val enabledModules: Map<String, Boolean> = DEFAULT_MODULES,
    val hasUnsavedChanges: Boolean = false,
    val lastSyncedEpochMs: Long = 0L,
    val lastCheckedEpochMs: Long = 0L
) {
    companion object {
        const val MAX_DOCK_APPS = 4
        const val APP_VERSION_LABEL = "0.5.0-beta1"
        const val BUNDLED_HOME_PACKAGE = "com.gathlin.tvhome"
        const val BUNDLED_HOME_FINGERPRINT = "com.gathlin.tvhome 3.3 - sha256 3845 8c96 b8a2"
        const val CURTAIN_PACKAGE = "tv.cleanyour.curtain"

        val DEFAULT_DOCK_PACKAGES = listOf(
            "com.google.android.youtube.tv",
            "com.amazon.amazonvideo.livingroom",
            "in.startv.hotstar"
        )

        val DEFAULT_KNOWN_APP_LABELS = mapOf(
            "com.google.android.youtube.tv" to "YouTube",
            "com.amazon.amazonvideo.livingroom" to "Prime Video",
            "in.startv.hotstar" to "JioHotstar",
            "com.android.documentsui" to "Documentsui",
            "com.kgurgul.cpuinfo" to "Kgurgul Cpuinfo",
            "com.android.tv.settings" to "TV settings",
            "com.android.vending" to "Vending",
            "com.android.virtualization.terminal" to "Virtualization Terminal",
            "com.netflix.ninja" to "Netflix",
            "com.spotify.tv.android" to "Spotify"
        )

        val DEFAULT_MODULES = mapOf(
            "spotlight_banner" to true,
            "quick_status_pills" to true,
            "continue_watching_card" to false,
            "inputs_pill" to true,
            "wifi_pill" to true,
            "settings_pill" to true,
            "app_library_row" to true,
            "ambient_clock_card" to true
        )
    }

    fun displayNameFor(packageName: String, fallbackLabel: String = ""): String {
        val custom = customAppNames[packageName]?.trim()
        if (!custom.isNullOrBlank()) return custom
        if (fallbackLabel.isNotBlank()) return fallbackLabel
        return DEFAULT_KNOWN_APP_LABELS[packageName]
            ?: packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }
    }
}

/**
 * Single synchronized state object driving the "Making it clean" live tracker,
 * the "Live from the TV" mirror card, and the 11-command ADB console (Bugs #2, #3, #6).
 */
data class CleanTvInstallPipelineState(
    val isActive: Boolean = false,
    val isRunning: Boolean = false,
    val isRollingBack: Boolean = false,
    val isComplete: Boolean = false,
    val isAborted: Boolean = false,
    val deviceName: String = "Android TV",
    val overallPercent: Int = 0,
    val tvCurtainHeadline: String = "Preparing your clean home screen...",
    val tvCurtainPercent: Int = 0,
    val restorePointCreated: Boolean = false,
    val restorePointSnapshotId: Long? = null,
    val safetyTimerArmed: Boolean = false,
    val safetyTimerSecondsRemaining: Int = 90,
    val awaitingTvConfirmation: Boolean = false,
    val detectedStockLauncher: String? = null,
    val resolvedLauncherPackage: String = CleanTvDraftConfig.BUNDLED_HOME_PACKAGE,
    val steps: List<CleanTvInstallStep> = defaultSeventeenSteps(),
    val commands: List<CleanTvCommandEntry> = defaultElevenCommands(),
    val errorMessage: String? = null,
    val completionMessage: String? = null,
    val completedBuzzEventId: Long = 0L
) {
    val completedStepsCount: Int
        get() = steps.count { it.status == CleanTvStepStatus.DONE || it.status == CleanTvStepStatus.AUTO_FIXED }

    val activeStepIndex: Int
        get() = steps.indexOfFirst { it.status == CleanTvStepStatus.RUNNING }
            .takeIf { it >= 0 }
            ?: steps.indexOfFirst { it.status == CleanTvStepStatus.PENDING }
                .takeIf { it >= 0 }
            ?: (steps.lastIndex.coerceAtLeast(0))

    companion object {
        val STEP_TITLES = listOf(
            "Connecting & creating safety restore point",
            "Uploading bundled home screen APK & assets",
            "Installing the new home screen",
            "Setting up curtain overlay",
            "Preparing theme & dock configuration",
            "Verifying launcher permissions",
            "Sending the look to the TV",
            "Clearing the old wallpaper",
            "Restarting the home screen",
            "Starting the new home screen",
            "Preparing the safety timer",
            "Arming the safety timer",
            "Switching off the TV's own home screen",
            "Making the new home screen the default",
            "Checking the home screen",
            "Confirming the new home screen",
            "Disarming the safety timer"
        )

        val COMMAND_TEMPLATES = listOf(
            "sync /data/user/0/tv.cleanyour.app/files/bundled/tvhome.apk /data/local/tmp/cleanyourtv/",
            "am start -n tv.cleanyour.curtain/.curtainActivity",
            "am broadcast -n tv.cleanyour.curtain/.CueReceiver -a tv.cleanyour.curtain.CUE",
            "am start -W -n com.gathlin.tvhome/.MainActivity",
            "mkdir -p /data/local/tmp/cleanyourtv",
            "sync /data/local/tmp/cleanyourtv/theme-config.json",
            "run-as com.gathlin.tvhome rm -f /sdcard/Android/data/com.gathlin.tvhome/files/config.json 2>/dev/null",
            "content delete --uri content://com.gathlin.tvhome.theme/wallpaper",
            "am force-stop com.gathlin.tvhome",
            "am start -n com.gathlin.tvhome/.MainActivity",
            "pm uninstall --user 0 tv.cleanyour.curtain"
        )

        fun defaultSeventeenSteps(): List<CleanTvInstallStep> =
            STEP_TITLES.mapIndexed { idx, title -> CleanTvInstallStep(index = idx, title = title) }

        fun defaultElevenCommands(): List<CleanTvCommandEntry> =
            COMMAND_TEMPLATES.mapIndexed { idx, cmd -> CleanTvCommandEntry(index = idx, command = cmd) }
    }
}

data class CleanYourTvHubState(
    val draft: CleanTvDraftConfig = CleanTvDraftConfig(),
    val pipeline: CleanTvInstallPipelineState = CleanTvInstallPipelineState(),
    val isReadingTvState: Boolean = false,
    val isSendingLook: Boolean = false,
    val isScanningLeftovers: Boolean = false,
    val leftovers: List<CleanTvLeftoverItem> = emptyList(),
    val leftoverStatusText: String = "",
    val switchedOffApps: List<CleanTvDisabledAppItem> = emptyList(),
    val isKnownTvProfile: Boolean = false,
    val updateCheckSummary: String = "",
    val isCheckingUpdates: Boolean = false,
    val lastReportPreview: String = "",
    val hasEarlierLookBackup: Boolean = false
)
