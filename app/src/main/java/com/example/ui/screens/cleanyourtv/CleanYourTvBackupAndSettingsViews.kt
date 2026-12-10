package com.example.ui.screens.cleanyourtv

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.cleanyourtv.CleanTvDraftConfig
import com.example.data.local.RestoreSnapshotEntity
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.viewmodel.MainUiState

private val MODULE_DEFINITIONS = listOf(
    Triple("spotlight_banner", "Spotlight banner", "Large focused app banner above the dock"),
    Triple("quick_status_pills", "Top status pills", "Inputs, Wi-Fi, and Settings bar"),
    Triple("inputs_pill", "Inputs button", "Quick HDMI / TV inputs pill"),
    Triple("wifi_pill", "Home Wi-Fi button", "Network status shortcut"),
    Triple("settings_pill", "Settings button", "TV system settings shortcut"),
    Triple("continue_watching_card", "Continue watching card", "Optional resume shelf below dock"),
    Triple("app_library_row", "App library row", "Dedicated full-library drawer button"),
    Triple("ambient_clock_card", "Ambient clock card", "Top-left clock and greeting header")
)

/**
 * Module 5: Backup, Recovery & Maintenance (Restore Points, Leftover Scanner,
 * Switched Off Packages, Cards & Modules).
 */
@Composable
internal fun CleanYourTvBackupView(
    uiState: MainUiState,
    snapshots: List<RestoreSnapshotEntity>,
    onCreateRestorePoint: () -> Unit,
    onRestoreSnapshot: (RestoreSnapshotEntity) -> Unit,
    onPutEverythingBack: () -> Unit,
    onScanLeftovers: () -> Unit,
    onCleanLeftovers: () -> Unit,
    onRefreshDisabledApps: () -> Unit,
    onReEnableApp: (String) -> Unit,
    onToggleModule: (String, Boolean) -> Unit
) {
    val hub = uiState.cleanYourTvState
    val draft = hub.draft

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("cleantv_backup_screen"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Backup & Recovery", style = MaterialTheme.typography.headlineMedium, color = Color.White)
        }

        // Restore points card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = CleanCardBg,
                border = BorderStroke(1.dp, CleanCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Restore point", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = Color.White)
                            Text("Undo anything from here", style = MaterialTheme.typography.bodySmall, color = CleanMutedText)
                        }
                        OutlinedButton(
                            onClick = onCreateRestorePoint,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, CleanSecondaryButtonBorder),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = CleanSecondaryButtonBg, contentColor = Color.White),
                            modifier = Modifier.testTag("cleantv_create_snapshot_btn")
                        ) {
                            Text("Save now")
                        }
                    }

                    if (snapshots.isEmpty()) {
                        Text(
                            text = "No snapshots saved yet. A RESTORE POINT is also created automatically before every setup.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CleanMutedText
                        )
                    } else {
                        snapshots.take(4).forEach { snap ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = CleanSecondaryButtonBg,
                                border = BorderStroke(1.dp, CleanCardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = formatRestorePointTimestamp(snap.createdAt),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "${snap.tvName} (${snap.tvIp})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CleanMutedText
                                        )
                                    }
                                    TextButton(onClick = { onRestoreSnapshot(snap) }) {
                                        Text("Undo", color = CleanAccentLink, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onPutEverythingBack,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, CleanSecondaryButtonBorder),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = CleanSecondaryButtonBg, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("cleantv_put_everything_back_btn")
                    ) {
                        Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Undo everything & restore stock TV", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Leftover scanner card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = CleanCardBg,
                border = BorderStroke(1.dp, CleanCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Check for leftovers", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = Color.White)
                            Text("After a TV software update", style = MaterialTheme.typography.bodySmall, color = CleanMutedText)
                        }
                        OutlinedButton(
                            onClick = onScanLeftovers,
                            enabled = !hub.isScanningLeftovers,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, CleanSecondaryButtonBorder),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = CleanSecondaryButtonBg, contentColor = Color.White),
                            modifier = Modifier.testTag("cleantv_scan_leftovers_btn")
                        ) {
                            Text(if (hub.isScanningLeftovers) "Scanning..." else "Scan TV")
                        }
                    }

                    if (hub.leftoverStatusText.isNotBlank()) {
                        Text(hub.leftoverStatusText, style = MaterialTheme.typography.bodySmall, color = CleanMutedText)
                    }

                    hub.leftovers.forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CleanSecondaryButtonBg,
                            border = BorderStroke(1.dp, CleanCardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("${item.kind}: ${item.pathOrPackage}", style = MaterialTheme.typography.labelMedium, fontFamily = JetBrainsMonoFamily, color = Color.White)
                                Text(item.detail, style = MaterialTheme.typography.labelSmall, color = CleanMutedText)
                            }
                        }
                    }

                    if (hub.leftovers.isNotEmpty()) {
                        Button(
                            onClick = onCleanLeftovers,
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CleanPrimaryButtonBg, contentColor = CleanPrimaryButtonText),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("cleantv_clean_leftovers_btn")
                        ) {
                            Icon(Icons.Filled.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Clean ${hub.leftovers.size} leftover(s)", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // Switched off packages
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = CleanCardBg,
                border = BorderStroke(1.dp, CleanCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Switched off (${hub.switchedOffApps.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = Color.White)
                            Text("Put any of them back", style = MaterialTheme.typography.bodySmall, color = CleanMutedText)
                        }
                        TextButton(onClick = onRefreshDisabledApps) {
                            Text("Refresh", color = CleanAccentLink)
                        }
                    }

                    if (hub.switchedOffApps.isEmpty()) {
                        Text(
                            text = "No disabled packages reported on the connected TV.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CleanMutedText
                        )
                    } else {
                        hub.switchedOffApps.forEach { app ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(app.label, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                                    Text(app.packageName, style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMonoFamily, color = CleanMutedText)
                                }
                                TextButton(onClick = { onReEnableApp(app.packageName) }) {
                                    Text("Put back", color = CleanAccentLink, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Cards and modules
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = CleanCardBg,
                border = BorderStroke(1.dp, CleanCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Cards and modules", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = Color.White)
                    MODULE_DEFINITIONS.forEachIndexed { idx, (id, title, subtitle) ->
                        CleanToggleRow(
                            title = title,
                            subtitle = subtitle,
                            checked = draft.enabledModules[id] != false,
                            onCheckedChange = { enabled -> onToggleModule(id, enabled) }
                        )
                        if (idx < MODULE_DEFINITIONS.lastIndex) {
                            HorizontalDivider(color = CleanDivider)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(14.dp)) }
    }
}

/**
 * Module 6: App Settings & Security (0.5.0-beta1 version, SHA-256 fingerprints,
 * diagnostic report preview, connection details, Reset my key & Delete everything guard modals).
 */
@Composable
internal fun CleanYourTvSettingsSecurityView(
    uiState: MainUiState,
    onToggleLargeText: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onCheckForUpdates: () -> Unit,
    onBuildDiagnosticReport: () -> String,
    onResetPhoneKey: () -> Unit,
    onDeleteEverything: () -> Unit
) {
    val context = LocalContext.current
    val hub = uiState.cleanYourTvState
    val draft = hub.draft

    var showReportDialog by rememberSaveable { mutableStateOf(false) }
    var reportText by rememberSaveable { mutableStateOf("") }
    var showConnectionDialog by rememberSaveable { mutableStateOf(false) }
    var showLicencesDialog by rememberSaveable { mutableStateOf(false) }
    var showPrivacyDialog by rememberSaveable { mutableStateOf(false) }
    var showResetKeyConfirm by rememberSaveable { mutableStateOf(false) }
    var deleteConfirmStep by rememberSaveable { mutableIntStateOf(0) } // 0=hidden, 1=first confirm, 2=final confirm

    if (showReportDialog) {
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            containerColor = CleanCardBg,
            titleContentColor = Color.White,
            textContentColor = CleanMutedText,
            title = { Text("Diagnostic report preview") },
            text = {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF0A0B0F),
                    border = BorderStroke(1.dp, CleanCardBorder)
                ) {
                    Text(
                        text = reportText,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = Color.White,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("CleanYourTV Report", reportText))
                    }) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Copy")
                    }
                    Button(
                        onClick = {
                            runCatching {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Clean Your TV Diagnostic Report (0.5.0-beta1)")
                                    putExtra(Intent.EXTRA_TEXT, reportText)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share diagnostic report"))
                            }
                            showReportDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CleanPrimaryButtonBg, contentColor = CleanPrimaryButtonText)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Share")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/Gathin23/cleanyourtv/issues/new"))
                        )
                    }
                }) {
                    Text("Open GitHub", color = CleanAccentLink)
                }
            }
        )
    }

    if (showConnectionDialog) {
        AlertDialog(
            onDismissRequest = { showConnectionDialog = false },
            containerColor = CleanCardBg,
            titleContentColor = Color.White,
            textContentColor = CleanMutedText,
            title = { Text("Connection details") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("State: ${uiState.unifiedConnectionState.label}", color = Color.White)
                    Text("Wi-Fi: ${uiState.localWifiIp} (${if (uiState.isWifiConnected) "Active" else "Off"})")
                    Text("TV: ${uiState.connectedTvName.ifBlank { "Not connected" }}")
                    Text("Endpoint: ${uiState.connectedTvIp.ifBlank { "--" }}:${uiState.connectedTvPort}", fontFamily = JetBrainsMonoFamily)
                    Text("Banner: ${uiState.deviceBanner.ifBlank { "--" }}", fontFamily = JetBrainsMonoFamily)
                }
            },
            confirmButton = {
                TextButton(onClick = { showConnectionDialog = false }) { Text("Close", color = CleanAccentLink) }
            }
        )
    }

    if (showLicencesDialog) {
        AlertDialog(
            onDismissRequest = { showLicencesDialog = false },
            containerColor = CleanCardBg,
            titleContentColor = Color.White,
            textContentColor = CleanMutedText,
            title = { Text("Open-source licences") },
            text = {
                Text("CleanYourTV (Gathin23/cleanyourtv) and Android Jetpack libraries are licensed under Apache 2.0 / MIT open-source licences.")
            },
            confirmButton = {
                TextButton(onClick = { showLicencesDialog = false }) { Text("Close", color = CleanAccentLink) }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            containerColor = CleanCardBg,
            titleContentColor = Color.White,
            textContentColor = CleanMutedText,
            title = { Text("Privacy") },
            text = {
                Text("Clean Your TV talks directly to your TV over your local Wi-Fi network using your on-device RSA-2048 ADB key. No telemetry or usage analytics are collected automatically; diagnostic reports are only shared when you explicitly choose to share them.")
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("Close", color = CleanAccentLink) }
            }
        )
    }

    if (showResetKeyConfirm) {
        AlertDialog(
            onDismissRequest = { showResetKeyConfirm = false },
            containerColor = CleanCardBg,
            titleContentColor = Color.White,
            textContentColor = CleanMutedText,
            title = { Text("Reset phone ADB key?") },
            text = {
                Text("This generates a brand-new RSA-2048 keypair and disconnects the current TV session. You will need to tap \"Always allow\" on your TV screen next time you connect.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetKeyConfirm = false
                        onResetPhoneKey()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CleanDanger, contentColor = Color.White),
                    modifier = Modifier.testTag("cleantv_confirm_reset_key_btn")
                ) {
                    Text("Reset key")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetKeyConfirm = false }) { Text("Cancel", color = CleanMutedText) }
            }
        )
    }

    if (deleteConfirmStep > 0) {
        AlertDialog(
            onDismissRequest = { deleteConfirmStep = 0 },
            containerColor = CleanCardBg,
            titleContentColor = Color.White,
            textContentColor = CleanMutedText,
            title = {
                Text(if (deleteConfirmStep == 1) "Delete everything?" else "Confirm permanent wipe")
            },
            text = {
                Text(
                    if (deleteConfirmStep == 1) {
                        "This removes all saved TV records, CleanYourTV drafts, restore points, diagnostic logs, and resets your phone ADB key."
                    } else {
                        "This action cannot be undone. Are you sure you want to wipe all CleanYourTV records and regenerate your phone key?"
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (deleteConfirmStep == 1) {
                            deleteConfirmStep = 2
                        } else {
                            deleteConfirmStep = 0
                            onDeleteEverything()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CleanDanger, contentColor = Color.White),
                    modifier = Modifier.testTag("cleantv_confirm_delete_all_btn")
                ) {
                    Text(if (deleteConfirmStep == 1) "Continue" else "Delete everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmStep = 0 }) { Text("Cancel", color = CleanMutedText) }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("cleantv_settings_security_screen"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Settings & Security", style = MaterialTheme.typography.headlineMedium, color = Color.White)
        }

        // Accessibility & Feedback
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = CleanCardBg,
                border = BorderStroke(1.dp, CleanCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
                    CleanToggleRow(
                        title = "Large text follows system",
                        subtitle = "Respects Android system font scale",
                        checked = draft.largeTextFollowsSystem,
                        onCheckedChange = onToggleLargeText
                    )
                    HorizontalDivider(color = CleanDivider)
                    CleanToggleRow(
                        title = "Haptics",
                        subtitle = "Small taps when something finishes or needs you",
                        checked = draft.hapticsEnabled,
                        onCheckedChange = onToggleHaptics
                    )
                }
            }
        }

        // About & Security Info
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = CleanCardBg,
                border = BorderStroke(1.dp, CleanCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("ABOUT & SECURITY", style = MaterialTheme.typography.labelMedium, color = CleanMutedText)
                    SecurityKeyValueRow("App version", CleanTvDraftConfig.APP_VERSION_LABEL)
                    HorizontalDivider(color = CleanDivider)
                    SecurityKeyValueRow("Bundled home screen app", CleanTvDraftConfig.BUNDLED_HOME_FINGERPRINT, mono = true)
                    HorizontalDivider(color = CleanDivider)
                    SecurityKeyValueRow(
                        label = "Phone key (software-wrapped RSA-2048)",
                        value = uiState.adbKeyFingerprint.ifBlank { "Generating key fingerprint..." },
                        mono = true
                    )
                }
            }
        }

        // Diagnostics & Support
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = CleanCardBg,
                border = BorderStroke(1.dp, CleanCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    OverviewMenuRow(
                        title = if (hub.isCheckingUpdates) "Checking for updates..." else "Check for updates",
                        subtitle = hub.updateCheckSummary.ifBlank { "Inspect official Gathin23/cleanyourtv release" },
                        tag = "cleantv_check_updates_row",
                        onClick = onCheckForUpdates
                    )
                    HorizontalDivider(color = CleanDivider)
                    OverviewMenuRow(
                        title = "Connection details",
                        subtitle = "${uiState.unifiedConnectionState.label} • ${uiState.localWifiIp}",
                        tag = "cleantv_connection_details_row",
                        onClick = { showConnectionDialog = true }
                    )
                    HorizontalDivider(color = CleanDivider)
                    OverviewMenuRow(
                        title = "Report a problem",
                        subtitle = "Preview diagnostic report before sharing or posting to GitHub",
                        tag = "cleantv_report_problem_row",
                        onClick = {
                            reportText = onBuildDiagnosticReport()
                            showReportDialog = true
                        }
                    )
                    HorizontalDivider(color = CleanDivider)
                    OverviewMenuRow(title = "Licences", subtitle = null, tag = "cleantv_licences_row", onClick = { showLicencesDialog = true })
                    HorizontalDivider(color = CleanDivider)
                    OverviewMenuRow(title = "Privacy", subtitle = null, tag = "cleantv_privacy_row", onClick = { showPrivacyDialog = true })
                }
            }
        }

        // Guarded Reset & Delete Actions (Bug #8 Fix)
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = CleanCardBg,
                border = BorderStroke(1.dp, CleanDanger.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { showResetKeyConfirm = true },
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, CleanSecondaryButtonBorder),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = CleanSecondaryButtonBg, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("cleantv_reset_key_btn")
                    ) {
                        Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Reset my key", fontWeight = FontWeight.SemiBold)
                    }

                    OutlinedButton(
                        onClick = { deleteConfirmStep = 1 },
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, CleanDanger.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = CleanDanger.copy(alpha = 0.12f), contentColor = CleanDanger),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("cleantv_delete_everything_btn")
                    ) {
                        Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Delete everything", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(14.dp)) }
    }
}

@Composable
private fun SecurityKeyValueRow(label: String, value: String, mono: Boolean = false) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = CleanMutedText)
        Text(
            text = value,
            style = if (mono) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodyMedium,
            fontFamily = if (mono) JetBrainsMonoFamily else null,
            color = Color.White
        )
    }
}
