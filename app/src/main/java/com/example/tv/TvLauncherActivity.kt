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
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import java.util.Calendar
import java.util.Date
import java.util.Locale

class TvLauncherActivity : ComponentActivity() {

    private lateinit var preferencesRepository: PreferencesRepository
    private val resumeSignal = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
    val scope = rememberCoroutineScope()
    val extended = LocalMyTvColors.current
    val activeLook = remember(config.launcherLookId) { LauncherLookCatalog.byId(config.launcherLookId) }

    val isTvDevice = remember(context) {
        val uiMode = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        uiMode?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION ||
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
    }

    var allApps by remember { mutableStateOf<List<TvLaunchableApp>>(emptyList()) }
    var lastFocusedPkg by rememberSaveable { mutableStateOf<String?>(null) }
    var contextMenuApp by remember { mutableStateOf<TvLaunchableApp?>(null) }
    var showInputsDialog by remember { mutableStateOf(false) }
    var showSettingsDrawer by remember { mutableStateOf(false) }
    var showAmbientScreensaver by remember { mutableStateOf(false) }
    var pinChallengeTarget by remember { mutableStateOf<(() -> Unit)?>(null) }
    var pinEntered by remember { mutableStateOf("") }
    var selectedSidebarCategory by rememberSaveable { mutableStateOf("All") }
    var quickFindQuery by rememberSaveable { mutableStateOf("") }
    var clockDigits by remember { mutableStateOf("2:34") }
    var clockAmPm by remember { mutableStateOf("AM") }
    var dateText by remember { mutableStateOf("MONDAY 26 OCTOBER") }
    var greetingText by remember { mutableStateOf("GOOD NIGHT") }
    var wifiLabel by remember { mutableStateOf("Wi-Fi") }
    var freeRamLabel by remember { mutableStateOf("") }
    var pixelShiftTick by remember { mutableIntStateOf(0) }
    var albumIndex by remember { mutableIntStateOf(0) }
    var wallpaperReloadTick by remember { mutableLongStateOf(0L) }
    var weatherIndex by rememberSaveable { mutableIntStateOf(0) }
    val weatherPresets = remember {
        listOf("26°C Clear", "24°C Breeze", "28°C Sunny", "22°C Night")
    }
    var floatingTvToastTitle by remember { mutableStateOf<String?>(null) }
    var floatingTvToastBody by remember { mutableStateOf<String?>(null) }

    // Live 2-second watcher so phone-pushed config.json, wallpaper.jpg, and tv_toast.json reflect immediately on TV
    LaunchedEffect(Unit) {
        var lastConfigMtime = 0L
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

    LaunchedEffect(Unit) {
        val timeFmt = SimpleDateFormat("h:mm", Locale.getDefault())
        val amPmFmt = SimpleDateFormat("a", Locale.getDefault())
        val dateFmt = SimpleDateFormat("EEEE dd MMMM", Locale.getDefault())
        while (true) {
            val now = Date()
            clockDigits = timeFmt.format(now)
            clockAmPm = amPmFmt.format(now).uppercase(Locale.getDefault())
            dateText = dateFmt.format(now).uppercase(Locale.getDefault())
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            greetingText = when (hour) {
                in 5..11 -> "GOOD MORNING"
                in 12..16 -> "GOOD AFTERNOON"
                in 17..21 -> "GOOD EVENING"
                else -> "GOOD NIGHT"
            }
            wifiLabel = readCleanWifiLabel(context)
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            if (am != null) {
                val mi = ActivityManager.MemoryInfo()
                am.getMemoryInfo(mi)
                freeRamLabel = "${mi.availMem / (1024 * 1024)} MB"
            }
            delay(15_000L)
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

    val visibleApps = remember(allApps, config.hiddenPackages, config.appRenames, config.appSortOrder, config.pinnedPackages) {
        val base = allApps
            .filterNot { it.packageName in config.hiddenPackages }
            .map { app ->
                val renamed = config.appRenames[app.packageName]
                if (!renamed.isNullOrBlank()) app.copy(label = renamed) else app
            }
        when (config.appSortOrder) {
            TvAppSortOrder.AZ -> base.sortedBy { it.label.lowercase() }
            TvAppSortOrder.STREAMING_FIRST -> base
            TvAppSortOrder.PINNED -> base.sortedByDescending { it.packageName in config.pinnedPackages }
        }
    }

    val effectiveDockCount = config.dockCount.coerceIn(4, 6)
    val pinnedApps = remember(visibleApps, config.pinnedPackages, effectiveDockCount) {
        val explicit = config.pinnedPackages.mapNotNull { pkg -> visibleApps.firstOrNull { it.packageName == pkg } }
        if (explicit.size >= effectiveDockCount) {
            explicit.take(effectiveDockCount)
        } else {
            val explicitSet = explicit.map { it.packageName }.toSet()
            (explicit + visibleApps.filterNot { it.packageName in explicitSet }).take(effectiveDockCount)
        }
    }
    val remainingApps = remember(visibleApps, pinnedApps) {
        val pinnedSet = pinnedApps.map { it.packageName }.toSet()
        visibleApps.filterNot { it.packageName in pinnedSet }
    }

    val focusedAppForGlow = remember(visibleApps, pinnedApps, lastFocusedPkg) {
        visibleApps.firstOrNull { it.packageName == lastFocusedPkg } ?: pinnedApps.firstOrNull()
    }
    val dynamicGlowColor by animateColorAsState(
        targetValue = dynamicGlowColorForApp(focusedAppForGlow?.packageName, focusedAppForGlow?.label),
        animationSpec = tween(durationMillis = 520),
        label = "tv_dynamic_app_glow"
    )
    val useDynamicGlow = config.dynamicAppGlowEnabled || activeLook.id == "glass_dynamic"
    val showInputsPill = AddonRegistry.ID_QUICK_INPUTS in config.enabledAddonIds
    val showDockAddOn = AddonRegistry.ID_APP_SHORTCUTS_DOCK in config.enabledAddonIds

    fun launchWithPinGuard(app: TvLaunchableApp) {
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
                (config.pinnedPackages + visibleApps.map { it.packageName }).distinct()
            } else {
                visibleApps.map { it.packageName }
            }.toMutableList()
            val idx = baseOrder.indexOf(packageName)
            if (idx >= 0) {
                val targetIdx = (idx + delta).coerceIn(0, baseOrder.lastIndex)
                if (targetIdx != idx) {
                    baseOrder.removeAt(idx)
                    baseOrder.add(targetIdx, packageName)
                    preferencesRepository.setPinnedPackages(baseOrder.take(12))
                }
            }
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
                            }
                            contextMenuApp = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.PushPin, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isPinned) "Unpin from Dock" else "Pin to Dock")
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
                            scope.launch { preferencesRepository.setHiddenPackages(config.hiddenPackages + target.packageName) }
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF05070B))
            .testTag("tv_launcher_root")
    ) {
        // Authentic CleanYourTV Atmospheric Backdrop (Glass Dynamic / Aurora / Classic / Nature Calm / Glass / Scenes / Custom Photo)
        CleanYourTvBackdrop(
            look = activeLook,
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
                .offset(x = shiftX.dp, y = shiftY.dp)
                .padding(horizontal = 36.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // =================================================================
            // CLEAN YOUR TV TOP BAR: Greeting + Light Clock + Date | 3 Glass Pills
            // =================================================================
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    if (config.showClockOnTv) {
                        Text(
                            text = greetingText,
                            color = Color.White.copy(alpha = 0.56f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 2.4.sp
                        )
                        Spacer(Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = clockDigits,
                                    color = Color.White,
                                    fontSize = 42.sp,
                                    fontWeight = FontWeight.ExtraLight,
                                    letterSpacing = (-1.0).sp
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = clockAmPm,
                                    color = Color.White.copy(alpha = 0.72f),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Light,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )
                            }
                            Spacer(Modifier.width(16.dp))
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(28.dp)
                                    .background(Color.White.copy(alpha = 0.28f))
                            )
                            Spacer(Modifier.width(16.dp))
                            Text(
                                text = dateText,
                                color = Color.White.copy(alpha = 0.70f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 1.8.sp
                            )
                        }
                    }
                    if (config.kidsModeEnabled) {
                        Spacer(Modifier.height(6.dp))
                        Surface(shape = RoundedCornerShape(10.dp), color = extended.warning) {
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

                // Top-Right: Frosted-Glass Smart Pills (Weather, Now Playing, Bluetooth Audio, Inputs, Wi-Fi, Settings)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (config.showWeatherOnTv) {
                        FrostedTopPill(
                            icon = Icons.Filled.WbSunny,
                            label = weatherPresets[weatherIndex % weatherPresets.size],
                            onClick = { weatherIndex = (weatherIndex + 1) % weatherPresets.size },
                            modifier = Modifier.testTag("tv_pill_weather")
                        )
                    }
                    FrostedTopPill(
                        icon = Icons.Filled.MusicNote,
                        label = "Now Playing",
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
                        onClick = {
                            showInputsDialog = false
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }
                        },
                        modifier = Modifier.testTag("tv_pill_bluetooth")
                    )
                    if (config.showRamOnTv && freeRamLabel.isNotBlank()) {
                        FrostedTopPill(
                            icon = Icons.Filled.Tv,
                            label = freeRamLabel,
                            onClick = {},
                            modifier = Modifier.testTag("tv_pill_ram")
                        )
                    }
                    if (showInputsPill) {
                        FrostedTopPill(
                            icon = Icons.Filled.Input,
                            label = "Inputs",
                            isActive = showInputsDialog,
                            onClick = {
                                showSettingsDrawer = false
                                showInputsDialog = !showInputsDialog
                            },
                            modifier = Modifier.testTag("tv_pill_inputs")
                        )
                    }
                    FrostedTopPill(
                        icon = Icons.Filled.Wifi,
                        label = wifiLabel,
                        onClick = {
                            showInputsDialog = false
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }
                        },
                        modifier = Modifier.testTag("tv_pill_wifi")
                    )
                    FrostedTopPill(
                        icon = Icons.Filled.Settings,
                        label = "Settings",
                        isActive = showSettingsDrawer,
                        onClick = {
                            showInputsDialog = false
                            if (config.kidsModeEnabled) {
                                pinEntered = ""
                                pinChallengeTarget = { showSettingsDrawer = true }
                            } else {
                                showSettingsDrawer = true
                            }
                        },
                        modifier = Modifier.testTag("tv_pill_settings")
                    )
                    // Only show compact exit pill when previewing TV launcher on a phone (never on Android TV!)
                    if (!isTvDevice) {
                        FrostedTopPill(
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            label = "Exit",
                            onClick = onExitPreview,
                            modifier = Modifier.testTag("tv_launcher_back_button")
                        )
                    }
                }
            }

            // Floating Glass TV Toast / Notification Banner sent from Phone App
            AnimatedVisibility(
                visible = !floatingTvToastTitle.isNullOrBlank(),
                enter = fadeIn(tween(220)),
                exit = fadeOut(tween(180))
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

            // =================================================================
            // MAIN LAUNCHER LAYOUT ENGINE
            // =================================================================
            when (activeLook.layoutKind) {
                LauncherLayoutKind.HERO_DOCK, LauncherLayoutKind.BIG_SHELF -> {
                    val focusedApp = visibleApps.firstOrNull { it.packageName == lastFocusedPkg } ?: pinnedApps.firstOrNull()
                    // Spacious breathing room above the dock so the Aurora / Classic / Glass / Scenes canvas shines
                    Spacer(Modifier.height(if (remainingApps.isEmpty()) 96.dp else 44.dp))

                    if (focusedApp != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(start = 6.dp)
                        ) {
                            Text(
                                text = focusedApp.label,
                                color = Color.White,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Light,
                                letterSpacing = 0.3.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.12f),
                                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.20f))
                            ) {
                                Text(
                                    text = TvAppLoader.categorizeApp(focusedApp),
                                    color = Color.White.copy(alpha = 0.85f),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    // Translucent Dark 4-Card Full-Bleed Glass Dock Bar (when App Shortcuts Dock add-on is enabled)
                    if (showDockAddOn) {
                        CleanYourTvFourCardDock(
                            apps = pinnedApps.take(4),
                            lastFocusedPkg = lastFocusedPkg,
                            onFocus = { lastFocusedPkg = it },
                            onLaunch = ::launchWithPinGuard,
                            onLongPress = { contextMenuApp = it }
                        )
                    }

                    // Matching 4-Column Scrollable Full-Bleed Grid Below Dock
                    val lowerApps = remember(visibleApps, pinnedApps, showDockAddOn) {
                        if (!showDockAddOn) visibleApps
                        else {
                            val dockSet = pinnedApps.take(4).map { it.packageName }.toSet()
                            visibleApps.filterNot { it.packageName in dockSet }
                        }
                    }
                    if (lowerApps.isNotEmpty()) {
                        CleanYourTvFourColumnGrid(
                            apps = lowerApps,
                            columns = 4,
                            lastFocusedPkg = lastFocusedPkg,
                            onFocus = { lastFocusedPkg = it },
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
                            CleanYourTvFourCardDock(pinnedApps.take(4), lastFocusedPkg, { lastFocusedPkg = it }, ::launchWithPinGuard, { contextMenuApp = it })
                        }
                        if (recentApps.isNotEmpty()) {
                            item {
                                Text("Recent Apps", style = MaterialTheme.typography.titleSmall, color = Color.White.copy(alpha = 0.85f), fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.height(8.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                    items(recentApps, key = { "recent_${it.packageName}" }) { app ->
                                        CleanTvAppCard(
                                            app = app,
                                            isRememberedFocus = app.packageName == lastFocusedPkg,
                                            showLabelBelow = true,
                                            onFocused = { lastFocusedPkg = app.packageName },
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
                                            isRememberedFocus = app.packageName == lastFocusedPkg,
                                            showLabelBelow = true,
                                            onFocused = { lastFocusedPkg = app.packageName },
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
                                            isRememberedFocus = app.packageName == lastFocusedPkg,
                                            showLabelBelow = true,
                                            onFocused = { lastFocusedPkg = app.packageName },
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
                                            isRememberedFocus = app.packageName == lastFocusedPkg,
                                            showLabelBelow = true,
                                            onFocused = { lastFocusedPkg = app.packageName },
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
                                            isRememberedFocus = app.packageName == lastFocusedPkg,
                                            showLabelBelow = true,
                                            onFocused = { lastFocusedPkg = app.packageName },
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
                                        isRememberedFocus = app.packageName == lastFocusedPkg,
                                        showLabelBelow = true,
                                        onFocused = { lastFocusedPkg = app.packageName },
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
                    CleanYourTvFourColumnGrid(visibleApps, 5, lastFocusedPkg, { lastFocusedPkg = it }, ::launchWithPinGuard, { contextMenuApp = it }, Modifier.weight(1f))
                }

                LauncherLayoutKind.BIG_CARDS -> {
                    CleanYourTvFourColumnGrid(visibleApps, 3, lastFocusedPkg, { lastFocusedPkg = it }, ::launchWithPinGuard, { contextMenuApp = it }, Modifier.weight(1f))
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
                    CleanYourTvFourCardDock(pinnedApps.take(4), lastFocusedPkg, { lastFocusedPkg = it }, ::launchWithPinGuard, { contextMenuApp = it })
                    Spacer(Modifier.height(10.dp))
                }

                LauncherLayoutKind.FOCUS_ZEN -> {
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "$clockDigits $clockAmPm",
                        color = Color.White,
                        fontSize = 58.sp,
                        fontWeight = FontWeight.ExtraLight,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                    Spacer(Modifier.height(18.dp))
                    CleanYourTvFourCardDock(pinnedApps.take(4), lastFocusedPkg, { lastFocusedPkg = it }, ::launchWithPinGuard, { contextMenuApp = it })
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
                    CleanYourTvFourColumnGrid(filtered, 4, lastFocusedPkg, { lastFocusedPkg = it }, ::launchWithPinGuard, { contextMenuApp = it }, Modifier.weight(1f))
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
                                Text("$clockDigits $clockAmPm", style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.Light)
                                Text("${activeLook.name} • ${freeRamLabel.ifBlank { "TV Ready" }}", style = MaterialTheme.typography.bodySmall, color = activeLook.accent)
                            }
                            Icon(Icons.Filled.WbSunny, contentDescription = null, tint = activeLook.accent, modifier = Modifier.size(32.dp))
                        }
                    }
                    CleanYourTvFourColumnGrid(visibleApps, 4, lastFocusedPkg, { lastFocusedPkg = it }, ::launchWithPinGuard, { contextMenuApp = it }, Modifier.weight(1f))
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
                        CleanYourTvFourColumnGrid(sideApps, 4, lastFocusedPkg, { lastFocusedPkg = it }, ::launchWithPinGuard, { contextMenuApp = it }, Modifier.weight(1f))
                    }
                }

                LauncherLayoutKind.APP_GRID -> {
                    CleanYourTvFourColumnGrid(visibleApps, 4, lastFocusedPkg, { lastFocusedPkg = it }, ::launchWithPinGuard, { contextMenuApp = it }, Modifier.weight(1f))
                }
            }
        }

        // Anchored Frosted-Glass Inputs Dropdown right beneath the top-right Inputs pill
        if (showInputsDialog) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { showInputsDialog = false }
            )
        }
        TvAnchoredInputsDropdown(
            visible = showInputsDialog,
            onSelectInput = { option ->
                showInputsDialog = false
                launchTvInputSource(context, option)
            },
            onDismiss = { showInputsDialog = false },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 68.dp, end = if (isTvDevice) 196.dp else 264.dp)
        )

        // Slide-Out Right-Side Glass Settings Drawer (Network, Sound, Picture, Personalize, Add-Ons, Apps, Accounts, Remotes, More)
        TvSlideOutSettingsDrawer(
            visible = showSettingsDrawer,
            wifiLabel = wifiLabel,
            config = config,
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
            onLaunchScreensaver = { showAmbientScreensaver = true },
            onDismiss = { showSettingsDrawer = false },
            context = context
        )

        // CleanYourTV Drifting Ambient Clock Screensaver Overlay
        AnimatedVisibility(
            visible = showAmbientScreensaver,
            enter = fadeIn(tween(380)),
            exit = fadeOut(tween(260)),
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

@Composable
private fun CleanYourTvBackdrop(
    look: TvLauncherLook,
    wallpaperId: String,
    activeWallpaper: com.example.ui.theme.WallpaperItem,
    customWallpaperBitmap: ImageBitmap?,
    dynamicGlowColor: Color,
    useDynamicGlow: Boolean,
    modifier: Modifier = Modifier
) {
    if (look.isPureOled && !useDynamicGlow) {
        Box(modifier = modifier.background(Color.Black))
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
        val baseCanvasColor = if (isDaylightGlass) Color(0xFF1A2942) else Color(0xFF05070B)
        Canvas(modifier = modifier.background(baseCanvasColor)) {
            val w = size.width
            val h = size.height
            when {
                isGlassDynamic -> {
                    // Signature Venom's Tech CleanYourTV Dynamic App-Color Radial Glow + Liquid Glass Veil
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                dynamicGlowColor.copy(alpha = 0.56f),
                                dynamicGlowColor.copy(alpha = 0.24f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.44f, h * 0.12f),
                            radius = maxOf(w, h) * 0.76f
                        )
                    )
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                dynamicGlowColor.copy(alpha = 0.26f),
                                Color(0xFF161D2F).copy(alpha = 0.20f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.80f, h * 0.34f),
                            radius = maxOf(w, h) * 0.58f
                        )
                    )
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.05f),
                                Color.Transparent,
                                Color(0xFF04060A).copy(alpha = 0.94f)
                            ),
                            start = Offset(0f, 0f),
                            end = Offset(w * 0.5f, h)
                        )
                    )
                }

                isCleanAurora -> {
                    // Luminous emerald-cyan upper glow + violet-indigo aurora veil into obsidian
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
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color(0xFF05070B).copy(alpha = 0.55f),
                                Color(0xFF05070B).copy(alpha = 0.96f)
                            ),
                            startY = h * 0.32f,
                            endY = h
                        )
                    )
                }

                isCleanClassic -> {
                    // OLED Cinema: deep crimson radial cinema spotlight fading into obsidian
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
                    // Nature Calm: misty pine-emerald twilight valley with layered soft hills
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
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF34D399).copy(alpha = 0.32f), Color.Transparent),
                            center = Offset(w * 0.62f, h * 0.14f),
                            radius = maxOf(w, h) * 0.65f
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
                    // Cartoon Pop: energetic violet-magenta + coral glass bubbles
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
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color(0xFF0D081C).copy(alpha = 0.90f)),
                            startY = h * 0.38f,
                            endY = h
                        )
                    )
                }

                isDaylightGlass -> {
                    // Daylight: luminous frosted arctic sky-blue mist for bright rooms
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF28538A),
                                Color(0xFF1D3B63),
                                Color(0xFF102038)
                            )
                        )
                    )
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF7DD3FC).copy(alpha = 0.42f), Color.Transparent),
                            center = Offset(w * 0.48f, h * 0.12f),
                            radius = maxOf(w, h) * 0.72f
                        )
                    )
                }

                isCleanGlass -> {
                    // CleanYourTV Glass: deep emerald-jade translucent glow with crisp sheen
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
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.06f),
                                Color.Transparent,
                                Color(0xFF05090C).copy(alpha = 0.86f)
                            ),
                            start = Offset(0f, 0f),
                            end = Offset(w, h)
                        )
                    )
                }

                isCleanScenes -> {
                    // CleanYourTV Scenes: twilight dusk sky with layered mountain silhouette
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
                    val farRidge = Path().apply {
                        moveTo(0f, h * 0.62f)
                        lineTo(w * 0.22f, h * 0.42f)
                        lineTo(w * 0.46f, h * 0.56f)
                        lineTo(w * 0.74f, h * 0.36f)
                        lineTo(w, h * 0.54f)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(farRidge, color = Color(0xFF161326).copy(alpha = 0.78f))
                    val nearRidge = Path().apply {
                        moveTo(0f, h * 0.72f)
                        lineTo(w * 0.30f, h * 0.52f)
                        lineTo(w * 0.60f, h * 0.66f)
                        lineTo(w * 0.88f, h * 0.48f)
                        lineTo(w, h * 0.62f)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(nearRidge, color = Color(0xFF07090E).copy(alpha = 0.94f))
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
                            colors = listOf(dynamicGlowColor.copy(alpha = 0.30f), Color.Transparent),
                            center = Offset(size.width * 0.45f, size.height * 0.14f),
                            radius = maxOf(size.width, size.height) * 0.68f
                        )
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                look.bgTop.copy(alpha = 0.35f),
                                look.bgBottom.copy(alpha = 0.68f),
                                Color(0xFF05070B).copy(alpha = 0.94f)
                            )
                        )
                    )
            )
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
            .background(Color(0xFF030508))
            .focusable()
            .clickable(onClick = onDismiss)
            .testTag("tv_ambient_screensaver"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(glowColor.copy(alpha = 0.32f), Color.Transparent),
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
                    fontWeight = FontWeight.Thin,
                    letterSpacing = (-2.0).sp
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = clockAmPm,
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Light,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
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
                text = "Press Back or OK to wake Home",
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
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    val highlighted = isFocused || isActive
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.08f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "top_pill_scale"
    )
    Surface(
        shape = RoundedCornerShape(50),
        color = if (highlighted) Color.White else Color.White.copy(alpha = 0.11f),
        border = BorderStroke(
            width = if (highlighted) 1.6.dp else 1.dp,
            color = if (highlighted) Color.White else Color.White.copy(alpha = 0.22f)
        ),
        shadowElevation = if (highlighted) 12.dp else 0.dp,
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(50))
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (highlighted) Color(0xFF0A0D12) else Color.White.copy(alpha = 0.92f),
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                color = if (highlighted) Color(0xFF0A0D12) else Color.White.copy(alpha = 0.92f),
                fontSize = 12.sp,
                fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CleanYourTvFourCardDock(
    apps: List<TvLaunchableApp>,
    lastFocusedPkg: String?,
    onFocus: (String) -> Unit,
    onLaunch: (TvLaunchableApp) -> Unit,
    onLongPress: (TvLaunchableApp) -> Unit
) {
    Surface(
        color = Color.Black.copy(alpha = 0.42f),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tv_clean_four_card_dock")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val slotCount = apps.size.coerceAtLeast(1)
            apps.forEach { app ->
                CleanTvAppCard(
                    app = app,
                    isRememberedFocus = app.packageName == lastFocusedPkg,
                    showLabelBelow = false,
                    onFocused = { onFocus(app.packageName) },
                    onClick = { onLaunch(app) },
                    onLongClick = { onLongPress(app) },
                    modifier = Modifier.weight(1f)
                )
            }
            if (slotCount < 4) {
                repeat(4 - slotCount) {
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
    lastFocusedPkg: String?,
    onFocus: (String) -> Unit,
    onLaunch: (TvLaunchableApp) -> Unit,
    onLongPress: (TvLaunchableApp) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        items(apps, key = { it.packageName }) { app ->
            CleanTvAppCard(
                app = app,
                isRememberedFocus = app.packageName == lastFocusedPkg,
                showLabelBelow = true,
                onFocused = { onFocus(app.packageName) },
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
        "netflix" in k -> BrandPosterStyle(Color(0xFFFFFFFF), Color(0xFFF3F4F6), Color(0xFFE50914), "NETFLIX")
        "youtube" in k -> BrandPosterStyle(Color(0xFFFFFFFF), Color(0xFFF6F7F9), Color(0xFF181818), "YouTube")
        "amazonvideo" in k || "prime" in k -> BrandPosterStyle(Color(0xFF00A8E1), Color(0xFF006CB5), Color.White, "prime video")
        "hotstar" in k || "jiohotstar" in k -> BrandPosterStyle(Color(0xFF0D2E72), Color(0xFF9C165B), Color.White, "JioHotstar")
        "disney" in k -> BrandPosterStyle(Color(0xFF0B256B), Color(0xFF040D2E), Color.White, "Disney+")
        "spotify" in k -> BrandPosterStyle(Color(0xFF1DB954), Color(0xFF0E4D24), Color.White, "Spotify")
        "plex" in k -> BrandPosterStyle(Color(0xFF2B2210), Color(0xFF120F0A), Color(0xFFE5A00D), "plex")
        "kodi" in k -> BrandPosterStyle(Color(0xFF17B2E7), Color(0xFF0C4870), Color.White, "Kodi")
        "vending" in k || "play store" in k -> BrandPosterStyle(Color(0xFFFFFFFF), Color(0xFFEEF2F6), Color(0xFF1F2937))
        "localsend" in k -> BrandPosterStyle(Color(0xFFFFFFFF), Color(0xFFEEF7F6), Color(0xFF0F766E))
        "settings" in k -> BrandPosterStyle(Color(0xFF283446), Color(0xFF151C28), Color.White)
        "live" in k || "tvinput" in k -> BrandPosterStyle(Color(0xFFE84C3D), Color(0xFF9A1D1D), Color.White)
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
    isRememberedFocus: Boolean,
    showLabelBelow: Boolean,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.07f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "clean_tv_card_scale"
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

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .scale(scale)
                .shadow(
                    elevation = if (isFocused) 20.dp else 4.dp,
                    shape = RoundedCornerShape(16.dp),
                    ambientColor = if (isFocused) cardGlow else Color.Black,
                    spotColor = if (isFocused) cardGlow.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.20f)
                )
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.linearGradient(listOf(posterStyle.startColor, posterStyle.endColor)))
                .border(
                    width = if (isFocused) 2.8.dp else if (isRememberedFocus) 1.2.dp else 0.8.dp,
                    color = if (isFocused) Color.White else if (isRememberedFocus) Color.White.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(16.dp)
                )
                .onFocusChanged {
                    isFocused = it.isFocused
                    if (it.isFocused) onFocused()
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
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (loaded != null) {
                        Image(
                            bitmap = loaded.bitmap,
                            contentDescription = app.label,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(if (posterStyle.wordmark != null) 40.dp else 46.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        if (posterStyle.wordmark != null || !showLabelBelow) {
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = posterStyle.wordmark ?: app.label,
                                color = posterStyle.titleColor,
                                fontSize = 16.sp,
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
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = posterStyle.wordmark ?: app.label,
                            color = posterStyle.titleColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            // Liquid frosted-glass diagonal sheen highlight on focused tile
            if (isFocused) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.24f),
                                    Color.White.copy(alpha = 0.05f),
                                    Color.Transparent,
                                    cardGlow.copy(alpha = 0.14f)
                                )
                            )
                        )
                )
            }
        }

        if (showLabelBelow) {
            Text(
                text = app.label,
                color = if (isFocused) Color.White else Color.White.copy(alpha = 0.72f),
                fontSize = 12.sp,
                fontWeight = if (isFocused) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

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
