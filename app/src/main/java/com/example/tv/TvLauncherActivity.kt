package com.example.tv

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
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.PreferencesRepository
import com.example.data.model.ThemeAndLauncherConfig
import com.example.data.model.TvLauncherStyle
import com.example.ui.theme.LocalMyTvColors
import com.example.ui.theme.MyTvTheme
import com.example.ui.theme.ThemeCatalog
import com.example.ui.theme.WallpaperBackdrop
import com.example.ui.theme.WallpaperCatalog
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TvLauncherActivity : ComponentActivity() {

    private lateinit var preferencesRepository: PreferencesRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        preferencesRepository = PreferencesRepository(applicationContext)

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
                    preferencesRepository = preferencesRepository,
                    onExitPreview = { finish() }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        kotlinx.coroutines.MainScope().launch {
            preferencesRepository.syncFromExternalTvConfigIfPresent()
        }
    }
}

@Composable
private fun TvLauncherRoot(
    config: ThemeAndLauncherConfig,
    preferencesRepository: PreferencesRepository,
    onExitPreview: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val extended = LocalMyTvColors.current

    var allApps by remember { mutableStateOf<List<TvLaunchableApp>>(emptyList()) }
    var lastFocusedPkg by rememberSaveable { mutableStateOf<String?>(null) }
    var contextMenuApp by remember { mutableStateOf<TvLaunchableApp?>(null) }
    var pinChallengeTarget by remember { mutableStateOf<(() -> Unit)?>(null) }
    var pinEntered by remember { mutableStateOf("") }
    var selectedSidebarCategory by rememberSaveable { mutableStateOf("All") }
    var clockText by remember { mutableStateOf("") }
    var pixelShiftTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        while (true) {
            clockText = fmt.format(Date())
            delay(15_000L)
        }
    }

    LaunchedEffect(config.oledPixelShiftEnabled) {
        while (config.oledPixelShiftEnabled) {
            delay(60_000L)
            pixelShiftTick = (pixelShiftTick + 1) % 4
        }
    }

    LaunchedEffect(Unit) { allApps = TvAppLoader.loadApps(context) }

    val customWallpaperBitmap by produceState<ImageBitmap?>(initialValue = null, config.wallpaperId, config.customWallpaperPath) {
        val file = File("/sdcard/Download/MyTV/wallpaper.jpg")
        value = if (config.wallpaperId == "custom_photo" && file.exists() && file.canRead()) {
            runCatching { BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() }.getOrNull()
        } else null
    }

    val visibleApps = remember(allApps, config.hiddenPackages) {
        allApps.filterNot { it.packageName in config.hiddenPackages }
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
            .background(Color(0xFF05070B))
            .testTag("tv_launcher_root")
    ) {
        if (config.tvLauncherStyle != TvLauncherStyle.MINIMALIST_GRID) {
            if (customWallpaperBitmap != null) {
                Image(bitmap = customWallpaperBitmap!!, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                WallpaperBackdrop(wallpaper = activeWallpaper, modifier = Modifier.fillMaxSize())
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color(0x4405070B), Color(0xAA05070B), Color(0xF005070B))))
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .offset(x = shiftX.dp, y = shiftY.dp)
                .padding(horizontal = 22.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // TV Top Bar + Quick HDMI Input Pills + 54-Theme Cycler
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    IconButton(onClick = onExitPreview, modifier = Modifier.testTag("tv_launcher_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Controller", tint = Color.White)
                    }
                    Column {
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
                        Text("${ThemeCatalog.byId(config.themeId).name} • ${config.tvLauncherStyle.label}", style = MaterialTheme.typography.labelMedium, color = extended.glowStart)
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(
                        onClick = {
                            scope.launch {
                                val all = ThemeCatalog.ALL_THEMES
                                val idx = all.indexOfFirst { it.id == config.themeId }.coerceAtLeast(0)
                                preferencesRepository.setThemeId(all[(idx + 1) % all.size].id)
                            }
                        },
                        modifier = Modifier.testTag("tv_cycle_theme_button")
                    ) {
                        Icon(Icons.Filled.Palette, contentDescription = "Next Theme", tint = extended.glowStart)
                    }
                    IconButton(onClick = {
                        val openSettings = { runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
                        if (config.kidsModeEnabled) {
                            pinEntered = ""
                            pinChallengeTarget = { openSettings() }
                        } else {
                            openSettings()
                        }
                    }) {
                        Icon(Icons.Filled.Settings, contentDescription = "TV Settings", tint = Color.White)
                    }
                    Text(clockText, style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }

            // Quick HDMI Input Tiles Row
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("HDMI 1", "HDMI 2", "HDMI 3", "Live TV")) { source ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xAA111827),
                        border = BorderStroke(if (extended.isCartoon) 2.dp else 1.dp, extended.glowStart.copy(alpha = 0.55f))
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.Tv, contentDescription = null, tint = extended.glowStart, modifier = Modifier.size(16.dp))
                            Text(source, style = MaterialTheme.typography.labelMedium, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 4 Layout Engines
            when (config.tvLauncherStyle) {
                TvLauncherStyle.FOCUS_MODE -> {
                    Spacer(Modifier.weight(1f))
                    FloatingTvDock(pinnedApps, lastFocusedPkg, { lastFocusedPkg = it }, ::launchWithPinGuard, { contextMenuApp = it })
                    Spacer(Modifier.height(22.dp))
                }

                TvLauncherStyle.APPLE_TV_HERO -> {
                    FloatingTvDock(pinnedApps, lastFocusedPkg, { lastFocusedPkg = it }, ::launchWithPinGuard, { contextMenuApp = it })
                    TvAppGrid(remainingApps, lastFocusedPkg, { lastFocusedPkg = it }, ::launchWithPinGuard, { contextMenuApp = it }, Modifier.weight(1f))
                }

                TvLauncherStyle.MINIMALIST_GRID -> {
                    TvAppGrid(visibleApps, lastFocusedPkg, { lastFocusedPkg = it }, ::launchWithPinGuard, { contextMenuApp = it }, Modifier.weight(1f))
                }

                TvLauncherStyle.SIDEBAR_RAIL -> {
                    Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Column(
                            modifier = Modifier.width(126.dp).fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("All", "Pinned", "Streaming", "Games", "Tools").forEach { cat ->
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
                        TvAppGrid(sideApps, lastFocusedPkg, { lastFocusedPkg = it }, ::launchWithPinGuard, { contextMenuApp = it }, Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingTvDock(
    apps: List<TvLaunchableApp>,
    lastFocusedPkg: String?,
    onFocus: (String) -> Unit,
    onLaunch: (TvLaunchableApp) -> Unit,
    onLongPress: (TvLaunchableApp) -> Unit
) {
    val extended = LocalMyTvColors.current
    Surface(
        color = Color(0xCC0D121B),
        shape = RoundedCornerShape(if (extended.isCartoon) 26.dp else 20.dp),
        border = BorderStroke(if (extended.isCartoon) 2.2.dp else 1.dp, extended.glowStart.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        LazyRow(contentPadding = PaddingValues(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(apps, key = { it.packageName }) { app ->
                TvAppTile(app, app.packageName == lastFocusedPkg, { onFocus(app.packageName) }, { onLaunch(app) }, { onLongPress(app) }, Modifier.width(136.dp))
            }
        }
    }
}

@Composable
private fun TvAppGrid(
    apps: List<TvLaunchableApp>,
    lastFocusedPkg: String?,
    onFocus: (String) -> Unit,
    onLaunch: (TvLaunchableApp) -> Unit,
    onLongPress: (TvLaunchableApp) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 128.dp),
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(bottom = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(apps, key = { it.packageName }) { app ->
            TvAppTile(app, app.packageName == lastFocusedPkg, { onFocus(app.packageName) }, { onLaunch(app) }, { onLongPress(app) })
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TvAppTile(
    app: TvLaunchableApp,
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
            .background(if (isFocused) Color(0xFF1A2538) else Color(0xE0101622))
            .border(
                width = if (isFocused) 2.6.dp else if (extended.isCartoon) 1.8.dp else 1.dp,
                color = if (isFocused) extended.glowStart else if (isRememberedFocus) extended.glowEnd else Color.White.copy(alpha = 0.16f),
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
                Icon(Icons.Filled.Apps, contentDescription = app.label, tint = extended.glowStart, modifier = Modifier.size(28.dp))
            }
        }
        Text(app.label, style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
