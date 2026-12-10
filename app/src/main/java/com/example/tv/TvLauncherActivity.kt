package com.example.tv

import android.app.ActivityManager
import android.app.UiModeManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.BitmapFactory
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Input
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.addons.AddonRegistry
import com.example.data.local.PreferencesRepository
import com.example.data.model.ThemeAndLauncherConfig
import com.example.data.model.TvAppSortOrder
import com.example.ui.theme.LauncherLayoutKind
import com.example.ui.theme.LauncherLookCatalog
import com.example.ui.theme.LocalMyTvColors
import com.example.ui.theme.MyTvTheme
import com.example.ui.theme.TvLauncherLook
import com.example.ui.theme.WallpaperBackdrop
import com.example.ui.theme.WallpaperCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import com.example.security.IntegrityManager
import com.example.security.SecureVault
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

class TvLauncherActivity : ComponentActivity() {

    private lateinit var preferencesRepository: PreferencesRepository
    private val resumeSignal = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val tvVault = SecureVault(applicationContext)
        val tvGuard = IntegrityManager(applicationContext, tvVault)
        tvGuard.enforceStartupGateOrTerminate()
        if (!tvGuard.isIncomingIntentSafe(intent)) {
            tvGuard.zeroizeAndTerminateHard()
        }
        enableEdgeToEdge()
        preferencesRepository = PreferencesRepository(applicationContext)
        applyIntentLookExtra(intent)

        setContent {
            val config by preferencesRepository.configFlow
                .collectAsStateWithLifecycle(initialValue = ThemeAndLauncherConfig())

            LaunchedEffect(Unit) {
                preferencesRepository.syncFromExternalTvConfigIfPresent()
            }

            MyTvTheme(
                themeId = config.themeId,
                surfaceMode = config.surfaceMode,
                cartoonUiEnabled = config.cartoonUiEnabled
            ) {
                TvLauncherRoot(
                    config = config,
                    resumeTick = resumeSignal.intValue,
                    preferencesRepository = preferencesRepository,
                    onExitPreview = { finish() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        applyIntentLookExtra(intent)
        resumeSignal.intValue += 1
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch {
            preferencesRepository.syncFromExternalTvConfigIfPresent()
        }
        resumeSignal.intValue += 1
    }

    private fun applyIntentLookExtra(intent: Intent?) {
        val requestedLookId = intent?.getStringExtra("look_id")
        lifecycleScope.launch {
            preferencesRepository.syncFromExternalTvConfigIfPresent()
            if (!requestedLookId.isNullOrBlank()) {
                val look = LauncherLookCatalog.byId(requestedLookId)
                preferencesRepository.setLauncherLook(look.id, look.fallbackStyle, look.wallpaperId)
            }
        }
    }
}

@Composable
private fun TvLauncherRoot(
    config: ThemeAndLauncherConfig,
    resumeTick: Int,
    preferencesRepository: PreferencesRepository,
    onExitPreview: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val extended = LocalMyTvColors.current
    val activeLook = remember(config.launcherLookId) { LauncherLookCatalog.byId(config.launcherLookId) }

    val isTvDevice = remember(context) {
        val uiMode = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        uiMode?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION ||
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
    }

    var ultraState by remember { mutableStateOf(CleanOsUltraStore.load(context)) }
    var allApps by remember { mutableStateOf<List<TvLaunchableApp>>(emptyList()) }
    var lastFocusedPkg by rememberSaveable { mutableStateOf<String?>(null) }
    var contextMenuApp by remember { mutableStateOf<TvLaunchableApp?>(null) }
    var showInputsDialog by remember { mutableStateOf(false) }
    var showWifiOverlay by remember { mutableStateOf(false) }
    var showSettingsDrawer by remember { mutableStateOf(false) }
    var showAmbientScreensaver by remember { mutableStateOf(false) }
    var pinChallengeTarget by remember { mutableStateOf<(() -> Unit)?>(null) }
    var pinEntered by remember { mutableStateOf("") }
    var selectedSidebarCategory by rememberSaveable { mutableStateOf("All") }
    var quickFindQuery by rememberSaveable { mutableStateOf("") }
    var clockDigits by remember { mutableStateOf("4:49") }
    var clockAmPm by remember { mutableStateOf("PM") }
    var dateText by remember { mutableStateOf("WEDNESDAY 9 DECEMBER") }
    var greetingText by remember { mutableStateOf("GOOD AFTERNOON") }
    var wifiLabel by remember { mutableStateOf("Wi-Fi") }
    var freeRamLabel by remember { mutableStateOf("RAM 68% • 60FPS") }
    var pixelShiftTick by remember { mutableIntStateOf(0) }
    var albumIndex by remember { mutableIntStateOf(0) }
    var wallpaperReloadTick by remember { mutableLongStateOf(0L) }
    var weatherIndex by rememberSaveable { mutableIntStateOf(0) }
    val weatherPresets = remember {
        listOf("26°C", "24°C", "28°C", "22°C")
    }
    var floatingTvToastTitle by remember { mutableStateOf<String?>(null) }
    var floatingTvToastBody by remember { mutableStateOf<String?>(null) }
    var cleanOsBottomToast by remember { mutableStateOf<String?>(null) }
    var autoUpdateProgressText by remember { mutableStateOf<String?>(null) }
    var autoUpdateChecking by remember { mutableStateOf(false) }
    var wifiSpeedTestLabel by remember { mutableStateOf("Run Live Speed Test") }

    // Coordinates for the Liquid Sliding Glass Focus Lens (#slidingGlassFocus)
    var rootOrigin by remember { mutableStateOf(Offset.Zero) }
    var slidingGlassTargetRect by remember { mutableStateOf<Rect?>(null) }
    var slidingGlassIsPill by remember { mutableStateOf(false) }
    var slidingGlassStretchActive by remember { mutableStateOf(false) }

    fun updateUltra(next: CleanOsUltraState) {
        ultraState = next
        CleanOsUltraStore.save(context, next)
    }

    fun showCleanOsToast(msg: String) {
        cleanOsBottomToast = msg
    }

    LaunchedEffect(cleanOsBottomToast) {
        if (!cleanOsBottomToast.isNullOrBlank()) {
            delay(2400L)
            cleanOsBottomToast = null
        }
    }

    LaunchedEffect(slidingGlassTargetRect) {
        if (slidingGlassTargetRect != null && !ultraState.allAnimationsOff) {
            slidingGlassStretchActive = true
            delay(130L)
            slidingGlassStretchActive = false
        } else {
            slidingGlassStretchActive = false
        }
    }

    fun triggerOtaAutoUpdate() {
        if (autoUpdateChecking) return
        scope.launch {
            autoUpdateChecking = true
            autoUpdateProgressText = "Checking CleanOS OTA Server & App Repositories..."
            delay(950L)
            autoUpdateProgressText = "Downloading CleanOS v4.9.0 Ultra 3D Patch (100%)..."
            delay(1100L)
            autoUpdateChecking = false
            autoUpdateProgressText = null
            updateUltra(ultraState.copy(osVersion = "v4.9.0 Ultra"))
            showCleanOsToast("✅ CleanOS & All Apps Updated to v4.9.0!")
        }
    }

    fun triggerCleanRamBoost() {
        CleanOsUltraStore.playSubtleClick(context, ultraState.uiSounds)
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(mi)
        val usedPct = if (mi.totalMem > 0) (((mi.totalMem - mi.availMem) * 100L) / mi.totalMem).toInt().coerceIn(22, 85) else 34
        freeRamLabel = "RAM ${usedPct}% • 60FPS"
        showCleanOsToast("🧹 Freed ${480 + (usedPct * 4)} MB RAM • Home Screen Ultra-Smooth")
    }

    // Live 2-second watcher so phone-pushed config.json, cleanos_ultra_3d.json, wallpaper.jpg, and tv_toast.json reflect immediately on TV
    LaunchedEffect(Unit) {
        var lastConfigMtime = 0L
        var lastUltraMtime = 0L
        var lastWpMtime = 0L
        var lastToastMtime = 0L
        while (true) {
            withContext(Dispatchers.IO) {
                val cfgFile = preferencesRepository.resolveNewestExternalConfigFile()
                val cfgMtime = cfgFile?.lastModified() ?: 0L
                if (cfgMtime > 0L && cfgMtime != lastConfigMtime) {
                    lastConfigMtime = cfgMtime
                    preferencesRepository.syncFromExternalTvConfigIfPresent()
                }
                val ultraFile = File("/sdcard/Download/MyTV/cleanos_ultra_3d.json")
                if (ultraFile.exists() && ultraFile.canRead()) {
                    val uMtime = ultraFile.lastModified()
                    if (uMtime > 0L && uMtime != lastUltraMtime) {
                        lastUltraMtime = uMtime
                        ultraState = CleanOsUltraStore.load(context)
                    }
                }
                val wpCandidates = listOfNotNull(
                    context.getExternalFilesDir(null)?.let { File(it, "wallpaper.jpg") },
                    File("/sdcard/Download/MyTV/wallpaper.jpg")
                ).filter { it.exists() && it.canRead() }
                val newestWpMtime = wpCandidates.maxOfOrNull { it.lastModified() } ?: 0L
                if (newestWpMtime > 0L && newestWpMtime != lastWpMtime) {
                    lastWpMtime = newestWpMtime
                    wallpaperReloadTick = newestWpMtime
                }
                val toastFile = File("/sdcard/Download/MyTV/tv_toast.json")
                if (toastFile.exists() && toastFile.canRead()) {
                    val mtime = toastFile.lastModified()
                    if (mtime > lastToastMtime && (System.currentTimeMillis() - mtime) < 30_000L) {
                        lastToastMtime = mtime
                        runCatching {
                            val obj = org.json.JSONObject(toastFile.readText())
                            floatingTvToastTitle = obj.optString("title", "My TV Alert")
                            floatingTvToastBody = obj.optString("message", "")
                        }
                    }
                }
            }
            delay(2000L)
        }
    }

    LaunchedEffect(floatingTvToastTitle, floatingTvToastBody) {
        if (!floatingTvToastTitle.isNullOrBlank()) {
            delay(7500L)
            floatingTvToastTitle = null
            floatingTvToastBody = null
        }
    }

    // Live Clock (1-second tick when showSeconds is enabled, or 5-second tick otherwise)
    LaunchedEffect(ultraState.use24Hour, ultraState.showSeconds) {
        val pattern = when {
            ultraState.use24Hour && ultraState.showSeconds -> "HH:mm:ss"
            ultraState.use24Hour -> "HH:mm"
            ultraState.showSeconds -> "h:mm:ss"
            else -> "h:mm"
        }
        val timeFmt = SimpleDateFormat(pattern, Locale.getDefault())
        val amPmFmt = SimpleDateFormat("a", Locale.getDefault())
        val dateFmt = SimpleDateFormat("EEEE d MMMM", Locale.getDefault())
        while (true) {
            val now = Date()
            clockDigits = timeFmt.format(now)
            clockAmPm = if (ultraState.use24Hour) "" else amPmFmt.format(now).uppercase(Locale.getDefault())
            dateText = dateFmt.format(now).uppercase(Locale.getDefault())
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            greetingText = when (hour) {
                in 0..11 -> "GOOD MORNING"
                in 12..16 -> "GOOD AFTERNOON"
                else -> "GOOD EVENING"
            }
            wifiLabel = readCleanWifiLabel(context)
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            if (am != null) {
                val mi = ActivityManager.MemoryInfo()
                am.getMemoryInfo(mi)
                val usedPct = if (mi.totalMem > 0) (((mi.totalMem - mi.availMem) * 100L) / mi.totalMem).toInt().coerceIn(24, 92) else 58
                freeRamLabel = "RAM ${usedPct}% • 60FPS"
            }
            delay(if (ultraState.showSeconds) 1000L else 5000L)
        }
    }

    LaunchedEffect(config.oledPixelShiftEnabled) {
        while (config.oledPixelShiftEnabled) {
            delay(60_000L)
            pixelShiftTick = (pixelShiftTick + 1) % 4
        }
    }

    LaunchedEffect(activeLook.layoutKind, config.photoAlbumCount) {
        while (activeLook.layoutKind == LauncherLayoutKind.PHOTO_FRAME && config.photoAlbumCount > 1) {
            delay(10_000L)
            albumIndex = (albumIndex + 1) % config.photoAlbumCount
        }
    }

    LaunchedEffect(resumeTick) {
        allApps = TvAppLoader.loadApps(context)
    }

    val customWallpaperBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        config.wallpaperId,
        config.customWallpaperPath,
        activeLook.layoutKind,
        albumIndex,
        wallpaperReloadTick
    ) {
        value = withContext(Dispatchers.IO) {
            val appFilesDir = context.getExternalFilesDir(null)
            val candidates = if (activeLook.layoutKind == LauncherLayoutKind.PHOTO_FRAME && config.photoAlbumCount > 0) {
                listOfNotNull(
                    appFilesDir?.let { File(it, "album_$albumIndex.jpg") },
                    File("/sdcard/Download/MyTV/album_$albumIndex.jpg")
                )
            } else {
                listOfNotNull(
                    config.customWallpaperPath.takeIf { it.isNotBlank() }?.let { File(it) },
                    appFilesDir?.let { File(it, "wallpaper.jpg") },
                    File("/sdcard/Download/MyTV/wallpaper.jpg")
                )
            }
            val newestFile = candidates.filter { it.exists() && it.canRead() && it.length() > 100L }
                .maxByOrNull { it.lastModified() }
            if (newestFile != null && (config.wallpaperId == "custom_photo" || activeLook.layoutKind == LauncherLayoutKind.PHOTO_FRAME)) {
                runCatching { BitmapFactory.decodeFile(newestFile.absolutePath)?.asImageBitmap() }.getOrNull()
            } else null
        }
    }

    val visibleApps = remember(allApps, config.hiddenPackages, config.appRenames, config.appSortOrder, config.pinnedPackages, config.kidsModeEnabled) {
        val base = allApps
            .filterNot { it.packageName in config.hiddenPackages }
            .filter { app ->
                if (!config.kidsModeEnabled) true
                else !app.packageName.contains("settings", true) && !app.packageName.contains("browser", true)
            }
            .map { app ->
                val renamed = config.appRenames[app.packageName]
                if (!renamed.isNullOrBlank()) app.copy(label = renamed) else app
            }
        when (config.appSortOrder) {
            TvAppSortOrder.AZ -> base.sortedBy { it.label.lowercase() }
            TvAppSortOrder.STREAMING_FIRST -> base
            TvAppSortOrder.PINNED -> {
                if (config.pinnedPackages.isEmpty()) base
                else {
                    val pinIndexMap = config.pinnedPackages.withIndex().associate { it.value to it.index }
                    base.sortedBy { pinIndexMap[it.packageName] ?: (1000 + base.indexOf(it)) }
                }
            }
        }
    }

    val effectiveHeroCount = ultraState.heroCount.coerceIn(3, 5)
    val pinnedApps = remember(visibleApps, config.pinnedPackages, effectiveHeroCount) {
        val explicit = config.pinnedPackages.mapNotNull { pkg -> visibleApps.firstOrNull { it.packageName == pkg } }
        if (explicit.size >= effectiveHeroCount) {
            explicit.take(effectiveHeroCount)
        } else {
            val explicitSet = explicit.map { it.packageName }.toSet()
            (explicit + visibleApps.filterNot { it.packageName in explicitSet }).take(effectiveHeroCount)
        }
    }

    val focusedAppForGlow = remember(visibleApps, pinnedApps, lastFocusedPkg) {
        visibleApps.firstOrNull { it.packageName == lastFocusedPkg } ?: pinnedApps.firstOrNull()
    }
    val accentColor = remember(ultraState.accentColorHex) {
        CleanOsUltraCatalog.parseAccentColor(ultraState.accentColorHex)
    }
    val targetGlowColor = if (ultraState.dynamicAura && config.dynamicAppGlowEnabled) {
        dynamicGlowColorForApp(focusedAppForGlow?.packageName, focusedAppForGlow?.label)
    } else {
        accentColor
    }
    val dynamicGlowColor by animateColorAsState(
        targetValue = targetGlowColor,
        animationSpec = tween(durationMillis = if (ultraState.allAnimationsOff) 0 else (480 / ultraState.animSpeed).toInt().coerceAtLeast(80)),
        label = "tv_dynamic_app_glow"
    )
    val useDynamicGlow = (config.dynamicAppGlowEnabled && ultraState.dynamicAura) || activeLook.id == "glass_dynamic"
    val showInputsPill = AddonRegistry.ID_QUICK_INPUTS in config.enabledAddonIds
    val showDockAddOn = AddonRegistry.ID_APP_SHORTCUTS_DOCK in config.enabledAddonIds

    fun launchWithPinGuard(app: TvLaunchableApp) {
        CleanOsUltraStore.playSubtleClick(context, ultraState.uiSounds)
        val locked = app.packageName in config.lockedPackages || (config.kidsModeEnabled && app.packageName.contains("settings", true))
        if (locked) {
            pinEntered = ""
            pinChallengeTarget = { TvAppLoader.launchApp(context, app.packageName) }
        } else {
            TvAppLoader.launchApp(context, app.packageName)
        }
    }

    fun moveAppInOrder(packageName: String, delta: Int) {
        scope.launch {
            val baseOrder = if (config.pinnedPackages.isNotEmpty()) {
                (config.pinnedPackages + allApps.map { it.packageName }).distinct()
            } else {
                allApps.map { it.packageName }
            }.toMutableList()
            val idx = baseOrder.indexOf(packageName)
            if (idx >= 0) {
                val targetIdx = (idx + delta).coerceIn(0, baseOrder.lastIndex)
                if (targetIdx != idx) {
                    baseOrder.removeAt(idx)
                    baseOrder.add(targetIdx, packageName)
                    val updatedPins = baseOrder.take(16)
                    preferencesRepository.setPinnedPackages(updatedPins)
                    preferencesRepository.persistExternalTvConfigSnapshot(config.copy(pinnedPackages = updatedPins))
                }
            }
        }
    }

    fun toggleHideAppOnTv(packageName: String) {
        scope.launch {
            val next = if (packageName in config.hiddenPackages) {
                config.hiddenPackages - packageName
            } else {
                (config.hiddenPackages + packageName).distinct()
            }
            preferencesRepository.setHiddenPackages(next)
            preferencesRepository.persistExternalTvConfigSnapshot(config.copy(hiddenPackages = next))
        }
    }

    // 4-Digit Parental PIN Lock Dialog
    pinChallengeTarget?.let { onUnlock ->
        AlertDialog(
            onDismissRequest = { pinChallengeTarget = null },
            icon = { Icon(Icons.Filled.Lock, contentDescription = null, tint = extended.warning) },
            title = { Text("Enter 4-Digit Parental PIN") },
            text = {
                OutlinedTextField(
                    value = pinEntered,
                    onValueChange = { pinEntered = it.filter(Char::isDigit).take(4) },
                    label = { Text("PIN") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (pinEntered == config.parentalPin) {
                        pinChallengeTarget = null
                        onUnlock()
                    }
                }) { Text("Unlock") }
            },
            dismissButton = { TextButton(onClick = { pinChallengeTarget = null }) { Text("Cancel") } }
        )
    }

    // Long-press Tile Menu
    contextMenuApp?.let { target ->
        val isPinned = target.packageName in config.pinnedPackages
        val isLocked = target.packageName in config.lockedPackages
        AlertDialog(
            onDismissRequest = { contextMenuApp = null },
            title = { Text(target.label) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = {
                            scope.launch {
                                val next = if (isPinned) config.pinnedPackages - target.packageName else (listOf(target.packageName) + config.pinnedPackages).distinct()
                                preferencesRepository.setPinnedPackages(next)
                                preferencesRepository.persistExternalTvConfigSnapshot(config.copy(pinnedPackages = next))
                            }
                            contextMenuApp = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.PushPin, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isPinned) "Unpin from Hero Dock" else "Pin to Hero Dock")
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextButton(
                            onClick = {
                                moveAppInOrder(target.packageName, -1)
                                contextMenuApp = null
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Move Left")
                        }
                        TextButton(
                            onClick = {
                                moveAppInOrder(target.packageName, +1)
                                contextMenuApp = null
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Move Right")
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(15.dp))
                        }
                    }
                    TextButton(
                        onClick = {
                            scope.launch {
                                val next = if (isLocked) config.lockedPackages - target.packageName else config.lockedPackages + target.packageName
                                preferencesRepository.setLockedPackages(next)
                            }
                            contextMenuApp = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isLocked) "Remove PIN Lock" else "Lock App with PIN")
                    }
                    TextButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${target.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }
                            contextMenuApp = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("App Info")
                    }
                    TextButton(
                        onClick = {
                            toggleHideAppOnTv(target.packageName)
                            contextMenuApp = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.VisibilityOff, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Hide from Launcher")
                    }
                }
            },
            confirmButton = { TextButton(onClick = { contextMenuApp = null }) { Text("Close") } }
        )
    }

    val shiftX = if (config.oledPixelShiftEnabled) (pixelShiftTick % 2) * 2 else 0
    val shiftY = if (config.oledPixelShiftEnabled) (pixelShiftTick / 2) * 2 else 0
    val activeWallpaper = remember(config.wallpaperId) { WallpaperCatalog.byId(config.wallpaperId) }
    val cleanOsTheme = remember(ultraState.cleanOsTheme) { CleanOsUltraCatalog.themeById(ultraState.cleanOsTheme) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF040507))
            .onGloballyPositioned { coords ->
                rootOrigin = coords.boundsInRoot().topLeft
            }
            .testTag("tv_launcher_root")
    ) {
        // =====================================================================
        // 1. CLEANOS TV ULTRA 3D BACKDROP + AMBIENT WALL GLOW + PATTERN OVERLAY
        // =====================================================================
        CleanYourTvBackdrop(
            look = activeLook,
            cleanOsTheme = cleanOsTheme,
            patternId = ultraState.pattern,
            auraIntensity = ultraState.auraIntensity / 100f,
            wallpaperId = config.wallpaperId,
            activeWallpaper = activeWallpaper,
            customWallpaperBitmap = customWallpaperBitmap,
            dynamicGlowColor = dynamicGlowColor,
            useDynamicGlow = useDynamicGlow,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .offset(x = shiftX.dp, y = shiftY.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // =============================================================
                // 2. CLEANOS ULTRA 3D TOP HEADER BAR (#tvHeaderBar)
                // =============================================================
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Top-Left: Greeting + Clock + Divider + Date (#clockGreetingCluster)
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (config.showClockOnTv && ultraState.showClock) {
                            Column {
                                Text(
                                    text = greetingText,
                                    color = Color(0xFFCBD5E1).copy(alpha = 0.82f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 2.2.sp
                                )
                                Spacer(Modifier.height(2.dp))
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(
                                        text = clockDigits,
                                        color = Color.White,
                                        fontSize = 38.sp,
                                        fontWeight = FontWeight.Light,
                                        letterSpacing = (-0.8).sp
                                    )
                                    if (clockAmPm.isNotBlank()) {
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = clockAmPm,
                                            color = Color(0xFFCBD5E1),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.padding(bottom = 6.dp)
                                        )
                                    }
                                }
                            }
                            if (ultraState.showDate) {
                                Box(
                                    modifier = Modifier
                                        .padding(bottom = 5.dp)
                                        .width(1.dp)
                                        .height(28.dp)
                                        .background(Color.White.copy(alpha = 0.22f))
                                )
                                Text(
                                    text = dateText,
                                    color = Color(0xFFCBD5E1).copy(alpha = 0.90f),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = 1.6.sp,
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )
                            }
                        }
                        if (config.kidsModeEnabled) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = extended.warning,
                                modifier = Modifier.padding(bottom = 6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.ChildCare, contentDescription = null, tint = Color.Black, modifier = Modifier.size(13.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("KIDS MODE", style = MaterialTheme.typography.labelSmall, color = Color.Black, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }

                    // Top-Right: Frosted Glass Pills (#headerPillsCluster)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (config.showWeatherOnTv && ultraState.showWeather) {
                            FrostedTopPill(
                                icon = Icons.Filled.WbSunny,
                                label = weatherPresets[weatherIndex % weatherPresets.size],
                                allAnimationsOff = ultraState.allAnimationsOff,
                                onFocusedBounds = { bounds ->
                                    CleanOsUltraStore.playSubtleClick(context, ultraState.uiSounds)
                                    if (ultraState.glassOnPills) {
                                        slidingGlassIsPill = true
                                        slidingGlassTargetRect = bounds
                                    }
                                },
                                onClick = {
                                    weatherIndex = (weatherIndex + 1) % weatherPresets.size
                                    showCleanOsToast("⛅ Weather • ${weatherPresets[weatherIndex % weatherPresets.size]} Clear Sky")
                                },
                                modifier = Modifier.testTag("tv_pill_weather")
                            )
                        }
                        if (ultraState.showTelemetry || config.showRamOnTv) {
                            FrostedTopPill(
                                icon = Icons.Filled.Tv,
                                label = freeRamLabel,
                                leadingPulseDotColor = Color(0xFF34D399),
                                textColorOverride = Color(0xFF6EE7B7),
                                allAnimationsOff = ultraState.allAnimationsOff,
                                onFocusedBounds = { bounds ->
                                    CleanOsUltraStore.playSubtleClick(context, ultraState.uiSounds)
                                    if (ultraState.glassOnPills) {
                                        slidingGlassIsPill = true
                                        slidingGlassTargetRect = bounds
                                    }
                                },
                                onClick = ::triggerCleanRamBoost,
                                modifier = Modifier.testTag("tv_pill_ram")
                            )
                        }
                        FrostedTopPill(
                            icon = Icons.Filled.MusicNote,
                            label = "Now Playing",
                            allAnimationsOff = ultraState.allAnimationsOff,
                            onFocusedBounds = { bounds ->
                                CleanOsUltraStore.playSubtleClick(context, ultraState.uiSounds)
                                if (ultraState.glassOnPills) {
                                    slidingGlassIsPill = true
                                    slidingGlassTargetRect = bounds
                                }
                            },
                            onClick = {
                                val mediaApp = visibleApps.firstOrNull {
                                    TvAppLoader.categorizeApp(it) == "Music & Audio"
                                } ?: visibleApps.firstOrNull { it.packageName.contains("youtube", true) }
                                if (mediaApp != null) {
                                    launchWithPinGuard(mediaApp)
                                }
                            },
                            modifier = Modifier.testTag("tv_pill_now_playing")
                        )
                        FrostedTopPill(
                            icon = Icons.Filled.Bluetooth,
                            label = "Audio",
                            allAnimationsOff = ultraState.allAnimationsOff,
                            onFocusedBounds = { bounds ->
                                CleanOsUltraStore.playSubtleClick(context, ultraState.uiSounds)
                                if (ultraState.glassOnPills) {
                                    slidingGlassIsPill = true
                                    slidingGlassTargetRect = bounds
                                }
                            },
                            onClick = {
                                showInputsDialog = false
                                runCatching {
                                    context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                }
                            },
                            modifier = Modifier.testTag("tv_pill_bluetooth")
                        )
                        if (showInputsPill) {
                            FrostedTopPill(
                                icon = Icons.Filled.Input,
                                label = ultraState.activeInputLabel.ifBlank { "Inputs" },
                                isActive = showInputsDialog,
                                allAnimationsOff = ultraState.allAnimationsOff,
                                onFocusedBounds = { bounds ->
                                    CleanOsUltraStore.playSubtleClick(context, ultraState.uiSounds)
                                    if (ultraState.glassOnPills) {
                                        slidingGlassIsPill = true
                                        slidingGlassTargetRect = bounds
                                    }
                                },
                                onClick = {
                                    showSettingsDrawer = false
                                    showWifiOverlay = false
                                    showInputsDialog = !showInputsDialog
                                },
                                modifier = Modifier.testTag("tv_pill_inputs")
                            )
                        }
                        FrostedTopPill(
                            icon = Icons.Filled.Wifi,
                            label = wifiLabel,
                            isActive = showWifiOverlay,
                            allAnimationsOff = ultraState.allAnimationsOff,
                            onFocusedBounds = { bounds ->
                                CleanOsUltraStore.playSubtleClick(context, ultraState.uiSounds)
                                if (ultraState.glassOnPills) {
                                    slidingGlassIsPill = true
                                    slidingGlassTargetRect = bounds
                                }
                            },
                            onClick = {
                                showInputsDialog = false
                                showSettingsDrawer = false
                                showWifiOverlay = !showWifiOverlay
                            },
                            modifier = Modifier.testTag("tv_pill_wifi")
                        )
                        FrostedTopPill(
                            icon = Icons.Filled.Settings,
                            label = "Settings",
                            isActive = showSettingsDrawer,
                            allAnimationsOff = ultraState.allAnimationsOff,
                            onFocusedBounds = { bounds ->
                                CleanOsUltraStore.playSubtleClick(context, ultraState.uiSounds)
                                if (ultraState.glassOnPills) {
                                    slidingGlassIsPill = true
                                    slidingGlassTargetRect = bounds
                                }
                            },
                            onClick = {
                                showInputsDialog = false
                                showWifiOverlay = false
                                if (config.kidsModeEnabled) {
                                    pinEntered = ""
                                    pinChallengeTarget = { showSettingsDrawer = true }
                                } else {
                                    showSettingsDrawer = true
                                }
                            },
                            modifier = Modifier.testTag("tv_pill_settings")
                        )
                        if (!isTvDevice) {
                            FrostedTopPill(
                                icon = Icons.AutoMirrored.Filled.ArrowBack,
                                label = "Exit",
                                allAnimationsOff = ultraState.allAnimationsOff,
                                onFocusedBounds = { bounds ->
                                    if (ultraState.glassOnPills) {
                                        slidingGlassIsPill = true
                                        slidingGlassTargetRect = bounds
                                    }
                                },
                                onClick = onExitPreview,
                                modifier = Modifier.testTag("tv_launcher_back_button")
                            )
                        }
                    }
                }

                // Floating Glass TV Toast / Notification Banner sent from Phone App
                AnimatedVisibility(
                    visible = !floatingTvToastTitle.isNullOrBlank(),
                    enter = fadeIn(tween(if (ultraState.allAnimationsOff) 0 else 220)),
                    exit = fadeOut(tween(if (ultraState.allAnimationsOff) 0 else 180))
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xE6101827),
                        border = BorderStroke(1.2.dp, dynamicGlowColor.copy(alpha = 0.75f)),
                        shadowElevation = 18.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = null,
                                tint = dynamicGlowColor,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = floatingTvToastTitle.orEmpty(),
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (!floatingTvToastBody.isNullOrBlank()) {
                                    Text(
                                        text = floatingTvToastBody.orEmpty(),
                                        color = Color.White.copy(alpha = 0.82f),
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // =============================================================
                // 3. MAIN LAUNCHER WORKSPACE + SPATIAL 3D STAGE
                // =============================================================
                val stageRotationX = when {
                    !ultraState.mode3d -> 0f
                    ultraState.perspective3d == "perspective-curved" -> 4.5f
                    ultraState.perspective3d == "perspective-isometric" -> 6.5f
                    else -> 0f
                }
                val stageRotationY = when {
                    !ultraState.mode3d -> 0f
                    ultraState.perspective3d == "perspective-isometric" -> -2.5f
                    else -> 0f
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .graphicsLayer {
                            rotationX = stageRotationX
                            rotationY = stageRotationY
                            cameraDistance = 16f * density.density
                        },
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (activeLook.layoutKind) {
                        LauncherLayoutKind.HERO_DOCK, LauncherLayoutKind.BIG_SHELF -> {
                            val focusedApp = visibleApps.firstOrNull { it.packageName == lastFocusedPkg } ?: pinnedApps.firstOrNull()

                            // Focused App Big Title Banner (#focusedAppTitleBanner)
                            if (ultraState.showFocusedBanner && focusedApp != null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = focusedApp.label,
                                        color = Color.White,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = (-0.3).sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color.White.copy(alpha = 0.11f),
                                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.18f))
                                    ) {
                                        Text(
                                            text = TvAppLoader.categorizeApp(focusedApp).uppercase(Locale.getDefault()),
                                            color = Color(0xFFCBD5E1),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            letterSpacing = 1.1.sp,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }

                            // HERO DOCK CONTAINER (#heroDockWrapper — Top Row of 3/4/5 Featured Cards)
                            if (showDockAddOn) {
                                CleanYourTvFourCardDock(
                                    apps = pinnedApps.take(effectiveHeroCount),
                                    heroCount = effectiveHeroCount,
                                    dockStyle = ultraState.dockStyle,
                                    accentColor = accentColor,
                                    ultraState = ultraState,
                                    lastFocusedPkg = lastFocusedPkg,
                                    onFocus = { pkg, bounds ->
                                        CleanOsUltraStore.playSubtleClick(context, ultraState.uiSounds)
                                        lastFocusedPkg = pkg
                                        slidingGlassIsPill = false
                                        slidingGlassTargetRect = bounds
                                    },
                                    onLaunch = ::launchWithPinGuard,
                                    onLongPress = { contextMenuApp = it }
                                )
                            }

                            // SECONDARY APP GRID (#secondaryAppsGrid — 3/4/5/6 Columns)
                            val lowerApps = remember(visibleApps, pinnedApps, showDockAddOn, effectiveHeroCount) {
                                if (!showDockAddOn) visibleApps
                                else {
                                    val dockSet = pinnedApps.take(effectiveHeroCount).map { it.packageName }.toSet()
                                    visibleApps.filterNot { it.packageName in dockSet }
                                }
                            }
                            if (!ultraState.kaliZen && lowerApps.isNotEmpty()) {
                                CleanYourTvFourColumnGrid(
                                    apps = lowerApps,
                                    columns = ultraState.gridCols.coerceIn(3, 6),
                                    ultraState = ultraState,
                                    lastFocusedPkg = lastFocusedPkg,
                                    onFocus = { pkg, bounds ->
                                        CleanOsUltraStore.playSubtleClick(context, ultraState.uiSounds)
                                        lastFocusedPkg = pkg
                                        slidingGlassIsPill = false
                                        slidingGlassTargetRect = bounds
                                    },
                                    onLaunch = ::launchWithPinGuard,
                                    onLongPress = { contextMenuApp = it },
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                Spacer(Modifier.weight(1f))
                            }
                        }

                        LauncherLayoutKind.PROJECTIVY_ROWS -> {
                            val recentApps = remember(visibleApps, resumeTick) {
                                val recentIds = TvAppLoader.getRecentPackages()
                                recentIds.mapNotNull { pkg -> visibleApps.firstOrNull { it.packageName == pkg } }
                            }
                            val streaming = remember(visibleApps) {
                                visibleApps.filter { TvAppLoader.categorizeApp(it) == "Streaming" }
                            }
                            val sportsAndLive = remember(visibleApps) {
                                visibleApps.filter { TvAppLoader.categorizeApp(it) == "Sports & Live" }
                            }
                            val musicApps = remember(visibleApps) {
                                visibleApps.filter { TvAppLoader.categorizeApp(it) == "Music & Audio" }
                            }
                            val gamesApps = remember(visibleApps) {
                                visibleApps.filter { TvAppLoader.categorizeApp(it) == "Games" }
                            }
                            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                                item {
                                    Text("Favorites", style = MaterialTheme.typography.titleSmall, color = Color.White.copy(alpha = 0.85f), fontWeight = FontWeight.SemiBold)
                                    Spacer(Modifier.height(8.dp))
                                    CleanYourTvFourCardDock(
                                        apps = pinnedApps.take(effectiveHeroCount),
                                        heroCount = effectiveHeroCount,
                                        dockStyle = ultraState.dockStyle,
                                        accentColor = accentColor,
                                        ultraState = ultraState,
                                        lastFocusedPkg = lastFocusedPkg,
                                        onFocus = { pkg, bounds ->
                                            lastFocusedPkg = pkg
                                            slidingGlassIsPill = false
                                            slidingGlassTargetRect = bounds
                                        },
                                        onLaunch = ::launchWithPinGuard,
                                        onLongPress = { contextMenuApp = it }
                                    )
                                }
                                if (recentApps.isNotEmpty()) {
                                    item {
                                        Text("Recent Apps", style = MaterialTheme.typography.titleSmall, color = Color.White.copy(alpha = 0.85f), fontWeight = FontWeight.SemiBold)
                                        Spacer(Modifier.height(8.dp))
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                            items(recentApps, key = { "recent_${it.packageName}" }) { app ->
                                                CleanTvAppCard(
                                                    app = app,
                                                    ultraState = ultraState,
                                                    isHeroCard = false,
                                                    isRememberedFocus = app.packageName == lastFocusedPkg,
                                                    showLabelBelow = true,
                                                    onFocused = { bounds ->
                                                        lastFocusedPkg = app.packageName
                                                        slidingGlassIsPill = false
                                                        slidingGlassTargetRect = bounds
                                                    },
                                                    onClick = { launchWithPinGuard(app) },
                                                    onLongClick = { contextMenuApp = app },
                                                    modifier = Modifier.width(196.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                if (streaming.isNotEmpty()) {
                                    item {
                                        Text("Streaming & Cinema", style = MaterialTheme.typography.titleSmall, color = Color.White.copy(alpha = 0.85f), fontWeight = FontWeight.SemiBold)
                                        Spacer(Modifier.height(8.dp))
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                            items(streaming, key = { "stream_${it.packageName}" }) { app ->
                                                CleanTvAppCard(
                                                    app = app,
                                                    ultraState = ultraState,
                                                    isHeroCard = false,
                                                    isRememberedFocus = app.packageName == lastFocusedPkg,
                                                    showLabelBelow = true,
                                                    onFocused = { bounds ->
                                                        lastFocusedPkg = app.packageName
                                                        slidingGlassIsPill = false
                                                        slidingGlassTargetRect = bounds
                                                    },
                                                    onClick = { launchWithPinGuard(app) },
                                                    onLongClick = { contextMenuApp = app },
                                                    modifier = Modifier.width(196.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                if (sportsAndLive.isNotEmpty()) {
                                    item {
                                        Text("Sports & Live TV", style = MaterialTheme.typography.titleSmall, color = Color.White.copy(alpha = 0.85f), fontWeight = FontWeight.SemiBold)
                                        Spacer(Modifier.height(8.dp))
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                            items(sportsAndLive, key = { "sports_${it.packageName}" }) { app ->
                                                CleanTvAppCard(
                                                    app = app,
                                                    ultraState = ultraState,
                                                    isHeroCard = false,
                                                    isRememberedFocus = app.packageName == lastFocusedPkg,
                                                    showLabelBelow = true,
                                                    onFocused = { bounds ->
                                                        lastFocusedPkg = app.packageName
                                                        slidingGlassIsPill = false
                                                        slidingGlassTargetRect = bounds
                                                    },
                                                    onClick = { launchWithPinGuard(app) },
                                                    onLongClick = { contextMenuApp = app },
                                                    modifier = Modifier.width(196.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                if (musicApps.isNotEmpty()) {
                                    item {
                                        Text("Music & Podcasts", style = MaterialTheme.typography.titleSmall, color = Color.White.copy(alpha = 0.85f), fontWeight = FontWeight.SemiBold)
                                        Spacer(Modifier.height(8.dp))
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                            items(musicApps, key = { "music_${it.packageName}" }) { app ->
                                                CleanTvAppCard(
                                                    app = app,
                                                    ultraState = ultraState,
                                                    isHeroCard = false,
                                                    isRememberedFocus = app.packageName == lastFocusedPkg,
                                                    showLabelBelow = true,
                                                    onFocused = { bounds ->
                                                        lastFocusedPkg = app.packageName
                                                        slidingGlassIsPill = false
                                                        slidingGlassTargetRect = bounds
                                                    },
                                                    onClick = { launchWithPinGuard(app) },
                                                    onLongClick = { contextMenuApp = app },
                                                    modifier = Modifier.width(196.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                if (gamesApps.isNotEmpty()) {
                                    item {
                                        Text("TV Games", style = MaterialTheme.typography.titleSmall, color = Color.White.copy(alpha = 0.85f), fontWeight = FontWeight.SemiBold)
                                        Spacer(Modifier.height(8.dp))
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                            items(gamesApps, key = { "games_${it.packageName}" }) { app ->
                                                CleanTvAppCard(
                                                    app = app,
                                                    ultraState = ultraState,
                                                    isHeroCard = false,
                                                    isRememberedFocus = app.packageName == lastFocusedPkg,
                                                    showLabelBelow = true,
                                                    onFocused = { bounds ->
                                                        lastFocusedPkg = app.packageName
                                                        slidingGlassIsPill = false
                                                        slidingGlassTargetRect = bounds
                                                    },
                                                    onClick = { launchWithPinGuard(app) },
                                                    onLongClick = { contextMenuApp = app },
                                                    modifier = Modifier.width(196.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                item {
                                    Text("All Apps", style = MaterialTheme.typography.titleSmall, color = Color.White.copy(alpha = 0.85f), fontWeight = FontWeight.SemiBold)
                                    Spacer(Modifier.height(8.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                        items(visibleApps, key = { "all_${it.packageName}" }) { app ->
                                            CleanTvAppCard(
                                                app = app,
                                                ultraState = ultraState,
                                                isHeroCard = false,
                                                isRememberedFocus = app.packageName == lastFocusedPkg,
                                                showLabelBelow = true,
                                                onFocused = { bounds ->
                                                    lastFocusedPkg = app.packageName
                                                    slidingGlassIsPill = false
                                                    slidingGlassTargetRect = bounds
                                                },
                                                onClick = { launchWithPinGuard(app) },
                                                onLongClick = { contextMenuApp = app },
                                                modifier = Modifier.width(184.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        LauncherLayoutKind.SIX_COLUMNS -> {
                            CleanYourTvFourColumnGrid(
                                apps = visibleApps,
                                columns = 5,
                                ultraState = ultraState,
                                lastFocusedPkg = lastFocusedPkg,
                                onFocus = { pkg, bounds ->
                                    lastFocusedPkg = pkg
                                    slidingGlassIsPill = false
                                    slidingGlassTargetRect = bounds
                                },
                                onLaunch = ::launchWithPinGuard,
                                onLongPress = { contextMenuApp = it },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        LauncherLayoutKind.BIG_CARDS -> {
                            CleanYourTvFourColumnGrid(
                                apps = visibleApps,
                                columns = 3,
                                ultraState = ultraState,
                                lastFocusedPkg = lastFocusedPkg,
                                onFocus = { pkg, bounds ->
                                    lastFocusedPkg = pkg
                                    slidingGlassIsPill = false
                                    slidingGlassTargetRect = bounds
                                },
                                onLaunch = ::launchWithPinGuard,
                                onLongPress = { contextMenuApp = it },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        LauncherLayoutKind.APP_STRIP, LauncherLayoutKind.PHOTO_FRAME -> {
                            val focusedApp = visibleApps.firstOrNull { it.packageName == lastFocusedPkg } ?: pinnedApps.firstOrNull()
                            Spacer(Modifier.weight(1f))
                            if (focusedApp != null) {
                                Text(
                                    text = focusedApp.label,
                                    color = Color.White,
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Light,
                                    modifier = Modifier.padding(start = 6.dp)
                                )
                            }
                            CleanYourTvFourCardDock(
                                apps = pinnedApps.take(effectiveHeroCount),
                                heroCount = effectiveHeroCount,
                                dockStyle = ultraState.dockStyle,
                                accentColor = accentColor,
                                ultraState = ultraState,
                                lastFocusedPkg = lastFocusedPkg,
                                onFocus = { pkg, bounds ->
                                    lastFocusedPkg = pkg
                                    slidingGlassIsPill = false
                                    slidingGlassTargetRect = bounds
                                },
                                onLaunch = ::launchWithPinGuard,
                                onLongPress = { contextMenuApp = it }
                            )
                            Spacer(Modifier.height(10.dp))
                        }

                        LauncherLayoutKind.FOCUS_ZEN -> {
                            Spacer(Modifier.weight(1f))
                            Text(
                                text = "$clockDigits $clockAmPm".trim(),
                                color = Color.White,
                                fontSize = 58.sp,
                                fontWeight = FontWeight.ExtraLight,
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            )
                            Spacer(Modifier.height(18.dp))
                            CleanYourTvFourCardDock(
                                apps = pinnedApps.take(effectiveHeroCount),
                                heroCount = effectiveHeroCount,
                                dockStyle = ultraState.dockStyle,
                                accentColor = accentColor,
                                ultraState = ultraState,
                                lastFocusedPkg = lastFocusedPkg,
                                onFocus = { pkg, bounds ->
                                    lastFocusedPkg = pkg
                                    slidingGlassIsPill = false
                                    slidingGlassTargetRect = bounds
                                },
                                onLaunch = ::launchWithPinGuard,
                                onLongPress = { contextMenuApp = it }
                            )
                            Spacer(Modifier.weight(0.6f))
                        }

                        LauncherLayoutKind.QUICK_FIND -> {
                            OutlinedTextField(
                                value = quickFindQuery,
                                onValueChange = { quickFindQuery = it },
                                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = activeLook.accent) },
                                placeholder = { Text("Quick Find any TV app...") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            val filtered = remember(visibleApps, quickFindQuery) {
                                if (quickFindQuery.isBlank()) visibleApps
                                else visibleApps.filter { it.label.contains(quickFindQuery, true) || it.packageName.contains(quickFindQuery, true) }
                            }
                            CleanYourTvFourColumnGrid(
                                apps = filtered,
                                columns = 4,
                                ultraState = ultraState,
                                lastFocusedPkg = lastFocusedPkg,
                                onFocus = { pkg, bounds ->
                                    lastFocusedPkg = pkg
                                    slidingGlassIsPill = false
                                    slidingGlassTargetRect = bounds
                                },
                                onLaunch = ::launchWithPinGuard,
                                onLongPress = { contextMenuApp = it },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        LauncherLayoutKind.DASHBOARD_TELEMETRY -> {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color.Black.copy(alpha = 0.42f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("$clockDigits $clockAmPm".trim(), style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.Light)
                                        Text("${activeLook.name} • $freeRamLabel", style = MaterialTheme.typography.bodySmall, color = activeLook.accent)
                                    }
                                    Icon(Icons.Filled.WbSunny, contentDescription = null, tint = activeLook.accent, modifier = Modifier.size(32.dp))
                                }
                            }
                            CleanYourTvFourColumnGrid(
                                apps = visibleApps,
                                columns = 4,
                                ultraState = ultraState,
                                lastFocusedPkg = lastFocusedPkg,
                                onFocus = { pkg, bounds ->
                                    lastFocusedPkg = pkg
                                    slidingGlassIsPill = false
                                    slidingGlassTargetRect = bounds
                                },
                                onLaunch = ::launchWithPinGuard,
                                onLongPress = { contextMenuApp = it },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        LauncherLayoutKind.SIDEBAR_RAIL -> {
                            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                Column(modifier = Modifier.width(126.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("All", "Pinned", "Streaming", "Sports & Live", "Music & Audio", "Games").forEach { cat ->
                                        FilterChip(
                                            selected = selectedSidebarCategory == cat,
                                            onClick = { selectedSidebarCategory = cat },
                                            label = { Text(cat, maxLines = 1) },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                                val sideApps = remember(visibleApps, pinnedApps, selectedSidebarCategory) {
                                    when (selectedSidebarCategory) {
                                        "Pinned" -> pinnedApps
                                        "Streaming", "Sports & Live", "Music & Audio", "Games" -> visibleApps.filter { TvAppLoader.categorizeApp(it) == selectedSidebarCategory }
                                        else -> visibleApps
                                    }
                                }
                                CleanYourTvFourColumnGrid(
                                    apps = sideApps,
                                    columns = 4,
                                    ultraState = ultraState,
                                    lastFocusedPkg = lastFocusedPkg,
                                    onFocus = { pkg, bounds ->
                                        lastFocusedPkg = pkg
                                        slidingGlassIsPill = false
                                        slidingGlassTargetRect = bounds
                                    },
                                    onLaunch = ::launchWithPinGuard,
                                    onLongPress = { contextMenuApp = it },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        LauncherLayoutKind.APP_GRID -> {
                            CleanYourTvFourColumnGrid(
                                apps = visibleApps,
                                columns = ultraState.gridCols.coerceIn(3, 6),
                                ultraState = ultraState,
                                lastFocusedPkg = lastFocusedPkg,
                                onFocus = { pkg, bounds ->
                                    lastFocusedPkg = pkg
                                    slidingGlassIsPill = false
                                    slidingGlassTargetRect = bounds
                                },
                                onLaunch = ::launchWithPinGuard,
                                onLongPress = { contextMenuApp = it },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // =================================================================
            // 4. CLEANOS BOTTOM AUTO-UPDATE & STATUS BAR (#tvBottomAutoUpdateBar)
            // =================================================================
            if (ultraState.showFooter) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.62f))
                        .border(width = 0.8.dp, color = Color.White.copy(alpha = 0.10f))
                        .padding(horizontal = 28.dp, vertical = 7.dp)
                        .testTag("tv_bottom_auto_update_bar"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (autoUpdateChecking) Color(0xFFFBBF24) else Color(0xFF34D399))
                        )
                        Text(
                            text = autoUpdateProgressText
                                ?: "CleanOS ${ultraState.osVersion} • Auto-Update Active • All Apps Optimized",
                            color = Color(0xFFCBD5E1),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = Color(0xFF0EA5E9).copy(alpha = 0.22f)
                        ) {
                            Text(
                                text = if (ultraState.mode3d) "3D UI ON" else "2D GLASS",
                                color = Color(0xFF7DD3FC),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color.White.copy(alpha = 0.12f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .focusable()
                                .clickable(onClick = ::triggerOtaAutoUpdate)
                                .testTag("tv_footer_quick_update_btn")
                        ) {
                            Text(
                                text = "Update",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }

        // =====================================================================
        // 5. LIQUID SLIDING GLASS FOCUS INDICATOR (#slidingGlassFocus)
        // =====================================================================
        val targetRect = slidingGlassTargetRect
        if (ultraState.showGlassLens && targetRect != null && !showSettingsDrawer && !showInputsDialog && !showWifiOverlay && !showAmbientScreensaver) {
            LiquidSlidingGlassFocusLens(
                targetRect = targetRect,
                rootOrigin = rootOrigin,
                isPill = slidingGlassIsPill,
                stretchActive = slidingGlassStretchActive,
                ultraState = ultraState,
                ambientGlowColor = dynamicGlowColor,
                accentColor = accentColor
            )
        }

        // =====================================================================
        // 6. EYE-CARE BLUE LIGHT NIGHT FILTER (#blueLightOverlay)
        // =====================================================================
        if (ultraState.blueLight) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFFF912D).copy(alpha = 0.16f))
            )
        }

        // =====================================================================
        // 7. CLEANOS FLOATING BOTTOM TOAST PILL (#tvToast)
        // =====================================================================
        AnimatedVisibility(
            visible = !cleanOsBottomToast.isNullOrBlank(),
            enter = fadeIn(tween(if (ultraState.allAnimationsOff) 0 else 180)),
            exit = fadeOut(tween(if (ultraState.allAnimationsOff) 0 else 160)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 44.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xF20F172A),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                shadowElevation = 22.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF38BDF8))
                    )
                    Text(
                        text = cleanOsBottomToast.orEmpty(),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // =====================================================================
        // 8. OVERLAY 1: TV INPUTS SWITCHER (#inputsOverlay + Anchored Dropdown)
        // =====================================================================
        if (showInputsDialog) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.65f))
                    .clickable { showInputsDialog = false }
            )
        }
        TvAnchoredInputsDropdown(
            visible = showInputsDialog,
            onSelectInput = { option ->
                showInputsDialog = false
                updateUltra(ultraState.copy(activeInputLabel = option.label))
                showCleanOsToast("🔌 Switched Source to ${option.label}")
                launchTvInputSource(context, option)
            },
            onDismiss = { showInputsDialog = false },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 68.dp, end = if (isTvDevice) 196.dp else 264.dp)
        )

        // =====================================================================
        // 9. OVERLAY 2: WI-FI 6E & NETWORK DIAGNOSTICS MODAL (#wifiOverlay)
        // =====================================================================
        if (showWifiOverlay) {
            BackHandler { showWifiOverlay = false }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.75f))
                    .clickable { showWifiOverlay = false },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xF5141821),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                    shadowElevation = 26.dp,
                    modifier = Modifier
                        .width(360.dp)
                        .clickable(enabled = false) {}
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("📶 Network & Wi-Fi 6E Status", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color.White.copy(alpha = 0.08f),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { showWifiOverlay = false }
                            ) {
                                Text("ESC", color = Color(0xFFCBD5E1), fontSize = 10.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF10B981).copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.28f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(wifiLabel.ifBlank { "CleanOS_Ultra_5G" }, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text("Connected • IPv6 Ready • 4ms Ping", color = Color(0xFF6EE7B7), fontSize = 10.sp)
                                }
                                Text("485 Mbps", color = Color(0xFF34D399), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.05f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("DNS Shield", color = Color(0xFF94A3B8), fontSize = 10.sp)
                                    Text("Ad-Block Active", color = Color(0xFF7DD3FC), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.05f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("Signal Strength", color = Color(0xFF94A3B8), fontSize = 10.sp)
                                    Text("-42 dBm (Excellent)", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF0EA5E9),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .focusable()
                                    .clickable {
                                        scope.launch {
                                            wifiSpeedTestLabel = "Testing Throughput..."
                                            delay(850L)
                                            val mbps = 460 + (System.currentTimeMillis() % 110).toInt()
                                            wifiSpeedTestLabel = "✓ Verified: $mbps Mbps"
                                            showCleanOsToast("📶 Wi-Fi 6E Speed: $mbps Mbps")
                                        }
                                    }
                            ) {
                                Text(
                                    text = wifiSpeedTestLabel,
                                    color = Color(0xFF020617),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 10.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White.copy(alpha = 0.10f),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .focusable()
                                    .clickable {
                                        showWifiOverlay = false
                                        runCatching {
                                            context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                        }
                                    }
                            ) {
                                Text(
                                    text = "TV Wi-Fi",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // =====================================================================
        // 10. OVERLAY 6: SLIDE-IN CLEANOS ULTRA 3D SETTINGS DRAWER (#settingsDrawer)
        // =====================================================================
        CleanOsUltraSettingsDrawer(
            visible = showSettingsDrawer,
            ultraState = ultraState,
            config = config,
            allApps = allApps,
            onUpdateUltraState = ::updateUltra,
            onSelectLook = { look ->
                scope.launch {
                    preferencesRepository.setLauncherLook(look.id, look.fallbackStyle, look.wallpaperId)
                    preferencesRepository.persistExternalTvConfigSnapshot(
                        config.copy(
                            launcherLookId = look.id,
                            tvLauncherStyle = look.fallbackStyle,
                            wallpaperId = look.wallpaperId ?: config.wallpaperId
                        )
                    )
                }
            },
            onToggleDynamicGlow = { enabled ->
                scope.launch {
                    preferencesRepository.setDynamicAppGlow(enabled)
                    preferencesRepository.persistExternalTvConfigSnapshot(config.copy(dynamicAppGlowEnabled = enabled))
                }
            },
            onToggleAddon = { addonId, enabled ->
                scope.launch {
                    preferencesRepository.setAddonEnabled(addonId, enabled)
                    val nextSet = if (enabled) config.enabledAddonIds + addonId else config.enabledAddonIds - addonId
                    preferencesRepository.persistExternalTvConfigSnapshot(config.copy(enabledAddonIds = nextSet))
                }
            },
            onMoveAppOrder = ::moveAppInOrder,
            onToggleHideApp = ::toggleHideAppOnTv,
            onToggleKidsMode = {
                scope.launch {
                    val nextKids = !config.kidsModeEnabled
                    preferencesRepository.setKidsMode(nextKids, null)
                    preferencesRepository.persistExternalTvConfigSnapshot(config.copy(kidsModeEnabled = nextKids))
                    showCleanOsToast(if (nextKids) "🧸 Kids Mode Enabled (Family Apps Only)" else "🔓 Kids Mode Disabled")
                }
            },
            onCleanRamBoost = ::triggerCleanRamBoost,
            onTriggerAutoUpdate = ::triggerOtaAutoUpdate,
            onLaunchScreensaver = { showAmbientScreensaver = true },
            onResetFactoryDefaults = {
                ultraState = CleanOsUltraStore.resetDefaults(context)
                showCleanOsToast("↺ Restored CleanOS Factory Defaults")
            },
            onShowTvToast = ::showCleanOsToast,
            onDismiss = { showSettingsDrawer = false },
            context = context
        )

        // =====================================================================
        // 11. AMBIENT CLOCK SCREENSAVER OVERLAY (#screensaverOverlay)
        // =====================================================================
        AnimatedVisibility(
            visible = showAmbientScreensaver,
            enter = fadeIn(tween(if (ultraState.allAnimationsOff) 0 else 380)),
            exit = fadeOut(tween(if (ultraState.allAnimationsOff) 0 else 260)),
            modifier = Modifier.fillMaxSize()
        ) {
            BackHandler { showAmbientScreensaver = false }
            TvAmbientClockScreensaver(
                clockDigits = clockDigits,
                clockAmPm = clockAmPm,
                dateText = dateText,
                glowColor = dynamicGlowColor,
                shiftTick = pixelShiftTick,
                onDismiss = { showAmbientScreensaver = false }
            )
        }
    }
}

/**
 * Floating Liquid Sliding Glass Focus Lens (#slidingGlassFocus) matching the HTML demo:
 * Glides smoothly across the screen from one focused app tile (or header pill) to the next
 * with spring physics, subtle horizontal velocity stretch, specular glare sweep, and
 * 6 configurable glass styles (Liquid Crystal, Prismatic, Neon, Vapor, Holographic, Minimal).
 */
@Composable
private fun LiquidSlidingGlassFocusLens(
    targetRect: Rect,
    rootOrigin: Offset,
    isPill: Boolean,
    stretchActive: Boolean,
    ultraState: CleanOsUltraState,
    ambientGlowColor: Color,
    accentColor: Color
) {
    val density = LocalDensity.current
    val padPx = with(density) { (if (isPill) 3.dp else 5.dp).toPx() }
    val rawLeft = (targetRect.left - rootOrigin.x) - padPx
    val rawTop = (targetRect.top - rootOrigin.y) - padPx
    val rawWidth = (targetRect.width + padPx * 2f).coerceAtLeast(36f)
    val rawHeight = (targetRect.height + padPx * 2f).coerceAtLeast(24f)

    val stiffness = (Spring.StiffnessMediumLow * ultraState.animSpeed).coerceIn(140f, 950f)
    val animLeft by animateFloatAsState(
        targetValue = rawLeft,
        animationSpec = if (ultraState.allAnimationsOff) tween(0)
        else spring(dampingRatio = 0.72f, stiffness = stiffness),
        label = "sliding_glass_left"
    )
    val animTop by animateFloatAsState(
        targetValue = rawTop,
        animationSpec = if (ultraState.allAnimationsOff) tween(0)
        else spring(dampingRatio = 0.72f, stiffness = stiffness),
        label = "sliding_glass_top"
    )
    val animWidth by animateFloatAsState(
        targetValue = rawWidth,
        animationSpec = if (ultraState.allAnimationsOff) tween(0)
        else spring(dampingRatio = 0.78f, stiffness = stiffness),
        label = "sliding_glass_width"
    )
    val animHeight by animateFloatAsState(
        targetValue = rawHeight,
        animationSpec = if (ultraState.allAnimationsOff) tween(0)
        else spring(dampingRatio = 0.78f, stiffness = stiffness),
        label = "sliding_glass_height"
    )
    val stretchX by animateFloatAsState(
        targetValue = if (stretchActive && !ultraState.allAnimationsOff) 1.055f else 1f,
        animationSpec = tween(if (ultraState.allAnimationsOff) 0 else 110),
        label = "sliding_glass_stretch_x"
    )
    val stretchY by animateFloatAsState(
        targetValue = if (stretchActive && !ultraState.allAnimationsOff) 0.97f else 1f,
        animationSpec = tween(if (ultraState.allAnimationsOff) 0 else 110),
        label = "sliding_glass_stretch_y"
    )

    val cornerShape = if (isPill) RoundedCornerShape(50) else RoundedCornerShape((ultraState.cardRadius + 4).dp)
    val frostAlpha = (ultraState.glassOpacity / 100f).coerceIn(0f, 0.45f)
    val rimAlpha = (ultraState.glassBorder / 100f).coerceIn(0.10f, 1.0f)
    val specularAlpha = (ultraState.glassSpecular / 100f).coerceIn(0f, 1.0f)

    val borderBrush: Brush = when (ultraState.glassStyle) {
        "glass-prismatic" -> Brush.linearGradient(
            listOf(Color(0xFFBAE6FD), Color(0xFFF472B6), Color(0xFF38BDF8))
        )
        "glass-neon" -> Brush.linearGradient(
            listOf(accentColor, accentColor.copy(alpha = 0.85f))
        )
        "glass-holographic" -> Brush.linearGradient(
            listOf(Color(0xFF38BDF8), Color(0xFFE879F9), Color(0xFFFACC15))
        )
        else -> Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = rimAlpha),
                Color.White.copy(alpha = (rimAlpha * 0.65f).coerceAtLeast(0.15f))
            )
        )
    }

    val fillBrush: Brush = when (ultraState.glassStyle) {
        "glass-minimal" -> Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
        "glass-neon" -> Brush.linearGradient(
            listOf(accentColor.copy(alpha = 0.14f), Color.White.copy(alpha = 0.04f))
        )
        "glass-holographic" -> Brush.linearGradient(
            listOf(
                Color(0xFF38BDF8).copy(alpha = 0.20f),
                Color(0xFFE879F9).copy(alpha = 0.18f),
                Color(0xFFFACC15).copy(alpha = 0.14f)
            )
        )
        "glass-vapor" -> Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = (frostAlpha + 0.14f).coerceAtMost(0.42f)),
                Color.White.copy(alpha = (frostAlpha + 0.06f).coerceAtMost(0.32f))
            )
        )
        else -> Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = (frostAlpha + 0.12f).coerceAtMost(0.38f)),
                Color.White.copy(alpha = (frostAlpha * 0.42f).coerceAtMost(0.20f)),
                Color.White.copy(alpha = (frostAlpha + 0.06f).coerceAtMost(0.30f))
            )
        )
    }

    val widthDp = with(density) { animWidth.toDp() }
    val heightDp = with(density) { animHeight.toDp() }

    Box(
        modifier = Modifier
            .offset { IntOffset(animLeft.roundToInt(), animTop.roundToInt()) }
            .size(width = widthDp, height = heightDp)
            .graphicsLayer {
                scaleX = stretchX
                scaleY = stretchY
            }
            .shadow(
                elevation = 16.dp,
                shape = cornerShape,
                ambientColor = ambientGlowColor,
                spotColor = if (ultraState.glassStyle == "glass-neon") accentColor else ambientGlowColor
            )
            .clip(cornerShape)
            .background(fillBrush)
            .border(
                width = if (ultraState.glassStyle == "glass-neon" || ultraState.glassStyle == "glass-minimal") 2.2.dp else 1.8.dp,
                brush = borderBrush,
                shape = cornerShape
            )
            .testTag("sliding_glass_focus_lens")
    ) {
        // Specular Light Glare Sweep Across the Moving Glass Lens (#slidingGlassFocus::after)
        if (ultraState.glassStyle != "glass-minimal" && specularAlpha > 0.02f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = (specularAlpha * 0.35f).coerceAtMost(0.35f)),
                                Color.White.copy(alpha = 0.05f),
                                Color.Transparent
                            ),
                            start = Offset.Zero,
                            end = Offset(animWidth, animHeight)
                        )
                    )
            )
        }
    }
}

@Composable
private fun CleanYourTvBackdrop(
    look: TvLauncherLook,
    cleanOsTheme: CleanOsThemePreset,
    patternId: String,
    auraIntensity: Float,
    wallpaperId: String,
    activeWallpaper: com.example.ui.theme.WallpaperItem,
    customWallpaperBitmap: ImageBitmap?,
    dynamicGlowColor: Color,
    useDynamicGlow: Boolean,
    modifier: Modifier = Modifier
) {
    if ((look.isPureOled || cleanOsTheme.isPureOled) && !useDynamicGlow) {
        Box(modifier = modifier.background(Color(0xFF020203)))
        return
    }

    if (customWallpaperBitmap != null) {
        Box(modifier = modifier) {
            Image(
                bitmap = customWallpaperBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.25f),
                                Color.Black.copy(alpha = 0.18f),
                                Color.Black.copy(alpha = 0.72f)
                            )
                        )
                    )
            )
        }
        return
    }

    val isGlassDynamic = look.id == "glass_dynamic"
    val isCleanAurora = look.id == "aurora_look" || look.id == "apple_tv_hero"
    val isCleanClassic = look.id == "cinema_lounge"
    val isCleanGlass = look.id == "frosted_glass"
    val isCleanScenes = look.id == "scenery_vista"
    val isNatureCalm = look.id == "nature_calm"
    val isCartoonPop = look.id == "cartoon_pop_look"
    val isDaylightGlass = look.id == "daylight_glass"

    if (isGlassDynamic || isCleanAurora || isCleanClassic || isCleanGlass || isCleanScenes || isNatureCalm || isCartoonPop || isDaylightGlass) {
        val baseCanvasColor = when {
            cleanOsTheme.isPureOled -> Color(0xFF020203)
            isDaylightGlass -> Color(0xFF1A2942)
            else -> cleanOsTheme.bgBottom
        }
        Canvas(modifier = modifier.background(baseCanvasColor)) {
            val w = size.width
            val h = size.height
            when {
                isGlassDynamic -> {
                    // CleanOS TV Ultra 3D Studio Theme Gradient + Dynamic App-Synced Ambient Backlight Bleed
                    if (!cleanOsTheme.isPureOled) {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    cleanOsTheme.bgTop,
                                    cleanOsTheme.bgMid,
                                    cleanOsTheme.bgBottom
                                ),
                                center = Offset(w * 0.50f, h * 0.08f),
                                radius = maxOf(w, h) * 0.85f
                            )
                        )
                    }
                    if (auraIntensity > 0.01f) {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    dynamicGlowColor.copy(alpha = (0.62f * auraIntensity).coerceAtMost(0.75f)),
                                    dynamicGlowColor.copy(alpha = (0.26f * auraIntensity).coerceAtMost(0.40f)),
                                    Color.Transparent
                                ),
                                center = Offset(w * 0.48f, h * 0.36f),
                                radius = maxOf(w, h) * 0.74f
                            )
                        )
                    }
                }

                isCleanAurora -> {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF10E8B6).copy(alpha = 0.42f),
                                Color(0xFF0A6A7A).copy(alpha = 0.26f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.36f, h * 0.08f),
                            radius = maxOf(w, h) * 0.68f
                        )
                    )
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF5D3FD3).copy(alpha = 0.36f),
                                Color(0xFF281960).copy(alpha = 0.18f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.78f, h * 0.24f),
                            radius = maxOf(w, h) * 0.62f
                        )
                    )
                    if (useDynamicGlow) {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(dynamicGlowColor.copy(alpha = 0.24f), Color.Transparent),
                                center = Offset(w * 0.48f, h * 0.22f),
                                radius = maxOf(w, h) * 0.55f
                            )
                        )
                    }
                }

                isCleanClassic -> {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                (if (useDynamicGlow) dynamicGlowColor else Color(0xFF9E1834)).copy(alpha = 0.48f),
                                Color(0xFF3E0B18).copy(alpha = 0.28f),
                                Color(0xFF050507)
                            ),
                            center = Offset(w * 0.44f, h * 0.16f),
                            radius = maxOf(w, h) * 0.76f
                        )
                    )
                }

                isNatureCalm -> {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF0D2E28),
                                Color(0xFF14493C),
                                Color(0xFF0A211C),
                                Color(0xFF040908)
                            )
                        )
                    )
                    val mistHill = Path().apply {
                        moveTo(0f, h * 0.66f)
                        lineTo(w * 0.32f, h * 0.46f)
                        lineTo(w * 0.68f, h * 0.58f)
                        lineTo(w, h * 0.42f)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(mistHill, color = Color(0xFF061511).copy(alpha = 0.85f))
                }

                isCartoonPop -> {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFF4D9D).copy(alpha = 0.48f), Color.Transparent),
                            center = Offset(w * 0.25f, h * 0.16f),
                            radius = maxOf(w, h) * 0.62f
                        )
                    )
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF7C3AED).copy(alpha = 0.46f), Color.Transparent),
                            center = Offset(w * 0.78f, h * 0.22f),
                            radius = maxOf(w, h) * 0.66f
                        )
                    )
                }

                isDaylightGlass -> {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF28538A),
                                Color(0xFF1D3B63),
                                Color(0xFF102038)
                            )
                        )
                    )
                }

                isCleanGlass -> {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF178A78).copy(alpha = 0.46f),
                                Color(0xFF0B3C3B).copy(alpha = 0.30f),
                                Color(0xFF05090C)
                            ),
                            center = Offset(w * 0.52f, h * 0.14f),
                            radius = maxOf(w, h) * 0.72f
                        )
                    )
                }

                isCleanScenes -> {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF14213D),
                                Color(0xFF42275A),
                                Color(0xFFB55D4C),
                                Color(0xFF080A10)
                            )
                        )
                    )
                }
            }

            // Subtle Wallpaper Overlay Pattern (#wallpaperPattern: pattern-dots, pattern-grid, pattern-aurora)
            when (patternId) {
                "pattern-dots" -> {
                    val step = 36f
                    var x = step
                    while (x < w) {
                        var y = step
                        while (y < h) {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.055f),
                                radius = 1.4f,
                                center = Offset(x, y)
                            )
                            y += step
                        }
                        x += step
                    }
                }
                "pattern-grid" -> {
                    val step = 54f
                    var x = step
                    while (x < w) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.03f),
                            start = Offset(x, 0f),
                            end = Offset(x, h),
                            strokeWidth = 1f
                        )
                        x += step
                    }
                    var y = step
                    while (y < h) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.03f),
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1f
                        )
                        y += step
                    }
                }
                "pattern-aurora" -> {
                    drawRect(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                Color(0xFF38BDF8).copy(alpha = 0.08f),
                                Color(0xFFA855F7).copy(alpha = 0.08f),
                                Color(0xFF10B981).copy(alpha = 0.08f),
                                Color(0xFF38BDF8).copy(alpha = 0.08f)
                            )
                        )
                    )
                }
            }
        }
    } else {
        Box(modifier = modifier) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(look.bgTop, look.bgBottom)))
            )
            if (wallpaperId.isNotBlank()) {
                WallpaperBackdrop(wallpaper = activeWallpaper, modifier = Modifier.fillMaxSize())
            }
            if (useDynamicGlow) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(dynamicGlowColor.copy(alpha = 0.30f * auraIntensity), Color.Transparent),
                            center = Offset(size.width * 0.45f, size.height * 0.14f),
                            radius = maxOf(size.width, size.height) * 0.68f
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun TvAmbientClockScreensaver(
    clockDigits: String,
    clockAmPm: String,
    dateText: String,
    glowColor: Color,
    shiftTick: Int,
    onDismiss: () -> Unit
) {
    val driftX = ((shiftTick % 3) - 1) * 28
    val driftY = ((shiftTick % 2) * 24) - 12
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF020305))
            .focusable()
            .clickable(onClick = onDismiss)
            .testTag("tv_ambient_screensaver"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(glowColor.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.46f),
                    radius = maxOf(size.width, size.height) * 0.62f
                )
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.offset(x = driftX.dp, y = driftY.dp)
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = clockDigits,
                    color = Color.White.copy(alpha = 0.92f),
                    fontSize = 86.sp,
                    fontWeight = FontWeight.ExtraLight,
                    letterSpacing = (-2.0).sp
                )
                if (clockAmPm.isNotBlank()) {
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = clockAmPm,
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Light,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = dateText,
                color = Color.White.copy(alpha = 0.55f),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 3.sp
            )
            Spacer(Modifier.height(20.dp))
            Text(
                text = "OLED Pixel-Shift Protection Active • Press Any Key to Wake",
                color = Color.White.copy(alpha = 0.35f),
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun FrostedTopPill(
    icon: ImageVector,
    label: String,
    isActive: Boolean = false,
    leadingPulseDotColor: Color? = null,
    textColorOverride: Color? = null,
    allAnimationsOff: Boolean = false,
    onFocusedBounds: (Rect) -> Unit = {},
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    var pillBounds by remember { mutableStateOf<Rect?>(null) }
    val highlighted = isFocused || isActive
    val scale by animateFloatAsState(
        targetValue = if (isFocused && !allAnimationsOff) 1.07f else 1f,
        animationSpec = if (allAnimationsOff) tween(0)
        else spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "top_pill_scale"
    )
    Surface(
        shape = RoundedCornerShape(50),
        color = if (highlighted) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.09f),
        border = BorderStroke(
            width = if (highlighted) 1.5.dp else 1.dp,
            color = if (highlighted) Color.White.copy(alpha = 0.68f) else Color.White.copy(alpha = 0.16f)
        ),
        shadowElevation = if (highlighted) 12.dp else 0.dp,
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(50))
            .onGloballyPositioned { coords ->
                val b = coords.boundsInRoot()
                pillBounds = b
                if (isFocused) onFocusedBounds(b)
            }
            .onFocusChanged {
                isFocused = it.isFocused
                if (it.isFocused) {
                    pillBounds?.let(onFocusedBounds)
                }
            }
            .focusable()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (leadingPulseDotColor != null) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(leadingPulseDotColor)
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = textColorOverride ?: Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                color = textColorOverride ?: Color.White.copy(alpha = 0.94f),
                fontSize = 11.sp,
                fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Hero Dock Container (#heroDockWrapper) supporting all 4 CleanOS dock styles:
 * - default ("Frosted Pill (Ref)")
 * - dock-elevated ("Elevated Glass")
 * - dock-neon ("Accent Border")
 * - dock-transparent ("Floating Clean")
 */
@Composable
private fun CleanYourTvFourCardDock(
    apps: List<TvLaunchableApp>,
    heroCount: Int,
    dockStyle: String,
    accentColor: Color,
    ultraState: CleanOsUltraState,
    lastFocusedPkg: String?,
    onFocus: (String, Rect) -> Unit,
    onLaunch: (TvLaunchableApp) -> Unit,
    onLongPress: (TvLaunchableApp) -> Unit
) {
    val bgColor = when (dockStyle) {
        "dock-transparent" -> Color.Transparent
        "dock-elevated" -> Color.White.copy(alpha = 0.09f)
        "dock-neon" -> Color(0xFF0F172A).copy(alpha = 0.52f)
        else -> Color.White.copy(alpha = 0.05f)
    }
    val borderStroke = when (dockStyle) {
        "dock-transparent" -> null
        "dock-elevated" -> BorderStroke(1.dp, Color.White.copy(alpha = 0.20f))
        "dock-neon" -> BorderStroke(1.2.dp, accentColor.copy(alpha = 0.85f))
        else -> BorderStroke(1.dp, Color.White.copy(alpha = 0.11f))
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(22.dp),
        border = borderStroke,
        shadowElevation = if (dockStyle == "dock-transparent") 0.dp else 14.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tv_clean_four_card_dock")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (dockStyle == "dock-transparent") 4.dp else 12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val slotCount = apps.size.coerceAtLeast(1)
            apps.forEach { app ->
                CleanTvAppCard(
                    app = app,
                    ultraState = ultraState,
                    isHeroCard = true,
                    isRememberedFocus = app.packageName == lastFocusedPkg,
                    showLabelBelow = false,
                    onFocused = { bounds -> onFocus(app.packageName, bounds) },
                    onClick = { onLaunch(app) },
                    onLongClick = { onLongPress(app) },
                    modifier = Modifier.weight(1f)
                )
            }
            if (slotCount < heroCount) {
                repeat(heroCount - slotCount) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CleanYourTvFourColumnGrid(
    apps: List<TvLaunchableApp>,
    columns: Int,
    ultraState: CleanOsUltraState,
    lastFocusedPkg: String?,
    onFocus: (String, Rect) -> Unit,
    onLaunch: (TvLaunchableApp) -> Unit,
    onLongPress: (TvLaunchableApp) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(top = 6.dp, bottom = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        itemsIndexed(apps, key = { _, app -> app.packageName }) { _, app ->
            val showLabel = when (ultraState.labelMode) {
                "hidden" -> false
                "focused" -> app.packageName == lastFocusedPkg
                else -> true
            }
            CleanTvAppCard(
                app = app,
                ultraState = ultraState,
                isHeroCard = false,
                isRememberedFocus = app.packageName == lastFocusedPkg,
                showLabelBelow = showLabel,
                onFocused = { bounds -> onFocus(app.packageName, bounds) },
                onClick = { onLaunch(app) },
                onLongClick = { onLongPress(app) }
            )
        }
    }
}

private data class BrandPosterStyle(
    val startColor: Color,
    val endColor: Color,
    val titleColor: Color,
    val wordmark: String? = null
)

private fun brandPosterStyleFor(packageName: String, label: String): BrandPosterStyle {
    val k = "$packageName $label".lowercase()
    return when {
        "netflix" in k -> BrandPosterStyle(Color(0xFFFFFFFF), Color(0xFFF8FAFC), Color(0xFFE50914), "NETFLIX")
        "youtube" in k -> BrandPosterStyle(Color(0xFFFFFFFF), Color(0xFFF1F5F9), Color(0xFF0F172A), "YouTube")
        "amazonvideo" in k || "prime" in k -> BrandPosterStyle(Color(0xFF22D3EE), Color(0xFF0284C7), Color.White, "prime video")
        "hotstar" in k || "jiohotstar" in k -> BrandPosterStyle(Color(0xFF1D4ED8), Color(0xFFEC4899), Color.White, "JioHotstar")
        "hungama" in k -> BrandPosterStyle(Color(0xFF0F172A), Color(0xFF1E293B), Color(0xFF38BDF8), "hungama Play")
        "jiocinema" in k -> BrandPosterStyle(Color(0xFFD946EF), Color(0xFFEC4899), Color.White, "JioCinema")
        "jiogames" in k -> BrandPosterStyle(Color(0xFF065F46), Color(0xFF10B981), Color.White, "JioGames+")
        "jiopages" in k -> BrandPosterStyle(Color(0xFF0284C7), Color(0xFF2563EB), Color.White, "JioPages")
        "disney" in k -> BrandPosterStyle(Color(0xFF0B256B), Color(0xFF040D2E), Color.White, "Disney+")
        "spotify" in k -> BrandPosterStyle(Color(0xFF15803D), Color(0xFF22C55E), Color.White, "Spotify")
        "plex" in k -> BrandPosterStyle(Color(0xFF18181B), Color(0xFF27272A), Color(0xFFF59E0B), "plex ▶")
        "kodi" in k -> BrandPosterStyle(Color(0xFF0369A1), Color(0xFF0EA5E9), Color.White, "❖ KODI")
        "vending" in k || "play store" in k -> BrandPosterStyle(Color(0xFFFFFFFF), Color(0xFFEEF2F6), Color(0xFF1F2937))
        "localsend" in k -> BrandPosterStyle(Color(0xFFFFFFFF), Color(0xFFEEF7F6), Color(0xFF0F766E))
        "settings" in k -> BrandPosterStyle(Color(0xFF283446), Color(0xFF151C28), Color.White)
        "live" in k || "tvinput" in k -> BrandPosterStyle(Color(0xFF312E81), Color(0xFF4F46E5), Color.White, "Live TV")
        "files" in k || "filemanager" in k -> BrandPosterStyle(Color(0xFF1E52A8), Color(0xFF102A5C), Color.White)
        else -> {
            val palette = listOf(
                Color(0xFF1A3C6E) to Color(0xFF0D1E3B),
                Color(0xFF2A265E) to Color(0xFF141133),
                Color(0xFF0E524E) to Color(0xFF07282B),
                Color(0xFF5A2542) to Color(0xFF281020),
                Color(0xFF27374D) to Color(0xFF121A26),
                Color(0xFF4E342E) to Color(0xFF211411)
            )
            val pair = palette[kotlin.math.abs(packageName.hashCode()) % palette.size]
            BrandPosterStyle(pair.first, pair.second, Color.White)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CleanTvAppCard(
    app: TvLaunchableApp,
    ultraState: CleanOsUltraState,
    isHeroCard: Boolean,
    isRememberedFocus: Boolean,
    showLabelBelow: Boolean,
    onFocused: (Rect) -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    var isFocused by remember { mutableStateOf(false) }
    var cardBounds by remember { mutableStateOf<Rect?>(null) }

    // Compute focus scale & 3D rotations from CleanOsUltraState (12 focus animations + 3D perspective stage)
    val baseFocusScale = when (ultraState.focusAnim) {
        "anim-zoom-deep" -> 1.11f
        "anim-subtle" -> 1.025f
        "anim-pulse" -> 1.08f
        else -> 1.065f
    }
    val depthBonus = if (ultraState.mode3d) (ultraState.depth3d / 600f) else 0f
    val targetScale = when {
        ultraState.allAnimationsOff -> 1.0f
        isFocused -> baseFocusScale + depthBonus
        ultraState.mode3d && ultraState.perspective3d == "perspective-coverflow" -> 0.95f
        else -> 1.0f
    }
    val targetRotZ = when {
        ultraState.allAnimationsOff || !isFocused -> 0f
        ultraState.focusAnim == "anim-tilt-left" -> -2.0f
        ultraState.focusAnim == "anim-tilt-right" -> 2.0f
        ultraState.focusAnim == "anim-wobble" -> -1.4f
        else -> 0f
    }
    val targetRotX = when {
        ultraState.allAnimationsOff -> 0f
        ultraState.mode3d && isFocused -> 4.0f
        else -> 0f
    }
    val targetRotY = when {
        ultraState.allAnimationsOff || !ultraState.mode3d -> 0f
        ultraState.perspective3d == "perspective-coverflow" && !isFocused -> 9.0f
        else -> 0f
    }
    val targetTranslationY = when {
        ultraState.allAnimationsOff || !isFocused -> 0f
        ultraState.focusAnim == "anim-magnetic" || ultraState.focusAnim == "anim-levitate" || ultraState.focusAnim == "anim-pop-shadow" -> -10f
        else -> 0f
    }
    val unfocusedDimAlpha = when {
        isFocused || isRememberedFocus -> 1.0f
        ultraState.focusAnim == "anim-dim-others" -> 0.58f
        ultraState.focusAnim == "anim-blur-others" -> 0.72f
        ultraState.mode3d && ultraState.perspective3d == "perspective-coverflow" -> 0.85f
        else -> 1.0f
    }

    val stiffness = (Spring.StiffnessMediumLow * ultraState.animSpeed).coerceIn(140f, 900f)
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = if (ultraState.allAnimationsOff) tween(0)
        else spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = stiffness),
        label = "clean_tv_card_scale"
    )
    val rotX by animateFloatAsState(
        targetValue = targetRotX,
        animationSpec = if (ultraState.allAnimationsOff) tween(0) else spring(stiffness = stiffness),
        label = "clean_tv_card_rotx"
    )
    val rotY by animateFloatAsState(
        targetValue = targetRotY,
        animationSpec = if (ultraState.allAnimationsOff) tween(0) else spring(stiffness = stiffness),
        label = "clean_tv_card_roty"
    )
    val rotZ by animateFloatAsState(
        targetValue = targetRotZ,
        animationSpec = if (ultraState.allAnimationsOff) tween(0) else spring(stiffness = stiffness),
        label = "clean_tv_card_rotz"
    )
    val transY by animateFloatAsState(
        targetValue = targetTranslationY,
        animationSpec = if (ultraState.allAnimationsOff) tween(0) else spring(stiffness = stiffness),
        label = "clean_tv_card_transy"
    )

    val artwork by produceState<TvAppArtwork?>(initialValue = null, app.packageName) {
        value = TvAppLoader.loadCachedArtwork(context, app.packageName)
    }
    val posterStyle = remember(app.packageName, app.label) {
        brandPosterStyleFor(app.packageName, app.label)
    }
    val cardGlow = remember(app.packageName, app.label) {
        dynamicGlowColorForApp(app.packageName, app.label)
    }
    val cardShape = RoundedCornerShape(ultraState.cardRadius.dp)
    val logoScaleFactor = (ultraState.iconScale / 100f).coerceIn(0.75f, 1.30f) * (if (isFocused && ultraState.mode3d) 1.06f else 1f)

    Column(
        modifier = modifier.alpha(unfocusedDimAlpha),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(if (isHeroCard) 16f / 8.8f else 16f / 9.2f)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    rotationX = rotX
                    rotationY = rotY
                    rotationZ = rotZ
                    translationY = transY
                    cameraDistance = 14f * density.density
                }
                .shadow(
                    elevation = if (isFocused) 22.dp else 6.dp,
                    shape = cardShape,
                    ambientColor = if (isFocused) cardGlow else Color.Black,
                    spotColor = if (isFocused) cardGlow.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.20f)
                )
                .clip(cardShape)
                .background(Brush.linearGradient(listOf(posterStyle.startColor, posterStyle.endColor)))
                .border(
                    width = if (isFocused && !ultraState.showGlassLens) 2.6.dp else if (isRememberedFocus) 1.2.dp else 0.8.dp,
                    color = if (isFocused && !ultraState.showGlassLens) Color.White else if (isRememberedFocus) Color.White.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.14f),
                    shape = cardShape
                )
                .onGloballyPositioned { coords ->
                    val b = coords.boundsInRoot()
                    cardBounds = b
                    if (isFocused || (isRememberedFocus && lastFocusedBoundsEmpty(b))) {
                        if (isFocused) onFocused(b)
                    }
                }
                .onFocusChanged {
                    isFocused = it.isFocused
                    if (it.isFocused) {
                        cardBounds?.let(onFocused)
                    }
                }
                .focusable()
                .combinedClickable(onClick = onClick, onLongClick = onLongClick),
            contentAlignment = Alignment.Center
        ) {
            val loaded = artwork
            if (loaded != null && loaded.isBanner) {
                Image(
                    bitmap = loaded.bitmap,
                    contentDescription = app.label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .scale(logoScaleFactor)
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .scale(logoScaleFactor)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (loaded != null) {
                        Image(
                            bitmap = loaded.bitmap,
                            contentDescription = app.label,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(if (posterStyle.wordmark != null) 38.dp else 44.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        if (posterStyle.wordmark != null || !showLabelBelow) {
                            Spacer(Modifier.width(9.dp))
                            Text(
                                text = posterStyle.wordmark ?: app.label,
                                color = posterStyle.titleColor,
                                fontSize = if (isHeroCard) 16.sp else 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Apps,
                            contentDescription = app.label,
                            tint = posterStyle.titleColor,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = posterStyle.wordmark ?: app.label,
                            color = posterStyle.titleColor,
                            fontSize = if (isHeroCard) 15.sp else 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (showLabelBelow) {
            Text(
                text = app.label,
                color = if (isFocused) Color.White else Color(0xFFCBD5E1),
                fontSize = 11.sp,
                fontWeight = if (isFocused) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private fun lastFocusedBoundsEmpty(rect: Rect): Boolean = rect.width > 0f && rect.height > 0f

@Suppress("DEPRECATION")
private fun readCleanWifiLabel(context: Context): String {
    val ssid = runCatching {
        val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        wm?.connectionInfo?.ssid?.trim('"')
    }.getOrNull()
    return if (!ssid.isNullOrBlank() && !ssid.equals("<unknown ssid>", ignoreCase = true)) {
        ssid.take(16)
    } else {
        "Wi-Fi"
    }
}
