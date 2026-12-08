package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.adb.AdbKeyEvents
import com.example.ui.theme.LocalMyTvColors

/**
 * Interactive Live TV Screen Mirroring Viewport:
 * Displays the connected Android TV's actual screen (Home screen, YouTube, Settings, etc.)
 * auto-refreshing every ~1.5 seconds, with direct tap-anywhere click injection and quick controls.
 */
@Composable
fun LiveTvMirrorCard(
    tvName: String,
    frameBytes: ByteArray?,
    isPaused: Boolean,
    updatedAt: String,
    errorMessage: String?,
    onTogglePause: () -> Unit,
    onRefreshNow: () -> Unit,
    onTapScreen: (normX: Float, normY: Float) -> Unit,
    onSendKey: (keyCode: Int, label: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = LocalMyTvColors.current
    val haptic = LocalHapticFeedback.current
    var expandedFullscreen by remember { mutableStateOf(false) }
    var lastTapLabel by remember { mutableStateOf<String?>(null) }

    val decodedBitmap = remember(frameBytes) {
        frameBytes?.let { runCatching { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }.getOrNull() }
    }

    val pulse = rememberInfiniteTransition(label = "live_dot")
    val dotAlpha by pulse.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "live_alpha"
    )

    if (expandedFullscreen) {
        AlertDialog(
            onDismissRequest = { expandedFullscreen = false },
            title = { Text("Live TV Screen • $tvName") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF06090F))
                            .border(1.5.dp, extended.glowStart, RoundedCornerShape(14.dp))
                            .pointerInput(Unit) {
                                detectTapGestures { offset ->
                                    val nx = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                    val ny = (offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onTapScreen(nx, ny)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (decodedBitmap != null) {
                            Image(
                                bitmap = decodedBitmap,
                                contentDescription = "Live Android TV screen fullscreen",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp))
                        }
                    }
                    Text(
                        "Tap anywhere on the TV screen above to click directly on your TV.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = { Button(onClick = { expandedFullscreen = false }) { Text("Done") } }
        )
    }

    CartoonPopCard(borderColor = extended.glowStart, modifier = modifier.testTag("live_tv_mirror_card")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (isPaused) MaterialTheme.colorScheme.surfaceVariant else extended.success.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, if (isPaused) extended.cardBorder else extended.success)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .alpha(if (isPaused) 0.5f else dotAlpha)
                                .clip(CircleShape)
                                .background(if (isPaused) MaterialTheme.colorScheme.onSurfaceVariant else extended.success)
                        )
                        Text(
                            text = if (isPaused) "PAUSED" else "LIVE TV",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isPaused) MaterialTheme.colorScheme.onSurfaceVariant else extended.success
                        )
                    }
                }
                Text(
                    text = if (updatedAt.isNotBlank()) "Updated $updatedAt" else "Live TV Screen",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row {
                IconButton(onClick = onTogglePause, modifier = Modifier.size(36.dp).testTag("live_mirror_pause_btn")) {
                    Icon(
                        imageVector = if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                        contentDescription = if (isPaused) "Resume live TV view" else "Pause live TV view",
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onRefreshNow, modifier = Modifier.size(36.dp).testTag("live_mirror_refresh_btn")) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh TV frame", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { expandedFullscreen = true }, modifier = Modifier.size(36.dp).testTag("live_mirror_expand_btn")) {
                    Icon(Icons.Filled.Fullscreen, contentDescription = "Expand live TV view", modifier = Modifier.size(20.dp))
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF06090F))
                .border(1.5.dp, extended.glowStart.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val nx = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        val ny = (offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onTapScreen(nx, ny)
                        lastTapLabel = "Tapped (${(nx * 1920).toInt()}, ${(ny * 1080).toInt()})"
                    }
                }
                .testTag("live_tv_mirror_surface"),
            contentAlignment = Alignment.Center
        ) {
            if (decodedBitmap != null) {
                Image(
                    bitmap = decodedBitmap,
                    contentDescription = "Live screen of $tvName",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xAA05070B),
                    modifier = Modifier.align(Alignment.BottomStart).padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.TouchApp, contentDescription = null, tint = extended.glowStart, modifier = Modifier.size(13.dp))
                        Text(
                            text = lastTapLabel ?: "Tap TV screen to click",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.5.dp)
                    Text(
                        text = errorMessage ?: "Loading live screen from $tvName...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Quick TV Controls directly under the live screen
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalIconButton(onClick = { onSendKey(AdbKeyEvents.KEYCODE_BACK, "BACK") }, modifier = Modifier.size(44.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            FilledTonalIconButton(onClick = { onSendKey(AdbKeyEvents.KEYCODE_HOME, "HOME") }, modifier = Modifier.size(44.dp)) {
                Icon(Icons.Filled.Home, contentDescription = "Home")
            }
            Button(
                onClick = { onSendKey(AdbKeyEvents.KEYCODE_DPAD_CENTER, "OK") },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.height(42.dp)
            ) {
                Text("OK", fontWeight = FontWeight.ExtraBold)
            }
            FilledTonalIconButton(onClick = { onSendKey(AdbKeyEvents.KEYCODE_VOLUME_DOWN, "VOL-") }, modifier = Modifier.size(44.dp)) {
                Icon(Icons.AutoMirrored.Filled.VolumeDown, contentDescription = "Volume Down")
            }
            FilledTonalIconButton(onClick = { onSendKey(AdbKeyEvents.KEYCODE_VOLUME_UP, "VOL+") }, modifier = Modifier.size(44.dp)) {
                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Volume Up")
            }
        }
    }
}
