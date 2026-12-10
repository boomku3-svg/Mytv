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
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.AlertDialog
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
import com.example.adb.TvRemoteFileEntry
import com.example.data.model.InstalledTvApp
import com.example.data.model.PrivateDnsPreset
import com.example.data.model.RemoteButtonSlot
import com.example.data.model.ThemeAndLauncherConfig
import com.example.ui.components.AddonsHubCard
import com.example.ui.components.CartoonPopCard
import com.example.ui.components.CinemaDisplayAndAudioStudioSection
import com.example.ui.components.HardwareWidevineAndPowerLabSection
import com.example.ui.components.HundredPlusFeaturesHubCard
import com.example.ui.components.NetworkAndWakeOnLanStudioSection
import com.example.ui.components.PowerFeatureSpec
import com.example.ui.components.TvFileAndUsbExplorerSection
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMyTvColors
import com.example.viewmodel.ConnectionStatus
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
    onStartAllClean: () -> Unit,
    onPushFile: (uri: Uri, isWallpaper: Boolean, autoInstallApk: Boolean, allowDowngrade: Boolean) -> Unit,
    onInstallRemoteApk: (remotePath: String, allowDowngrade: Boolean) -> Unit,
    onSetPrivateDns: (PrivateDnsPreset) -> Unit,
    onSetButtonRemap: (keyCode: Int, targetAction: String?) -> Unit,
    onCastUrl: (String) -> Unit,
    onRunShell: (String) -> Unit,
    onRefreshApps: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onForceStopApp: (String) -> Unit,
    onClearAppCache: (String) -> Unit,
    onGrantPermissions: (String) -> Unit,
    onToggleAppEnabled: (InstalledTvApp) -> Unit,
    onUninstallSingleApp: (String) -> Unit,
    onRestoreAllDisabledApps: () -> Unit,
    onToggleBatchApp: (String) -> Unit,
    onClearBatchSelection: () -> Unit,
    onBatchUninstallSelected: () -> Unit,
    onExtractApkToUri: (packageName: String, destUri: Uri) -> Unit,
    onToggleDynamicAppGlow: (Boolean) -> Unit = {},
    onToggleAddon: (addonId: String, enabled: Boolean) -> Unit = { _, _ -> },
    onRunAddonQuickAction: (addonId: String) -> Unit = {},
    onToggleNightBlueLightFilter: (Boolean, Int) -> Unit = { _, _ -> },
    onToggleAudioOnlyScreenOff: (Boolean) -> Unit = {},
    onToggleLiveFpsOverlay: (Boolean) -> Unit = {},
    onSetCustomResolution: (String?) -> Unit = {},
    onSetFontScale: (Float) -> Unit = {},
    onSetNightVolumeCap: (Int) -> Unit = {},
    onShowCalibrationSlide: (String) -> Unit = {},
    onRunAudioDelaySyncBeep: () -> Unit = {},
    onSwitchHardwareInput: (String) -> Unit = {},
    onBrowseTvDirectory: (String) -> Unit = {},
    onUploadFileToCurrentTvFolder: (Uri) -> Unit = {},
    onDeleteTvRemoteEntry: (TvRemoteFileEntry) -> Unit = {},
    onRunSpeedProbe: () -> Unit = {},
    onRunDnsBenchmark: () -> Unit = {},
    onFixClockAndCaptivePortal: () -> Unit = {},
    onSendWakeOnLan: (String) -> Unit = {},
    onSendFloatingToast: (String, String) -> Unit = { _, _ -> },
    onInspectHardwareAndWidevine: () -> Unit = {},
    onRefreshLogcatErrors: () -> Unit = {},
    onRunPowerCommand: (String) -> Unit = {},
    onExecutePowerFeature: (PowerFeatureSpec) -> Unit = {}
) {
    val extended = LocalMyTvColors.current
    // 0 = All Clean & Apps, 1 = Display & Audio, 2 = Files & USB, 3 = Network & Toast, 4 = Hardware & Power
    var selectedStudioSubTab by rememberSaveable { mutableIntStateOf(0) }
    var allowDowngrade by rememberSaveable { mutableStateOf(false) }
    var castUrlInput by rememberSaveable { mutableStateOf("") }
    var shellInput by rememberSaveable { mutableStateOf("") }
    var appQuery by rememberSaveable { mutableStateOf("") }
    // 0 = Installed Only (User Enabled), 1 = Disabled / Off, 2 = All Apps
    var appMonitorTab by rememberSaveable { mutableIntStateOf(0) }
    var pendingExtractPkg by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingSingleUninstallPkg by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmBatchUninstall by rememberSaveable { mutableStateOf(false) }
    var confirmRestoreAllDisabled by rememberSaveable { mutableStateOf(false) }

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

    val installedUserCount = remember(uiState.installedTvApps) { uiState.installedTvApps.count { !it.isSystem && it.isEnabled } }
    val disabledCount = remember(uiState.installedTvApps) { uiState.installedTvApps.count { !it.isEnabled } }
    val enabledTotalCount = remember(uiState.installedTvApps) { uiState.installedTvApps.count { it.isEnabled } }

    val filteredApps = remember(uiState.installedTvApps, appQuery, appMonitorTab) {
        uiState.installedTvApps.filter { app ->
            val tabMatch = when (appMonitorTab) {
                0 -> !app.isSystem && app.isEnabled
                1 -> !app.isEnabled
                else -> true
            }
            tabMatch && (appQuery.isBlank() || app.label.contains(appQuery, true) || app.packageName.contains(appQuery, true))
        }
    }

    pendingSingleUninstallPkg?.let { targetPkg ->
        AlertDialog(
            onDismissRequest = { pendingSingleUninstallPkg = null },
            title = { Text("Uninstall App on TV?") },
            text = { Text("Remove package \"$targetPkg\" from your connected Android TV? You can reinstall it later from Play Store or APK.") },
            confirmButton = {
                Button(
                    onClick = {
                        onUninstallSingleApp(targetPkg)
                        pendingSingleUninstallPkg = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = extended.danger, contentColor = Color.White)
                ) { Text("Uninstall") }
            },
            dismissButton = { TextButton(onClick = { pendingSingleUninstallPkg = null }) { Text("Cancel") } }
        )
    }

    if (confirmBatchUninstall && uiState.selectedBatchApps.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { confirmBatchUninstall = false },
            title = { Text("Uninstall ${uiState.selectedBatchApps.size} TV Apps?") },
            text = {
                Text("This will uninstall the following packages from your Android TV:\n\n" + uiState.selectedBatchApps.joinToString("\n• ", prefix = "• "))
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmBatchUninstall = false
                        onBatchUninstallSelected()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = extended.danger, contentColor = Color.White)
                ) { Text("Confirm Uninstall") }
            },
            dismissButton = { TextButton(onClick = { confirmBatchUninstall = false }) { Text("Cancel") } }
        )
    }

    if (confirmRestoreAllDisabled && disabledCount > 0) {
        AlertDialog(
            onDismissRequest = { confirmRestoreAllDisabled = false },
            title = { Text("Re-enable $disabledCount Disabled Packages?") },
            text = { Text("This runs `pm enable` for all currently disabled packages on your TV.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmRestoreAllDisabled = false
                        onRestoreAllDisabledApps()
                    }
                ) { Text("Re-enable All") }
            },
            dismissButton = { TextButton(onClick = { confirmRestoreAllDisabled = false }) { Text("Cancel") } }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // CATEGORIZED PRO COMMAND STUDIO SUB-TABS
        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    0 to "All Clean & Apps",
                    1 to "Display & Audio",
                    2 to "Files & USB",
                    3 to "Network & Toast",
                    4 to "Hardware & Power",
                    5 to "100+ Features (112)"
                ).forEach { (idx, title) ->
                    FilterChip(
                        selected = selectedStudioSubTab == idx,
                        onClick = {
                            selectedStudioSubTab = idx
                            if (idx == 2 && uiState.tvFileEntries.isEmpty()) {
                                onBrowseTvDirectory(uiState.currentTvFilePath)
                            }
                        },
                        label = { Text(title, fontWeight = FontWeight.Bold) },
                        modifier = Modifier.testTag("tools_subtab_$idx")
                    )
                }
            }
        }

        if (selectedStudioSubTab == 1) {
            item {
                CinemaDisplayAndAudioStudioSection(
                    uiState = uiState,
                    onToggleNightBlueLightFilter = onToggleNightBlueLightFilter,
                    onToggleAudioOnlyScreenOff = onToggleAudioOnlyScreenOff,
                    onToggleLiveFpsOverlay = onToggleLiveFpsOverlay,
                    onSetCustomResolution = onSetCustomResolution,
                    onSetFontScale = onSetFontScale,
                    onSetNightVolumeCap = onSetNightVolumeCap,
                    onShowCalibrationSlide = onShowCalibrationSlide,
                    onRunAudioDelaySyncBeep = onRunAudioDelaySyncBeep,
                    onSwitchHardwareInput = onSwitchHardwareInput
                )
            }
        } else if (selectedStudioSubTab == 2) {
            item {
                TvFileAndUsbExplorerSection(
                    uiState = uiState,
                    onBrowseDirectory = onBrowseTvDirectory,
                    onUploadFileToCurrentFolder = onUploadFileToCurrentTvFolder,
                    onDeleteEntry = onDeleteTvRemoteEntry,
                    onInstallRemoteApk = { path -> onInstallRemoteApk(path, allowDowngrade) }
                )
            }
        } else if (selectedStudioSubTab == 3) {
            item {
                NetworkAndWakeOnLanStudioSection(
                    uiState = uiState,
                    onRunSpeedProbe = onRunSpeedProbe,
                    onRunDnsBenchmark = onRunDnsBenchmark,
                    onFixClockAndCaptivePortal = onFixClockAndCaptivePortal,
                    onSendWakeOnLan = onSendWakeOnLan,
                    onSendFloatingToast = onSendFloatingToast
                )
            }
        } else if (selectedStudioSubTab == 4) {
            item {
                HardwareWidevineAndPowerLabSection(
                    uiState = uiState,
                    onInspectHardwareAndWidevine = onInspectHardwareAndWidevine,
                    onRefreshLogcatErrors = onRefreshLogcatErrors,
                    onRunPowerCommand = onRunPowerCommand
                )
            }
        } else if (selectedStudioSubTab == 5) {
            item {
                HundredPlusFeaturesHubCard(
                    selectedAiModel = uiState.selectedAiModel,
                    lastExecutedOutput = uiState.lastPowerFeatureOutput,
                    onExecuteFeature = onExecutePowerFeature
                )
            }
        }

        // 0. ONE-TAP ALL CLEAN (CleanYourTV Engine — gathin23/cleanyourtv + Auto-Fix + Live Logs + 150s Watchdog)
        item {
            CartoonPopCard(borderColor = extended.glowStart) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.AutoFixHigh, contentDescription = null, tint = extended.glowStart, modifier = Modifier.size(26.dp))
                        Column {
                            Text("All Clean (CleanYourTV Engine)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                            Text(
                                "Syncs gathin23/cleanyourtv rules • Auto-fixes ADB errors • Live 0–100% logs • Apple TV Home + 150s undo safety",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Auto Error-Fix", "Live Progress Logs", "AdGuard DNS", "Apple TV Home", "150s Safe Undo").forEach { badge ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = extended.glowStart.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, extended.glowStart.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = extended.glowStart,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = onStartAllClean,
                    enabled = !uiState.allCleanState.isRunning,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extended.glowStart,
                        contentColor = Color(0xFF0B0E14)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("tools_all_clean_button")
                ) {
                    Icon(Icons.Filled.CleaningServices, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (uiState.allCleanState.isRunning) "All Clean Running (${uiState.allCleanState.progressPercent}%)..." else "All Clean My TV (CleanYourTV)",
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        // 0.5. Modular TV Settings & Add-Ons Hub (AdGuard DNS, RAM Cleaner, Quick Inputs, Screensaver, Dock, Themes, ADB Remote)
        item {
            AddonsHubCard(
                config = config,
                isTvConnected = uiState.connectionStatus == ConnectionStatus.CONNECTED,
                onToggleDynamicAppGlow = onToggleDynamicAppGlow,
                onToggleAddon = onToggleAddon,
                onRunAddonQuickAction = onRunAddonQuickAction
            )
        }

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
                    Checkbox(
                        checked = allowDowngrade,
                        onCheckedChange = { allowDowngrade = it },
                        modifier = Modifier.testTag("apk_allow_downgrade_checkbox")
                    )
                    Text("Allow Version Downgrade (-r -d) • Off by default", style = MaterialTheme.typography.bodySmall)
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

        // 6. Live TV App Monitor (Installed Only / Disabled / All Apps) with Full Control
        item {
            CartoonPopCard(borderColor = if (uiState.selectedBatchApps.isNotEmpty()) extended.danger else extended.glowEnd) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Apps, contentDescription = null, tint = extended.glowEnd)
                            Text("Live TV App Monitor", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                        }
                        Text(
                            "$enabledTotalCount enabled • $disabledCount disabled • $installedUserCount user installed",
                            style = MaterialTheme.typography.labelSmall,
                            color = extended.glowStart,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = onRefreshApps, modifier = Modifier.testTag("refresh_apps_button")) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh TV apps")
                    }
                }
                Spacer(Modifier.height(8.dp))
                // 3-Tab Live App Monitor Switcher
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = appMonitorTab == 0,
                        onClick = { appMonitorTab = 0 },
                        label = { Text("Installed ($installedUserCount)", maxLines = 1, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.weight(1f).testTag("app_monitor_tab_installed")
                    )
                    FilterChip(
                        selected = appMonitorTab == 1,
                        onClick = { appMonitorTab = 1 },
                        label = { Text("Disabled ($disabledCount)", maxLines = 1, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.weight(1f).testTag("app_monitor_tab_disabled")
                    )
                    FilterChip(
                        selected = appMonitorTab == 2,
                        onClick = { appMonitorTab = 2 },
                        label = { Text("All (${uiState.installedTvApps.size})", maxLines = 1, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.weight(1f).testTag("app_monitor_tab_all")
                    )
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = appQuery,
                    onValueChange = { appQuery = it },
                    placeholder = { Text("Search TV apps or package name...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("app_monitor_search_input")
                )
                if (appMonitorTab == 1 && disabledCount > 0) {
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { confirmRestoreAllDisabled = true },
                        enabled = !uiState.isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = extended.success, contentColor = Color.Black),
                        modifier = Modifier.fillMaxWidth().testTag("restore_all_disabled_apps_btn")
                    ) {
                        Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Restore Everything ($disabledCount Disabled Apps)", fontWeight = FontWeight.ExtraBold)
                    }
                }
                if (uiState.selectedBatchApps.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button(
                            onClick = { confirmBatchUninstall = true },
                            enabled = !uiState.isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = extended.danger, contentColor = Color.White),
                            modifier = Modifier.weight(1f).testTag("batch_uninstall_button")
                        ) {
                            Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Uninstall (${uiState.selectedBatchApps.size})", fontWeight = FontWeight.Bold)
                        }
                        TextButton(onClick = onClearBatchSelection) { Text("Clear") }
                    }
                }
                if (filteredApps.isEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (uiState.installedTvApps.isEmpty()) "Connect to your TV and tap Refresh to monitor installed & disabled apps live."
                        else if (appMonitorTab == 1) "No disabled apps on this TV right now."
                        else "No apps match \"$appQuery\".",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        items(filteredApps.take(80), key = { it.packageName }) { app ->
            val checked = app.packageName in uiState.selectedBatchApps
            val isExtracting = uiState.extractingApkPkg == app.packageName
            CartoonPopCard(
                contentPadding = 10.dp,
                borderColor = if (!app.isEnabled) extended.warning.copy(alpha = 0.65f) else extended.cardBorder
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!app.isSystem && app.isEnabled) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { onToggleBatchApp(app.packageName) },
                            modifier = Modifier.testTag("batch_check_${app.packageName}")
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(app.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (app.isEnabled) extended.success.copy(alpha = 0.16f) else extended.warning.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = if (!app.isEnabled) "OFF" else if (app.isSystem) "SYS" else "APP",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (app.isEnabled) extended.success else extended.warning,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                        Text(app.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (!app.isEnabled) {
                        Button(
                            onClick = { onToggleAppEnabled(app) },
                            colors = ButtonDefaults.buttonColors(containerColor = extended.success, contentColor = Color.Black),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("turn_on_${app.packageName}")
                        ) {
                            Text("Turn On", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold)
                        }
                    } else {
                        IconButton(onClick = { onLaunchApp(app.packageName) }) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Launch ${app.label}", tint = extended.success)
                        }
                        IconButton(onClick = { onForceStopApp(app.packageName) }) {
                            Icon(Icons.Filled.StopCircle, contentDescription = "Force stop ${app.label}", tint = extended.warning)
                        }
                    }
                }
                if (app.isEnabled) {
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedButton(
                            onClick = { onClearAppCache(app.packageName) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Icon(Icons.Filled.CleaningServices, contentDescription = null, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Cache", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = { onToggleAppEnabled(app) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp).testTag("turn_off_${app.packageName}")
                        ) {
                            Icon(Icons.Filled.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Turn Off", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = {
                                pendingExtractPkg = app.packageName
                                val safeName = app.label.replace(Regex("[^A-Za-z0-9_.-]"), "_").ifBlank { app.packageName }
                                apkBackupSaver.launch("${safeName}.apk")
                            },
                            enabled = uiState.extractingApkPkg == null,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp).testTag("backup_apk_${app.packageName}")
                        ) {
                            if (isExtracting) {
                                CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(13.dp))
                            }
                            Spacer(Modifier.width(4.dp))
                            Text("APK", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = { onGrantPermissions(app.packageName) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Perms", style = MaterialTheme.typography.labelSmall)
                        }
                        if (!app.isSystem) {
                            OutlinedButton(
                                onClick = { pendingSingleUninstallPkg = app.packageName },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                border = BorderStroke(1.dp, extended.danger.copy(alpha = 0.6f)),
                                modifier = Modifier.height(32.dp).testTag("uninstall_${app.packageName}")
                            ) {
                                Icon(Icons.Filled.DeleteForever, contentDescription = null, tint = extended.danger, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Remove", style = MaterialTheme.typography.labelSmall, color = extended.danger)
                            }
                        }
                    }
                }
            }
        }
    }
}
