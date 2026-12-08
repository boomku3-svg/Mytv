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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.PreferencesRepository
import com.example.data.model.AppThemeAccent
import com.example.data.model.ThemeAndLauncherConfig
import com.example.data.model.TvLauncherStyle
import com.example.data.model.TvWallpaperPreset
import com.example.ui.theme.LocalMyTvColors
import com.example.ui.theme.MyTvTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Ultra-Smooth 60fps Android TV / Google TV Home Launcher.
 * - Zero heavy blur shaders (low-RAM Mali GPU friendly)
 * - Apple TV Hero, Minimalist OLED Grid, and Focus Mode layouts
 * - Deterministic D-pad focus with 1.08x spring scale & last-focused memory
 * - Long-press OK context menu (Pin, Reorder, App Info, Hide)
 * - Syncs theme & wallpaper remotely from /sdcard/Download/MyTV/config.json & wallpaper.jpg
 */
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
                accent = config.accent,
                surfaceMode = config.surfaceMode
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
        // Check for any newly pushed config.json from the Phone Controller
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
    var clockText by remember { mutableStateOf("") }

    // Live lightweight clock (updates once every 15s, zero network polling)
    LaunchedEffect(Unit) {
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        while (true) {
            clockText = fmt.format(Date())
            delay(15_000L)
        }
    }

    LaunchedEffect(Unit) {
        allApps = TvAppLoader.loadApps(context)
    }

    // Load custom pushed wallpaper if present on TV storage
    val customWallpaperBitmap by produceState<ImageBitmap?>(initialValue = null, config.wallpaperPreset, config.customWallpaperPath) {
        value = if (config.wallpaperPreset == TvWallpaperPreset.CUSTOM_PHOTO) {
            val file = File("/sdcard/Download/MyTV/wallpaper.jpg")
            if (file.exists() && file.canRead()) {
                runCatching { BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() }.getOrNull()
            } else null
        } else null
    }

    val visibleApps = remember(allApps, config.hiddenPackages) {
        allApps.filterNot { it.packageName in config.hiddenPackages }
    }

    val pinnedApps = remember(visibleApps, config.pinnedPackages, config.dockCount) {
        val explicit = config.pinnedPackages.mapNotNull { pkg -> visibleApps.firstOrNull { it.packageName == pkg } }
        if (explicit.isNotEmpty()) explicit.take(config.dockCount)
        else visibleApps.take(config.dockCount)
    }

    val remainingApps = remember(visibleApps, pinnedApps) {
        val pinnedSet = pinnedApps.map { it.packageName }.toSet()
        visibleApps.filterNot { it.packageName in pinnedSet }
    }

    // Long-press OK Quick Context Menu
    contextMenuApp?.let { targetApp ->
        val isPinned = targetApp.packageName in config.pinnedPackages
        AlertDialog(
            onDismissRequest = { contextMenuApp = null },
            title = { Text(targetApp.label) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = targetApp.packageName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = {
                            scope.launch {
                                val nextPinned = if (isPinned) {
                                    config.pinnedPackages - targetApp.packageName
                                } else {
                                    (listOf(targetApp.packageName) + config.pinnedPackages).distinct()
                                }
                                preferencesRepository.setPinnedPackages(nextPinned)
                            }
                            contextMenuApp = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.PushPin, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isPinned) "Unpin from Top Dock" else "Pin to Top Dock")
                    }
                    if (isPinned && config.pinnedPackages.size > 1) {
                        TextButton(
                            onClick = {
                                scope.launch {
                                    val list = config.pinnedPackages.toMutableList()
                                    val idx = list.indexOf(targetApp.packageName)
                                    if (idx > 0) {
                                        list.removeAt(idx)
                                        list.add(idx - 1, targetApp.packageName)
                                        preferencesRepository.setPinnedPackages(list)
                                    }
                                }
                                contextMenuApp = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Move Earlier in Dock")
                        }
                    }
                    TextButton(
                        onClick = {
                            runCatching {
                                val infoIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = Uri.parse("package:${targetApp.packageName}")
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(infoIntent)
                            }
                            contextMenuApp = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("App Info")
                    }
                    TextButton(
                        onClick = {
                            scope.launch {
                                preferencesRepository.setHiddenPackages(config.hiddenPackages + targetApp.packageName)
                            }
                            contextMenuApp = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.VisibilityOff, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Hide App from Launcher")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { contextMenuApp = null }) { Text("Close") }
            }
        )
    }

    val wallpaperRes = when (config.wallpaperPreset) {
        TvWallpaperPreset.AURORA -> R.drawable.img_wallpaper_aurora_1796751698221
        TvWallpaperPreset.GLASS -> R.drawable.img_wallpaper_glass_1796751698394
        TvWallpaperPreset.MIDNIGHT -> R.drawable.img_wallpaper_midnight_1796751699535
        TvWallpaperPreset.CUSTOM_PHOTO -> R.drawable.img_wallpaper_aurora_1796751698221
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF05070B))
            .testTag("tv_launcher_root")
    ) {
        // Wallpaper Layer (only in Apple TV Hero & Focus modes — zero blur shaders for 60fps on Mali GPUs)
        if (config.tvLauncherStyle != TvLauncherStyle.MINIMALIST_GRID) {
            if (customWallpaperBitmap != null) {
                Image(
                    bitmap = customWallpaperBitmap!!,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Image(
                    painter = painterResource(id = wallpaperRes),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF05070B).copy(alpha = 0.35f),
                                Color(0xFF05070B).copy(alpha = 0.72f),
                                Color(0xFF05070B).copy(alpha = 0.96f)
                            )
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Top Minimal TV Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IconButton(
                        onClick = onExitPreview,
                        modifier = Modifier.testTag("tv_launcher_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Return to Phone Controller",
                            tint = Color.White
                        )
                    }
                    Column {
                        Text(
                            text = "My TV",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${config.tvLauncherStyle.label} • ${config.bootTarget.label}",
                            style = MaterialTheme.typography.labelMedium,
                            color = extended.glowStart
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Cycle Accent Theme right from TV
                    IconButton(
                        onClick = {
                            scope.launch {
                                val list = AppThemeAccent.entries
                                val next = list[(list.indexOf(config.accent) + 1) % list.size]
                                preferencesRepository.setAccent(next)
                            }
                        },
                        modifier = Modifier.testTag("tv_cycle_theme_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Palette,
                            contentDescription = "Cycle custom accent color",
                            tint = extended.glowStart
                        )
                    }
                    // Open Android Settings on TV
                    IconButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "Open TV Settings",
                            tint = Color.White.copy(alpha = 0.85f)
                        )
                    }
                    Text(
                        text = clockText,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            when (config.tvLauncherStyle) {
                TvLauncherStyle.FOCUS_MODE -> {
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "Focus Dock (${pinnedApps.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    FloatingTvDock(
                        apps = pinnedApps,
                        lastFocusedPkg = lastFocusedPkg,
                        onFocus = { lastFocusedPkg = it },
                        onLaunch = { TvAppLoader.launchApp(context, it.packageName) },
                        onLongPress = { contextMenuApp = it }
                    )
                    Spacer(Modifier.height(28.dp))
                }

                TvLauncherStyle.APPLE_TV_HERO -> {
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Favorites Dock • Long-press tile for options",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                    FloatingTvDock(
                        apps = pinnedApps,
                        lastFocusedPkg = lastFocusedPkg,
                        onFocus = { lastFocusedPkg = it },
                        onLaunch = { TvAppLoader.launchApp(context, it.packageName) },
                        onLongPress = { contextMenuApp = it }
                    )
                    Text(
                        text = "All Apps (${remainingApps.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                    TvAppGrid(
                        apps = remainingApps,
                        lastFocusedPkg = lastFocusedPkg,
                        onFocus = { lastFocusedPkg = it },
                        onLaunch = { TvAppLoader.launchApp(context, it.packageName) },
                        onLongPress = { contextMenuApp = it },
                        modifier = Modifier.weight(1f)
                    )
                }

                TvLauncherStyle.MINIMALIST_GRID -> {
                    Text(
                        text = "OLED Minimalist Grid • ${visibleApps.size} Apps",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                    TvAppGrid(
                        apps = visibleApps,
                        lastFocusedPkg = lastFocusedPkg,
                        onFocus = { lastFocusedPkg = it },
                        onLaunch = { TvAppLoader.launchApp(context, it.packageName) },
                        onLongPress = { contextMenuApp = it },
                        modifier = Modifier.weight(1f)
                    )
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
        color = Color(0xFF0D121B).copy(alpha = 0.80f),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, extended.glowStart.copy(alpha = 0.30f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        if (apps.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Loading installed apps...", color = Color.White.copy(alpha = 0.7f))
            }
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(apps, key = { it.packageName }) { app ->
                    TvAppTile(
                        app = app,
                        isRememberedFocus = app.packageName == lastFocusedPkg,
                        onFocused = { onFocus(app.packageName) },
                        onClick = { onLaunch(app) },
                        onLongClick = { onLongPress(app) },
                        modifier = Modifier.width(142.dp)
                    )
                }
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
        columns = GridCells.Adaptive(minSize = 132.dp),
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(apps, key = { it.packageName }) { app ->
            TvAppTile(
                app = app,
                isRememberedFocus = app.packageName == lastFocusedPkg,
                onFocused = { onFocus(app.packageName) },
                onClick = { onLaunch(app) },
                onLongClick = { onLongPress(app) }
            )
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
        targetValue = if (isFocused) 1.08f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tv_tile_scale"
    )

    val bitmap by produceState<ImageBitmap?>(initialValue = null, app.packageName) {
        value = TvAppLoader.loadCachedIcon(context, app.packageName)
    }

    Column(
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (isFocused) Color(0xFF1A2538) else Color(0xFF101622).copy(alpha = 0.88f)
            )
            .border(
                width = if (isFocused) 2.2.dp else if (isRememberedFocus) 1.dp else 0.8.dp,
                color = when {
                    isFocused -> extended.glowStart
                    isRememberedFocus -> extended.glowStart.copy(alpha = 0.45f)
                    else -> Color.White.copy(alpha = 0.12f)
                },
                shape = RoundedCornerShape(16.dp)
            )
            .onFocusChanged { focusState ->
                isFocused = focusState.isFocused
                if (focusState.isFocused) onFocused()
            }
            .focusable()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF0A0F18)),
            contentAlignment = Alignment.Center
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap!!,
                    contentDescription = app.label,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Apps,
                    contentDescription = app.label,
                    tint = extended.glowStart.copy(alpha = 0.7f),
                    modifier = Modifier.size(30.dp)
                )
            }
        }
        Text(
            text = app.label,
            style = MaterialTheme.typography.labelLarge,
            color = if (isFocused) Color.White else Color(0xFFD2DCEB),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
