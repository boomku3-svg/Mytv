package com.example.tv

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SettingsInputComposite
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.addons.AddonRegistry
import com.example.data.model.ThemeAndLauncherConfig
import com.example.ui.theme.LauncherLookCatalog
import com.example.ui.theme.TvLauncherLook

/**
 * Curated ambient glow palette that shifts the TV Home backdrop smoothly
 * whenever D-pad focus moves across cards (matching the CleanYourTV glass video).
 */
fun dynamicGlowColorForApp(packageName: String?, label: String?): Color {
    val k = "${packageName.orEmpty()} ${label.orEmpty()}".lowercase()
    return when {
        "youtube" in k -> Color(0xFFD91E2A)
        "netflix" in k -> Color(0xFFE50914)
        "amazonvideo" in k || "prime" in k -> Color(0xFF00A8E1)
        "hotstar" in k || "jiohotstar" in k -> Color(0xFF7C3AED)
        "jiocinema" in k -> Color(0xFFE11D84)
        "jiogames" in k -> Color(0xFF10B981)
        "jiopages" in k -> Color(0xFF0EA5E9)
        "hungama" in k -> Color(0xFF2563EB)
        "disney" in k -> Color(0xFF1D4ED8)
        "spotify" in k -> Color(0xFF1DB954)
        "zee5" in k || "z5" in k -> Color(0xFF9333EA)
        "sony" in k -> Color(0xFF0284C7)
        "voot" in k -> Color(0xFF6D28D9)
        "plex" in k -> Color(0xFFE5A00D)
        "kodi" in k -> Color(0xFF17B2E7)
        "vending" in k || "play store" in k -> Color(0xFF38BDF8)
        "live" in k || "tvinput" in k || "miracast" in k -> Color(0xFF06B6D4)
        "settings" in k -> Color(0xFF64748B)
        else -> {
            val palette = listOf(
                Color(0xFF10E89B),
                Color(0xFF00A8E1),
                Color(0xFF7C3AED),
                Color(0xFFE11D48),
                Color(0xFFF59E0B),
                Color(0xFF06B6D4)
            )
            val hash = (packageName ?: label ?: "mytv").hashCode()
            palette[kotlin.math.abs(hash) % palette.size]
        }
    }
}

data class TvInputOption(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val hdmiIndex: Int? = null
)

val TV_INPUT_OPTIONS = listOf(
    TvInputOption("hdmi1", "HDMI 1", Icons.Filled.Cable, 1),
    TvInputOption("hdmi2", "HDMI 2", Icons.Filled.Cable, 2),
    TvInputOption("hdmi3", "HDMI 3", Icons.Filled.Cable, 3),
    TvInputOption("composite", "Composite", Icons.Filled.SettingsInputComposite, null),
    TvInputOption("live_tv", "Live TV", Icons.Filled.Tv, null)
)

fun launchTvInputSource(context: Context, option: TvInputOption) {
    val launched = when (option.id) {
        "live_tv" -> runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("content://android.media.tv/channel"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            true
        }.getOrDefault(false)

        else -> runCatching {
            val inputIntent = Intent("android.intent.action.VIEW").apply {
                data = Uri.parse("content://android.media.tv/passthrough/com.android.tv/.${option.id}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(inputIntent)
            true
        }.getOrDefault(false)
    }
    if (!launched) {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure {
            runCatching {
                context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
    }
}

/**
 * Anchored dark frosted-glass Inputs dropdown matching the shared CleanYourTV video
 * (HDMI 1, HDMI 2, HDMI 3, Composite, Live TV with crisp pure-white focused row).
 */
@Composable
fun TvAnchoredInputsDropdown(
    visible: Boolean,
    onSelectInput: (TvInputOption) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (visible) {
        BackHandler(onBack = onDismiss)
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)) + expandVertically(tween(220), expandFrom = Alignment.Top),
        exit = fadeOut(tween(150)) + shrinkVertically(tween(180), shrinkTowards = Alignment.Top),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xEB0D1017),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
            shadowElevation = 20.dp,
            modifier = Modifier
                .width(196.dp)
                .testTag("tv_inputs_dropdown")
        ) {
            Column(
                modifier = Modifier.padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TV_INPUT_OPTIONS.forEach { option ->
                    var focused by remember { mutableStateOf(false) }
                    val scale by animateFloatAsState(
                        targetValue = if (focused) 1.03f else 1f,
                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                        label = "input_item_scale"
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (focused) Color.White else Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .scale(scale)
                            .clip(RoundedCornerShape(12.dp))
                            .onFocusChanged { focused = it.isFocused }
                            .focusable()
                            .clickable { onSelectInput(option) }
                            .testTag("tv_input_${option.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = option.icon,
                                contentDescription = option.label,
                                tint = if (focused) Color(0xFF0A0D12) else Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = option.label,
                                color = if (focused) Color(0xFF0A0D12) else Color.White.copy(alpha = 0.92f),
                                fontSize = 13.sp,
                                fontWeight = if (focused) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

private enum class TvSettingsDrawerTab {
    GENERAL,
    PERSONALIZE,
    ADDONS
}

/**
 * Right-side slide-out Glass Settings Drawer inspired by the Venom's Tech CleanYourTV video:
 * General Settings (Network & Internet, Sound, Picture, Personalize, Apps, Accounts & sign-in,
 * Remotes & accessories, More settings) + inline Personalize (Themes/Looks/Glow) & Add-Ons manager.
 */
@Composable
fun TvSlideOutSettingsDrawer(
    visible: Boolean,
    wifiLabel: String,
    config: ThemeAndLauncherConfig,
    onSelectLook: (TvLauncherLook) -> Unit,
    onToggleDynamicGlow: (Boolean) -> Unit,
    onToggleAddon: (String, Boolean) -> Unit,
    onLaunchScreensaver: () -> Unit = {},
    onDismiss: () -> Unit,
    context: Context
) {
    var activeTab by remember(visible) { mutableStateOf(TvSettingsDrawerTab.GENERAL) }

    if (visible) {
        BackHandler {
            if (activeTab != TvSettingsDrawerTab.GENERAL) {
                activeTab = TvSettingsDrawerTab.GENERAL
            } else {
                onDismiss()
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Subtle dark glass scrim behind the drawer
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(180))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(onClick = onDismiss)
            )
        }

        // Right-anchored frosted glass drawer panel
        AnimatedVisibility(
            visible = visible,
            enter = slideInHorizontally(tween(260)) { it } + fadeIn(tween(220)),
            exit = slideOutHorizontally(tween(220)) { it } + fadeOut(tween(180)),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 26.dp, bottomStart = 26.dp),
                color = Color(0xF00B0E15),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                shadowElevation = 24.dp,
                modifier = Modifier
                    .width(340.dp)
                    .fillMaxHeight()
                    .testTag("tv_settings_glass_drawer")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xFF141B29).copy(alpha = 0.65f),
                                    Color(0xFF090C12).copy(alpha = 0.94f)
                                )
                            )
                        )
                        .padding(horizontal = 20.dp, vertical = 26.dp)
                ) {
                    // Drawer Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (activeTab != TvSettingsDrawerTab.GENERAL) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.12f),
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .focusable()
                                    .clickable { activeTab = TvSettingsDrawerTab.GENERAL }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        Column {
                            Text(
                                text = when (activeTab) {
                                    TvSettingsDrawerTab.GENERAL -> "Settings"
                                    TvSettingsDrawerTab.PERSONALIZE -> "Personalize"
                                    TvSettingsDrawerTab.ADDONS -> "Add-Ons"
                                },
                                color = Color.White,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Light
                            )
                            Text(
                                text = when (activeTab) {
                                    TvSettingsDrawerTab.GENERAL -> "General settings"
                                    TvSettingsDrawerTab.PERSONALIZE -> "Glass Themes, Glow & Looks"
                                    TvSettingsDrawerTab.ADDONS -> "Modular TV Plugins (${config.enabledAddonIds.size} active)"
                                },
                                color = Color(0xFF38BDF8),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.4.sp
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
                    Spacer(Modifier.height(12.dp))

                    when (activeTab) {
                        TvSettingsDrawerTab.GENERAL -> {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                item {
                                    GlassDrawerItem(
                                        icon = Icons.Filled.Wifi,
                                        title = "Network & Internet",
                                        subtitle = wifiLabel,
                                        onClick = { openTvSetting(context, Settings.ACTION_WIFI_SETTINGS) }
                                    )
                                }
                                item {
                                    GlassDrawerItem(
                                        icon = Icons.Filled.GraphicEq,
                                        title = "Sound",
                                        subtitle = "Audio output & system volume",
                                        onClick = { openTvSetting(context, Settings.ACTION_SOUND_SETTINGS) }
                                    )
                                }
                                item {
                                    GlassDrawerItem(
                                        icon = Icons.Filled.Image,
                                        title = "Picture",
                                        subtitle = "Display resolution & HDR",
                                        onClick = { openTvSetting(context, Settings.ACTION_DISPLAY_SETTINGS) }
                                    )
                                }
                                item {
                                    GlassDrawerItem(
                                        icon = Icons.Filled.Palette,
                                        title = "Personalize",
                                        subtitle = "${LauncherLookCatalog.byId(config.launcherLookId).name} • Glow ${if (config.dynamicAppGlowEnabled) "Dynamic" else "Preset"}",
                                        onClick = { activeTab = TvSettingsDrawerTab.PERSONALIZE },
                                        modifier = Modifier.testTag("tv_drawer_personalize")
                                    )
                                }
                                item {
                                    GlassDrawerItem(
                                        icon = Icons.Filled.Extension,
                                        title = "Add-Ons Hub",
                                        subtitle = "${config.enabledAddonIds.size}/${AddonRegistry.all().size} modules active",
                                        onClick = { activeTab = TvSettingsDrawerTab.ADDONS },
                                        modifier = Modifier.testTag("tv_drawer_addons")
                                    )
                                }
                                item {
                                    GlassDrawerItem(
                                        icon = Icons.Filled.NightlightRound,
                                        title = "Ambient Clock Screensaver",
                                        subtitle = "Drifting glass clock over ambient glow",
                                        onClick = {
                                            onDismiss()
                                            onLaunchScreensaver()
                                        },
                                        modifier = Modifier.testTag("tv_drawer_screensaver")
                                    )
                                }
                                item {
                                    GlassDrawerItem(
                                        icon = Icons.Filled.Apps,
                                        title = "Apps",
                                        subtitle = "Manage installed TV apps",
                                        onClick = { openTvSetting(context, Settings.ACTION_APPLICATION_SETTINGS) }
                                    )
                                }
                                item {
                                    GlassDrawerItem(
                                        icon = Icons.Filled.AccountCircle,
                                        title = "Accounts & sign-in",
                                        subtitle = "Google & streaming accounts",
                                        onClick = { openTvSetting(context, Settings.ACTION_SYNC_SETTINGS) }
                                    )
                                }
                                item {
                                    GlassDrawerItem(
                                        icon = Icons.Filled.SettingsRemote,
                                        title = "Remotes & accessories",
                                        subtitle = "Bluetooth remotes & gamepads",
                                        onClick = { openTvSetting(context, Settings.ACTION_BLUETOOTH_SETTINGS) }
                                    )
                                }
                                item {
                                    GlassDrawerItem(
                                        icon = Icons.Filled.MoreHoriz,
                                        title = "More settings",
                                        subtitle = "Full Android TV system settings",
                                        onClick = { openTvSetting(context, Settings.ACTION_SETTINGS) }
                                    )
                                }
                            }
                        }

                        TvSettingsDrawerTab.PERSONALIZE -> {
                            val quickLooks = remember {
                                listOf(
                                    "glass_dynamic",
                                    "aurora_look",
                                    "cinema_lounge",
                                    "nature_calm",
                                    "frosted_glass",
                                    "scenery_vista",
                                    "apple_tv_hero",
                                    "cartoon_pop_look",
                                    "daylight_glass",
                                    "oled_black",
                                    "projectivy_clean"
                                ).map { LauncherLookCatalog.byId(it) }.distinctBy { it.id }
                            }
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color.White.copy(alpha = 0.08f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .focusable()
                                            .clickable { onToggleDynamicGlow(!config.dynamicAppGlowEnabled) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(18.dp))
                                                Column {
                                                    Text("Dynamic App Glow", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                                    Text("Shifts backdrop to focused app color", color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp)
                                                }
                                            }
                                            Switch(
                                                checked = config.dynamicAppGlowEnabled,
                                                onCheckedChange = onToggleDynamicGlow,
                                                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Color(0xFF38BDF8))
                                            )
                                        }
                                    }
                                }
                                item {
                                    Text(
                                        text = "HOME SCREEN THEMES & LOOKS",
                                        color = Color.White.copy(alpha = 0.55f),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.4.sp,
                                        modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                                    )
                                }
                                items(quickLooks, key = { it.id }) { look ->
                                    val isActive = config.launcherLookId == look.id
                                    GlassDrawerItem(
                                        icon = if (isActive) Icons.Filled.Check else Icons.Filled.Palette,
                                        title = look.name,
                                        subtitle = look.tagline,
                                        isHighlighted = isActive,
                                        accentDot = look.accent,
                                        onClick = { onSelectLook(look) }
                                    )
                                }
                            }
                        }

                        TvSettingsDrawerTab.ADDONS -> {
                            val tvAddons = remember { AddonRegistry.tvVisibleModules() }
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                items(tvAddons, key = { it.id }) { addon ->
                                    val enabled = addon.id in config.enabledAddonIds
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (enabled) Color(0xFF38BDF8).copy(alpha = 0.14f) else Color.White.copy(alpha = 0.06f),
                                        border = BorderStroke(
                                            1.dp,
                                            if (enabled) Color(0xFF38BDF8).copy(alpha = 0.45f) else Color.White.copy(alpha = 0.10f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .focusable()
                                            .clickable { onToggleAddon(addon.id, !enabled) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(addon.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(addon.subtitle, color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            Switch(
                                                checked = enabled,
                                                onCheckedChange = { onToggleAddon(addon.id, it) },
                                                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Color(0xFF38BDF8))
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
}

@Composable
private fun GlassDrawerItem(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    isHighlighted: Boolean = false,
    accentDot: Color? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.02f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "drawer_row_scale"
    )
    val bgColor = when {
        focused -> Color(0xFF38BDF8)
        isHighlighted -> Color.White.copy(alpha = 0.12f)
        else -> Color.Transparent
    }
    val fgColor = if (focused) Color(0xFF071018) else Color.White
    val subColor = if (focused) Color(0xFF0B1C28) else Color.White.copy(alpha = 0.62f)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(RoundedCornerShape(14.dp))
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (accentDot != null) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(accentDot)
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = fgColor,
                    modifier = Modifier.size(19.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = fgColor,
                    fontSize = 14.sp,
                    fontWeight = if (focused || isHighlighted) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = subColor,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun openTvSetting(context: Context, action: String) {
    runCatching {
        context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.onFailure {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}
