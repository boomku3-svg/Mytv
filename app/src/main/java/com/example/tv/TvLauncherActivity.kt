package com.example.tv

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.ui.unit.sp
import java.util.Calendar
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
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

    var allApps by remember { mutableStateOf<List<TvLaunchableApp>>(emptyList()) }
    var lastFocusedPkg by rememberSaveable { mutableStateOf<String?>(null) }
    var contextMenuApp by remember { mutableStateOf<TvLaunchableApp?>(null) }
    var pinChallengeTarget by remember { mutableStateOf<(() -> Unit)?>(null) }
    var pinEntered by remember { mutableStateOf("") }
    var selectedSidebarCategory by rememberSaveable { mutableStateOf("All") }
    var quickFindQuery by rememberSaveable { mutableStateOf("") }
    var clockText by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf("") }
    var greetingText by remember { mutableStateOf("GOOD EVENING") }
    var freeRamLabel by remember { mutableStateOf("") }
    var pixelShiftTick by remember { mutableIntStateOf(0) }
    var albumIndex by remember { mutableIntStateOf(0) }
    var wallpaperReloadTick by remember { mutableLongStateOf(0L) }

    // Live 2-second watcher so phone-pushed config.json and wallpaper.jpg reflect immediately on TV
    LaunchedEffect(Unit) {
        var lastConfigMtime = 0L
        var lastWpMtime = 0L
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
            }
            delay(2000L)
        }
    }

    LaunchedEffect(Unit) {
        val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        val dateFmt = SimpleDateFormat("EEEE dd MMMM", Locale.getDefault())
        while (true) {
            val now = Date()
            clockText = timeFmt.format(now)
            dateText = dateFmt.format(now).uppercase(Locale.getDefault())
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            greetingText = when (hour) {
                in 5..11 -> "GOOD MORNING"
                in 12..16 -> "GOOD AFTERNOON"
                in 17..21 -> "GOOD EVENING"
                else -> "GOOD NIGHT"
            }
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
            if (newestFile != null && (config.wallpaperId == "custom_photo" || activeLook.layoutKind == LauncherLayoutKind.PHOTO_FRAME || wallpaperReloadTick > 0L)) {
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
            TvAppSortOrder.STREAMING_FIRST -> base.sortedByDescending { app ->
                val k = (app.label + app.packageName).lowercase()
                listOf("youtube", "netflix", "prime", "hotstar", "disney", "plex", "kodi", "spotify").any { it in k }
            }
            TvAppSortOrder.PINNED -> base.sortedByDescending { it.packageName in config.pinnedPackages }
        }
    }

    val pinnedApps = remember(visibleApps, config.pinnedPackages, config.dockCount) {
        val explicit = config.pinnedPackages.mapNotNull { pkg -> visibleApps.firstOrNull { it.packageName == pkg } }
        if (explicit.isNotEmpty()) explicit.take(config.dockCount) else visibleApps.take(config.dockCount)
    }
    val remainingApps = remember(visibleApps, pinnedApps) {
        val pinnedSet = pinnedApps.map { it.packageName }.toSet()
        visibleApps.filterNot { it.packageName in pinnedSet }
    }

    fun launchWithPinGuard(app: TvLaunchableApp) {
        val locked = app.packageName in config.lockedPackages || (config.kidsModeEnabled && app.packageName.contains("settings", true))
        if (locked) {
            pinEntered = ""
            pinChallengeTarget = { TvAppLoader.launchApp(context, app.packageName) }
        } else {
            TvAppLoader.launchApp(context, app.packageName)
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
            .background(if (activeLook.isPureOled) Color.Black else activeLook.bgBottom)
            .testTag("tv_launcher_root")
    ) {
        if (!activeLook.isPureOled) {
            if (customWallpaperBitmap != null) {
                Image(bitmap = customWallpaperBitmap!!, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(activeLook.bgTop, activeLook.bgBottom))))
                WallpaperBackdrop(wallpaper = activeWallpaper, modifier = Modifier.fillMaxSize())
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                activeLook.bgTop.copy(alpha = 0.45f),
                                activeLook.bgBottom.copy(alpha = 0.72f),
                                activeLook.bgBottom.copy(alpha = 0.94f)
                            )
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .offset(x = shiftX.dp, y = shiftY.dp)
                .padding(horizontal = 22.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Authentic Apple TV / Cinema Ambient Top Header + Frosted Glass Utility Pills
            val isAppleAmbientHero = activeLook.id.contains("apple", ignoreCase = true) ||
                activeLook.layoutKind == LauncherLayoutKind.HERO_DOCK ||
                activeLook.layoutKind == LauncherLayoutKind.APP_STRIP ||
                activeLook.layoutKind == LauncherLayoutKind.PHOTO_FRAME

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    IconButton(onClick = onExitPreview, modifier = Modifier.testTag("tv_launcher_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Controller", tint = Color.White.copy(alpha = 0.85f))
                    }
                    Column {
                        if (isAppleAmbientHero && config.showClockOnTv) {
                            Text(
                                text = greetingText,
                                style = MaterialTheme.typography.labelMedium,
                                color = activeLook.accent,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.6.sp
                            )
                            Text(
                                text = clockText,
                                style = MaterialTheme.typography.displaySmall,
                                color = Color.White,
                                fontWeight = FontWeight.Light
                            )
                            Text(
                                text = dateText,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f),
                                letterSpacing = 1.1.sp
                            )
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("My TV", style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.ExtraBold)
                                if (config.kidsModeEnabled) {
                                    Surface(shape = RoundedCornerShape(10.dp), color = extended.warning) {
                                        Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.ChildCare, contentDescription = null, tint = Color.Black, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(3.dp))
                                            Text("KIDS", style = MaterialTheme.typography.labelSmall, color = Color.Black, fontWeight = FontWeight.ExtraBold)
                                        }
                                    }
                                }
                            }
                            Text("${activeLook.name} Look • ${visibleApps.size} apps", style = MaterialTheme.typography.labelMedium, color = activeLook.accent)
                        }
                    }
                }

                // Top-Right Frosted Glass Pill Cluster (Apple TV / ClearTV Style)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (config.kidsModeEnabled && isAppleAmbientHero) {
                        Surface(shape = RoundedCornerShape(20.dp), color = extended.warning) {
                            Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.ChildCare, contentDescription = null, tint = Color.Black, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("KIDS", style = MaterialTheme.typography.labelSmall, color = Color.Black, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                    if (config.showRamOnTv && freeRamLabel.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color.White.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Filled.Memory, contentDescription = null, tint = extended.success, modifier = Modifier.size(14.dp))
                                Text(freeRamLabel, style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Filled.Wifi, contentDescription = null, tint = activeLook.accent, modifier = Modifier.size(14.dp))
                            Text(activeLook.name, style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    }
                    // Cycle through all 29 Launcher Looks directly on TV!
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                    ) {
                        IconButton(
                            onClick = {
                                scope.launch {
                                    val all = LauncherLookCatalog.ALL_LOOKS
                                    val idx = all.indexOfFirst { it.id == config.launcherLookId }.coerceAtLeast(0)
                                    val next = all[(idx + 1) % all.size]
                                    preferencesRepository.setLauncherLook(next.id, next.fallbackStyle, next.wallpaperId)
                                }
                            },
                            modifier = Modifier.size(36.dp).testTag("tv_cycle_theme_button")
                        ) {
                            Icon(Icons.Filled.Palette, contentDescription = "Next Launcher Look", tint = activeLook.accent, modifier = Modifier.size(18.dp))
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                    ) {
                        IconButton(
                            onClick = {
                                val openSettings = { runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
                                if (config.kidsModeEnabled) {
                                    pinEntered = ""
                                    pinChallengeTarget = { openSettings() }
                                } else {
                                    openSettings()
                                }
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Filled.Settings, contentDescription = "TV Settings", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                    if (!isAppleAmbientHero && config.showClockOnTv) {
                        Text(clockText, style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Optional Quick HDMI Strip
            if (config.showHdmiStripOnTv && activeLook.layoutKind != LauncherLayoutKind.PHOTO_FRAME && activeLook.layoutKind != LauncherLayoutKind.FOCUS_ZEN) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("HDMI 1", "HDMI 2", "HDMI 3", "Live TV")) { source ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = activeLook.cardColor,
                            border = BorderStroke(1.dp, activeLook.accent.copy(alpha = 0.5f))
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.Tv, contentDescription = null, tint = activeLook.accent, modifier = Modifier.size(16.dp))
                                Text(source, style = MaterialTheme.typography.labelMedium, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // 12 Distinct Multi-Look Layout Engines powering all 29 Launcher Looks!
            when (activeLook.layoutKind) {
                LauncherLayoutKind.HERO_DOCK, LauncherLayoutKind.BIG_SHELF -> {
                    val focusedApp = visibleApps.firstOrNull { it.packageName == lastFocusedPkg } ?: pinnedApps.firstOrNull()
                    if (focusedApp != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            Text(
                                text = focusedApp.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "• Press OK to launch",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.65f)
                            )
                        }
                    }
                    FloatingTvDock(pinnedApps, activeLook, lastFocusedPkg, { lastFocusedPkg = it }, ::launchWithPinGuard, { contextMenuApp = it })
                    TvAppGrid(remainingApps, activeLook, 132.dp, lastFocusedPkg, { lastFocusedPkg = it }, ::launchWithPinGuard, { contextMenuApp = it }, Modifier.weight(1f))
                }

                LauncherLayoutKind.PROJECTIVY_ROWS -> {
                    val streaming = remember(visibleApps) {
                        visibleApps.filter { app ->
                            val k = (app.label + app.packageName).lowercase()
                            listOf("youtube", "netflix", "prime", "hotstar", "disney", "plex", "kodi", "spotify", "tv").any { it in k }
                        }
                    }
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        item {
                            Text("Favorites", style = MaterialTheme.typography.titleSmall, color = activeLook.accent, fontWeight = FontWeight.ExtraBold)
                            Spacer(Modifier.height(6.dp))
                            FloatingTvDock(pinnedApps, activeLook, lastFocusedPkg, { lastFocusedPkg = it }, ::launchWithPinGuard, { contextMenuApp = it })
                        }
                        if (streaming.isNotEmpty()) {
                            item {
                                Text("Streaming & Media", style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.ExtraBold)
                                Spacer(Modifier.height(6.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    items(streaming, key = { "stream_${it.packageName}" }) { app ->
                                        TvAppTile(app, activeLook, app.packageName == lastFocusedPkg, { lastFocusedPkg = app.packageName }, { launchWithPinGuard(app) }, { contextMenuApp = app }, Modifier.width(142.dp))
                                    }
                                }
                            }
                        }
                        item {
                            Text("All Apps", style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.ExtraBold)
                            Spacer(Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(visibleApps, key = { "all_${it.packageName}" }) { app ->
                                    TvAppTile(app, activeLook, app.packageName == lastFocusedPkg, { lastFocusedPkg = app.packageName }, { launchWithPinGuard(app) }, { contextMenuApp = app }, Modifier.width(136.dp))
                                }
                            }
                        }
                    }
                }

                LauncherLayoutKind.SIX_COLUMNS -> {
                    TvAppGrid(visibleApps, activeLook, 102.dp, lastFocusedPkg, { lastFocusedPkg = it }, ::launchWithPinGuard, { contextMenuApp = it }, Modifier.weight(1f))
                }

                LauncherLayoutKind.BIG_CARDS -> {
                    TvAppGrid(visibleApps, activeLook, 178.dp, lastFocusedPkg, { lastFocusedPkg = it }, ::launchWithPinGuard, { contextMenuApp = it }, Modifier.weight(1f))
                }

                LauncherLayoutKind.APP_STRIP, LauncherLayoutKind.PHOTO_FRAME -> {
                    Spacer(Modifier.weight(1f))
                    FloatingTvDock(pinnedApps, activeLook, lastFocusedPkg, { lastFocusedPkg = it }, ::launchWithPinGuard, { contextMenuApp = it })
                    Spacer(Modifier.height(10.dp))
                }

                LauncherLayoutKind.FOCUS_ZEN -> {
                    Spacer(Modifier.weight(1f))
                    Text(clockText, style = MaterialTheme.typography.displayLarge, color = Color.White, fontWeight = FontWeight.ExtraBold, modifier = Modifier.align(Alignment.CenterHorizontally))
                    Spacer(Modifier.height(12.dp))
                    FloatingTvDock(pinnedApps, activeLook, lastFocusedPkg, { lastFocusedPkg = it }, ::launchWithPinGuard, { contextMenuApp = it })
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
                    TvAppGrid(filtered, activeLook, 128.dp, lastFocusedPkg, { lastFocusedPkg = it }, ::launchWithPinGuard, { contextMenuApp = it }, Modifier.weight(1f))
                }

                LauncherLayoutKind.DASHBOARD_TELEMETRY -> {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = activeLook.cardColor,
                        border = BorderStroke(1.dp, activeLook.accent.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(clockText, style = MaterialTheme.typography.displaySmall, color = Color.White, fontWeight = FontWeight.ExtraBold)
                                Text("${activeLook.name} • ${freeRamLabel.ifBlank { "TV Ready" }}", style = MaterialTheme.typography.bodySmall, color = activeLook.accent)
                            }
                            Icon(Icons.Filled.WbSunny, contentDescription = null, tint = activeLook.accent, modifier = Modifier.size(34.dp))
                        }
                    }
                    TvAppGrid(visibleApps, activeLook, 132.dp, lastFocusedPkg, { lastFocusedPkg = it }, ::launchWithPinGuard, { contextMenuApp = it }, Modifier.weight(1f))
                }

                LauncherLayoutKind.SIDEBAR_RAIL -> {
                    Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Column(modifier = Modifier.width(122.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("All", "Pinned", "Streaming", "Games").forEach { cat ->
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
                                "Streaming" -> visibleApps.filter { app ->
                                    val k = (app.label + app.packageName).lowercase()
                                    listOf("youtube", "netflix", "prime", "hotstar", "disney", "plex", "kodi", "spotify", "tv").any { it in k }
                                }
                                "Games" -> visibleApps.filter { it.packageName.contains("game", true) || it.label.contains("game", true) }
                                else -> visibleApps
                            }
                        }
                        TvAppGrid(sideApps, activeLook, 128.dp, lastFocusedPkg, { lastFocusedPkg = it }, ::launchWithPinGuard, { contextMenuApp = it }, Modifier.weight(1f))
                    }
                }

                LauncherLayoutKind.APP_GRID -> {
                    TvAppGrid(visibleApps, activeLook, 128.dp, lastFocusedPkg, { lastFocusedPkg = it }, ::launchWithPinGuard, { contextMenuApp = it }, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun FloatingTvDock(
    apps: List<TvLaunchableApp>,
    look: TvLauncherLook,
    lastFocusedPkg: String?,
    onFocus: (String) -> Unit,
    onLaunch: (TvLaunchableApp) -> Unit,
    onLongPress: (TvLaunchableApp) -> Unit
) {
    val extended = LocalMyTvColors.current
    Surface(
        color = look.cardColor,
        shape = RoundedCornerShape(if (extended.isCartoon) 26.dp else 20.dp),
        border = BorderStroke(if (look.isFrostedGlass) 1.5.dp else 1.dp, look.accent.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        LazyRow(contentPadding = PaddingValues(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(apps, key = { "dock_${it.packageName}" }) { app ->
                TvAppTile(app, look, app.packageName == lastFocusedPkg, { onFocus(app.packageName) }, { onLaunch(app) }, { onLongPress(app) }, Modifier.width(136.dp))
            }
        }
    }
}

@Composable
private fun TvAppGrid(
    apps: List<TvLaunchableApp>,
    look: TvLauncherLook,
    minTileSize: Dp,
    lastFocusedPkg: String?,
    onFocus: (String) -> Unit,
    onLaunch: (TvLaunchableApp) -> Unit,
    onLongPress: (TvLaunchableApp) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = minTileSize),
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(bottom = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(apps, key = { it.packageName }) { app ->
            TvAppTile(app, look, app.packageName == lastFocusedPkg, { onFocus(app.packageName) }, { onLaunch(app) }, { onLongPress(app) })
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TvAppTile(
    app: TvLaunchableApp,
    look: TvLauncherLook,
    isRememberedFocus: Boolean,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val extended = LocalMyTvColors.current
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.09f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "tv_tile_scale"
    )
    val bitmap by produceState<ImageBitmap?>(initialValue = null, app.packageName) {
        value = TvAppLoader.loadCachedIcon(context, app.packageName)
    }
    val corner = if (extended.isCartoon) 22.dp else 14.dp

    Column(
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(corner))
            .background(if (isFocused) look.accent.copy(alpha = 0.24f) else look.cardColor)
            .border(
                width = if (isFocused) 2.6.dp else if (look.isFrostedGlass) 1.4.dp else 1.dp,
                color = if (isFocused) look.accent else if (isRememberedFocus) Color.White.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.16f),
                shape = RoundedCornerShape(corner)
            )
            .onFocusChanged {
                isFocused = it.isFocused
                if (it.isFocused) onFocused()
            }
            .focusable()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(12.dp)).background(Color(0xFF0A0F18)),
            contentAlignment = Alignment.Center
        ) {
            if (bitmap != null) {
                Image(bitmap = bitmap!!, contentDescription = app.label, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(6.dp))
            } else {
                Icon(Icons.Filled.Apps, contentDescription = app.label, tint = look.accent, modifier = Modifier.size(28.dp))
            }
        }
        Text(app.label, style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
