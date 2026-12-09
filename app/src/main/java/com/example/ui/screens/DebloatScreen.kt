package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.catalog.DebloatCatalog
import com.example.data.local.PendingRestoreTaskEntity
import com.example.data.local.RestoreSnapshotEntity
import com.example.data.model.DebloatCategory
import com.example.data.model.DebloatPackageRule
import com.example.data.model.RiskLevel
import com.example.data.model.TvBrand
import com.example.ui.components.BoostScorecardCard
import com.example.ui.components.CartoonPopCard
import com.example.ui.components.UndoAndBoostHistoryCard
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalMyTvColors
import com.example.viewmodel.MainUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DebloatScreen(
    uiState: MainUiState,
    snapshots: List<RestoreSnapshotEntity>,
    pendingTasks: List<PendingRestoreTaskEntity>,
    onSelectBrand: (TvBrand) -> Unit,
    onToggleCategory: (DebloatCategory, Boolean) -> Unit,
    onToggleRule: (DebloatPackageRule) -> Unit,
    onRunOptimize: () -> Unit,
    onRunQuickBoost: () -> Unit,
    onRestoreAnimations: () -> Unit,
    onDismissWifiTrap: () -> Unit,
    onConfirmSkipWifiTrap: () -> Unit,
    onConfirmIncludeWifiTrap: () -> Unit,
    onRunOtaAudit: () -> Unit,
    onUndoRestore: (RestoreSnapshotEntity) -> Unit,
    onExportProfileJson: (Uri) -> Unit,
    onImportProfileJson: (Uri) -> Unit,
    onDisableUsbDebugging: () -> Unit,
    onDeepTrimCache: () -> Unit,
    onCleanOrphanApks: () -> Unit,
    onKillRetailDemo: () -> Unit,
    onSetAppsOnlyMode: (Boolean) -> Unit,
    onSilenceDropboxLogs: () -> Unit,
    onBlockWakelocks: () -> Unit,
    onSetAnimationSpeed: (Float) -> Unit,
    onSetDisplayDpi: (Int?) -> Unit,
    onSetOverscan: (Int) -> Unit,
    onSetSleepTimer: (Int) -> Unit,
    onSetBgProcessLimit: (Int) -> Unit,
    onAutoDetectBrand: () -> Unit = {},
    onRunDnsBenchmark: () -> Unit = {},
    onAnalyzeTopStorage: () -> Unit = {}
) {
    val extended = LocalMyTvColors.current
    val strings = LocalAppStrings.current
    val brandRules = remember(uiState.selectedBrand) { DebloatCatalog.rulesForBrand(uiState.selectedBrand) }
    val selectedRules = remember(brandRules, uiState.enabledRulePackages) {
        brandRules.filter { it.packageName in uiState.enabledRulePackages }
    }
    val estRamMb = remember(selectedRules) { selectedRules.sumOf { it.estimatedRamMb } }
    var expandedCategory by rememberSaveable { mutableStateOf<String?>(null) }
    var cleanSegment by rememberSaveable { mutableStateOf("Suggested") } // Suggested | Off | All
    var showProTuners by rememberSaveable { mutableStateOf(false) }
    var appsOnlyChecked by rememberSaveable { mutableStateOf(false) }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportProfileJson(uri)
    }
    val importJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportProfileJson(uri)
    }

    if (uiState.wifiTrapWarningVisible) {
        AlertDialog(
            onDismissRequest = onDismissWifiTrap,
            icon = { Icon(Icons.Filled.Warning, contentDescription = null, tint = extended.warning) },
            title = { Text("Wi-Fi Credential Trap Guard") },
            text = {
                Text("Google TV Setup Wizard may own saved Wi-Fi credentials. Re-save Wi-Fi in TV Settings first or skip Setup Wizard safely.")
            },
            confirmButton = {
                Button(onClick = onConfirmSkipWifiTrap) { Text("Skip Setup Wizard (Safe)") }
            },
            dismissButton = {
                TextButton(onClick = onConfirmIncludeWifiTrap) { Text("Include Anyway") }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 0. Measured Before -> After TV Boost Scorecard (TVCleanzer style)
        item {
            BoostScorecardCard(
                latestBoost = uiState.latestBoostSession,
                telemetry = uiState.telemetry,
                isBusy = uiState.isBusy,
                onRunQuickBoost = onRunQuickBoost,
                onRestoreAnimations = onRestoreAnimations
            )
        }

        // 1. Celebratory Mascot Scorecard after cleaning
        uiState.lastDebloatSummary?.let { summary ->
            item {
                CartoonPopCard(borderColor = extended.success) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_mytv_mascot_1796761169040),
                            contentDescription = "Happy My TV Mascot",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(60.dp).clip(RoundedCornerShape(16.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Your TV is clean!", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = extended.success)
                            Text(
                                "${summary.disabledCount} bloat apps off • ~${summary.ramFreedMb} MB RAM freed • Backup #${summary.snapshotId} saved",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // 2. CleanYourTV-Style Step 2 Summary Card ("We found X things to switch off" -> "Make it clean")
        item {
            CartoonPopCard(borderColor = extended.glowStart) {
                Text(
                    text = "Step 2 • Analyse (${uiState.selectedBrand.shortName})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = extended.glowStart
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "We found ${selectedRules.size} things to switch off",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Est. +$estRamMb MB RAM freed • Pre-flight backup created automatically",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))

                val summaryRows = listOf(
                    "Adverts" to "off",
                    "Tracking" to "off",
                    "Apps nobody asked for" to "off",
                    "Brand extras" to "off",
                    "Your apps" to "stay"
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    summaryRows.forEach { (label, status) ->
                        val isStay = status == "stay"
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = status,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isStay) MaterialTheme.colorScheme.onSurfaceVariant else extended.glowStart
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onRunOptimize,
                        enabled = !uiState.isBusy,
                        modifier = Modifier.weight(1.3f).height(48.dp).testTag("run_safe_debloat_button")
                    ) {
                        Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.makeItClean, fontWeight = FontWeight.ExtraBold)
                    }
                    FilledTonalButton(
                        onClick = onRunOtaAudit,
                        enabled = !uiState.isBusy,
                        modifier = Modifier.weight(0.9f).height(48.dp).testTag("run_ota_audit_button")
                    ) {
                        Icon(Icons.Filled.HealthAndSafety, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.checkTv)
                    }
                }
            }
        }

        // Busy Progress Bar
        if (uiState.isBusy) {
            item {
                CartoonPopCard(borderColor = extended.glowStart) {
                    Text(uiState.busyMessage, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { uiState.busyProgress.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp))
                    )
                }
            }
        }

        // 3. 12-Brand Smart Selector + Auto-Detect + Shareable JSON Export / Import
        item {
            CartoonPopCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Security, contentDescription = null, tint = extended.success)
                        Text("12-Brand Profile & JSON Share", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                    }
                    FilledTonalButton(
                        onClick = onAutoDetectBrand,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("Auto-Detect Brand", style = MaterialTheme.typography.labelSmall)
                    }
                }
                Text(
                    "Hardcoded Anti-Brick Shield locks Settings, SystemUI, Play Store, Bluetooth & Wi-Fi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TvBrand.entries, key = { it.id }) { brand ->
                        FilterChip(
                            selected = uiState.selectedBrand == brand,
                            onClick = { onSelectBrand(brand) },
                            label = { Text(brand.shortName) },
                            modifier = Modifier.testTag("brand_chip_${brand.id}")
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { exportJsonLauncher.launch("mytv_${uiState.selectedBrand.id}_debloat.json") },
                        modifier = Modifier.weight(1f).testTag("export_debloat_json_button")
                    ) {
                        Icon(Icons.Filled.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Export JSON")
                    }
                    OutlinedButton(
                        onClick = { importJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                        modifier = Modifier.weight(1f).testTag("import_debloat_json_button")
                    ) {
                        Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Import JSON")
                    }
                }
            }
        }

        // 3.5 DNS Ping Benchmark & App Storage Analyzer
        item {
            CartoonPopCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Ad-Block DNS Ping Benchmark & Storage", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                        Text("Measure live DNS ping on TV and scan largest app storage folders", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilledTonalButton(
                        onClick = onRunDnsBenchmark,
                        enabled = !uiState.isRunningDnsBenchmark,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (uiState.isRunningDnsBenchmark) "Pinging DNS..." else "Benchmark DNS")
                    }
                    OutlinedButton(
                        onClick = onAnalyzeTopStorage,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Analyze Storage")
                    }
                }
                if (uiState.dnsBenchmarkResults.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        uiState.dnsBenchmarkResults.forEachIndexed { idx, res ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${if (idx == 0) "🏆 " else "• "}${res.providerName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (idx == 0) FontWeight.ExtraBold else FontWeight.Normal
                                )
                                Text(
                                    text = if (res.reachable) "${res.latencyMs} ms" else "Timeout",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (idx == 0) extended.success else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                if (uiState.topStorageApps.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text("Top TV App Data Consumers:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    uiState.topStorageApps.take(6).forEach { (pkg, size) ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(pkg, style = MaterialTheme.typography.bodySmall)
                            Text(size, style = MaterialTheme.typography.labelSmall, color = extended.glowStart)
                        }
                    }
                }
            }
        }

        // 4. Deep Clean & Speed Tuner Deck
        item {
            CartoonPopCard {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { showProTuners = !showProTuners },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Tune, contentDescription = null, tint = extended.glowEnd)
                        Text("Deep Clean & Speed Tuners", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                    }
                    Icon(if (showProTuners) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, contentDescription = "Toggle tuners")
                }
                AnimatedVisibility(visible = showProTuners) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 10.dp)) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(onClick = onDeepTrimCache, modifier = Modifier.testTag("btn_deep_cache")) { Text("Deep Cache 999G") }
                            FilledTonalButton(onClick = onCleanOrphanApks, modifier = Modifier.testTag("btn_orphan_apks")) { Text("Clean Orphan APKs") }
                            FilledTonalButton(onClick = onKillRetailDemo, modifier = Modifier.testTag("btn_kill_demo")) { Text("Kill Retail Demo") }
                            FilledTonalButton(onClick = onSilenceDropboxLogs, modifier = Modifier.testTag("btn_silence_logs")) { Text("Silence Crash Logs") }
                            FilledTonalButton(onClick = onBlockWakelocks, modifier = Modifier.testTag("btn_block_wakelocks")) { Text("Block Wakelocks") }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Google TV Apps-Only Mode", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Text("Hides movie/show ads on stock Google TV", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = appsOnlyChecked,
                                onCheckedChange = {
                                    appsOnlyChecked = it
                                    onSetAppsOnlyMode(it)
                                },
                                modifier = Modifier.testTag("switch_apps_only")
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.Speed, contentDescription = null, tint = extended.glowStart, modifier = Modifier.size(16.dp))
                            Text("Animation Speed", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0.0f to "0x Instant", 0.25f to "0.25x Turbo", 0.5f to "0.5x Fast", 1.0f to "1.0x Normal").forEach { (scale, label) ->
                                OutlinedButton(onClick = { onSetAnimationSpeed(scale) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                                    Text(label, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }

                        Text("Display DPI & Overscan Calibration", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(240 to "240 DPI Sharp", 280 to "280 DPI", 320 to "320 DPI Stock", null to "Reset DPI").forEach { (dpi, label) ->
                                OutlinedButton(onClick = { onSetDisplayDpi(dpi) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                                    Text(label, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            OutlinedButton(onClick = { onSetOverscan(24) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) { Text("Overscan 24px") }
                            OutlinedButton(onClick = { onSetOverscan(0) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) { Text("Reset Overscan") }
                        }

                        Text("Sleep Timer & RAM Background Cap", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = { onSetSleepTimer(0) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) { Text("Keep Awake") }
                            OutlinedButton(onClick = { onSetSleepTimer(30) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) { Text("Sleep 30m") }
                            OutlinedButton(onClick = { onSetSleepTimer(60) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) { Text("Sleep 1h") }
                            OutlinedButton(onClick = { onSetBgProcessLimit(2) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) { Text("Cap 2 BG Apps") }
                            OutlinedButton(onClick = { onSetBgProcessLimit(4) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) { Text("Cap 4 BG Apps") }
                        }
                    }
                }
            }
        }

        // 4.5 ClearTV-Style Segmented Clean Filter (Suggested | Off | All)
        item {
            val disabledSet = remember(uiState.installedTvApps) {
                uiState.installedTvApps.filter { !it.isEnabled }.map { it.packageName }.toSet()
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf("Suggested", "Off (${disabledSet.size})", "All").forEach { seg ->
                    val segKey = seg.substringBefore(" ")
                    FilterChip(
                        selected = cleanSegment == segKey,
                        onClick = { cleanSegment = segKey },
                        label = { Text(seg, maxLines = 1, fontWeight = if (cleanSegment == segKey) FontWeight.ExtraBold else FontWeight.Medium) },
                        modifier = Modifier.weight(1f).testTag("clean_segment_${segKey.lowercase()}")
                    )
                }
            }
        }

        // 5. Risk-Coded Debloat Categories (Filtered by Suggested | Off | All)
        items(DebloatCategory.entries, key = { it.id }) { category ->
            val disabledSet = remember(uiState.installedTvApps) {
                uiState.installedTvApps.filter { !it.isEnabled }.map { it.packageName }.toSet()
            }
            val rules = remember(brandRules, category, cleanSegment, disabledSet) {
                val base = brandRules.filter { it.category == category }
                when (cleanSegment) {
                    "Suggested" -> base.filter { it.category.defaultEnabled || it.riskLevel == RiskLevel.SAFE_GREEN }
                    "Off" -> base.filter { it.packageName in disabledSet }
                    else -> base
                }
            }
            if (rules.isNotEmpty()) {
                val selectedCount = rules.count { it.packageName in uiState.enabledRulePackages }
                val isExpanded = expandedCategory == category.id
                CartoonPopCard {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { expandedCategory = if (isExpanded) null else category.id },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(category.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("$selectedCount/${rules.size} selected • ${category.subtitle}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = selectedCount == rules.size,
                            onCheckedChange = { onToggleCategory(category, it) }
                        )
                    }
                    AnimatedVisibility(visible = isExpanded) {
                        Column(modifier = Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            rules.forEach { rule ->
                                val riskColor = when (rule.riskLevel) {
                                    RiskLevel.SAFE_GREEN -> extended.success
                                    RiskLevel.OPTIONAL_YELLOW -> extended.warning
                                    RiskLevel.CRITICAL_RED -> extended.danger
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable { onToggleRule(rule) },
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = rule.packageName in uiState.enabledRulePackages,
                                        onCheckedChange = { onToggleRule(rule) }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(rule.displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = riskColor.copy(alpha = 0.16f),
                                                border = BorderStroke(1.dp, riskColor)
                                            ) {
                                                Text(
                                                    rule.riskLevel.label,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = riskColor
                                                )
                                            }
                                        }
                                        Text("${rule.packageName} • ~${rule.estimatedRamMb}MB", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. OTA Audit Findings
        if (uiState.hasRunAudit) {
            item {
                CartoonPopCard(borderColor = if (uiState.auditFindings.isEmpty()) extended.success else extended.warning) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = if (uiState.auditFindings.isEmpty()) extended.success else extended.warning)
                        Text(
                            if (uiState.auditFindings.isEmpty()) "TV OTA Audit Passed!" else "Audit Findings (${uiState.auditFindings.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    uiState.auditFindings.take(6).forEach { finding ->
                        Spacer(Modifier.height(6.dp))
                        Text("• ${finding.displayName} (${finding.severity})", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Text("  ${finding.reason}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // 7. History, One-Tap Undo Everything & Restore Animations
        if (snapshots.isNotEmpty() || uiState.boostHistory.isNotEmpty() || pendingTasks.isNotEmpty()) {
            item {
                UndoAndBoostHistoryCard(
                    snapshots = snapshots,
                    boostHistory = uiState.boostHistory,
                    onUndoRestore = onUndoRestore,
                    onRestoreAnimations = onRestoreAnimations
                )
            }
        }

        if (uiState.showUsbPowerWarning) {
            item {
                CartoonPopCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Restore TV USB Port Power", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text("Done cleaning? Turn off ADB debugging to restore shared USB drive power.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = onDisableUsbDebugging) { Text("Turn Off ADB") }
                    }
                }
            }
        }
    }
}
