package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BootTarget
import com.example.data.model.SurfaceMode
import com.example.data.model.ThemeAndLauncherConfig
import com.example.data.model.TvLauncherStyle
import com.example.ui.components.CartoonPopCard
import com.example.ui.theme.LocalMyTvColors
import com.example.ui.theme.ThemeCatalog
import com.example.ui.theme.WallpaperBackdrop
import com.example.ui.theme.WallpaperCatalog
import com.example.ui.theme.WallpaperItem
import com.example.viewmodel.MainUiState
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemeAndLauncherScreen(
    uiState: MainUiState,
    config: ThemeAndLauncherConfig,
    onSelectThemeId: (String) -> Unit,
    onSelectSurfaceMode: (SurfaceMode) -> Unit,
    onToggleCartoonUi: (Boolean) -> Unit,
    onSelectLauncherStyle: (TvLauncherStyle) -> Unit,
    onInstallWallpaper: (WallpaperItem) -> Unit,
    onDockCountChange: (Int) -> Unit,
    onSelectBootTarget: (BootTarget) -> Unit,
    onToggleOledShift: (Boolean) -> Unit,
    onSetKidsMode: (Boolean, String?) -> Unit,
    onPushLauncherToTv: (disableStockAfterVerify: Boolean) -> Unit,
    onSyncConfigNow: () -> Unit,
    onPreviewTvLauncher: () -> Unit
) {
    val extended = LocalMyTvColors.current
    var selectedThemeCat by rememberSaveable { mutableStateOf("All") }
    var selectedWpCat by rememberSaveable { mutableStateOf("All") }
    var disableStockLauncher by rememberSaveable { mutableStateOf(false) }
    var pinInput by rememberSaveable(config.parentalPin) { mutableStateOf(config.parentalPin) }

    val filteredThemes = remember(selectedThemeCat) {
        if (selectedThemeCat == "All") ThemeCatalog.ALL_THEMES
        else ThemeCatalog.ALL_THEMES.filter { it.category == selectedThemeCat }
    }
    val filteredWallpapers = remember(selectedWpCat) {
        if (selectedWpCat == "All") WallpaperCatalog.ALL_WALLPAPERS
        else WallpaperCatalog.ALL_WALLPAPERS.filter { it.category == selectedWpCat }
    }
    val activeWallpaper = remember(config.wallpaperId) { WallpaperCatalog.byId(config.wallpaperId) }
    val activeTheme = remember(config.themeId) { ThemeCatalog.byId(config.themeId) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Live 16:9 TV Launcher Preview Card
        item {
            CartoonPopCard(borderColor = extended.glowStart) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Live TV Studio Preview", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                        Text("${activeTheme.name} • ${activeWallpaper.name}", style = MaterialTheme.typography.bodySmall, color = extended.glowStart)
                    }
                    OutlinedButton(onClick = onPreviewTvLauncher, modifier = Modifier.testTag("studio_preview_tv_btn")) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Full TV")
                    }
                }
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(18.dp))
                        .border(2.dp, extended.glowStart, RoundedCornerShape(18.dp))
                ) {
                    WallpaperBackdrop(wallpaper = activeWallpaper, modifier = Modifier.fillMaxSize())
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC05070B))))
                    )
                    Column(
                        modifier = Modifier.fillMaxSize().padding(12.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("My TV • ${config.tvLauncherStyle.label}", color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Text(if (config.cartoonUiEnabled) "Cartoon UI" else "OLED Pro", color = extended.glowStart, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            repeat(config.dockCount.coerceAtMost(5)) { idx ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(if (config.cartoonUiEnabled) 12.dp else 8.dp))
                                        .background(if (idx == 0) activeTheme.primary else Color(0xBB111827))
                                        .border(if (idx == 0) 2.dp else 1.dp, if (idx == 0) Color.White else activeTheme.primary.copy(alpha = 0.5f), RoundedCornerShape(if (config.cartoonUiEnabled) 12.dp else 8.dp))
                                )
                            }
                        }
                    }
                }
            }
        }

        // Cartoon Pop UI & Surface Mode Card
        item {
            CartoonPopCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Cartoon Pop UI & Animations", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                        Text("Chunky comic borders, bouncy spring cards & floating badges", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = config.cartoonUiEnabled,
                        onCheckedChange = onToggleCartoonUi,
                        modifier = Modifier.testTag("cartoon_ui_switch")
                    )
                }
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SurfaceMode.entries.forEach { mode ->
                        FilterChip(
                            selected = config.surfaceMode == mode,
                            onClick = { onSelectSurfaceMode(mode) },
                            label = { Text(mode.label) }
                        )
                    }
                }
            }
        }

        // 54 Custom Themes Gallery
        item {
            CartoonPopCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Palette, contentDescription = null, tint = extended.glowStart)
                    Text("54 Custom Themes (${ThemeCatalog.ALL_THEMES.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                }
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ThemeCatalog.CATEGORIES, key = { it }) { cat ->
                        FilterChip(
                            selected = selectedThemeCat == cat,
                            onClick = { selectedThemeCat = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(filteredThemes, key = { it.id }) { preset ->
                        val selected = config.themeId == preset.id
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(88.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onSelectThemeId(preset.id) }
                                .padding(4.dp)
                                .testTag("theme_swatch_${preset.id}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(preset.primary, preset.secondary, preset.tertiary)))
                                    .border(if (selected) 3.dp else 1.5.dp, if (selected) Color.White else Color.Black.copy(alpha = 0.4f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(Icons.Filled.Check, contentDescription = "Selected", tint = Color(0xFF06080F))
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(preset.name, style = MaterialTheme.typography.labelSmall, fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // 54 HD Wallpapers Gallery with 1-Tap TV Auto-Install
        item {
            CartoonPopCard(borderColor = extended.glowEnd) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Wallpaper, contentDescription = null, tint = extended.glowEnd)
                    Text("54 HD Wallpapers — 1-Tap TV Install", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                }
                Text(
                    "Tap any wallpaper to render at 1080p and automatically install it onto your Android TV.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(WallpaperCatalog.CATEGORIES, key = { it }) { cat ->
                        FilterChip(
                            selected = selectedWpCat == cat,
                            onClick = { selectedWpCat = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(filteredWallpapers, key = { it.id }) { wp ->
                        val selected = config.wallpaperId == wp.id
                        Column(
                            modifier = Modifier
                                .width(154.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(if (selected) 2.5.dp else 1.dp, if (selected) extended.glowStart else extended.cardBorder, RoundedCornerShape(16.dp))
                                .clickable { onInstallWallpaper(wp) }
                                .testTag("wallpaper_${wp.id}")
                        ) {
                            Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
                                WallpaperBackdrop(wallpaper = wp, modifier = Modifier.fillMaxSize())
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xAA05070B),
                                    modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (selected) Icons.Filled.Check else Icons.Filled.CloudDownload,
                                        contentDescription = "Install wallpaper on TV",
                                        tint = if (selected) extended.success else Color.White,
                                        modifier = Modifier.padding(4.dp).size(14.dp)
                                    )
                                }
                            }
                            Text(
                                text = wp.name,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // 4 TV Launcher Layouts + Kids Mode + OLED Burn-in Shield
        item {
            CartoonPopCard {
                Text("60fps TV Launcher Layout & Safety", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TvLauncherStyle.entries.forEach { style ->
                        FilterChip(
                            selected = config.tvLauncherStyle == style,
                            onClick = { onSelectLauncherStyle(style) },
                            label = { Text(style.label) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Dock Favorites Count: ${config.dockCount}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Slider(
                    value = config.dockCount.toFloat(),
                    onValueChange = { onDockCountChange(it.roundToInt()) },
                    valueRange = 4f..7f,
                    steps = 2
                )

                Text("Boot-on-Startup Action", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BootTarget.entries.forEach { target ->
                        FilterChip(
                            selected = config.bootTarget == target,
                            onClick = { onSelectBootTarget(target) },
                            label = { Text(target.label) }
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("OLED Burn-In Pixel Shift", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text("Micro-shifts clock & dock by 1–2px on OLED TVs", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = config.oledPixelShiftEnabled, onCheckedChange = onToggleOledShift)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.ChildCare, contentDescription = null, tint = extended.warning)
                        Column {
                            Text("Kids Mode & Parental PIN", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text("Locks TV Settings & restricted apps behind 4-digit PIN", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(
                        checked = config.kidsModeEnabled,
                        onCheckedChange = { onSetKidsMode(it, pinInput.takeIf { p -> p.length == 4 }) },
                        modifier = Modifier.testTag("kids_mode_switch")
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it.filter(Char::isDigit).take(4) },
                        label = { Text("4-Digit PIN") },
                        singleLine = true,
                        modifier = Modifier.width(130.dp)
                    )
                    FilledTonalButton(onClick = { onSetKidsMode(config.kidsModeEnabled, pinInput) }) {
                        Text("Save PIN")
                    }
                }
            }
        }

        // One-Tap Push Dual-Mode APK to TV
        item {
            CartoonPopCard(borderColor = extended.glowStart) {
                Text("Push & Activate My TV on Your TV", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                Text(
                    "Installs this dual-mode APK onto your TV over Wi-Fi, syncs your theme & wallpaper, and activates My TV as Home.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = disableStockLauncher, onCheckedChange = { disableStockLauncher = it })
                    Text("Disable stock ad launcher after verification", style = MaterialTheme.typography.bodySmall)
                }
                if (uiState.isBusy) {
                    Spacer(Modifier.height(6.dp))
                    Text(uiState.busyMessage, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    LinearProgressIndicator(progress = { uiState.busyProgress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onPushLauncherToTv(disableStockLauncher) },
                        enabled = !uiState.isBusy,
                        modifier = Modifier.weight(1.3f).testTag("push_launcher_to_tv_button")
                    ) {
                        Icon(Icons.Filled.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Install on TV")
                    }
                    OutlinedButton(onClick = onSyncConfigNow, modifier = Modifier.weight(0.9f).testTag("sync_theme_now_button")) {
                        Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Sync Now")
                    }
                }
            }
        }
    }
}
