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
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.UsbOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.catalog.DebloatCatalog
import com.example.data.local.PendingRestoreTaskEntity
import com.example.data.local.RestoreSnapshotEntity
import com.example.data.model.DebloatCategory
import com.example.data.model.DebloatPackageRule
import com.example.data.model.TvBrand
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMyTvColors
import com.example.viewmodel.MainUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DebloatScreen(
    uiState: MainUiState,
    snapshots: List<RestoreSnapshotEntity>,
    pendingTasks: List<PendingRestoreTaskEntity>,
    onSelectBrand: (TvBrand) -> Unit,
    onToggleCategory: (DebloatCategory, Boolean) -> Unit,
    onToggleRule: (DebloatPackageRule) -> Unit,
    onRunOptimize: () -> Unit,
    onDismissWifiTrap: () -> Unit,
    onConfirmSkipWifiTrap: () -> Unit,
    onConfirmIncludeWifiTrap: () -> Unit,
    onRunOtaAudit: () -> Unit,
    onUndoRestore: (RestoreSnapshotEntity) -> Unit,
    onDisableUsbDebugging: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = LocalMyTvColors.current
    val brandRules = remember(uiState.selectedBrand) {
        DebloatCatalog.rulesForBrand(uiState.selectedBrand)
    }
    val selectedRules = remember(brandRules, uiState.enabledRulePackages) {
        brandRules.filter { it.packageName in uiState.enabledRulePackages }
    }
    val estimatedRam = remember(selectedRules) { selectedRules.sumOf { it.estimatedRamMb } }
    var expandedCategoryId by rememberSaveable { mutableStateOf<String?>(DebloatCategory.SPONSORED_ADS.id) }
    val dateFormat = remember { SimpleDateFormat("MMM d, HH:mm", Locale.US) }

    if (uiState.wifiTrapWarningVisible) {
        AlertDialog(
            onDismissRequest = onDismissWifiTrap,
            icon = { Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = extended.warning) },
            title = { Text("Wi-Fi Setup Trap Detected") },
            text = {
                Text(
                    "Google TV's Setup Wizard currently owns your TV's saved Wi-Fi credentials. " +
                        "Disabling it before re-saving your Wi-Fi password in TV Settings can cause the TV to disconnect.\n\n" +
                        "We recommend skipping Setup Wizard now, or re-saving Wi-Fi in Settings first."
                )
            },
            confirmButton = {
                Button(onClick = onConfirmSkipWifiTrap) {
                    Text("Skip Setup Wizard (Safe)")
                }
            },
            dismissButton = {
                TextButton(onClick = onConfirmIncludeWifiTrap) {
                    Text("Already Re-Saved Wi-Fi")
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Brand Profile Selector (Google TV, Sony, TCL first)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(
                    title = "TV Brand Profile",
                    trailingText = "Non-destructive pm disable-user"
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(TvBrand.entries, key = { it.id }) { brand ->
                        FilterChip(
                            selected = uiState.selectedBrand == brand,
                            onClick = { onSelectBrand(brand) },
                            label = {
                                Text(
                                    text = if (brand.isPriority) "${brand.shortName} ★" else brand.shortName,
                                    maxLines = 1
                                )
                            },
                            modifier = Modifier.testTag("brand_chip_${brand.id}")
                        )
                    }
                }
            }
        }

        // 2. Anti-Brick Shield & Live Metrics Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, extended.success.copy(alpha = 0.4f)),
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(extended.success.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Security, contentDescription = null, tint = extended.success)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Anti-Brick Shield Active", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Locks Settings, Play Store, GMS, SystemUI, HDMI inputs, Bluetooth & Wi-Fi providers.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricPill(
                            label = "Selected",
                            value = "${selectedRules.size} pkgs",
                            modifier = Modifier.weight(1f)
                        )
                        MetricPill(
                            label = "Est. RAM Freed",
                            value = "~${estimatedRam} MB",
                            modifier = Modifier.weight(1f)
                        )
                        MetricPill(
                            label = "Restore Points",
                            value = "${snapshots.size}",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (uiState.isBusy) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            LinearProgressIndicator(
                                progress = { uiState.busyProgress.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                            Text(
                                text = uiState.busyMessage,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onRunOptimize,
                            enabled = !uiState.isBusy,
                            modifier = Modifier
                                .weight(1.3f)
                                .height(48.dp)
                                .testTag("optimize_tv_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Backup & Optimize")
                        }
                        OutlinedButton(
                            onClick = onRunOtaAudit,
                            enabled = !uiState.isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("check_my_tv_audit_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(Icons.Filled.HealthAndSafety, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Check My TV", maxLines = 1)
                        }
                    }
                }
            }
        }

        // 3. Post-Update "Check My TV" Audit Results
        if (uiState.hasRunAudit) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        1.dp,
                        if (uiState.auditFindings.isEmpty()) extended.success.copy(alpha = 0.5f)
                        else extended.warning.copy(alpha = 0.6f)
                    ),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (uiState.auditFindings.isEmpty()) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = if (uiState.auditFindings.isEmpty()) extended.success else extended.warning
                            )
                            Text(
                                text = if (uiState.auditFindings.isEmpty()) {
                                    "Post-OTA Audit Clean"
                                } else {
                                    "OTA Audit Found ${uiState.auditFindings.size} Item(s)"
                                },
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        uiState.auditFindings.forEach { finding ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = "${finding.displayName} • ${finding.severity}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = finding.reason,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Categorized Debloat Toggle Groups
        item {
            SectionHeader(
                title = "${uiState.selectedBrand.shortName} Optimization Groups",
                trailingText = "Tap group to inspect"
            )
        }
        items(DebloatCategory.entries, key = { it.id }) { category ->
            val rulesInCat = brandRules.filter { it.category == category }
            if (rulesInCat.isNotEmpty()) {
                val activeCount = rulesInCat.count { it.packageName in uiState.enabledRulePackages }
                val isExpanded = expandedCategoryId == category.id

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, extended.cardBorder),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    expandedCategoryId = if (isExpanded) null else category.id
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = category.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${activeCount}/${rulesInCat.size} selected • ${category.subtitle}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Switch(
                                checked = activeCount == rulesInCat.size,
                                onCheckedChange = { checked -> onToggleCategory(category, checked) },
                                modifier = Modifier.testTag("category_switch_${category.id}")
                            )
                            Icon(
                                imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = "Toggle package list",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        AnimatedVisibility(visible = isExpanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.5f))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rulesInCat.forEach { rule ->
                                    val checked = rule.packageName in uiState.enabledRulePackages
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { onToggleRule(rule) }
                                            .padding(horizontal = 6.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Checkbox(
                                            checked = checked,
                                            onCheckedChange = { onToggleRule(rule) }
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = rule.displayName,
                                                    style = MaterialTheme.typography.titleSmall
                                                )
                                                if (rule.isWifiSetupTrap) {
                                                    Text(
                                                        text = "WI-FI GUARD",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = extended.warning,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "${rule.packageName} • ~${rule.estimatedRamMb} MB",
                                                fontFamily = JetBrainsMonoFamily,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = rule.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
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

        // 5. Restore Points & One-Tap "Undo Everything"
        item {
            SectionHeader(
                title = "Pre-Flight Backups & Undo",
                trailingText = if (pendingTasks.isNotEmpty()) "${pendingTasks.size} queued" else "Resumable"
            )
        }
        if (snapshots.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, extended.cardBorder),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Every optimization automatically captures a full JSON snapshot of enabled packages and TV settings here so you can Undo Everything in one tap.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(snapshots, key = { it.id }) { snapshot ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, extended.cardBorder),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Snapshot #${snapshot.id} • ${snapshot.tvName}",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "${dateFormat.format(Date(snapshot.createdAt))} • ${snapshot.tvIp}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = { onUndoRestore(snapshot) },
                            enabled = !uiState.isBusy,
                            modifier = Modifier.testTag("undo_restore_button_${snapshot.id}")
                        ) {
                            Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Undo All")
                        }
                    }
                }
            }
        }

        // 6. USB Port Power Warning + One-Tap Disable USB Debugging
        if (uiState.showUsbPowerWarning) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, extended.warning.copy(alpha = 0.5f)),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.UsbOff, contentDescription = null, tint = extended.warning)
                            Text("USB Port Power Tip", style = MaterialTheme.typography.titleSmall)
                        }
                        Text(
                            text = "On some Sony, TCL, and Android TV boards, leaving USB Debugging enabled may cut power to external USB drives or DACs. Tap below once you finish setup.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = onDisableUsbDebugging,
                            modifier = Modifier.testTag("disable_usb_debugging_button")
                        ) {
                            Text("Turn Off TV USB Debugging")
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun MetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
    }
}
