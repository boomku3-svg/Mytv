package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Input
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.adb.AdbKeyEvents
import com.example.ui.theme.LocalMyTvColors
import com.example.viewmodel.ConnectionStatus
import com.example.viewmodel.MainUiState
import kotlin.math.abs

@Composable
fun RemoteScreen(
    uiState: MainUiState,
    onSendKey: (Int, String) -> Unit,
    onSendText: (String) -> Unit,
    onToggleTouchpadMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = LocalMyTvColors.current
    val haptics = LocalHapticFeedback.current
    var keyboardText by rememberSaveable { mutableStateOf("") }

    fun fireKey(code: Int, label: String) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onSendKey(code, label)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Top Control Strip: Power, HDMI Input, Settings, Touchpad Toggle
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                RemoteRoundButton(
                    icon = Icons.Filled.PowerSettingsNew,
                    contentDescription = stringResource(R.string.cd_remote_power),
                    tint = extended.danger,
                    onClick = { fireKey(AdbKeyEvents.KEYCODE_POWER, "POWER") },
                    modifier = Modifier.testTag("remote_power_button")
                )
                FilterChip(
                    selected = uiState.remoteTouchpadMode,
                    onClick = onToggleTouchpadMode,
                    leadingIcon = {
                        Icon(Icons.Filled.TouchApp, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = {
                        Text(if (uiState.remoteTouchpadMode) "Swipe Touchpad" else "D-Pad Ring")
                    },
                    modifier = Modifier.testTag("remote_touchpad_toggle")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RemoteRoundButton(
                        icon = Icons.Filled.Input,
                        contentDescription = stringResource(R.string.cd_remote_input),
                        tint = MaterialTheme.colorScheme.primary,
                        onClick = { fireKey(AdbKeyEvents.KEYCODE_TV_INPUT, "HDMI_INPUT") },
                        modifier = Modifier.testTag("remote_hdmi_button")
                    )
                    RemoteRoundButton(
                        icon = Icons.Filled.Settings,
                        contentDescription = "TV Settings",
                        tint = MaterialTheme.colorScheme.onSurface,
                        onClick = { fireKey(AdbKeyEvents.KEYCODE_SETTINGS, "SETTINGS") },
                        modifier = Modifier.testTag("remote_settings_button")
                    )
                }
            }
        }

        // 2. Hardware-Inspired Circular D-Pad OR Swipe Touchpad
        item {
            if (uiState.remoteTouchpadMode) {
                SwipeTouchpadSurface(
                    onSwipeDirection = { code, label -> fireKey(code, label) }
                )
            } else {
                CircularDpadSurface(
                    onDirection = { code, label -> fireKey(code, label) }
                )
            }
        }

        // 3. Navigation Row: Back, Home, Menu
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                RemotePillButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    label = "Back",
                    contentDescription = stringResource(R.string.cd_remote_back),
                    onClick = { fireKey(AdbKeyEvents.KEYCODE_BACK, "BACK") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("remote_back_button")
                )
                RemotePillButton(
                    icon = Icons.Filled.Home,
                    label = "Home",
                    contentDescription = stringResource(R.string.cd_remote_home),
                    highlighted = true,
                    onClick = { fireKey(AdbKeyEvents.KEYCODE_HOME, "HOME") },
                    modifier = Modifier
                        .weight(1.15f)
                        .testTag("remote_home_button")
                )
                RemotePillButton(
                    icon = Icons.Filled.Menu,
                    label = "Menu",
                    contentDescription = "TV Menu",
                    onClick = { fireKey(AdbKeyEvents.KEYCODE_MENU, "MENU") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("remote_menu_button")
                )
            }
        }

        // 4. Volume & Playback Deck
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, extended.cardBorder),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RemoteRoundButton(
                            icon = Icons.AutoMirrored.Filled.VolumeDown,
                            contentDescription = stringResource(R.string.cd_remote_vol_down),
                            onClick = { fireKey(AdbKeyEvents.KEYCODE_VOLUME_DOWN, "VOL_DOWN") },
                            modifier = Modifier.testTag("remote_vol_down")
                        )
                        RemoteRoundButton(
                            icon = Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = stringResource(R.string.cd_remote_mute),
                            tint = extended.warning,
                            onClick = { fireKey(AdbKeyEvents.KEYCODE_VOLUME_MUTE, "MUTE") },
                            modifier = Modifier.testTag("remote_mute")
                        )
                        RemoteRoundButton(
                            icon = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = stringResource(R.string.cd_remote_vol_up),
                            onClick = { fireKey(AdbKeyEvents.KEYCODE_VOLUME_UP, "VOL_UP") },
                            modifier = Modifier.testTag("remote_vol_up")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RemoteRoundButton(
                            icon = Icons.Filled.FastRewind,
                            contentDescription = "Rewind",
                            onClick = { fireKey(AdbKeyEvents.KEYCODE_MEDIA_REWIND, "REWIND") }
                        )
                        RemoteRoundButton(
                            icon = Icons.Filled.PlayArrow,
                            contentDescription = stringResource(R.string.cd_remote_play_pause),
                            tint = MaterialTheme.colorScheme.primary,
                            onClick = { fireKey(AdbKeyEvents.KEYCODE_MEDIA_PLAY_PAUSE, "PLAY_PAUSE") },
                            modifier = Modifier.testTag("remote_play_pause")
                        )
                        RemoteRoundButton(
                            icon = Icons.Filled.FastForward,
                            contentDescription = "Fast Forward",
                            onClick = { fireKey(AdbKeyEvents.KEYCODE_MEDIA_FAST_FORWARD, "FAST_FORWARD") }
                        )
                    }
                    // Quick HDMI 1 / HDMI 2 Switches
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilterChip(
                            selected = false,
                            onClick = { fireKey(AdbKeyEvents.KEYCODE_TV_INPUT_HDMI_1, "HDMI_1") },
                            label = { Text("HDMI 1") },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = false,
                            onClick = { fireKey(AdbKeyEvents.KEYCODE_TV_INPUT_HDMI_2, "HDMI_2") },
                            label = { Text("HDMI 2") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 5. Instant Phone-to-TV Keyboard Injector
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, extended.cardBorder),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Phone-to-TV Keyboard", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = if (uiState.connectionStatus == ConnectionStatus.CONNECTED) {
                            "Type YouTube searches, emails, or Wi-Fi keys directly into your TV."
                        } else {
                            "Connect your TV on the Dashboard to inject text directly via ADB."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = keyboardText,
                            onValueChange = { keyboardText = it },
                            placeholder = { Text("Type text to send to TV...") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    onSendText(keyboardText)
                                    keyboardText = ""
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tv_keyboard_input")
                        )
                        FilledIconButton(
                            onClick = { fireKey(AdbKeyEvents.KEYCODE_DEL, "BACKSPACE") },
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("tv_keyboard_backspace")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Backspace,
                                contentDescription = "Backspace on TV"
                            )
                        }
                        FilledIconButton(
                            onClick = {
                                onSendText(keyboardText)
                                keyboardText = ""
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("tv_keyboard_send")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = stringResource(R.string.cd_send_text)
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun CircularDpadSurface(
    onDirection: (Int, String) -> Unit
) {
    val extended = LocalMyTvColors.current
    Box(
        modifier = Modifier
            .size(236.dp)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.surfaceVariant,
                        MaterialTheme.colorScheme.surface
                    )
                )
            )
            .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(
                    listOf(extended.glowStart.copy(alpha = 0.65f), extended.glowEnd.copy(alpha = 0.25f))
                ),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        // UP
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 10.dp)
                .size(64.dp)
                .clip(CircleShape)
                .clickable { onDirection(AdbKeyEvents.KEYCODE_DPAD_UP, "UP") }
                .testTag("dpad_up"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.KeyboardArrowUp,
                contentDescription = stringResource(R.string.cd_dpad_up),
                modifier = Modifier.size(34.dp)
            )
        }
        // DOWN
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp)
                .size(64.dp)
                .clip(CircleShape)
                .clickable { onDirection(AdbKeyEvents.KEYCODE_DPAD_DOWN, "DOWN") }
                .testTag("dpad_down"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.KeyboardArrowDown,
                contentDescription = stringResource(R.string.cd_dpad_down),
                modifier = Modifier.size(34.dp)
            )
        }
        // LEFT
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 10.dp)
                .size(64.dp)
                .clip(CircleShape)
                .clickable { onDirection(AdbKeyEvents.KEYCODE_DPAD_LEFT, "LEFT") }
                .testTag("dpad_left"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.KeyboardArrowLeft,
                contentDescription = stringResource(R.string.cd_dpad_left),
                modifier = Modifier.size(34.dp)
            )
        }
        // RIGHT
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 10.dp)
                .size(64.dp)
                .clip(CircleShape)
                .clickable { onDirection(AdbKeyEvents.KEYCODE_DPAD_RIGHT, "RIGHT") }
                .testTag("dpad_right"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.KeyboardArrowRight,
                contentDescription = stringResource(R.string.cd_dpad_right),
                modifier = Modifier.size(34.dp)
            )
        }
        // CENTER OK
        Surface(
            onClick = { onDirection(AdbKeyEvents.KEYCODE_DPAD_CENTER, "OK") },
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .size(84.dp)
                .testTag("dpad_ok")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "OK",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    }
}

@Composable
private fun SwipeTouchpadSurface(
    onSwipeDirection: (Int, String) -> Unit
) {
    val extended = LocalMyTvColors.current
    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }
    var lastGestureLabel by remember { mutableStateOf("Swipe to navigate • Tap to select") }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(236.dp)
            .clip(MaterialTheme.shapes.extraLarge)
            .background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.surface,
                        MaterialTheme.colorScheme.surfaceVariant
                    )
                )
            )
            .border(
                width = 1.4.dp,
                brush = Brush.linearGradient(listOf(extended.glowStart, extended.glowEnd)),
                shape = MaterialTheme.shapes.extraLarge
            )
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        lastGestureLabel = "OK / Select"
                        onSwipeDirection(AdbKeyEvents.KEYCODE_DPAD_CENTER, "OK")
                    }
                )
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = {
                        dragX = 0f
                        dragY = 0f
                    },
                    onDrag = { _, dragAmount ->
                        dragX += dragAmount.x
                        dragY += dragAmount.y
                        val threshold = 72f
                        if (abs(dragX) > threshold || abs(dragY) > threshold) {
                            if (abs(dragX) > abs(dragY)) {
                                if (dragX > 0) {
                                    lastGestureLabel = "Swipe Right →"
                                    onSwipeDirection(AdbKeyEvents.KEYCODE_DPAD_RIGHT, "RIGHT")
                                } else {
                                    lastGestureLabel = "← Swipe Left"
                                    onSwipeDirection(AdbKeyEvents.KEYCODE_DPAD_LEFT, "LEFT")
                                }
                            } else {
                                if (dragY > 0) {
                                    lastGestureLabel = "Swipe Down ↓"
                                    onSwipeDirection(AdbKeyEvents.KEYCODE_DPAD_DOWN, "DOWN")
                                } else {
                                    lastGestureLabel = "↑ Swipe Up"
                                    onSwipeDirection(AdbKeyEvents.KEYCODE_DPAD_UP, "UP")
                                }
                            }
                            dragX = 0f
                            dragY = 0f
                        }
                    }
                )
            }
            .testTag("remote_swipe_touchpad"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.TouchApp,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp)
            )
            Text(
                text = lastGestureLabel,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun RemoteRoundButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface
) {
    val extended = LocalMyTvColors.current
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, extended.cardBorder),
        modifier = modifier
            .size(52.dp)
            .minimumInteractiveComponentSize()
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun RemotePillButton(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false
) {
    val extended = LocalMyTvColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (highlighted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (highlighted) MaterialTheme.colorScheme.primary else extended.cardBorder
        ),
        modifier = modifier.height(54.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(text = label, style = MaterialTheme.typography.titleSmall)
        }
    }
}
