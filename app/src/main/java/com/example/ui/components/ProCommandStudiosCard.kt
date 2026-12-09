package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DisplaySettings
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.adb.TvRemoteFileEntry
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMyTvColors
import com.example.viewmodel.MainUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CinemaDisplayAndAudioStudioSection(
    uiState: MainUiState,
    onToggleNightBlueLightFilter: (Boolean, Int) -> Unit,
    onToggleAudioOnlyScreenOff: (Boolean) -> Unit,
    onToggleLiveFpsOverlay: (Boolean) -> Unit,
    onSetCustomResolution: (String?) -> Unit,
    onSetFontScale: (Float) -> Unit,
    onSetNightVolumeCap: (Int) -> Unit,
    onShowCalibrationSlide: (String) -> Unit,
    onRunAudioDelaySyncBeep: () -> Unit,
    onSwitchHardwareInput: (String) -> Unit
) {
    val extended = LocalMyTvColors.current

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. Cinema Eye-Comfort, OLED Audio-Only & Live FPS Overlay
        CartoonPopCard(borderColor = extended.glowStart) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.DisplaySettings, contentDescription = null, tint = extended.glowStart)
                Column {
                    Text("Cinema Display, Eye-Comfort & OLED Lab", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text("Blue-light warmer, Audio-Only OLED screen saver, resolution scaler & live GPU FPS bars.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(10.dp))

            // Night Blue-Light Filter Toggle
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.NightlightRound, contentDescription = null, tint = extended.warning)
                        Column {
                            Text("Night Eye-Comfort Filter (3400K Warm)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text("Reduces harsh blue light for late-night movies", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(
                        checked = uiState.nightFilterEnabled,
                        onCheckedChange = { onToggleNightBlueLightFilter(it, 3400) },
                        modifier = Modifier.testTag("toggle_night_filter_switch")
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Audio-Only Screen-Off Mode (OLED Podcast / Music Saver)
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Audio-Only Screen-Off Mode (OLED Saver)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text("Dims TV panel to zero while YouTube / Spotify audio keeps playing", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = uiState.audioOnlyScreenOff,
                        onCheckedChange = onToggleAudioOnlyScreenOff,
                        modifier = Modifier.testTag("toggle_audio_only_screen_off_switch")
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Live GPU FPS Profile Bars
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Live GPU Frame-Time / FPS Overlay", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text("Enables Android TV HWUI frame-time graph on screen (`debug.hwui.profile`)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = uiState.liveFpsOverlayEnabled,
                        onCheckedChange = onToggleLiveFpsOverlay,
                        modifier = Modifier.testTag("toggle_live_fps_overlay_switch")
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Text("Resolution & Font Scale Presets (`wm size` / `font_scale`)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = { onSetCustomResolution("1920x1080") }, modifier = Modifier.testTag("res_1080p_btn")) {
                    Text("Force 1080p Fast")
                }
                FilledTonalButton(onClick = { onSetCustomResolution("3840x2160") }, modifier = Modifier.testTag("res_4k_btn")) {
                    Text("Force 4K UHD")
                }
                OutlinedButton(onClick = { onSetCustomResolution(null) }, modifier = Modifier.testTag("res_reset_btn")) {
                    Text("Reset Native")
                }
            }
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0.85f to "Compact 0.85x", 1.0f to "Default 1.0x", 1.15f to "Large 1.15x", 1.30f to "Cinema XL 1.3x").forEach { (scale, label) ->
                    FilterChip(
                        selected = false,
                        onClick = { onSetFontScale(scale) },
                        label = { Text(label) }
                    )
                }
            }
        }

        // 2. Real Android TV TIS / HDMI-CEC Input Switcher & Audio Calibration
        CartoonPopCard(borderColor = MaterialTheme.colorScheme.primary) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.VolumeUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text("Real TIS HDMI Input Switcher & Audio Studio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text("Direct Android TV Input Framework (`cmd tv_input` + CEC keycodes) & Night Volume Cap.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "HDMI1" to "HDMI 1",
                    "HDMI2" to "HDMI 2 (eARC/Game)",
                    "HDMI3" to "HDMI 3",
                    "HDMI4" to "HDMI 4",
                    "AV" to "AV / Composite",
                    "TV" to "Live TV Tuner"
                ).forEach { (key, label) ->
                    FilledTonalButton(
                        onClick = { onSwitchHardwareInput(key) },
                        modifier = Modifier.testTag("tis_input_$key")
                    ) {
                        Text(label, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Text("Night Volume Limiter (Caps sudden loud movie explosions)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(35 to "Whisper 35%", 50 to "Night 50%", 70 to "Evening 70%", 100 to "Full 100%").forEach { (pct, label) ->
                    OutlinedButton(onClick = { onSetNightVolumeCap(pct) }) {
                        Text(label)
                    }
                }
                Button(onClick = onRunAudioDelaySyncBeep, modifier = Modifier.testTag("audio_delay_sync_beep_btn")) {
                    Icon(Icons.Filled.AudioFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("AV Sync Beep Test")
                }
            }
        }

        // 3. Dead-Pixel & OLED Burn-In Uniformity Calibration Slides
        CartoonPopCard {
            Text("Dead-Pixel & OLED Uniformity Calibration Slides", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
            Text("Pushes a fullscreen solid color / 5% grey uniformity test slide to your TV screen.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("RED", "GREEN", "BLUE", "WHITE", "GRAY_5", "BLACK").forEach { pattern ->
                    OutlinedButton(
                        onClick = { onShowCalibrationSlide(pattern) },
                        modifier = Modifier.testTag("calib_slide_$pattern")
                    ) {
                        Text(pattern.replace("_", " "))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TvFileAndUsbExplorerSection(
    uiState: MainUiState,
    onBrowseDirectory: (String) -> Unit,
    onUploadFileToCurrentFolder: (Uri) -> Unit,
    onDeleteEntry: (TvRemoteFileEntry) -> Unit,
    onInstallRemoteApk: (String) -> Unit
) {
    val extended = LocalMyTvColors.current
    val uploadPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onUploadFileToCurrentFolder(uri)
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        CartoonPopCard(borderColor = extended.glowStart) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Usb, contentDescription = null, tint = extended.glowStart)
                    Column {
                        Text("Dual-Pane TV File & USB Drive Explorer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                        Text("Browse `/sdcard` & mounted USB drives, upload files from phone, install APKs or clean folders.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                IconButton(
                    onClick = { onBrowseDirectory(uiState.currentTvFilePath) },
                    modifier = Modifier.testTag("refresh_tv_files_btn")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh TV Folder")
                }
            }

            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                uiState.tvStorageRoots.forEach { rootPath ->
                    FilterChip(
                        selected = uiState.currentTvFilePath == rootPath,
                        onClick = { onBrowseDirectory(rootPath) },
                        label = { Text(rootPath.substringAfterLast('/').ifBlank { rootPath }) },
                        leadingIcon = { Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Path: ${uiState.currentTvFilePath}",
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = JetBrainsMonoFamily,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                if (uiState.currentTvFilePath != "/" && uiState.currentTvFilePath.count { it == '/' } > 1) {
                    OutlinedButton(
                        onClick = {
                            val parent = uiState.currentTvFilePath.substringBeforeLast('/').ifBlank { "/sdcard" }
                            onBrowseDirectory(parent)
                        },
                        modifier = Modifier.testTag("tv_files_up_btn")
                    ) {
                        Text("Up ..")
                    }
                }
                Spacer(Modifier.width(6.dp))
                Button(
                    onClick = { uploadPicker.launch(arrayOf("*/*")) },
                    modifier = Modifier.testTag("upload_to_tv_folder_btn")
                ) {
                    Icon(Icons.Filled.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Upload Here")
                }
            }

            if (uiState.transferState.isTransferring) {
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { uiState.transferState.progress },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                )
                Text(uiState.transferState.statusMessage, style = MaterialTheme.typography.labelSmall)
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider()
            Spacer(Modifier.height(8.dp))

            if (uiState.tvFileEntries.isEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (uiState.isLoadingTvFiles) "Scanning TV folder..." else "Tap Refresh or any storage chip above to load TV files.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FilledTonalButton(onClick = { onBrowseDirectory(uiState.currentTvFilePath) }) {
                        Text("Load Folder")
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    uiState.tvFileEntries.take(40).forEach { entry ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (entry.isDirectory) {
                                        onBrowseDirectory(entry.fullPath)
                                    } else if (entry.name.endsWith(".apk", ignoreCase = true)) {
                                        onInstallRemoteApk(entry.fullPath)
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = if (entry.isDirectory) Icons.Filled.Folder else Icons.Filled.InsertDriveFile,
                                        contentDescription = null,
                                        tint = if (entry.isDirectory) extended.warning else MaterialTheme.colorScheme.primary
                                    )
                                    Column {
                                        Text(
                                            text = entry.name,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (entry.isDirectory) "Folder • ${entry.modifiedText}"
                                            else "${entry.sizeText} • ${entry.modifiedText}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (!entry.isDirectory && entry.name.endsWith(".apk", ignoreCase = true)) {
                                        FilledTonalButton(
                                            onClick = { onInstallRemoteApk(entry.fullPath) }
                                        ) {
                                            Text("Install APK")
                                        }
                                        Spacer(Modifier.width(4.dp))
                                    }
                                    IconButton(onClick = { onDeleteEntry(entry) }) {
                                        Icon(Icons.Filled.DeleteForever, contentDescription = "Delete ${entry.name}", tint = extended.danger)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NetworkAndWakeOnLanStudioSection(
    uiState: MainUiState,
    onRunSpeedProbe: () -> Unit,
    onRunDnsBenchmark: () -> Unit,
    onFixClockAndCaptivePortal: () -> Unit,
    onSendWakeOnLan: (String) -> Unit,
    onSendFloatingToast: (String, String) -> Unit
) {
    val extended = LocalMyTvColors.current
    var macInput by rememberSaveable(uiState.savedMacAddress) { mutableStateOf(uiState.savedMacAddress) }
    var toastTitle by rememberSaveable { mutableStateOf("My TV Alert") }
    var toastMessage by rememberSaveable { mutableStateOf("Dinner is ready! Coming to living room.") }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. Floating Glass TV Notification & Toast Bridge
        CartoonPopCard(borderColor = extended.glowStart) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = extended.glowStart)
                Column {
                    Text("Floating Glass TV Notification Bridge", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text("Send instant frosted-glass banners onto your TV screen while someone is watching.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = toastTitle,
                    onValueChange = { toastTitle = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.weight(0.4f)
                )
                OutlinedTextField(
                    value = toastMessage,
                    onValueChange = { toastMessage = it },
                    label = { Text("TV Screen Message") },
                    singleLine = true,
                    modifier = Modifier.weight(0.6f)
                )
            }
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onSendFloatingToast(toastTitle, toastMessage) },
                    modifier = Modifier.testTag("send_custom_tv_toast_btn")
                ) {
                    Text("Beam to TV Screen", fontWeight = FontWeight.ExtraBold)
                }
                FilledTonalButton(onClick = { onSendFloatingToast("Dinner is Ready", "Food is on the table!") }) {
                    Text("Dinner Ready")
                }
                FilledTonalButton(onClick = { onSendFloatingToast("Match Alert", "Live match starting in 5 mins!") }) {
                    Text("Match Starting")
                }
                FilledTonalButton(onClick = { onSendFloatingToast("Sleep Reminder", "Time to wrap up this episode.") }) {
                    Text("Bedtime")
                }
            }
        }

        // 2. Network Speed Probe, Clock & Captive Portal Fixer, and DNS Benchmark
        CartoonPopCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Speed, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text("TV Wi-Fi Link Speed, DNS Ping & SSL Clock Fixer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text("Diagnose TV buffering, benchmark Ad-Block DNS latency & fix wrong TV date/captive portal.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onRunSpeedProbe, modifier = Modifier.testTag("run_tv_speed_probe_btn")) {
                    Icon(Icons.Filled.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Probe TV Wi-Fi & Latency")
                }
                FilledTonalButton(onClick = onRunDnsBenchmark, modifier = Modifier.testTag("tools_dns_bench_btn")) {
                    Icon(Icons.Filled.Dns, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Benchmark DNS")
                }
                OutlinedButton(onClick = onFixClockAndCaptivePortal, modifier = Modifier.testTag("fix_tv_clock_btn")) {
                    Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Sync TV Clock & Fix Wi-Fi")
                }
            }
            if (uiState.networkSpeedSummary.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = uiState.networkSpeedSummary,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = JetBrainsMonoFamily,
                    color = extended.success
                )
            }
        }

        // 3. Wake-on-LAN (WoL) IEEE 802.3 Magic Packet Sender
        CartoonPopCard {
            Text("Wake-on-LAN (WoL) Magic Packet Power-On", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
            Text("Wakes sleeping Sony, TCL, Xiaomi & LG TVs over Wi-Fi/Ethernet UDP Port 9.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = macInput,
                    onValueChange = { macInput = it },
                    label = { Text("TV MAC Address (AA:BB:CC:DD:EE:FF)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { onSendWakeOnLan(macInput) },
                    modifier = Modifier.testTag("send_wol_packet_btn")
                ) {
                    Text("Wake TV", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HardwareWidevineAndPowerLabSection(
    uiState: MainUiState,
    onInspectHardwareAndWidevine: () -> Unit,
    onRefreshLogcatErrors: () -> Unit,
    onRunPowerCommand: (String) -> Unit
) {
    val extended = LocalMyTvColors.current

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. Hardware & Widevine L1/L3 DRM Inspector
        CartoonPopCard(borderColor = extended.glowStart) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Memory, contentDescription = null, tint = extended.glowStart)
                    Column {
                        Text("Hardware, SoC & Widevine L1/L3 DRM Inspector", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                        Text("Reads CPU cores, ABI, Android security patch, 4K Widevine DRM certification & MAC address.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Button(
                    onClick = onInspectHardwareAndWidevine,
                    modifier = Modifier.testTag("scan_hardware_drm_btn")
                ) {
                    Text("Scan TV Spec", fontWeight = FontWeight.Bold)
                }
            }

            val spec = uiState.hardwareSpecReport
            if (spec != null) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("${spec.manufacturer} • ${spec.model}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                        Text("SoC / Board: ${spec.socBoard} (${spec.cpuCores} cores • ${spec.cpuAbiList})", style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMonoFamily)
                        Text("Android: ${spec.androidVersion} • Security Patch: ${spec.securityPatch}", style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMonoFamily)
                        Text("Display: ${spec.displayResolution} (${spec.displayDpi} dpi) • HDR: ${spec.hdrFormats}", style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMonoFamily)
                        Text("Widevine DRM: ${spec.widevineDrmStatus}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = extended.success)
                        Text("Audio Output: ${spec.audioOutputSummary}", style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMonoFamily)
                        Text("SDK: ${spec.sdkInt} • MAC: ${spec.macAddress}", style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMonoFamily)
                    }
                }
            }
        }

        // 2. Pro Power Menu Suite
        CartoonPopCard(borderColor = extended.warning) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.PowerSettingsNew, contentDescription = null, tint = extended.warning)
                Column {
                    Text("Pro TV Power & Boot Mode Menu", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text("Reboot normally, enter Recovery/Fastboot, or put TV into deep standby.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = { onRunPowerCommand("SLEEP") }) { Text("Sleep / Standby") }
                FilledTonalButton(onClick = { onRunPowerCommand("REBOOT") }) { Text("Normal Reboot") }
                OutlinedButton(onClick = { onRunPowerCommand("RECOVERY") }) { Text("Reboot Recovery") }
                OutlinedButton(onClick = { onRunPowerCommand("BOOTLOADER") }) { Text("Fastboot / Bootloader") }
                Button(
                    onClick = { onRunPowerCommand("POWER_OFF") },
                    colors = ButtonDefaults.buttonColors(containerColor = extended.danger, contentColor = Color.White)
                ) { Text("Power Off TV") }
            }
        }

        // 3. Live Logcat Crash & Error Inspector
        CartoonPopCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.BugReport, contentDescription = null, tint = extended.danger)
                    Column {
                        Text("Live TV Logcat Error & Crash Inspector", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                        Text("Pulls `logcat -d -t 45 *:E` from TV to diagnose crashing apps.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                FilledTonalButton(
                    onClick = onRefreshLogcatErrors,
                    modifier = Modifier.testTag("pull_logcat_errors_btn")
                ) {
                    Text("Pull Errors")
                }
            }

            if (uiState.logcatErrorLines.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    color = Color(0xFF090D16),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        uiState.logcatErrorLines.takeLast(25).forEach { line ->
                            Text(
                                text = line,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = Color(0xFFFCA5A5),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
