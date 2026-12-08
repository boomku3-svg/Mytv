package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.catalog.DebloatCatalog
import com.example.data.local.SavedTvEntity
import com.example.data.model.ThemeAndLauncherConfig
import com.example.ui.components.CartoonPopCard
import com.example.ui.components.rememberFloatOffsetDp
import com.example.ui.theme.LocalMyTvColors
import com.example.ui.theme.JetBrainsMonoFamily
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
    onDisconnectTv: () -> Unit,
    onRemoveSavedTv: (ip: String) -> Unit,
    onToggleAutoConnect: (Boolean) -> Unit,
    onToggleAutoMaintain: (Boolean) -> Unit,
    onRunMacro: (String) -> Unit,
    onRefreshTelemetry: () -> Unit,
    onOpenAiAutoPilot: () -> Unit,
    onOpenSetupGuide: () -> Unit,
    onOpenThemeStudio: () -> Unit,
    onLaunchTvPreview: () -> Unit,
    onClearLogs: () -> Unit
) {
    val extended = LocalMyTvColors.current
    var manualIp by rememberSaveable { mutableStateOf("") }
    var manualPort by rememberSaveable { mutableStateOf("5555") }
    var showTerminalLogs by rememberSaveable { mutableStateOf(false) }
    val floatY = rememberFloatOffsetDp(amplitudeDp = 3.5f, durationMs = 1700)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Connection + TV Health Score Card
        item {
            CartoonPopCard(borderColor = extended.glowStart) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    extended.glowStart.copy(alpha = 0.24f),
                                    extended.glowEnd.copy(alpha = 0.14f),
                                    extended.tertiaryAccent.copy(alpha = 0.12f)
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
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .offset(y = floatY.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    Brush.linearGradient(listOf(extended.glowStart, extended.glowEnd))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Tv,
                                contentDescription = "My TV Status",
                                tint = Color(0xFF06080F),
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            val statusTitle = when (uiState.connectionStatus) {
                                ConnectionStatus.CONNECTED -> uiState.connectedTvName.ifBlank { "TV Connected" }
                                ConnectionStatus.CONNECTING -> "Auto-Connecting..."
                                ConnectionStatus.AWAITING_TV_APPROVAL -> "Tap Allow on TV!"
                                ConnectionStatus.DISCONNECTED -> "Ready to Connect TV"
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
                                    else -> uiState.autoConnectStatus.ifBlank { "Wi-Fi: ${uiState.localWifiIp}" }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (uiState.connectionStatus == ConnectionStatus.CONNECTED) {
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
                            Text("Scanning...")
                        } else {
                            Icon(Icons.Filled.Radar, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Auto-Scan TV")
                        }
                    }
                    if (uiState.connectionStatus == ConnectionStatus.CONNECTED) {
                        OutlinedButton(
                            onClick = onDisconnectTv,
                            modifier = Modifier.testTag("disconnect_tv_button")
                        ) {
                            Icon(Icons.Filled.LinkOff, contentDescription = "Disconnect TV", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Disconnect")
                        }
                    } else {
                        FilledTonalButton(
                            onClick = onOpenSetupGuide,
                            modifier = Modifier.testTag("open_setup_guide_button")
                        ) {
                            Icon(Icons.Filled.HelpOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("TV Setup")
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Same-Wi-Fi Auto-Connect & Auto-Maintain Switches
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

        // Gemini AI TV Auto-Pilot Banner Card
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
                        Text("AI TV Auto-Pilot", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                        Text(
                            "Tell AI: \"Install Aurora wallpaper on my TV\" or \"Clean ads & turn on AdGuard DNS\"",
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

        // Live Hardware Telemetry Card when Connected
        if (uiState.connectionStatus == ConnectionStatus.CONNECTED) {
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
                        TelemetryChip("Ad-Block DNS", t.activeDnsMode, Modifier.weight(2f))
                    }
                    t.lowBatteryAlert?.let { alert ->
                        Spacer(Modifier.height(6.dp))
                        Text(alert, style = MaterialTheme.typography.labelMedium, color = extended.warning, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // One-Tap Macro Routines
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

        // Discovered & Saved TVs (Multi-TV Quick Switcher)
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

        if (savedTvs.isNotEmpty()) {
            item {
                CartoonPopCard {
                    Text("Multi-TV Quick Switcher", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    savedTvs.forEach { saved ->
                        val active = uiState.connectionStatus == ConnectionStatus.CONNECTED && uiState.connectedTvIp == saved.ipAddress
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Tv, contentDescription = null, tint = if (active) extended.success else MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(saved.friendlyName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                Text("${saved.ipAddress}:${saved.port}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

        // Manual IP Connection Card
        item {
            CartoonPopCard {
                Text("Manual IP Connect", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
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
                    OutlinedButton(onClick = onLaunchTvPreview, modifier = Modifier.testTag("preview_tv_launcher_button")) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("TV Mode")
                    }
                    OutlinedButton(onClick = onOpenThemeStudio, modifier = Modifier.testTag("open_theme_studio_button")) {
                        Icon(Icons.Filled.Palette, contentDescription = "Themes", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Live ADB Activity Console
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
                    Row {
                        if (uiState.adbLogs.isNotEmpty()) {
                            TextButton(onClick = onClearLogs) { Text("Clear") }
                        }
                        TextButton(onClick = { showTerminalLogs = !showTerminalLogs }) {
                            Text(if (showTerminalLogs) "Hide" else "Show")
                        }
                    }
                }
                AnimatedVisibility(visible = showTerminalLogs) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF070B12))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (uiState.adbLogs.isEmpty()) {
                            Text("No ADB commands yet.", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.bodySmall, color = Color(0xFF8CA0BC))
                        } else {
                            uiState.adbLogs.take(12).forEach { log ->
                                Text(
                                    text = "[${log.timestamp}] ${log.command} → ${log.output}",
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (log.isError) extended.danger else extended.success,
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
