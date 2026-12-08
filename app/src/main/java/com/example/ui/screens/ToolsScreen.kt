package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.model.RemoteButtonSlot
import com.example.data.model.ThemeAndLauncherConfig
import com.example.ui.components.CartoonPopCard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMyTvColors
import com.example.viewmodel.MainUiState

private val REMAP_TARGET_OPTIONS: List<Pair<String?, String>> = listOf(
    null to "Default",
    "MYTV_HOME" to "My TV Home",
    "YOUTUBE" to "YouTube",
    "MUTE" to "Mute",
    "SETTINGS" to "TV Settings"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ToolsScreen(
    uiState: MainUiState,
    config: ThemeAndLauncherConfig,
    onPushFile: (uri: Uri, isWallpaper: Boolean, autoInstallApk: Boolean, allowDowngrade: Boolean) -> Unit,
    onInstallRemoteApk: (remotePath: String, allowDowngrade: Boolean) -> Unit,
    onSetPrivateDns: (PrivateDnsPreset) -> Unit,
    onSetButtonRemap: (keyCode: Int, targetAction: String?) -> Unit,
    onCastUrl: (String) -> Unit,
    onRunShell: (String) -> Unit,
    onRefreshApps: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onForceStopApp: (String) -> Unit,
    onGrantPermissions: (String) -> Unit,
    onToggleAppEnabled: (InstalledTvApp) -> Unit,
    onToggleBatchApp: (String) -> Unit,
    onClearBatchSelection: () -> Unit,
    onBatchUninstallSelected: () -> Unit,
    onExtractApkToUri: (packageName: String, destUri: Uri) -> Unit
) {
    val extended = LocalMyTvColors.current
    var allowDowngrade by rememberSaveable { mutableStateOf(false) }
    var castUrlInput by rememberSaveable { mutableStateOf("") }
    var shellInput by rememberSaveable { mutableStateOf("") }
    var appQuery by rememberSaveable { mutableStateOf("") }
    var showSystemApps by rememberSaveable { mutableStateOf(false) }
    var pendingExtractPkg by rememberSaveable { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPushFile(uri, true, false, false)
    }
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPushFile(uri, false, false, false)
    }
    val apkOrSplitPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onPushFile(uri, false, true, allowDowngrade)
    }
    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onPushFile(uri, false, false, false)
    }
    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onPushFile(uri, false, false, false)
    }
    val apkBackupSaver = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.android.package-archive")
    ) { destUri ->
        val pkg = pendingExtractPkg
        pendingExtractPkg = null
        if (destUri != null && !pkg.isNullOrBlank()) {
            onExtractApkToUri(pkg, destUri)
        }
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
        // 1. TidyTV-Style Send Files Category Hub + Split-APK Sideloader
        item {
            CartoonPopCard(borderColor = extended.glowStart) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Send Files & Split-APK Hub", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                        Text(
                            "Push Photos, Videos, Music, Docs, .apk or .xapk bundles over Wi-Fi",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = extended.glowStart.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, extended.glowStart.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "Free: ${uiState.telemetry.storageFreeText}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = extended.glowStart,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { apkOrSplitPicker.launch(arrayOf("*/*")) },
                        modifier = Modifier.testTag("sideload_apk_button")
                    ) {
                        Icon(Icons.Filled.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("APK / XAPK")
                    }
                    FilledTonalButton(
                        onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.testTag("push_photo_wallpaper_button")
                    ) {
                        Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Photos")
                    }
                    FilledTonalButton(
                        onClick = { videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                        modifier = Modifier.testTag("push_video_button")
                    ) {
                        Icon(Icons.Filled.Movie, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Videos")
                    }
                    OutlinedButton(onClick = { audioPicker.launch(arrayOf("audio/*")) }) {
                        Icon(Icons.Filled.AudioFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Music")
                    }
                    OutlinedButton(onClick = { docPicker.launch(arrayOf("*/*")) }) {
                        Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Docs")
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

        // 2. Hardware Remote Button Remapper
        item {
            CartoonPopCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Gamepad, contentDescription = null, tint = extended.glowEnd)
                    Text("Hardware Remote Button Remapper", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                }
                Text(
                    "Reassign Netflix, Prime, Guide, or Red/Green/Yellow/Blue TV remote buttons via My TV's on-TV Accessibility service.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    RemoteButtonSlot.entries.forEach { slot ->
                        val currentAction = config.buttonRemaps[slot.keyCode]
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${slot.label} (Key ${slot.keyCode})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                REMAP_TARGET_OPTIONS.forEach { (actionCode, actionLabel) ->
                                    FilterChip(
                                        selected = currentAction == actionCode,
                                        onClick = { onSetButtonRemap(slot.keyCode, actionCode) },
                                        label = { Text(actionLabel, style = MaterialTheme.typography.labelSmall) },
                                        modifier = Modifier.testTag("remap_${slot.keyCode}_${actionCode ?: "default"}")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Private Ad-Block DNS Switcher
        item {
            CartoonPopCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Dns, contentDescription = null, tint = extended.glowStart)
                    Text("Private Ad-Block DNS (No Root)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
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

        // 4. Cast YouTube / Web URL directly to TV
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

        // 5. Power-User ADB Shell Terminal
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

        // 6. TV App Manager with Batch Uninstall + TV APK Backup Pull
        item {
            CartoonPopCard(borderColor = if (uiState.selectedBatchApps.isNotEmpty()) extended.danger else extended.cardBorder) {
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
                Text(
                    "Tick apps for Batch Uninstall or tap the download arrow to back up any TV app's .apk to your phone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = appQuery,
                    onValueChange = { appQuery = it },
                    placeholder = { Text("Search installed TV apps...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = showSystemApps, onCheckedChange = { showSystemApps = it })
                        Text("Show system packages", style = MaterialTheme.typography.bodySmall)
                    }
                    if (uiState.selectedBatchApps.isNotEmpty()) {
                        TextButton(onClick = onClearBatchSelection) { Text("Clear (${uiState.selectedBatchApps.size})") }
                    }
                }
                if (uiState.selectedBatchApps.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Button(
                        onClick = onBatchUninstallSelected,
                        enabled = !uiState.isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = extended.danger, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().testTag("batch_uninstall_button")
                    ) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Batch Uninstall (${uiState.selectedBatchApps.size} Selected)", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        items(filteredApps.take(50), key = { it.packageName }) { app ->
            val checked = app.packageName in uiState.selectedBatchApps
            val isExtracting = uiState.extractingApkPkg == app.packageName
            CartoonPopCard(contentPadding = 10.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { onToggleBatchApp(app.packageName) },
                        modifier = Modifier.testTag("batch_check_${app.packageName}")
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(app.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(app.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = { onLaunchApp(app.packageName) }) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = "Launch ${app.label}", tint = extended.success)
                    }
                    IconButton(
                        onClick = {
                            pendingExtractPkg = app.packageName
                            val safeName = app.label.replace(Regex("[^A-Za-z0-9_.-]"), "_").ifBlank { app.packageName }
                            apkBackupSaver.launch("${safeName}.apk")
                        },
                        enabled = uiState.extractingApkPkg == null,
                        modifier = Modifier.testTag("backup_apk_${app.packageName}")
                    ) {
                        if (isExtracting) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.Download, contentDescription = "Backup ${app.label} APK to phone", tint = extended.glowStart)
                        }
                    }
                    IconButton(onClick = { onGrantPermissions(app.packageName) }) {
                        Icon(Icons.Filled.VerifiedUser, contentDescription = "Grant Special Permissions", tint = extended.glowEnd)
                    }
                    IconButton(onClick = { onForceStopApp(app.packageName) }) {
                        Icon(Icons.Filled.StopCircle, contentDescription = "Force stop", tint = extended.warning)
                    }
                }
            }
        }
    }
}
