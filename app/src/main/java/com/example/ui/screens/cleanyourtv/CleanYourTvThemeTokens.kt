package com.example.ui.screens.cleanyourtv

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Input
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cleanyourtv.AdbUnifiedState
import com.example.cleanyourtv.CleanTvDraftConfig
import com.example.cleanyourtv.CleanTvGreetingMode
import com.example.cleanyourtv.CleanTvStylePreset
import com.example.cleanyourtv.CleanTvTimeFormat
import com.example.cleanyourtv.CleanTvWallpaperPreset
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

internal val CleanBg = Color(0xFF07080E)
internal val CleanTopGlow = Color(0xFF131833)
internal val CleanCardBg = Color(0xFF121319)
internal val CleanCardElevated = Color(0xFF171922)
internal val CleanCardBorder = Color(0xFF262834)
internal val CleanDivider = Color(0xFF222532)
internal val CleanPrimaryButtonBg = Color(0xFFF3F4F7)
internal val CleanPrimaryButtonText = Color(0xFF0A0B0F)
internal val CleanSecondaryButtonBg = Color(0xFF191B23)
internal val CleanSecondaryButtonBorder = Color(0xFF313443)
internal val CleanAccentLink = Color(0xFF7D8EFF)
internal val CleanMutedText = Color(0xFF9EA3B5)
internal val CleanSuccess = Color(0xFF2CD489)
internal val CleanAmber = Color(0xFFF2B84B)
internal val CleanDanger = Color(0xFFFF6B6B)

internal enum class CleanTvSection(val label: String) {
    OVERVIEW("Overview"),
    SETUP("Setup"),
    LOOK("Look"),
    APPS("Apps"),
    BACKUP("Backup"),
    SETTINGS("Settings")
}

/**
 * Custom smooth animated status ring (zero system emojis, 60fps Compose Canvas).
 */
@Composable
internal fun CleanTvSpinningRing(
    color: Color = Color.White,
    size: Dp = 15.dp,
    strokeWidth: Dp = 2.dp
) {
    val transition = rememberInfiniteTransition(label = "clean_ring")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 950, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "clean_ring_angle"
    )
    Canvas(modifier = Modifier.size(size)) {
        val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
        drawArc(
            color = color.copy(alpha = 0.22f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            style = stroke
        )
        drawArc(
            color = color,
            startAngle = angle,
            sweepAngle = 115f,
            useCenter = false,
            style = stroke
        )
    }
}

/**
 * Unified top status pill synced strictly to AdbUnifiedState (Bug #1 Fix).
 */
@Composable
internal fun CleanTvTopStatusBar(
    deviceName: String,
    unifiedState: AdbUnifiedState,
    onOpenSettings: () -> Unit,
    onTapStatusPill: () -> Unit
) {
    val statusColor = when (unifiedState) {
        AdbUnifiedState.CONNECTED_READY -> CleanSuccess
        AdbUnifiedState.WORKING_INSTALLING -> CleanAccentLink
        AdbUnifiedState.CONNECTING, AdbUnifiedState.AWAITING_TV_APPROVAL -> CleanAmber
        AdbUnifiedState.DEBUGGING_OFF -> CleanDanger
        AdbUnifiedState.DISCONNECTED -> CleanMutedText
    }
    val displayDevice = deviceName.ifBlank { "No TV yet" }
    val pillText = "$displayDevice  •  ${unifiedState.label}"

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = CleanCardBg,
            border = BorderStroke(1.dp, CleanCardBorder),
            modifier = Modifier
                .align(Alignment.Center)
                .clip(RoundedCornerShape(999.dp))
                .clickable(onClick = onTapStatusPill)
                .testTag("cleantv_unified_status_pill")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (unifiedState == AdbUnifiedState.WORKING_INSTALLING || unifiedState == AdbUnifiedState.CONNECTING) {
                    CleanTvSpinningRing(color = statusColor, size = 14.dp, strokeWidth = 1.8.dp)
                } else {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .border(
                                width = 1.8.dp,
                                color = statusColor,
                                shape = CircleShape
                            )
                            .background(
                                if (unifiedState == AdbUnifiedState.CONNECTED_READY) statusColor else Color.Transparent
                            )
                    )
                }
                Text(
                    text = pillText,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        IconButton(
            onClick = onOpenSettings,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .minimumInteractiveComponentSize()
                .testTag("cleantv_top_settings_btn")
        ) {
            Icon(
                imageVector = Icons.Filled.Tune,
                contentDescription = "Open CleanYourTV settings",
                tint = Color.White
            )
        }
    }
}

@Composable
internal fun CleanTvQuickSectionPills(
    activeSection: CleanTvSection,
    onSelectSection: (CleanTvSection) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CleanTvSection.entries.forEach { section ->
            val selected = section == activeSection
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (selected) CleanPrimaryButtonBg else CleanCardBg,
                border = BorderStroke(
                    1.dp,
                    if (selected) CleanPrimaryButtonBg else CleanCardBorder
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { onSelectSection(section) }
                    .testTag("cleantv_pill_${section.name.lowercase()}")
            ) {
                Text(
                    text = section.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) CleanPrimaryButtonText else CleanMutedText,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
internal fun CleanTvUnsavedChangesBanner(
    visible: Boolean,
    isSending: Boolean,
    onSendToTv: () -> Unit
) {
    AnimatedVisibility(visible = visible) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = CleanAccentLink.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, CleanAccentLink.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .testTag("cleantv_unsaved_banner")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Unsaved changes",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Saved locally — send to apply on TV",
                        style = MaterialTheme.typography.bodySmall,
                        color = CleanMutedText
                    )
                }
                Spacer(Modifier.width(10.dp))
                Button(
                    onClick = onSendToTv,
                    enabled = !isSending,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CleanPrimaryButtonBg,
                        contentColor = CleanPrimaryButtonText
                    ),
                    modifier = Modifier.testTag("cleantv_send_unsaved_btn")
                ) {
                    Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isSending) "Sending..." else "Send to TV", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

/**
 * Smooth dark shimmer placeholder used while reading TV state (Bug #5 Fix: zero black flash).
 */
@Composable
internal fun CleanTvLoadingSkeletonCard(message: String = "Reading what's on the TV...") {
    val transition = rememberInfiniteTransition(label = "clean_skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "clean_skeleton_alpha"
    )
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = CleanCardBg,
        border = BorderStroke(1.dp, CleanCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CleanTvSpinningRing(color = CleanAccentLink, size = 16.dp)
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = alpha * 0.22f))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.72f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = alpha * 0.16f))
            )
        }
    }
}

internal fun wallpaperBrushFor(preset: CleanTvWallpaperPreset, plusGlow: Boolean): Brush {
    val intensity = if (plusGlow) 1f else 0.72f
    return when (preset) {
        CleanTvWallpaperPreset.NO_PICTURE -> Brush.verticalGradient(
            listOf(
                Color(0xFF7D1418).copy(alpha = 0.88f * intensity),
                Color(0xFF280B10).copy(alpha = 0.92f),
                Color(0xFF0A0A0E)
            )
        )
        CleanTvWallpaperPreset.AURORA -> Brush.verticalGradient(
            listOf(
                Color(0xFF126B5B).copy(alpha = 0.92f * intensity),
                Color(0xFF202D64).copy(alpha = 0.9f),
                Color(0xFF090B12)
            )
        )
        CleanTvWallpaperPreset.MOUNTAINS -> Brush.verticalGradient(
            listOf(
                Color(0xFF25325E).copy(alpha = 0.95f * intensity),
                Color(0xFF191D38),
                Color(0xFF090B12)
            )
        )
        CleanTvWallpaperPreset.LAMP_LIGHT -> Brush.verticalGradient(
            listOf(
                Color(0xFF7A4B16).copy(alpha = 0.9f * intensity),
                Color(0xFF2C1A0B),
                Color(0xFF0B0A0D)
            )
        )
        CleanTvWallpaperPreset.NEON -> Brush.verticalGradient(
            listOf(
                Color(0xFF5D1D7A).copy(alpha = 0.92f * intensity),
                Color(0xFF162B5C),
                Color(0xFF090B14)
            )
        )
        CleanTvWallpaperPreset.COBALT -> Brush.verticalGradient(
            listOf(
                Color(0xFF12458A).copy(alpha = 0.95f * intensity),
                Color(0xFF0C2045),
                Color(0xFF070B14)
            )
        )
        CleanTvWallpaperPreset.CHOOSE_PHOTO -> Brush.verticalGradient(
            listOf(
                Color(0xFF3A2D66).copy(alpha = 0.92f * intensity),
                Color(0xFF1D1833),
                Color(0xFF0A0A10)
            )
        )
    }
}

/**
 * Live Interactive TV Preview Card (Bug #4 Fix):
 * Ticks dynamically from real system clock, respects 12h/24h/Like TV, updates greeting automatically,
 * and previews style, wallpaper, dock apps, and custom app renames in real time.
 */
@Composable
internal fun CleanTvLivePreviewCard(
    draft: CleanTvDraftConfig,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(10_000L)
        }
    }

    val cal = remember(nowMs) { Calendar.getInstance().apply { timeInMillis = nowMs } }
    val hour24 = cal.get(Calendar.HOUR_OF_DAY)
    val baseGreeting = when (hour24) {
        in 5..11 -> "GOOD MORNING"
        in 12..16 -> "GOOD AFTERNOON"
        else -> "GOOD EVENING"
    }
    val greetingText = if (draft.greetingMode == CleanTvGreetingMode.WITH_NAME && draft.greetingUserName.isNotBlank()) {
        "$baseGreeting, ${draft.greetingUserName.uppercase(Locale.US)}"
    } else {
        baseGreeting
    }

    val (clockDigits, amPm) = remember(nowMs, draft.timeFormat) {
        val date = Date(nowMs)
        when (draft.timeFormat) {
            CleanTvTimeFormat.HOUR_24 -> SimpleDateFormat("HH:mm", Locale.getDefault()).format(date) to ""
            CleanTvTimeFormat.HOUR_12, CleanTvTimeFormat.LIKE_TV -> {
                val timePart = SimpleDateFormat("h:mm", Locale.getDefault()).format(date)
                val meridiem = SimpleDateFormat("a", Locale.US).format(date).uppercase(Locale.US)
                timePart to meridiem
            }
        }
    }
    val dateText = remember(nowMs) {
        SimpleDateFormat("EEEE d MMMM", Locale.getDefault()).format(Date(nowMs)).uppercase(Locale.US)
    }

    val dockNames = remember(draft.dockPackages, draft.customAppNames) {
        val pkgs = draft.dockPackages.ifEmpty { CleanTvDraftConfig.DEFAULT_DOCK_PACKAGES }
        pkgs.map { pkg -> draft.displayNameFor(pkg) }
    }
    val focusedAppTitle = dockNames.firstOrNull() ?: "YouTube"
    val slotCount = draft.appsInRow.coerceIn(4, 6)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(if (compact) 18.dp else 22.dp))
            .background(wallpaperBrushFor(draft.wallpaperPreset, draft.plusGlow))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(if (compact) 18.dp else 22.dp))
            .padding(if (compact) 10.dp else 14.dp)
            .testTag("cleantv_live_preview_card")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar: Greeting + live dynamic clock + date + status pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (draft.showGreeting) {
                        Text(
                            text = greetingText,
                            fontSize = if (compact) 6.5.sp else 8.sp,
                            letterSpacing = 1.sp,
                            color = Color.White.copy(alpha = 0.65f),
                            maxLines = 1
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = clockDigits,
                            fontSize = if (compact) 16.sp else 22.sp,
                            fontWeight = FontWeight.Light,
                            color = Color.White
                        )
                        if (amPm.isNotEmpty()) {
                            Text(
                                text = amPm,
                                fontSize = if (compact) 7.sp else 9.sp,
                                color = Color.White.copy(alpha = 0.78f),
                                modifier = Modifier.padding(bottom = if (compact) 2.dp else 3.dp)
                            )
                        }
                        if (draft.dateUnderClock && !compact) {
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "|  $dateText",
                                fontSize = 8.sp,
                                letterSpacing = 0.6.sp,
                                color = Color.White.copy(alpha = if (draft.brighterDate) 0.92f else 0.58f),
                                modifier = Modifier.padding(bottom = 3.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (draft.dateUnderClock && compact) {
                        Text(
                            text = dateText,
                            fontSize = 6.sp,
                            color = Color.White.copy(alpha = if (draft.brighterDate) 0.9f else 0.55f),
                            maxLines = 1
                        )
                    }
                }

                if (draft.showDockAndButtons && (draft.enabledModules["quick_status_pills"] != false)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (draft.enabledModules["inputs_pill"] != false) {
                            PreviewMiniPill("Inputs", Icons.Filled.Input, compact)
                        }
                        if (draft.enabledModules["wifi_pill"] != false) {
                            PreviewMiniPill("Home Wi-Fi", Icons.Filled.Wifi, compact)
                        }
                        if (draft.enabledModules["settings_pill"] != false) {
                            PreviewMiniPill("Settings", Icons.Filled.Settings, compact)
                        }
                    }
                }
            }

            // Center: Focused Spotlight App Banner
            if (draft.stylePreset != CleanTvStylePreset.ALL_APPS && draft.enabledModules["spotlight_banner"] != false) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = focusedAppTitle,
                        fontSize = if (compact) 15.sp else 22.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (draft.stylePreset == CleanTvStylePreset.SPOTLIGHT) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(Modifier.width(12.dp).height(3.dp).clip(CircleShape).background(Color.White))
                            Box(Modifier.size(3.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.35f)))
                            Box(Modifier.size(3.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.35f)))
                        }
                    }
                }
            }

            // Bottom: Dock Row
            val dockContainerColor = when (draft.stylePreset) {
                CleanTvStylePreset.GLASS -> Color.White.copy(alpha = 0.08f)
                CleanTvStylePreset.CALM -> Color.Black.copy(alpha = 0.28f)
                else -> Color.Black.copy(alpha = 0.42f)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(if (compact) 10.dp else 14.dp))
                    .background(dockContainerColor)
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(if (compact) 10.dp else 14.dp))
                    .padding(if (compact) 5.dp else 7.dp),
                horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 7.dp)
            ) {
                for (i in 0 until slotCount) {
                    val title = dockNames.getOrNull(i)
                    val isFocused = i == 0 && title != null
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(if (compact) 26.dp else 38.dp)
                            .clip(RoundedCornerShape(if (compact) 6.dp else 9.dp))
                            .background(
                                when {
                                    title == null -> Color.White.copy(alpha = 0.03f)
                                    isFocused -> Color(0xFF23252F)
                                    else -> Color(0xFF171920)
                                }
                            )
                            .border(
                                width = if (isFocused) 1.5.dp else 0.7.dp,
                                color = if (isFocused) Color(0xFFE53935) else Color.White.copy(alpha = if (title != null) 0.14f else 0.05f),
                                shape = RoundedCornerShape(if (compact) 6.dp else 9.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (title != null) {
                            Text(
                                text = title,
                                fontSize = if (compact) 6.5.sp else 8.5.sp,
                                fontWeight = if (isFocused) FontWeight.SemiBold else FontWeight.Medium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewMiniPill(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    compact: Boolean
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color.White.copy(alpha = 0.14f))
            .border(0.6.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(999.dp))
            .padding(horizontal = if (compact) 5.dp else 7.dp, vertical = if (compact) 2.dp else 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(if (compact) 7.dp else 9.dp))
        if (!compact) {
            Text(text = text, fontSize = 7.sp, color = Color.White, maxLines = 1)
        }
    }
}

internal fun formatCheckedDateLabel(epochMs: Long): String {
    val target = if (epochMs > 0L) epochMs else System.currentTimeMillis()
    return "Clean. Checked ${SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(target))}."
}

internal fun formatRestorePointTimestamp(epochMs: Long): String {
    return SimpleDateFormat("d MMM, HH:mm", Locale.getDefault()).format(Date(epochMs))
}
