package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.FilterChip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.catalog.DebloatCatalog
import com.example.data.local.SavedTvEntity
import com.example.data.model.NetworkPosture
import com.example.data.model.ThemeAndLauncherConfig
import com.example.ui.components.CartoonPopCard
import com.example.ui.components.GuidedThreeStepStepper
import com.example.ui.components.LiveTvMirrorCard
import com.example.ui.components.QuickLaunchTvAppsStrip
import com.example.ui.components.SmartWifiGuardCard
import com.example.ui.components.VisualTvOnboardingCard
import com.example.ui.components.WirelessPairingDialog
import com.example.ui.components.rememberFloatOffsetDp
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMyTvColors
import com.example.viewmodel.ConnectionStatus
import com.example.viewmodel.MainUiState

@Composable
fun DashboardScreen(
    uiState: MainUiState,
    config: ThemeAndLauncherConfig,
    savedTvs: List<SavedTvEntity>,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onConnectTv: (ip: String, port: Int, name: String) -> Unit,
    onConnectWireless: (ip: String, port: Int, pairingCode: String) -> Unit,
    onDisconnectTv: () -> Unit,
    onRemoveSavedTv: (ip: String) -> Unit,
    onToggleAutoConnect: (Boolean) -> Unit,
    onToggleAutoMaintain: (Boolean) -> Unit,
    onToggleLiveMirrorPause: () -> Unit,
    onRefreshLiveMirror: () -> Unit,
    onLiveMirrorTap: (Float, Float) -> Unit,
    onSendRemoteKey: (Int, String) -> Unit,
    onRunMacro: (String) -> Unit,
    onRefreshTelemetry: () -> Unit,
    onOpenAiAutoPilot: () -> Unit,
    onOpenSetupGuide: () -> Unit,
    onOpenCleanTab: () -> Unit,
    onOpenRemoteTab: () -> Unit,
    onOpenToolsTab: () -> Unit,
    onOpenThemeStudio: () -> Unit,
    onRunQuickOtaAudit: () -> Unit,
    onStartAllClean: () -> Unit,
    onInstallMyTvLauncherDefault: () -> Unit = {},
    onInstallCleanYourTvPlusMyTv: () -> Unit = {},
    onLaunchTvPreview: () -> Unit,
    onSwitchToDefaultStockHome: () -> Unit = {},
    onLaunchTvApp: (String) -> Unit,
    onRunMultiTvCheck: () -> Unit,
    onClearLogs: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val extended = LocalMyTvColors.current
    val strings = LocalAppStrings.current
    var manualIp by rememberSaveable { mutableStateOf("") }
    var manualPort by rememberSaveable { mutableStateOf("5555") }
    var showTerminalLogs by rememberSaveable { mutableStateOf(false) }
    var logFilterMode by rememberSaveable { mutableStateOf("ALL") } // ALL, ERRORS, AUTOFIX
    var showWirelessDialog by rememberSaveable { mutableStateOf(false) }
    val floatY = rememberFloatOffsetDp(amplitudeDp = 3.5f, durationMs = 1700)

    val isConnected = uiState.connectionStatus == ConnectionStatus.CONNECTED
    val currentWizardStep = when {
        !isConnected -> 1
        uiState.lastDebloatSummary == null -> 2
        else -> 3
    }

    if (showWirelessDialog) {
        WirelessPairingDialog(
            initialIp = manualIp.ifBlank { uiState.discoveredTvs.firstOrNull()?.ipAddress ?: "" },
            onDismiss = { showWirelessDialog = false },
            onConnectWireless = onConnectWireless
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. CleanYourTV-style 3-Step Guided Stepper (1 Connect -> 2 Analyse -> 3 Clean)
        item {
            GuidedThreeStepStepper(
                currentStep = currentWizardStep,
                onStepTap = { step ->
                    when (step) {
                        1 -> if (!isConnected) onStartScan()
                        2, 3 -> onOpenCleanTab()
                    }
                }
            )
        }

        // 1B. Original Rescue MyTV Home & Official CleanYourTV GitHub Installer Card (Default Stock Home Safe)
        item {
            CartoonPopCard(borderColor = extended.glowStart) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = extended.glowStart.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, extended.glowStart.copy(alpha = 0.55f))
                            ) {
                                Box(modifier = Modifier.padding(9.dp)) {
                                    com.example.ui.components.AnimatedCustomEmoji(
                                        type = com.example.ui.components.CustomEmojiType.TV,
                                        size = 22.dp,
                                        primaryColor = extended.glowStart,
                                        secondaryColor = extended.success
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "Rescue MyTV Home & CleanYourTV",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "My TV v4.9.0 Rescue MyTV Home • Default Stock Home Safe",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = extended.success.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, extended.success.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = "v4.9.0",
                                style = MaterialTheme.typography.labelSmall,
                                color = extended.success,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Text(
                        text = "Your default/stock TV Home is NEVER permanently disabled or deleted. Use your original Rescue MyTV Home or switch back to Default Home anytime:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedButton(
                        onClick = onSwitchToDefaultStockHome,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_switch_default_stock_home_btn")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Switch Back to Default / Stock TV Home (Safe)",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Button 1: Install CleanYourTV (Official Ad-Free Style)
                    FilledTonalButton(
                        onClick = onStartAllClean,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_install_official_cleanyourtv_github_btn")
                    ) {
                        com.example.ui.components.AnimatedCustomEmoji(
                            type = com.example.ui.components.CustomEmojiType.ROCKET,
                            size = 16.dp,
                            primaryColor = extended.glowStart
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Install CleanYourTV (Official Ad-Free Style)",
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Button 2: Install Rescue MyTV Launcher (3D Ultra Studio)
                    // Button 3: Install Combo (CleanYourTV Debloat + Rescue MyTV Launcher)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onInstallMyTvLauncherDefault,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_install_mytv_launcher_btn")
                        ) {
                            Icon(Icons.Filled.Tv, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Rescue MyTV (3D Ultra)",
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Button(
                            onClick = onInstallCleanYourTvPlusMyTv,
                            modifier = Modifier
                                .weight(1.25f)
                                .testTag("home_install_cleanyourtv_plus_mytv_btn")
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Combo (CleanYourTV + Rescue MyTV)",
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalButton(
                            onClick = onLaunchTvPreview,
                            modifier = Modifier.testTag("home_preview_cleanos_ultra_btn")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Preview Classic TV 1", fontWeight = FontWeight.Bold)
                        }
                        TextButton(
                            onClick = onOpenThemeStudio,
                            modifier = Modifier.testTag("home_open_29_looks_btn")
                        ) {
                            Icon(Icons.Filled.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("55 Themes & AI Studio", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 2. Smart Wi-Fi Guard (if phone is off Wi-Fi)
        if (!uiState.isWifiConnected && !isConnected) {
            item {
                SmartWifiGuardCard(
                    onOpenWifiSettings = {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    },
                    onCheckAgain = onStartScan
                )
            }
        }

        // 3. LIVE AUTO-REFRESHING TV SCREEN VIEW (shown automatically when connected!)
        if (isConnected) {
            item {
                LiveTvMirrorCard(
                    tvName = uiState.connectedTvName.ifBlank { "Android TV" },
                    frameBytes = uiState.liveMirrorFrameBytes,
                    isPaused = uiState.liveMirrorPaused,
                    updatedAt = uiState.liveMirrorUpdatedAt,
                    errorMessage = uiState.liveMirrorError,
                    onTogglePause = onToggleLiveMirrorPause,
                    onRefreshNow = onRefreshLiveMirror,
                    onTapScreen = onLiveMirrorTap,
                    onSendKey = onSendRemoteKey
                )
            }
            item {
                QuickLaunchTvAppsStrip(
                    title = strings.appsOnYourTv,
                    installedApps = uiState.installedTvApps,
                    appRenames = config.appRenames,
                    onLaunchApp = onLaunchTvApp
                )
            }
            item {
                val enabledCount = uiState.installedTvApps.count { it.isEnabled }
                val disabledCount = uiState.installedTvApps.count { !it.isEnabled }
                CartoonPopCard(borderColor = extended.glowStart.copy(alpha = 0.75f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onOpenToolsTab() }
                        ) {
                            Text("Live App Monitor", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                            Text(
                                "$enabledCount enabled • $disabledCount disabled • Tap to manage",
                                style = MaterialTheme.typography.bodySmall,
                                color = extended.glowStart
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = onStartAllClean,
                            modifier = Modifier.testTag("home_all_clean_button")
                        ) {
                            Icon(Icons.Filled.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("All Clean", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }

        // 4. Hero Connection + Mascot + Health Score Card
        item {
            CartoonPopCard(borderColor = extended.glowStart) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    extended.glowStart.copy(alpha = 0.22f),
                                    extended.glowEnd.copy(alpha = 0.12f),
                                    extended.tertiaryAccent.copy(alpha = 0.10f)
                                )
                            )
                        )
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_mytv_mascot_1796761169040),
                            contentDescription = "My TV Mascot",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(58.dp)
                                .offset(y = floatY.dp)
                                .clip(RoundedCornerShape(16.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            val statusTitle = when (uiState.connectionStatus) {
                                ConnectionStatus.CONNECTED -> uiState.connectedTvName.ifBlank { "TV Connected" }
                                ConnectionStatus.CONNECTING -> "Auto-Connecting..."
                                ConnectionStatus.AWAITING_TV_APPROVAL -> "Tap Allow on TV!"
                                ConnectionStatus.DISCONNECTED -> "Ready to Clean Your TV"
                            }
                            Text(
                                text = statusTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = when (uiState.connectionStatus) {
                                    ConnectionStatus.CONNECTED -> "${uiState.connectedTvIp}:${uiState.connectedTvPort} • ${uiState.selectedBrand.shortName}"
                                    else -> uiState.autoConnectStatus.ifBlank { "${uiState.networkPosture.label}: ${uiState.localWifiIp}" }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            val postureColor = when (uiState.networkPosture) {
                                NetworkPosture.WIFI -> extended.success
                                NetworkPosture.HOTSPOT -> extended.warning
                                NetworkPosture.OFFLINE -> extended.danger
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = postureColor.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, postureColor.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "${uiState.networkPosture.label} • ${uiState.localWifiIp.ifBlank { "No IP" }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = postureColor,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (isConnected) {
                            Surface(
                                shape = CircleShape,
                                color = extended.success.copy(alpha = 0.18f),
                                border = BorderStroke(2.dp, extended.success)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "${uiState.telemetry.healthScore}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = extended.success
                                    )
                                    Text("HEALTH", style = MaterialTheme.typography.labelSmall, color = extended.success)
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = if (uiState.isScanning) onStopScan else onStartScan,
                        modifier = Modifier.weight(1f).testTag("scan_tv_button")
                    ) {
                        if (uiState.isScanning) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            Spacer(Modifier.width(6.dp))
                            Text(strings.scanning)
                        } else {
                            Icon(Icons.Filled.Radar, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.autoScanTv)
                        }
                    }
                    if (isConnected) {
                        OutlinedButton(
                            onClick = onDisconnectTv,
                            modifier = Modifier.testTag("disconnect_tv_button")
                        ) {
                            Icon(Icons.Filled.LinkOff, contentDescription = strings.disconnect, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.disconnect)
                        }
                    } else {
                        FilledTonalButton(
                            onClick = { showWirelessDialog = true },
                            modifier = Modifier.testTag("hero_wireless_pair_button")
                        ) {
                            Icon(Icons.Filled.Pin, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.pairCode)
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Same-Wi-Fi Auto-Connect", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text("Detects & connects your TV automatically", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = config.autoConnectEnabled,
                        onCheckedChange = onToggleAutoConnect,
                        modifier = Modifier.testTag("auto_connect_switch")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-Clean on Connect", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text("Trim caches & silence logs automatically", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = config.autoMaintainOnConnect,
                        onCheckedChange = onToggleAutoMaintain,
                        modifier = Modifier.testTag("auto_maintain_switch")
                    )
                }
            }
        }

        // 5. TidyTV-style 2x3 Quick Action Hub
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(strings.quickControlHub, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickHubTile(
                        title = "Tidy Up",
                        subtitle = "${uiState.enabledRulePackages.size} items ready",
                        icon = Icons.Filled.CleaningServices,
                        accent = extended.glowStart,
                        modifier = Modifier.weight(1f).testTag("hub_tidy_up"),
                        onClick = onOpenCleanTab
                    )
                    QuickHubTile(
                        title = "Live Remote",
                        subtitle = "TV View + D-Pad",
                        icon = Icons.Filled.SettingsRemote,
                        accent = extended.glowEnd,
                        modifier = Modifier.weight(1f).testTag("hub_live_remote"),
                        onClick = onOpenRemoteTab
                    )
                    QuickHubTile(
                        title = "Send Files",
                        subtitle = "APK & Media",
                        icon = Icons.Filled.FolderCopy,
                        accent = extended.tertiaryAccent,
                        modifier = Modifier.weight(1f).testTag("hub_send_files"),
                        onClick = onOpenToolsTab
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickHubTile(
                        title = "29 Launchers",
                        subtitle = "Apple TV & More",
                        icon = Icons.Filled.Palette,
                        accent = extended.glowStart,
                        modifier = Modifier.weight(1f).testTag("hub_home_screen"),
                        onClick = onOpenThemeStudio
                    )
                    QuickHubTile(
                        title = "Check My TV",
                        subtitle = "OTA Bloat Audit",
                        icon = Icons.Filled.FactCheck,
                        accent = extended.warning,
                        modifier = Modifier.weight(1f).testTag("hub_check_tv"),
                        onClick = {
                            onRunQuickOtaAudit()
                            onOpenCleanTab()
                        }
                    )
                    QuickHubTile(
                        title = "TV Mode",
                        subtitle = "60fps Launcher",
                        icon = Icons.Filled.PlayArrow,
                        accent = extended.success,
                        modifier = Modifier.weight(1f).testTag("hub_tv_mode"),
                        onClick = onLaunchTvPreview
                    )
                }
            }
        }

        // 6. Visual 3-Slide TV Onboarding Diagram (when disconnected)
        if (!isConnected) {
            item {
                VisualTvOnboardingCard(
                    brandName = uiState.selectedBrand.shortName,
                    isScanning = uiState.isScanning,
                    onOpenWirelessPairing = { showWirelessDialog = true },
                    onOpenFullGuide = onOpenSetupGuide
                )
            }
        }

        // 7. Gemini AI TV Auto-Pilot Banner Card
        item {
            CartoonPopCard(
                borderColor = extended.glowEnd,
                onClick = onOpenAiAutoPilot,
                modifier = Modifier.testTag("dashboard_ai_autopilot_card")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Brush.linearGradient(listOf(extended.glowEnd, extended.tertiaryAccent))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = "AI Auto-Pilot", tint = Color(0xFF06080F), modifier = Modifier.size(26.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Rescue AI TV & Wi-Fi Auto-Pilot", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                        Text(
                            "5-Model Gemini Engine • Wi-Fi Control, ADB Auto-Heal, CleanYourTV Debloat & 3D Theme Studio",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primary) {
                        Text(
                            "Ask AI",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }

        // 8. Live Hardware Telemetry Card when Connected
        if (isConnected) {
            item {
                val t = uiState.telemetry
                CartoonPopCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.Memory, contentDescription = null, tint = extended.glowStart, modifier = Modifier.size(18.dp))
                            Text("Live TV Hardware Telemetry", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = onRefreshTelemetry, modifier = Modifier.size(34.dp).testTag("refresh_telemetry_button")) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Refresh TV stats", modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        TelemetryChip("Free RAM", "${t.freeRamMb}/${t.totalRamMb}MB", Modifier.weight(1f))
                        TelemetryChip("Wi-Fi", "${t.wifiRssiDbm}dBm ${t.wifiBand}", Modifier.weight(1f))
                        TelemetryChip("Storage", t.storageFreeText, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        TelemetryChip("CPU Temp", if (t.cpuTempC > 0f) "${t.cpuTempC.toInt()}°C" else "Cool", Modifier.weight(1f))
                        TelemetryChip("Android OS", if (t.androidVersion.isNotBlank()) "Android ${t.androidVersion} (SDK ${t.sdkInt})" else "Android TV", Modifier.weight(2f))
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        TelemetryChip("Ad-Block DNS", t.activeDnsMode, Modifier.weight(1f))
                        TelemetryChip("Foreground", t.foregroundActivity.ifBlank { "Unknown" }, Modifier.weight(2f))
                    }
                    if (uiState.healthHistory.size >= 2) {
                        Spacer(Modifier.height(8.dp))
                        Text("Recent Health Snapshots", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(uiState.healthHistory.take(6), key = { it.timestamp + it.freeRamMb }) { snap ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                ) {
                                    Text(
                                        text = "${snap.timestamp} • ${snap.freeRamMb}MB • Score ${snap.healthScore}",
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                    t.lowBatteryAlert?.let { alert ->
                        Spacer(Modifier.height(6.dp))
                        Text(alert, style = MaterialTheme.typography.labelMedium, color = extended.warning, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 9. One-Tap Macro Routines
        item {
            Text("One-Tap TV Macros", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(DebloatCatalog.MACRO_PRESETS, key = { it.id }) { macro ->
                    CartoonPopCard(
                        onClick = { onRunMacro(macro.id) },
                        contentPadding = 12.dp,
                        modifier = Modifier.width(172.dp).testTag("macro_${macro.id}")
                    ) {
                        Text(macro.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                        Spacer(Modifier.height(2.dp))
                        Text(macro.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                    }
                }
            }
        }

        // 10. Discovered TVs on Wi-Fi
        if (uiState.discoveredTvs.isNotEmpty()) {
            item {
                CartoonPopCard {
                    Text("Detected TVs on Wi-Fi (${uiState.discoveredTvs.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    uiState.discoveredTvs.forEach { tv ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onConnectTv(tv.ipAddress, tv.port, tv.name) }
                                .padding(vertical = 8.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Wifi, contentDescription = null, tint = extended.glowStart)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tv.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                Text("${tv.ipAddress}:${tv.port} • ${tv.discoverySource}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            FilledTonalButton(onClick = { onConnectTv(tv.ipAddress, tv.port, tv.name) }) {
                                Text("Connect")
                            }
                        }
                    }
                }
            }
        }

        // 11. Multi-TV Quick Switcher + Reachability Sweep
        if (savedTvs.isNotEmpty()) {
            item {
                CartoonPopCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Multi-TV Quick Switcher (${savedTvs.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        OutlinedButton(
                            onClick = onRunMultiTvCheck,
                            enabled = !uiState.isRunningMultiTvCheck,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("multi_tv_sweep_button")
                        ) {
                            if (uiState.isRunningMultiTvCheck) {
                                CircularProgressIndicator(modifier = Modifier.size(13.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(5.dp))
                                Text("Checking...", style = MaterialTheme.typography.labelSmall)
                            } else {
                                Text("Check All", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    savedTvs.forEach { saved ->
                        val active = isConnected && uiState.connectedTvIp == saved.ipAddress
                        val sweep = uiState.multiTvBatchResults.firstOrNull { it.ipAddress == saved.ipAddress }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Tv, contentDescription = null, tint = if (active) extended.success else MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(saved.friendlyName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${saved.ipAddress}:${saved.port}" + (sweep?.let { " • ${it.summary}" } ?: ""),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = when {
                                        sweep == null -> MaterialTheme.colorScheme.onSurfaceVariant
                                        sweep.reachable -> extended.success
                                        else -> extended.danger
                                    }
                                )
                            }
                            if (active) {
                                Text("Active", style = MaterialTheme.typography.labelMedium, color = extended.success, fontWeight = FontWeight.Bold)
                            } else {
                                FilledTonalButton(onClick = { onConnectTv(saved.ipAddress, saved.port, saved.friendlyName) }) {
                                    Text("Switch")
                                }
                            }
                            IconButton(onClick = { onRemoveSavedTv(saved.ipAddress) }) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove saved TV", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // 12. Manual IP & Wireless Debugging Connect
        item {
            CartoonPopCard {
                Text("Manual IP / Wireless Port Connect", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = manualIp,
                        onValueChange = { manualIp = it },
                        label = { Text("TV IP Address") },
                        placeholder = { Text("192.168.1.42") },
                        singleLine = true,
                        modifier = Modifier.weight(1.7f).testTag("manual_ip_input")
                    )
                    OutlinedTextField(
                        value = manualPort,
                        onValueChange = { manualPort = it.filter(Char::isDigit).take(5) },
                        label = { Text("Port") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.9f).testTag("manual_port_input")
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onConnectTv(manualIp, manualPort.toIntOrNull() ?: 5555, "") },
                        modifier = Modifier.weight(1f).testTag("manual_connect_button")
                    ) {
                        Text("Connect TV")
                    }
                    OutlinedButton(
                        onClick = { showWirelessDialog = true },
                        modifier = Modifier.testTag("manual_wireless_pair_button")
                    ) {
                        Icon(Icons.Filled.Pin, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Pair Code")
                    }
                }
            }
        }

        // 13. Structured Live ADB Activity Console (Filters + Exit Codes + Copy)
        item {
            CartoonPopCard {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { showTerminalLogs = !showTerminalLogs },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Terminal, contentDescription = null, tint = extended.glowStart, modifier = Modifier.size(18.dp))
                        Text("Live ADB Log (${uiState.adbLogs.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (uiState.adbLogs.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    val text = uiState.adbLogs.joinToString("\n") { log ->
                                        val code = log.exitCode?.let { " [exit=$it]" } ?: ""
                                        "[${log.timestamp}]$code ${log.command} -> ${log.output}"
                                    }
                                    clipboard.setText(AnnotatedString(text))
                                },
                                modifier = Modifier.size(34.dp).testTag("dashboard_copy_logs_btn")
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy ADB logs", modifier = Modifier.size(16.dp))
                            }
                            TextButton(onClick = onClearLogs) { Text("Clear") }
                        }
                        TextButton(onClick = { showTerminalLogs = !showTerminalLogs }) {
                            Text(if (showTerminalLogs) "Hide" else "Show")
                        }
                    }
                }
                AnimatedVisibility(visible = showTerminalLogs) {
                    val displayedLogs = uiState.adbLogs.filter { log ->
                        when (logFilterMode) {
                            "ERRORS" -> log.isError || (log.exitCode != null && log.exitCode != 0)
                            "AUTOFIX" -> log.isAutoFix
                            else -> true
                        }
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("ALL" to "All", "ERRORS" to "Errors", "AUTOFIX" to "Auto-Fix").forEach { (id, label) ->
                                FilterChip(
                                    selected = logFilterMode == id,
                                    onClick = { logFilterMode = id },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF070B12))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (displayedLogs.isEmpty()) {
                                Text("No matching ADB logs yet.", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.bodySmall, color = Color(0xFF8CA0BC))
                            } else {
                                displayedLogs.take(20).forEach { log ->
                                    val codeTag = log.exitCode?.let { " [exit=$it]" } ?: ""
                                    val color = when {
                                        log.isAutoFix -> Color(0xFFE7C77E)
                                        log.isError || (log.exitCode != null && log.exitCode != 0) -> extended.danger
                                        else -> extended.success
                                    }
                                    Text(
                                        text = "[${log.timestamp}]$codeTag ${log.command} → ${log.output}",
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = color,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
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

@Composable
private fun QuickHubTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(19.dp))
            }
            Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun TelemetryChip(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
