package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.graphics.BitmapFactory
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Dangerous
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Brush
import androidx.compose.material3.Surface
import com.example.adb.AdbKeyEvents
import com.example.ui.components.CartoonPopCard
import com.example.ui.components.LiveTvMirrorCard
import com.example.ui.components.QuickLaunchTvAppsStrip
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalMyTvColors
import com.example.viewmodel.ConnectionStatus
import com.example.viewmodel.MainUiState
import com.example.viewmodel.RemoteInputMode

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RemoteScreen(
    uiState: MainUiState,
    leftHanded: Boolean,
    onToggleLeftHanded: (Boolean) -> Unit,
    onSetInputMode: (RemoteInputMode) -> Unit,
    onSendKey: (keyCode: Int, label: String) -> Unit,
    onSendText: (text: String, pressEnter: Boolean) -> Unit,
    onAirMouseTap: (Float, Float) -> Unit,
    onToggleLiveMirrorPause: () -> Unit,
    onRefreshLiveMirror: () -> Unit,
    onKillForegroundApp: () -> Unit,
    onCaptureScreenshot: () -> Unit,
    onDismissScreenshot: () -> Unit,
    onSendWakeOnLan: (String) -> Unit,
    onLaunchTvApp: (String) -> Unit,
    onPickTv: () -> Unit,
    appRenames: Map<String, String> = emptyMap(),
    onRunMacro: (String) -> Unit = {},
    onCastUrlToTv: (String) -> Unit = {},
    onRecordTvClip: () -> Unit = {},
    onSendTvAlertToast: (String, String) -> Unit = { _, _ -> },
    onSwitchHardwareInput: (String) -> Unit = {}
) {
    val extended = LocalMyTvColors.current
    val strings = LocalAppStrings.current
    val haptic = LocalHapticFeedback.current
    val clipboard = LocalClipboardManager.current

    var keyboardInput by rememberSaveable { mutableStateOf("") }
    var packageLaunchInput by rememberSaveable { mutableStateOf("") }
    var urlCastInput by rememberSaveable { mutableStateOf("") }
    var showNumpad by rememberSaveable { mutableStateOf(false) }
    var showWolDialog by rememberSaveable { mutableStateOf(false) }
    var wolMac by rememberSaveable(uiState.savedMacAddress) { mutableStateOf(uiState.savedMacAddress) }
    var cursorNormX by remember { mutableFloatStateOf(0.5f) }
    var cursorNormY by remember { mutableFloatStateOf(0.5f) }

    val voiceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                onSendText(spoken, true)
            }
        }
    }

    fun tapKey(code: Int, label: String) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onSendKey(code, label)
    }

    uiState.tvScreenshotBytes?.let { bytes ->
        val bmp = remember(bytes) { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }
        AlertDialog(
            onDismissRequest = onDismissScreenshot,
            title = { Text("Live TV Screenshot") },
            text = {
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Captured Android TV screen",
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                    )
                } else {
                    Text("Screenshot saved on TV.")
                }
            },
            confirmButton = { Button(onClick = onDismissScreenshot) { Text("Close") } }
        )
    }

    if (showWolDialog) {
        AlertDialog(
            onDismissRequest = { showWolDialog = false },
            title = { Text("Wake-on-LAN (Magic Packet)") },
            text = {
                OutlinedTextField(
                    value = wolMac,
                    onValueChange = { wolMac = it },
                    label = { Text("TV Ethernet / Wi-Fi MAC Address") },
                    placeholder = { Text("AA:BB:CC:DD:EE:FF") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    onSendWakeOnLan(wolMac)
                    showWolDialog = false
                }) { Text("Wake TV") }
            },
            dismissButton = { TextButton(onClick = { showWolDialog = false }) { Text("Cancel") } }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Live Auto-Refreshing TV Screen View or ClearTV-style "Pick a TV" card
        if (uiState.connectionStatus == ConnectionStatus.CONNECTED) {
            item {
                LiveTvMirrorCard(
                    tvName = uiState.connectedTvName.ifBlank { "Android TV" },
                    frameBytes = uiState.liveMirrorFrameBytes,
                    isPaused = uiState.liveMirrorPaused,
                    updatedAt = uiState.liveMirrorUpdatedAt,
                    errorMessage = uiState.liveMirrorError,
                    onTogglePause = onToggleLiveMirrorPause,
                    onRefreshNow = onRefreshLiveMirror,
                    onTapScreen = onAirMouseTap,
                    onSendKey = onSendKey
                )
            }
        } else {
            item {
                CartoonPopCard(borderColor = extended.glowStart.copy(alpha = 0.6f)) {
                    Text(strings.noTvConnected, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text("Pick a TV on Wi-Fi to control it with the glowing remote & live mirror.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = onPickTv, modifier = Modifier.testTag("remote_pick_tv_button")) {
                        Text(strings.pickATv, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        // 1-Tap Visual TV App Launcher Strip right inside Remote!
        item {
            QuickLaunchTvAppsStrip(
                title = strings.appsOnYourTv,
                installedApps = uiState.installedTvApps,
                appRenames = appRenames,
                onLaunchApp = onLaunchTvApp
            )
        }

        // Top Utility Bar + 4 Input Modes (D-Pad, Touchpad Cursor, Air-Mouse, Gamepad)
        item {
            CartoonPopCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalIconButton(
                        onClick = { tapKey(AdbKeyEvents.KEYCODE_POWER, "POWER") },
                        modifier = Modifier.size(48.dp).testTag("remote_power_button")
                    ) {
                        Icon(Icons.Filled.PowerSettingsNew, contentDescription = "TV Power", tint = extended.danger)
                    }
                    FilledTonalIconButton(
                        onClick = {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to search on TV...")
                            }
                            runCatching { voiceLauncher.launch(intent) }
                        },
                        modifier = Modifier.size(48.dp).testTag("remote_voice_button")
                    ) {
                        Icon(Icons.Filled.Mic, contentDescription = "Voice to TV", tint = extended.glowStart)
                    }
                    FilledTonalIconButton(
                        onClick = onCaptureScreenshot,
                        modifier = Modifier.size(48.dp).testTag("remote_screenshot_button")
                    ) {
                        if (uiState.isCapturingScreenshot) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.CameraAlt, contentDescription = "Capture TV Screenshot")
                        }
                    }
                    FilledTonalIconButton(
                        onClick = onKillForegroundApp,
                        modifier = Modifier.size(48.dp).testTag("remote_kill_app_button")
                    ) {
                        Icon(Icons.Filled.Dangerous, contentDescription = "Kill Frozen TV App", tint = extended.danger)
                    }
                    FilledTonalIconButton(
                        onClick = { onToggleLeftHanded(!leftHanded) },
                        modifier = Modifier.size(48.dp).testTag("remote_flip_handed_button")
                    ) {
                        Icon(Icons.Filled.SwapHoriz, contentDescription = "Flip Left/Right Handed")
                    }
                }
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    RemoteInputMode.entries.forEach { mode ->
                        FilterChip(
                            selected = uiState.remoteInputMode == mode,
                            onClick = { onSetInputMode(mode) },
                            label = { Text(mode.label, maxLines = 1) },
                            modifier = Modifier.testTag("remote_mode_${mode.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // Main D-Pad / Virtual Mouse Trackpad + Scroll Bar / Air-Mouse / Retro Gamepad
        item {
            CartoonPopCard(borderColor = extended.glowStart) {
                when (uiState.remoteInputMode) {
                    RemoteInputMode.DPAD -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(236.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            listOf(
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                                                Color(0xFF0A0D15)
                                            )
                                        )
                                    )
                                    .border(
                                        width = 1.6.dp,
                                        brush = Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary.copy(alpha = 0.65f), Color.White.copy(alpha = 0.12f))),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                FilledTonalIconButton(
                                    onClick = { tapKey(AdbKeyEvents.KEYCODE_DPAD_UP, "UP") },
                                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp).size(56.dp).testTag("dpad_up")
                                ) {
                                    Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Up", modifier = Modifier.size(34.dp))
                                }
                                FilledTonalIconButton(
                                    onClick = { tapKey(AdbKeyEvents.KEYCODE_DPAD_DOWN, "DOWN") },
                                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp).size(56.dp).testTag("dpad_down")
                                ) {
                                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Down", modifier = Modifier.size(34.dp))
                                }
                                FilledTonalIconButton(
                                    onClick = { tapKey(AdbKeyEvents.KEYCODE_DPAD_LEFT, "LEFT") },
                                    modifier = Modifier.align(Alignment.CenterStart).padding(start = 12.dp).size(56.dp).testTag("dpad_left")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Left", modifier = Modifier.size(34.dp))
                                }
                                FilledTonalIconButton(
                                    onClick = { tapKey(AdbKeyEvents.KEYCODE_DPAD_RIGHT, "RIGHT") },
                                    modifier = Modifier.align(Alignment.CenterEnd).padding(end = 12.dp).size(56.dp).testTag("dpad_right")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Right", modifier = Modifier.size(34.dp))
                                }
                                Surface(
                                    onClick = { tapKey(AdbKeyEvents.KEYCODE_DPAD_CENTER, "OK") },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    border = BorderStroke(2.5.dp, Color.White.copy(alpha = 0.35f)),
                                    shadowElevation = 10.dp,
                                    modifier = Modifier.size(84.dp).testTag("dpad_ok")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            "OK",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    RemoteInputMode.TOUCHPAD -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(215.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(Color(0xFF0A101A))
                                        .border(1.dp, extended.glowStart.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                                        .pointerInput(Unit) {
                                            detectTapGestures(
                                                onTap = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    onAirMouseTap(cursorNormX, cursorNormY)
                                                }
                                            )
                                        }
                                        .pointerInput(Unit) {
                                            detectDragGestures(
                                                onDrag = { _, dragAmount ->
                                                    cursorNormX = (cursorNormX + dragAmount.x / size.width.coerceAtLeast(1)).coerceIn(0.02f, 0.98f)
                                                    cursorNormY = (cursorNormY + dragAmount.y / size.height.coerceAtLeast(1)).coerceIn(0.02f, 0.98f)
                                                }
                                            )
                                        }
                                        .testTag("remote_touchpad")
                                ) {
                                    Column(
                                        modifier = Modifier.align(Alignment.Center).padding(12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            "Virtual Mouse Trackpad",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            "Slide to move cursor (${(cursorNormX * 1920).toInt()}, ${(cursorNormY * 1080).toInt()}) • Tap to Left-Click on TV",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = extended.glowStart
                                        )
                                    }
                                }
                                // Dedicated Scroll Strip on Right Edge
                                Column(
                                    modifier = Modifier
                                        .width(52.dp)
                                        .height(215.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                                    verticalArrangement = Arrangement.SpaceBetween,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    FilledTonalIconButton(
                                        onClick = { tapKey(AdbKeyEvents.KEYCODE_PAGE_UP, "SCROLL_UP") },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Scroll Up")
                                    }
                                    Text("SCRL", style = MaterialTheme.typography.labelSmall)
                                    FilledTonalIconButton(
                                        onClick = { tapKey(AdbKeyEvents.KEYCODE_PAGE_DOWN, "SCROLL_DOWN") },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Scroll Down")
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = { onAirMouseTap(cursorNormX, cursorNormY) },
                                    modifier = Modifier.weight(1f)
                                ) { Text("Left Click (${(cursorNormX * 1920).toInt()}, ${(cursorNormY * 1080).toInt()})") }
                                OutlinedButton(
                                    onClick = { tapKey(AdbKeyEvents.KEYCODE_MENU, "CONTEXT_MENU") },
                                    modifier = Modifier.weight(1f)
                                ) { Text("Right / Menu") }
                            }
                        }
                    }

                    RemoteInputMode.AIR_MOUSE -> {
                        var lastTapText by remember { mutableStateOf("Tap anywhere on this 16:9 screen map to click Chrome or sideloaded apps on TV!") }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color(0xFF0A111D))
                                .border(1.dp, extended.glowStart.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                                .pointerInput(Unit) {
                                    detectTapGestures { offset ->
                                        val nx = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                        val ny = (offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                                        cursorNormX = nx
                                        cursorNormY = ny
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onAirMouseTap(nx, ny)
                                        lastTapText = "Clicked TV at (${(nx * 1920).toInt()}, ${(ny * 1080).toInt()})"
                                    }
                                }
                                .testTag("remote_airmouse_pad"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = lastTapText,
                                style = MaterialTheme.typography.bodySmall,
                                color = extended.glowStart,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }

                    RemoteInputMode.GAMEPAD -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Top Bumpers: L1 | SELECT | START | R1
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                FilledTonalButton(onClick = { tapKey(AdbKeyEvents.KEYCODE_BUTTON_L1, "L1") }) { Text("L1", fontWeight = FontWeight.Bold) }
                                OutlinedButton(onClick = { tapKey(AdbKeyEvents.KEYCODE_BUTTON_SELECT, "SELECT") }) { Text("SELECT") }
                                OutlinedButton(onClick = { tapKey(AdbKeyEvents.KEYCODE_BUTTON_START, "START") }) { Text("START") }
                                FilledTonalButton(onClick = { tapKey(AdbKeyEvents.KEYCODE_BUTTON_R1, "R1") }) { Text("R1", fontWeight = FontWeight.Bold) }
                            }
                            // Left D-Pad + Right A/B/X/Y Cluster
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    FilledTonalButton(onClick = { tapKey(AdbKeyEvents.KEYCODE_DPAD_UP, "UP") }) { Text("▲") }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilledTonalButton(onClick = { tapKey(AdbKeyEvents.KEYCODE_DPAD_LEFT, "LEFT") }) { Text("◀") }
                                        FilledTonalButton(onClick = { tapKey(AdbKeyEvents.KEYCODE_DPAD_RIGHT, "RIGHT") }) { Text("▶") }
                                    }
                                    FilledTonalButton(onClick = { tapKey(AdbKeyEvents.KEYCODE_DPAD_DOWN, "DOWN") }) { Text("▼") }
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Button(onClick = { tapKey(AdbKeyEvents.KEYCODE_BUTTON_Y, "Y") }) { Text("Y", fontWeight = FontWeight.ExtraBold) }
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Button(onClick = { tapKey(AdbKeyEvents.KEYCODE_BUTTON_X, "X") }) { Text("X", fontWeight = FontWeight.ExtraBold) }
                                        Button(onClick = { tapKey(AdbKeyEvents.KEYCODE_BUTTON_B, "B") }) { Text("B", fontWeight = FontWeight.ExtraBold) }
                                    }
                                    Button(onClick = { tapKey(AdbKeyEvents.KEYCODE_BUTTON_A, "A") }) { Text("A", fontWeight = FontWeight.ExtraBold) }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                val navButtons: @Composable () -> Unit = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalIconButton(onClick = { tapKey(AdbKeyEvents.KEYCODE_BACK, "BACK") }, modifier = Modifier.size(50.dp).testTag("remote_back")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                        FilledTonalIconButton(onClick = { tapKey(AdbKeyEvents.KEYCODE_HOME, "HOME") }, modifier = Modifier.size(50.dp).testTag("remote_home")) {
                            Icon(Icons.Filled.Home, contentDescription = "Home")
                        }
                        FilledTonalIconButton(onClick = { showNumpad = !showNumpad }, modifier = Modifier.size(50.dp).testTag("remote_numpad_toggle")) {
                            Icon(Icons.Filled.Dialpad, contentDescription = "Numpad")
                        }
                    }
                }
                val volButtons: @Composable () -> Unit = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalIconButton(onClick = { tapKey(AdbKeyEvents.KEYCODE_VOLUME_DOWN, "VOL-") }, modifier = Modifier.size(50.dp).testTag("remote_vol_down")) {
                            Icon(Icons.AutoMirrored.Filled.VolumeDown, contentDescription = "Volume Down")
                        }
                        FilledTonalIconButton(onClick = { tapKey(AdbKeyEvents.KEYCODE_VOLUME_MUTE, "MUTE") }, modifier = Modifier.size(50.dp).testTag("remote_mute")) {
                            Icon(Icons.AutoMirrored.Filled.VolumeOff, contentDescription = "Mute")
                        }
                        FilledTonalIconButton(onClick = { tapKey(AdbKeyEvents.KEYCODE_VOLUME_UP, "VOL+") }, modifier = Modifier.size(50.dp).testTag("remote_vol_up")) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Volume Up")
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (leftHanded) { volButtons(); navButtons() } else { navButtons(); volButtons() }
                }

                Spacer(Modifier.height(10.dp))

                // Media Transport + Channel Up/Down/Guide Bar
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    FilledTonalIconButton(onClick = { tapKey(AdbKeyEvents.KEYCODE_MEDIA_REWIND, "REW") }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.FastRewind, contentDescription = "Rewind")
                    }
                    FilledTonalIconButton(onClick = { tapKey(AdbKeyEvents.KEYCODE_MEDIA_PLAY_PAUSE, "PLAY") }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = "Play Pause")
                    }
                    FilledTonalIconButton(onClick = { tapKey(AdbKeyEvents.KEYCODE_MEDIA_FAST_FORWARD, "FFW") }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.FastForward, contentDescription = "Fast Forward")
                    }
                    FilledTonalIconButton(onClick = { tapKey(AdbKeyEvents.KEYCODE_CAPTIONS, "SUBTITLES") }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.ClosedCaption, contentDescription = "Subtitles")
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Set-Top Box Color Buttons (Red, Green, Yellow, Blue) + Channel Up/Down/Guide
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        onClick = { tapKey(AdbKeyEvents.KEYCODE_PROG_RED, "RED") },
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFDC2626),
                        modifier = Modifier.weight(1f).height(36.dp)
                    ) { Box(contentAlignment = Alignment.Center) { Text("RED", color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) } }
                    Surface(
                        onClick = { tapKey(AdbKeyEvents.KEYCODE_PROG_GREEN, "GREEN") },
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF16A34A),
                        modifier = Modifier.weight(1f).height(36.dp)
                    ) { Box(contentAlignment = Alignment.Center) { Text("GRN", color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) } }
                    Surface(
                        onClick = { tapKey(AdbKeyEvents.KEYCODE_PROG_YELLOW, "YELLOW") },
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFD97706),
                        modifier = Modifier.weight(1f).height(36.dp)
                    ) { Box(contentAlignment = Alignment.Center) { Text("YLW", color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) } }
                    Surface(
                        onClick = { tapKey(AdbKeyEvents.KEYCODE_PROG_BLUE, "BLUE") },
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF2563EB),
                        modifier = Modifier.weight(1f).height(36.dp)
                    ) { Box(contentAlignment = Alignment.Center) { Text("BLU", color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) } }
                }

                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { tapKey(AdbKeyEvents.KEYCODE_CHANNEL_UP, "CH+") }) { Text("CH +") }
                    OutlinedButton(onClick = { tapKey(AdbKeyEvents.KEYCODE_CHANNEL_DOWN, "CH-") }) { Text("CH -") }
                    OutlinedButton(onClick = { tapKey(AdbKeyEvents.KEYCODE_GUIDE, "GUIDE") }) { Text("TV Guide") }
                    OutlinedButton(onClick = { onSwitchHardwareInput("hdmi1") }) { Text("HDMI 1") }
                    OutlinedButton(onClick = { onSwitchHardwareInput("hdmi2") }) { Text("HDMI 2") }
                    OutlinedButton(onClick = { onSwitchHardwareInput("hdmi3") }) { Text("HDMI 3") }
                    OutlinedButton(onClick = { tapKey(AdbKeyEvents.KEYCODE_MEDIA_AUDIO_TRACK, "AUDIO") }) { Text("Audio Track") }
                    OutlinedButton(onClick = { showWolDialog = true }) { Text("Wake-on-LAN") }
                }
            }
        }

        // 1-Tap Smart Remote Macros + Screen Recorder + TV Alert Banner
        item {
            CartoonPopCard {
                Text("1-Tap Smart Remote Macros & Capture", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = { onRunMacro("movie_night") }) { Text("🎬 Movie Night") }
                    FilledTonalButton(onClick = { onRunMacro("gaming_mode") }) { Text("🎮 Gaming HDMI 2") }
                    FilledTonalButton(onClick = { onRunMacro("turbo_clean") }) { Text("⚡ Turbo Boost") }
                    FilledTonalButton(onClick = { onRunMacro("bedtime") }) { Text("🌙 Sleep Timer") }
                    OutlinedButton(onClick = onRecordTvClip) { Text("⏺ Record 10s TV Clip") }
                    OutlinedButton(onClick = { onSendTvAlertToast("Find My Remote Alert", "Phone pinged your TV screen!") }) {
                        Text("🔔 Ping TV Screen")
                    }
                }
            }
        }

        // Collapsible 0-9 Numpad
        item {
            AnimatedVisibility(visible = showNumpad) {
                CartoonPopCard {
                    Text("0–9 Channel & PIN Numpad", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    val rows = listOf(listOf(1, 2, 3), listOf(4, 5, 6), listOf(7, 8, 9), listOf(0))
                    rows.forEach { rowNums ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                        ) {
                            rowNums.forEach { digit ->
                                FilledTonalButton(
                                    onClick = { tapKey(AdbKeyEvents.KEYCODE_0 + digit, "NUM_$digit") },
                                    modifier = Modifier.width(84.dp)
                                ) { Text("$digit", fontWeight = FontWeight.Bold) }
                            }
                        }
                    }
                }
            }
        }

        // Cast Any YouTube / Web URL + Direct Package Launcher
        item {
            CartoonPopCard(contentPadding = 12.dp) {
                Text("Beam Web / YouTube Link or Package to TV", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = urlCastInput,
                        onValueChange = { urlCastInput = it },
                        placeholder = { Text("https://youtu.be/... or website link") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (urlCastInput.isNotBlank()) {
                                onCastUrlToTv(urlCastInput.trim())
                                urlCastInput = ""
                            }
                        }
                    ) {
                        Text("Beam")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = packageLaunchInput,
                        onValueChange = { packageLaunchInput = it },
                        placeholder = { Text("com.google.android.youtube.tv") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("remote_launch_pkg_input")
                    )
                    Button(
                        onClick = {
                            val pkg = packageLaunchInput.trim()
                            if (pkg.isNotBlank()) {
                                onLaunchTvApp(pkg)
                                packageLaunchInput = ""
                            }
                        },
                        modifier = Modifier.testTag("remote_launch_pkg_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = "Launch package", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Phone Keyboard + One-Tap Clipboard Paste + Send & Enter to TV
        item {
            CartoonPopCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Keyboard & Clipboard Paste", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    TextButton(
                        onClick = {
                            val clip = clipboard.getText()?.text.orEmpty()
                            if (clip.isNotBlank()) onSendText(clip, false)
                        },
                        modifier = Modifier.testTag("remote_clipboard_paste_button")
                    ) {
                        Icon(Icons.Filled.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Paste to TV")
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = keyboardInput,
                    onValueChange = { keyboardInput = it },
                    placeholder = { Text("Type Wi-Fi password, YouTube search, or login...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("remote_keyboard_input")
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            if (keyboardInput.isNotBlank()) {
                                onSendText(keyboardInput, false)
                                keyboardInput = ""
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("remote_send_text_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Send Text")
                    }
                    Button(
                        onClick = {
                            if (keyboardInput.isNotBlank()) {
                                onSendText(keyboardInput, true)
                                keyboardInput = ""
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("remote_send_enter_button")
                    ) {
                        Text("Send + Enter", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
