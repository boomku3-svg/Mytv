package com.example.tv

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.addons.AddonRegistry
import com.example.data.model.ThemeAndLauncherConfig
import com.example.ui.theme.LauncherLookCatalog
import com.example.ui.theme.TvLauncherLook
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CleanOsUltraSettingsDrawer(
    visible: Boolean,
    ultraState: CleanOsUltraState,
    config: ThemeAndLauncherConfig,
    allApps: List<TvLaunchableApp>,
    onUpdateUltraState: (CleanOsUltraState) -> Unit,
    onSelectLook: (TvLauncherLook) -> Unit,
    onToggleDynamicGlow: (Boolean) -> Unit,
    onToggleAddon: (String, Boolean) -> Unit,
    onMoveAppOrder: (packageName: String, delta: Int) -> Unit,
    onToggleHideApp: (packageName: String) -> Unit,
    onToggleKidsMode: () -> Unit,
    onCleanRamBoost: () -> Unit,
    onTriggerAutoUpdate: () -> Unit,
    onLaunchScreensaver: () -> Unit,
    onResetFactoryDefaults: () -> Unit,
    onShowTvToast: (String) -> Unit,
    onDismiss: () -> Unit,
    context: Context
) {
    // 0 = Motion, 1 = 3D & Glass, 2 = Themes, 3 = Layout, 4 = Apps/Sys
    var activeTab by remember(visible) { mutableIntStateOf(0) }
    val animDuration = if (ultraState.allAnimationsOff) 0 else 240

    if (visible) {
        BackHandler(onBack = onDismiss)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(animDuration)),
            exit = fadeOut(tween(animDuration))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.52f))
                    .clickable(onClick = onDismiss)
            )
        }

        AnimatedVisibility(
            visible = visible,
            enter = slideInHorizontally(tween(animDuration)) { it } + fadeIn(tween(animDuration)),
            exit = slideOutHorizontally(tween(animDuration)) { it } + fadeOut(tween(animDuration)),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 22.dp, bottomStart = 22.dp),
                color = Color(0xF510131B),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
                shadowElevation = 28.dp,
                modifier = Modifier
                    .width(410.dp)
                    .fillMaxHeight()
                    .testTag("tv_settings_glass_drawer")
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Drawer Top Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "⚙️ CleanOS Ultra 3D Settings",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "100+ Home Screen, Glass, 3D & Motion Controls",
                                color = Color(0xFF94A3B8),
                                fontSize = 10.sp
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.White.copy(alpha = 0.12f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .focusable()
                                .clickable(onClick = onDismiss)
                                .testTag("cleanos_drawer_done_btn")
                        ) {
                            Text(
                                text = "Done ✕",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

                    // MASTER "ALL ANIMATIONS OFF" QUICK BAR (Always Accessible!)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xFFF43F5E).copy(alpha = 0.16f),
                                        Color(0xFFF59E0B).copy(alpha = 0.10f),
                                        Color.Transparent
                                    )
                                )
                            )
                            .clickable {
                                val next = !ultraState.allAnimationsOff
                                onUpdateUltraState(ultraState.copy(allAnimationsOff = next))
                                onShowTvToast(if (next) "⚡ All Animations Turned OFF" else "✨ Smooth Spring Motion Enabled")
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "⚡ All Animations OFF",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = if (ultraState.allAnimationsOff) Color(0xFFF43F5E).copy(alpha = 0.25f)
                                    else Color(0xFF10B981).copy(alpha = 0.22f)
                                ) {
                                    Text(
                                        text = if (ultraState.allAnimationsOff) "ALL OFF" else "MOTION ON",
                                        color = if (ultraState.allAnimationsOff) Color(0xFFFDA4AF) else Color(0xFF6EE7B7),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Instant zero-lag mode (disables all UI motion)",
                                color = Color(0xFF94A3B8),
                                fontSize = 10.sp
                            )
                        }
                        Switch(
                            checked = ultraState.allAnimationsOff,
                            onCheckedChange = { next ->
                                onUpdateUltraState(ultraState.copy(allAnimationsOff = next))
                                onShowTvToast(if (next) "⚡ All Animations Turned OFF" else "✨ Smooth Spring Motion Enabled")
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Color(0xFFF43F5E)
                            ),
                            modifier = Modifier.testTag("toggle_all_animations_off")
                        )
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

                    // 5 Category Tabs: Motion | 3D & Glass | Themes | Layout | Apps/Sys
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.32f))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        listOf(
                            0 to "Motion",
                            1 to "3D & Glass",
                            2 to "Themes",
                            3 to "Layout",
                            4 to "Apps/Sys"
                        ).forEach { (idx, label) ->
                            val selected = activeTab == idx
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.06f),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .focusable()
                                    .clickable { activeTab = idx }
                                    .testTag("cleanos_tab_$idx")
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) Color(0xFF020617) else Color(0xFFCBD5E1),
                                    fontSize = 10.sp,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

                    // Scrollable Tab Panels
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when (activeTab) {
                            // =====================================================
                            // TAB 0: MOTION & SLIDING GLASS ANIMATIONS
                            // =====================================================
                            0 -> {
                                item {
                                    DrawerSectionCard(title = "SLIDING GLASS FOCUS LENS STYLE") {
                                        TwoColumnOptionGrid(
                                            options = CleanOsUltraCatalog.GLASS_STYLES,
                                            selectedId = ultraState.glassStyle,
                                            onSelect = { opt ->
                                                onUpdateUltraState(ultraState.copy(glassStyle = opt.id))
                                                onShowTvToast("Glass Style: ${opt.name}")
                                            }
                                        )
                                    }
                                }

                                item {
                                    DrawerSectionCard(title = "MOTION PHYSICS & LENS OPTIONS") {
                                        DrawerSliderRow(
                                            label = "Animation Speed Multiplier",
                                            valueText = String.format(Locale.US, "%.1fx", ultraState.animSpeed),
                                            value = ultraState.animSpeed,
                                            valueRange = 0.4f..2.2f,
                                            onValueChange = { onUpdateUltraState(ultraState.copy(animSpeed = it)) }
                                        )
                                        DrawerToggleRow(
                                            label = "Show Sliding Glass Lens",
                                            checked = ultraState.showGlassLens,
                                            onCheckedChange = { onUpdateUltraState(ultraState.copy(showGlassLens = it)) }
                                        )
                                        DrawerToggleRow(
                                            label = "Glass Moves Into Top Header Pills",
                                            checked = ultraState.glassOnPills,
                                            onCheckedChange = { onUpdateUltraState(ultraState.copy(glassOnPills = it)) }
                                        )
                                        DrawerToggleRow(
                                            label = "Subtle UI Click Sound Effects",
                                            checked = ultraState.uiSounds,
                                            onCheckedChange = { onUpdateUltraState(ultraState.copy(uiSounds = it)) }
                                        )
                                    }
                                }

                                item {
                                    DrawerSectionCard(title = "20+ CARD FOCUS & MOTION EFFECTS") {
                                        TwoColumnOptionGrid(
                                            options = CleanOsUltraCatalog.FOCUS_ANIMATIONS,
                                            selectedId = ultraState.focusAnim,
                                            onSelect = { opt ->
                                                onUpdateUltraState(
                                                    ultraState.copy(
                                                        focusAnim = opt.id,
                                                        allAnimationsOff = false
                                                    )
                                                )
                                                onShowTvToast("Focus Animation: ${opt.name}")
                                            }
                                        )
                                    }
                                }
                            }

                            // =====================================================
                            // TAB 1: 3D UI ENGINE & GLASSMORPHISM LAB
                            // =====================================================
                            1 -> {
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color(0xFF0EA5E9).copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.35f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text("🧊 Spatial 3D UI Mode", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                                    Text("Layered depth, Z-axis elevation & tilt", color = Color(0xFFCBD5E1), fontSize = 10.sp)
                                                }
                                                Switch(
                                                    checked = ultraState.mode3d,
                                                    onCheckedChange = {
                                                        onUpdateUltraState(ultraState.copy(mode3d = it))
                                                        onShowTvToast(if (it) "🧊 Spatial 3D UI: ON" else "📐 Flat 2D Glass UI: ON")
                                                    },
                                                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Color(0xFF38BDF8))
                                                )
                                            }

                                            Text("3D Perspective Stage Preset", color = Color(0xFFCBD5E1), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                            TwoColumnOptionGrid(
                                                options = CleanOsUltraCatalog.PERSPECTIVES_3D,
                                                selectedId = ultraState.perspective3d,
                                                activeColor = Color(0xFFA855F7),
                                                onSelect = { opt ->
                                                    onUpdateUltraState(ultraState.copy(mode3d = true, perspective3d = opt.id))
                                                    onShowTvToast("3D Stage: ${opt.name}")
                                                }
                                            )

                                            DrawerSliderRow(
                                                label = "3D Z-Axis Pop Depth",
                                                valueText = "${ultraState.depth3d}px",
                                                value = ultraState.depth3d.toFloat(),
                                                valueRange = 0f..60f,
                                                onValueChange = { onUpdateUltraState(ultraState.copy(depth3d = it.toInt())) }
                                            )
                                        }
                                    }
                                }

                                item {
                                    DrawerSectionCard(title = "GLASSMORPHISM & SURFACE OPTICS") {
                                        DrawerSliderRow(
                                            label = "Glass Backdrop Blur",
                                            valueText = "${ultraState.glassBlur}px",
                                            value = ultraState.glassBlur.toFloat(),
                                            valueRange = 0f..32f,
                                            onValueChange = { onUpdateUltraState(ultraState.copy(glassBlur = it.toInt())) }
                                        )
                                        DrawerSliderRow(
                                            label = "Glass Frost Opacity",
                                            valueText = "${ultraState.glassOpacity}%",
                                            value = ultraState.glassOpacity.toFloat(),
                                            valueRange = 0f..45f,
                                            onValueChange = { onUpdateUltraState(ultraState.copy(glassOpacity = it.toInt())) }
                                        )
                                        DrawerSliderRow(
                                            label = "Glass Edge Rim Brightness",
                                            valueText = "${ultraState.glassBorder}%",
                                            value = ultraState.glassBorder.toFloat(),
                                            valueRange = 10f..100f,
                                            onValueChange = { onUpdateUltraState(ultraState.copy(glassBorder = it.toInt())) }
                                        )
                                        DrawerSliderRow(
                                            label = "Specular Light Glare",
                                            valueText = "${ultraState.glassSpecular}%",
                                            value = ultraState.glassSpecular.toFloat(),
                                            valueRange = 0f..100f,
                                            onValueChange = { onUpdateUltraState(ultraState.copy(glassSpecular = it.toInt())) }
                                        )
                                        DrawerSliderRow(
                                            label = "Card Corner Radius",
                                            valueText = "${ultraState.cardRadius}px",
                                            value = ultraState.cardRadius.toFloat(),
                                            valueRange = 4f..30f,
                                            onValueChange = { onUpdateUltraState(ultraState.copy(cardRadius = it.toInt())) }
                                        )
                                        DrawerSliderRow(
                                            label = "Ambient Wall Backlight Glow",
                                            valueText = "${ultraState.auraIntensity}%",
                                            value = ultraState.auraIntensity.toFloat(),
                                            valueRange = 0f..100f,
                                            onValueChange = { onUpdateUltraState(ultraState.copy(auraIntensity = it.toInt())) }
                                        )
                                    }
                                }
                            }

                            // =====================================================
                            // TAB 2: THEMES, WALLPAPERS & 29 LAUNCHER LOOKS
                            // =====================================================
                            2 -> {
                                item {
                                    DrawerSectionCard(title = "12 CLEANOS STUDIO & OLED THEMES") {
                                        val chunked = CleanOsUltraCatalog.THEMES.chunked(2)
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            chunked.forEach { rowItems ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    rowItems.forEach { theme ->
                                                        val selected = ultraState.cleanOsTheme == theme.id
                                                        Surface(
                                                            shape = RoundedCornerShape(10.dp),
                                                            color = if (selected) Color(0xFF38BDF8).copy(alpha = 0.24f) else Color.White.copy(alpha = 0.05f),
                                                            border = BorderStroke(
                                                                1.dp,
                                                                if (selected) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.10f)
                                                            ),
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .clip(RoundedCornerShape(10.dp))
                                                                .focusable()
                                                                .clickable {
                                                                    onUpdateUltraState(ultraState.copy(cleanOsTheme = theme.id))
                                                                    onShowTvToast("Theme: ${theme.name}")
                                                                }
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                                                            ) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .size(14.dp)
                                                                        .clip(CircleShape)
                                                                        .background(theme.swatch)
                                                                        .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                                                                )
                                                                Text(
                                                                    text = theme.name,
                                                                    color = if (selected) Color.White else Color(0xFFCBD5E1),
                                                                    fontSize = 11.sp,
                                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                item {
                                    DrawerSectionCard(title = "WALLPAPER TEXTURE & ACCENT") {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            CleanOsUltraCatalog.PATTERNS.forEach { pat ->
                                                val sel = ultraState.pattern == pat.id
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = if (sel) Color(0xFF38BDF8).copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f),
                                                    border = BorderStroke(1.dp, if (sel) Color(0xFF38BDF8) else Color.Transparent),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .clickable { onUpdateUltraState(ultraState.copy(pattern = pat.id)) }
                                                ) {
                                                    Text(
                                                        text = pat.name,
                                                        color = Color.White,
                                                        fontSize = 10.sp,
                                                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                                        modifier = Modifier.padding(vertical = 6.dp)
                                                    )
                                                }
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("Custom Accent Color", color = Color(0xFFCBD5E1), fontSize = 11.sp)
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                CleanOsUltraCatalog.ACCENT_SWATCHES.forEach { (hex, col) ->
                                                    val active = ultraState.accentColorHex.equals(hex, ignoreCase = true)
                                                    Box(
                                                        modifier = Modifier
                                                            .size(20.dp)
                                                            .clip(CircleShape)
                                                            .background(col)
                                                            .border(
                                                                width = if (active) 2.dp else 1.dp,
                                                                color = if (active) Color.White else Color.White.copy(alpha = 0.25f),
                                                                shape = CircleShape
                                                            )
                                                            .clickable { onUpdateUltraState(ultraState.copy(accentColorHex = hex)) }
                                                    )
                                                }
                                            }
                                        }

                                        DrawerToggleRow(
                                            label = "Dynamic App-Synced Aura",
                                            checked = ultraState.dynamicAura,
                                            onCheckedChange = {
                                                onUpdateUltraState(ultraState.copy(dynamicAura = it))
                                                onToggleDynamicGlow(it)
                                            }
                                        )
                                        DrawerToggleRow(
                                            label = "Eye-Care Blue Light Filter",
                                            checked = ultraState.blueLight,
                                            onCheckedChange = { onUpdateUltraState(ultraState.copy(blueLight = it)) }
                                        )
                                    }
                                }

                                // Preserve all 29 existing My TV Launcher Looks so user never loses any launcher style!
                                item {
                                    DrawerSectionCard(title = "SWITCH MY TV LAUNCHER LAYOUT (ALL 29 LOOKS)") {
                                        val looks = remember { LauncherLookCatalog.ALL_LOOKS }
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            looks.forEach { look ->
                                                val active = config.launcherLookId == look.id
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = if (active) Color(0xFF38BDF8).copy(alpha = 0.25f) else Color.White.copy(alpha = 0.06f),
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (active) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.12f)
                                                    ),
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .clickable {
                                                            onSelectLook(look)
                                                            onShowTvToast("Launcher Look: ${look.name}")
                                                        }
                                                ) {
                                                    Text(
                                                        text = look.name,
                                                        color = if (active) Color.White else Color(0xFFCBD5E1),
                                                        fontSize = 10.sp,
                                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // =====================================================
                            // TAB 3: HOME SCREEN LAYOUT & WIDGETS
                            // =====================================================
                            3 -> {
                                item {
                                    DrawerSectionCard(title = "HERO DOCK & GRID GEOMETRY") {
                                        Text("Hero Dock Container Style", color = Color(0xFFCBD5E1), fontSize = 11.sp)
                                        TwoColumnOptionGrid(
                                            options = CleanOsUltraCatalog.DOCK_STYLES,
                                            selectedId = ultraState.dockStyle,
                                            onSelect = { opt ->
                                                onUpdateUltraState(ultraState.copy(dockStyle = opt.id))
                                                onShowTvToast("Dock Style: ${opt.name}")
                                            }
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("Hero Dock Cards Count", color = Color(0xFFCBD5E1), fontSize = 11.sp)
                                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                                listOf(3 to "3 Large", 4 to "4 (Ref)", 5 to "5 Compact").forEach { (cnt, lbl) ->
                                                    val sel = ultraState.heroCount == cnt
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = if (sel) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.08f),
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(6.dp))
                                                            .clickable { onUpdateUltraState(ultraState.copy(heroCount = cnt)) }
                                                    ) {
                                                        Text(
                                                            text = lbl,
                                                            color = if (sel) Color(0xFF020617) else Color.White,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("App Grid Columns", color = Color(0xFFCBD5E1), fontSize = 11.sp)
                                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                                listOf(3, 4, 5, 6).forEach { col ->
                                                    val sel = ultraState.gridCols == col
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = if (sel) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.08f),
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(6.dp))
                                                            .clickable { onUpdateUltraState(ultraState.copy(gridCols = col)) }
                                                    ) {
                                                        Text(
                                                            text = "${col} Col",
                                                            color = if (sel) Color(0xFF020617) else Color.White,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("App Labels Mode", color = Color(0xFFCBD5E1), fontSize = 11.sp)
                                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                                listOf("always" to "Always", "focused" to "Focused", "hidden" to "Hidden").forEach { (id, lbl) ->
                                                    val sel = ultraState.labelMode == id
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = if (sel) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.08f),
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(6.dp))
                                                            .clickable { onUpdateUltraState(ultraState.copy(labelMode = id)) }
                                                    ) {
                                                        Text(
                                                            text = lbl,
                                                            color = if (sel) Color(0xFF020617) else Color.White,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        DrawerSliderRow(
                                            label = "App Logo Scale",
                                            valueText = "${ultraState.iconScale}%",
                                            value = ultraState.iconScale.toFloat(),
                                            valueRange = 75f..130f,
                                            onValueChange = { onUpdateUltraState(ultraState.copy(iconScale = it.toInt())) }
                                        )
                                    }
                                }

                                item {
                                    DrawerSectionCard(title = "CLOCK, HEADER & WIDGETS") {
                                        DrawerToggleRow("Show Greeting & Clock", ultraState.showClock) {
                                            onUpdateUltraState(ultraState.copy(showClock = it))
                                        }
                                        DrawerToggleRow("24-Hour Clock Format", ultraState.use24Hour) {
                                            onUpdateUltraState(ultraState.copy(use24Hour = it))
                                        }
                                        DrawerToggleRow("Show Live Seconds", ultraState.showSeconds) {
                                            onUpdateUltraState(ultraState.copy(showSeconds = it))
                                        }
                                        DrawerToggleRow("Show Date & Divider", ultraState.showDate) {
                                            onUpdateUltraState(ultraState.copy(showDate = it))
                                        }
                                        DrawerToggleRow("Show Focused App Title Banner", ultraState.showFocusedBanner) {
                                            onUpdateUltraState(ultraState.copy(showFocusedBanner = it))
                                        }
                                        DrawerToggleRow("Show Weather Pill", ultraState.showWeather) {
                                            onUpdateUltraState(ultraState.copy(showWeather = it))
                                        }
                                        DrawerToggleRow("Show Live RAM/FPS Pill", ultraState.showTelemetry) {
                                            onUpdateUltraState(ultraState.copy(showTelemetry = it))
                                        }
                                        DrawerToggleRow("Show Bottom Auto-Update Bar", ultraState.showFooter) {
                                            onUpdateUltraState(ultraState.copy(showFooter = it))
                                        }
                                        DrawerToggleRow("Kali Zen Mode (Hide Secondary Grid)", ultraState.kaliZen) {
                                            onUpdateUltraState(ultraState.copy(kaliZen = it))
                                        }
                                    }
                                }
                            }

                            // =====================================================
                            // TAB 4: APPS MANAGER, AUTO-UPDATE & UTILITIES
                            // =====================================================
                            else -> {
                                item {
                                    DrawerSectionCard(title = "SMART TV SYSTEM UTILITIES") {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            UtilityButton(
                                                label = "🧹 Clean RAM Boost",
                                                bgColor = Color(0xFF10B981).copy(alpha = 0.20f),
                                                textColor = Color(0xFF6EE7B7),
                                                onClick = onCleanRamBoost,
                                                modifier = Modifier.weight(1f)
                                            )
                                            UtilityButton(
                                                label = "🔄 Check Auto-Update",
                                                bgColor = Color(0xFF0EA5E9).copy(alpha = 0.20f),
                                                textColor = Color(0xFF7DD3FC),
                                                onClick = onTriggerAutoUpdate,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            UtilityButton(
                                                label = "🌙 OLED Screensaver",
                                                bgColor = Color(0xFFA855F7).copy(alpha = 0.20f),
                                                textColor = Color(0xFFD8B4FE),
                                                onClick = {
                                                    onDismiss()
                                                    onLaunchScreensaver()
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                            UtilityButton(
                                                label = if (config.kidsModeEnabled) "🧸 Kids Mode: ON" else "🧸 Kids Mode: OFF",
                                                bgColor = Color(0xFFF59E0B).copy(alpha = 0.20f),
                                                textColor = Color(0xFFFCD34D),
                                                onClick = onToggleKidsMode,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        DrawerToggleRow(
                                            label = "Auto-Update Background Engine",
                                            checked = ultraState.autoUpdate,
                                            onCheckedChange = { onUpdateUltraState(ultraState.copy(autoUpdate = it)) }
                                        )
                                    }
                                }

                                // Real Installed TV Apps Manager & Reorder (Top N = HERO Dock)
                                item {
                                    DrawerSectionCard(title = "MANAGE & REORDER APPS (TOP ${ultraState.heroCount} = HERO DOCK)") {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            allApps.take(24).forEachIndexed { idx, app ->
                                                val isHidden = app.packageName in config.hiddenPackages
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(Color.Black.copy(alpha = 0.42f))
                                                        .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(9.dp)
                                                                .clip(CircleShape)
                                                                .background(dynamicGlowColorForApp(app.packageName, app.label))
                                                        )
                                                        Text(
                                                            text = app.label,
                                                            color = if (isHidden) Color(0xFF64748B) else Color.White,
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            textDecoration = if (isHidden) TextDecoration.LineThrough else TextDecoration.None,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        if (idx < ultraState.heroCount && !isHidden) {
                                                            Surface(
                                                                shape = RoundedCornerShape(4.dp),
                                                                color = Color(0xFF0EA5E9).copy(alpha = 0.22f)
                                                            ) {
                                                                Text(
                                                                    text = "HERO",
                                                                    color = Color(0xFF7DD3FC),
                                                                    fontSize = 8.sp,
                                                                    fontWeight = FontWeight.ExtraBold,
                                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                                )
                                                            }
                                                        }
                                                    }

                                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        SmallActionChip("↑") { onMoveAppOrder(app.packageName, -1) }
                                                        SmallActionChip("↓") { onMoveAppOrder(app.packageName, +1) }
                                                        SmallActionChip(
                                                            label = if (isHidden) "Show" else "Hide",
                                                            bgColor = if (isHidden) Color(0xFF10B981).copy(alpha = 0.25f) else Color(0xFFF43F5E).copy(alpha = 0.25f),
                                                            textColor = if (isHidden) Color(0xFF6EE7B7) else Color(0xFFFDA4AF)
                                                        ) {
                                                            onToggleHideApp(app.packageName)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Modular Add-Ons Quick Toggles
                                item {
                                    DrawerSectionCard(title = "MODULAR TV ADD-ONS HUB") {
                                        val tvAddons = remember { AddonRegistry.tvVisibleModules() }
                                        tvAddons.forEach { addon ->
                                            val enabled = addon.id in config.enabledAddonIds
                                            DrawerToggleRow(
                                                label = addon.title,
                                                checked = enabled,
                                                onCheckedChange = { onToggleAddon(addon.id, it) }
                                            )
                                        }
                                    }
                                }

                                // Android TV System Settings Shortcuts
                                item {
                                    DrawerSectionCard(title = "ANDROID TV SYSTEM SETTINGS") {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            UtilityButton(
                                                label = "📶 Wi-Fi Settings",
                                                bgColor = Color.White.copy(alpha = 0.08f),
                                                textColor = Color.White,
                                                onClick = { openSystemSetting(context, Settings.ACTION_WIFI_SETTINGS) },
                                                modifier = Modifier.weight(1f)
                                            )
                                            UtilityButton(
                                                label = "🔊 Sound & eARC",
                                                bgColor = Color.White.copy(alpha = 0.08f),
                                                textColor = Color.White,
                                                onClick = { openSystemSetting(context, Settings.ACTION_SOUND_SETTINGS) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            UtilityButton(
                                                label = "🖼️ Picture & HDR",
                                                bgColor = Color.White.copy(alpha = 0.08f),
                                                textColor = Color.White,
                                                onClick = { openSystemSetting(context, Settings.ACTION_DISPLAY_SETTINGS) },
                                                modifier = Modifier.weight(1f)
                                            )
                                            UtilityButton(
                                                label = "⚙️ Full TV Settings",
                                                bgColor = Color.White.copy(alpha = 0.08f),
                                                textColor = Color.White,
                                                onClick = { openSystemSetting(context, Settings.ACTION_SETTINGS) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }

                                // Copy Layout JSON & Factory Reset
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        UtilityButton(
                                            label = "📋 Copy Layout JSON",
                                            bgColor = Color.White.copy(alpha = 0.10f),
                                            textColor = Color.White,
                                            onClick = {
                                                runCatching {
                                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                    cm?.setPrimaryClip(ClipData.newPlainText("CleanOS Ultra 3D", CleanOsUltraStore.toJson(ultraState)))
                                                }
                                                onShowTvToast("📋 Launcher Settings JSON Copied!")
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                        UtilityButton(
                                            label = "↺ Factory Reset",
                                            bgColor = Color(0xFFF43F5E).copy(alpha = 0.22f),
                                            textColor = Color(0xFFFDA4AF),
                                            onClick = onResetFactoryDefaults,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.05f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                color = Color(0xFF7DD3FC),
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp
            )
            content()
        }
    }
}

@Composable
private fun TwoColumnOptionGrid(
    options: List<CleanOsOptionPreset>,
    selectedId: String,
    activeColor: Color = Color(0xFF38BDF8),
    onSelect: (CleanOsOptionPreset) -> Unit
) {
    val chunked = options.chunked(2)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        chunked.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                row.forEach { opt ->
                    val selected = opt.id == selectedId
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) activeColor.copy(alpha = 0.26f) else Color.White.copy(alpha = 0.05f),
                        border = BorderStroke(
                            1.dp,
                            if (selected) activeColor else Color.White.copy(alpha = 0.10f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .focusable()
                            .clickable { onSelect(opt) }
                    ) {
                        Text(
                            text = opt.name,
                            color = if (selected) Color.White else Color(0xFFCBD5E1),
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, color = Color(0xFFE2E8F0), fontSize = 11.sp)
            Text(text = valueText, color = Color(0xFF38BDF8), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = Color(0xFF38BDF8),
                activeTrackColor = Color(0xFF38BDF8),
                inactiveTrackColor = Color.White.copy(alpha = 0.16f)
            ),
            modifier = Modifier.height(26.dp)
        )
    }
}

@Composable
private fun DrawerToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = Color(0xFFCBD5E1),
            fontSize = 11.sp,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF38BDF8)
            )
        )
    }
}

@Composable
private fun UtilityButton(
    label: String,
    bgColor: Color,
    textColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .focusable()
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp)
        )
    }
}

@Composable
private fun SmallActionChip(
    label: String,
    bgColor: Color = Color.White.copy(alpha = 0.12f),
    textColor: Color = Color.White,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bgColor,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
        )
    }
}

private fun openSystemSetting(context: Context, action: String) {
    runCatching {
        context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.onFailure {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}
