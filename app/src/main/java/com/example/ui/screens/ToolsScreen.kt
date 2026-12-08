package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.InstalledTvApp
import com.example.data.model.PrivateDnsPreset
import com.example.ui.components.CartoonPopCard
import com.example.ui.theme.LocalMyTvColors
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.viewmodel.MainUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ToolsScreen(
    uiState: MainUiState,
    onPushFile: (uri: Uri, isWallpaper: Boolean, autoInstallApk: Boolean, allowDowngrade: Boolean) -> Unit,
    onInstallRemoteApk: (remotePath: String, allowDowngrade: Boolean) -> Unit,
    onSetPrivateDns: (PrivateDnsPreset) -> Unit,
    onCastUrl: (String) -> Unit,
    onRunShell: (String) -> Unit,
    onRefreshApps: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onForceStopApp: (String) -> Unit,
    onGrantPermissions: (String) -> Unit,
    onToggleAppEnabled: (InstalledTvApp) -> Unit
) {
    val extended = LocalMyTvColors.current
    var allowDowngrade by rememberSaveable { mutableStateOf(false) }
    var castUrlInput by rememberSaveable { mutableStateOf("") }
    var shellInput by rememberSaveable { mutableStateOf("") }
    var appQuery by rememberSaveable { mutableStateOf("") }
    var showSystemApps by rememberSaveable { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPushFile(uri, true, false, false)
    }
    val apkOrSplitPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onPushFile(uri, false, true, allowDowngrade)
    }
    val anyFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onPushFile(uri, false, false, false)
    }

    val filteredApps = remember(uiState.installedTvApps, appQuery, showSystemApps) {
        uiState.installedTvApps.filter { app ->
            (showSystemApps || !app.isSystem) &&
                (appQuery.isBlank() || app.label.contains(appQuery, true) || app.packageName.contains(appQuery, true))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Private Ad-Block DNS Switcher
        item {
            CartoonPopCard(borderColor = extended.glowStart) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Dns, contentDescription = null, tint = extended.glowStart)
                    Text("Private Ad-Block DNS (No Root)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                }
                Text(
                    "Block banner ads & trackers across all TV apps via Android Private DNS (DoT).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PrivateDnsPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = uiState.activeDnsPreset == preset,
                            onClick = { onSetPrivateDns(preset) },
                            label = { Text(preset.label) },
                            modifier = Modifier.testTag("dns_${preset.id}")
                        )
                    }
                }
            }
        }

        // Send YouTube / Web URL directly to TV
        item {
            CartoonPopCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Cast, contentDescription = null, tint = extended.glowEnd)
                    Text("Cast YouTube or Web URL to TV", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = castUrlInput,
                        onValueChange = { castUrlInput = it },
                        placeholder = { Text("https://youtu.be/... or any link") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("cast_url_input")
                    )
                    Button(
                        onClick = {
                            if (castUrlInput.isNotBlank()) {
                                onCastUrl(castUrlInput)
                                castUrlInput = ""
                            }
                        },
                        modifier = Modifier.testTag("cast_url_button")
                    ) { Text("Open") }
                }
            }
        }

        // Wireless File Sender + Split-APK (.xapk/.apks) & Downgrade Sideloader
        item {
            CartoonPopCard {
                Text("Wireless Sideloader & Split-APK Installer", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                Text(
                    "Push wallpapers, .apk, or multi-part .xapk / .apks / .apkm bundles directly over Wi-Fi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { apkOrSplitPicker.launch(arrayOf("*/*")) },
                        modifier = Modifier.testTag("sideload_apk_button")
                    ) {
                        Icon(Icons.Filled.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Install APK / XAPK")
                    }
                    FilledTonalButton(
                        onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.testTag("push_photo_wallpaper_button")
                    ) {
                        Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Photo Wallpaper")
                    }
                    OutlinedButton(onClick = { anyFilePicker.launch(arrayOf("*/*")) }) {
                        Text("Send Any File")
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = allowDowngrade, onCheckedChange = { allowDowngrade = it })
                    Text("Allow APK Downgrade (-r -d)", style = MaterialTheme.typography.bodySmall)
                }
                if (uiState.transferState.isTransferring || uiState.transferState.statusMessage.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(uiState.transferState.statusMessage, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    if (uiState.transferState.isTransferring) {
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(progress = { uiState.transferState.progress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }

        // Power-User ADB Shell Terminal
        item {
            CartoonPopCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Terminal, contentDescription = null, tint = extended.glowStart)
                    Text("Power-User ADB Shell", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = shellInput,
                        onValueChange = { shellInput = it },
                        placeholder = { Text("getprop ro.product.model") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("adb_shell_input")
                    )
                    Button(
                        onClick = {
                            if (shellInput.isNotBlank()) {
                                onRunShell(shellInput)
                                shellInput = ""
                            }
                        },
                        modifier = Modifier.testTag("adb_shell_run_button")
                    ) { Text("Run") }
                }
                if (uiState.customShellOutput.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = uiState.customShellOutput.take(600),
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.bodySmall,
                        color = extended.success,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF070B12))
                            .padding(10.dp)
                    )
                }
            }
        }

        // TV App Manager + One-Tap Grant Special Permissions
        item {
            CartoonPopCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Apps, contentDescription = null, tint = extended.glowEnd)
                        Text("TV App Manager (${filteredApps.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                    }
                    IconButton(onClick = onRefreshApps, modifier = Modifier.testTag("refresh_apps_button")) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh TV apps")
                    }
                }
                OutlinedTextField(
                    value = appQuery,
                    onValueChange = { appQuery = it },
                    placeholder = { Text("Search installed TV apps...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = showSystemApps, onCheckedChange = { showSystemApps = it })
                    Text("Show system packages", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        items(filteredApps.take(40), key = { it.packageName }) { app ->
            CartoonPopCard(contentPadding = 12.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(app.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(app.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = { onLaunchApp(app.packageName) }) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = "Launch ${app.label}", tint = extended.success)
                    }
                    IconButton(onClick = { onGrantPermissions(app.packageName) }) {
                        Icon(Icons.Filled.VerifiedUser, contentDescription = "Grant Special Permissions", tint = extended.glowStart)
                    }
                    IconButton(onClick = { onForceStopApp(app.packageName) }) {
                        Icon(Icons.Filled.StopCircle, contentDescription = "Force stop", tint = extended.warning)
                    }
                }
            }
        }
    }
}
