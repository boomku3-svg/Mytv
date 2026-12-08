package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppThemeAccent
import com.example.data.model.BootTarget
import com.example.data.model.SurfaceMode
import com.example.data.model.ThemeAndLauncherConfig
import com.example.data.model.TvLauncherStyle
import com.example.data.model.TvWallpaperPreset
import com.example.ui.theme.LocalMyTvColors
import com.example.ui.theme.palette
import com.example.viewmodel.MainUiState
import kotlin.math.roundToInt

@Composable
fun ThemeAndLauncherScreen(
    uiState: MainUiState,
    config: ThemeAndLauncherConfig,
    onSelectAccent: (AppThemeAccent) -> Unit,
    onSelectSurfaceMode: (SurfaceMode) -> Unit,
    onSelectLauncherStyle: (TvLauncherStyle) -> Unit,
    onSelectWallpaperPreset: (TvWallpaperPreset) -> Unit,
    onDockCountChange: (Int) -> Unit,
    onSelectBootTarget: (BootTarget) -> Unit,
    onPushLauncherToTv: (disableStockAfterVerify: Boolean) -> Unit,
    onSyncConfigNow: () -> Unit,
    onPreviewTvLauncher: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = LocalMyTvColors.current
    var disableStockAfterVerify by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Live 16:9 TV Launcher & Theme Preview Canvas
        item {
            TvMiniLivePreview(
                config = config,
                onPreviewClick = onPreviewTvLauncher
            )
        }

        // 2. Custom Color Accent Studio
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, extended.cardBorder),
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SectionHeader(
                        title = "Custom Color Themes",
                        trailingText = config.accent.label
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        AppThemeAccent.entries.forEach { accent ->
                            val pal = accent.palette()
                            val selected = config.accent == accent
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectAccent(accent) }
                                    .padding(4.dp)
                                    .testTag("accent_swatch_${accent.id}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(pal.swatchStart, pal.swatchEnd)))
                                        .border(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.onBackground else Color.White.copy(alpha = 0.25f),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = "${accent.label} selected",
                                            tint = Color.Black,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = accent.label.substringAfter(" "),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Surface Mode selector
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Surface Mode", style = MaterialTheme.typography.titleSmall)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SurfaceMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = config.surfaceMode == mode,
                                    onClick = { onSelectSurfaceMode(mode) },
                                    label = { Text(mode.label, maxLines = 1) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("surface_mode_${mode.id}")
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. 60fps TV Launcher Layout & Wallpaper Studio
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, extended.cardBorder),
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SectionHeader(title = "TV Launcher Style", trailingText = "Zero-blur 60fps")
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        TvLauncherStyle.entries.forEach { style ->
                            val selected = config.tvLauncherStyle == style
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    )
                                    .border(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clickable { onSelectLauncherStyle(style) }
                                    .padding(12.dp)
                                    .testTag("tv_style_${style.id}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(style.label, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = style.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (selected) {
                                    Icon(
                                        Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    // Wallpaper Preset Carousel
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Hero Wallpaper Preset", style = MaterialTheme.typography.titleSmall)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            val presets = listOf(
                                TvWallpaperPreset.AURORA to R.drawable.img_wallpaper_aurora_1796751698221,
                                TvWallpaperPreset.GLASS to R.drawable.img_wallpaper_glass_1796751698394,
                                TvWallpaperPreset.MIDNIGHT to R.drawable.img_wallpaper_midnight_1796751699535
                            )
                            items(presets, key = { it.first.id }) { (preset, resId) ->
                                val selected = config.wallpaperPreset == preset
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .width(124.dp)
                                        .clickable { onSelectWallpaperPreset(preset) }
                                        .testTag("wallpaper_preset_${preset.id}")
                                ) {
                                    Image(
                                        painter = painterResource(id = resId),
                                        contentDescription = preset.label,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(16f / 9f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .border(
                                                width = if (selected) 2.5.dp else 1.dp,
                                                color = if (selected) MaterialTheme.colorScheme.primary else extended.cardBorder,
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                    )
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Dock App Count (4–7)
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Pinned Dock Tiles", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${config.dockCount} apps",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = config.dockCount.toFloat(),
                            onValueChange = { onDockCountChange(it.roundToInt()) },
                            valueRange = 4f..7f,
                            steps = 2
                        )
                    }

                    // Boot-to-Home vs Boot-to-HDMI / Live TV
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("TV Power-On Behavior", style = MaterialTheme.typography.titleSmall)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BootTarget.entries.forEach { target ->
                                FilterChip(
                                    selected = config.bootTarget == target,
                                    onClick = { onSelectBootTarget(target) },
                                    label = { Text(target.label.removePrefix("Boot to "), maxLines = 1) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Auto-Launcher Takeover & One-Tap Push to TV
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.RocketLaunch,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text("Install My TV Launcher on Your TV", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Pushes this Dual-Mode APK over ADB, installs it, syncs your theme config.json, sets Home activity, and verifies via dumpsys.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Disable Stock Launcher After Verify", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Only runs after confirming My TV Home is active.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = disableStockAfterVerify,
                            onCheckedChange = { disableStockAfterVerify = it }
                        )
                    }

                    if (uiState.isBusy) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            LinearProgressIndicator(
                                progress = { uiState.busyProgress.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                            Text(
                                text = uiState.busyMessage,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Button(
                        onClick = { onPushLauncherToTv(disableStockAfterVerify) },
                        enabled = !uiState.isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("push_mytv_launcher_button"),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(Icons.Filled.Tv, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Push & Activate My TV on TV")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onSyncConfigNow,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("sync_theme_to_tv_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sync Theme")
                        }
                        FilledTonalButton(
                            onClick = onPreviewTvLauncher,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("launch_tv_mode_now_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Preview TV UI")
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun TvMiniLivePreview(
    config: ThemeAndLauncherConfig,
    onPreviewClick: () -> Unit
) {
    val extended = LocalMyTvColors.current
    val wallpaperRes = when (config.wallpaperPreset) {
        TvWallpaperPreset.AURORA -> R.drawable.img_wallpaper_aurora_1796751698221
        TvWallpaperPreset.GLASS -> R.drawable.img_wallpaper_glass_1796751698394
        TvWallpaperPreset.MIDNIGHT -> R.drawable.img_wallpaper_midnight_1796751699535
        TvWallpaperPreset.CUSTOM_PHOTO -> R.drawable.img_wallpaper_aurora_1796751698221
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(MaterialTheme.shapes.extraLarge)
            .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(listOf(extended.glowStart, extended.glowEnd)),
                shape = MaterialTheme.shapes.extraLarge
            )
            .clickable(onClick = onPreviewClick)
            .testTag("tv_theme_live_preview")
    ) {
        if (config.tvLauncherStyle == TvLauncherStyle.MINIMALIST_GRID) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF05070B))
            )
        } else {
            Image(
                painter = painterResource(id = wallpaperRes),
                contentDescription = stringResource(R.string.cd_wallpaper_preview),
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
                                Color(0xFF05070B).copy(alpha = 0.88f)
                            )
                        )
                    )
            )
        }

        // Top mini status bar inside TV bezel preview
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "My TV • ${config.tvLauncherStyle.label}",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "09:42",
                style = MaterialTheme.typography.titleSmall,
                color = extended.glowStart
            )
        }

        // Simulated floating 60fps TV dock preview
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0D121B).copy(alpha = 0.82f))
                .border(1.dp, extended.glowStart.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val tileCount = config.dockCount.coerceIn(4, 6)
            repeat(tileCount) { idx ->
                val focused = idx == 0
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (focused) Brush.linearGradient(listOf(extended.glowStart, extended.glowEnd))
                            else Brush.linearGradient(listOf(Color(0xFF1A2333), Color(0xFF151D2B)))
                        )
                        .border(
                            width = if (focused) 1.5.dp else 0.5.dp,
                            color = if (focused) Color.White else Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp)
                        )
                )
            }
        }
    }
}
