package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Input
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.addons.AddonCategory
import com.example.addons.AddonModule
import com.example.addons.AddonRegistry
import com.example.data.model.ThemeAndLauncherConfig
import com.example.ui.theme.LocalMyTvColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddonsHubCard(
    config: ThemeAndLauncherConfig,
    isTvConnected: Boolean,
    onToggleDynamicAppGlow: (Boolean) -> Unit,
    onToggleAddon: (addonId: String, enabled: Boolean) -> Unit,
    onRunAddonQuickAction: (addonId: String) -> Unit
) {
    val extended = LocalMyTvColors.current
    val allModules = remember { AddonRegistry.all() }
    var selectedCategoryName by rememberSaveable { mutableStateOf("ALL") }

    val filteredModules = remember(allModules, selectedCategoryName) {
        if (selectedCategoryName == "ALL") allModules
        else allModules.filter { it.category.name == selectedCategoryName }
    }

    CartoonPopCard(borderColor = extended.glowEnd) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Filled.Extension,
                    contentDescription = null,
                    tint = extended.glowEnd,
                    modifier = Modifier.size(24.dp)
                )
                Column {
                    Text(
                        text = "TV Settings & Modular Add-Ons Hub",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Toggle Glass TV modules live — syncs instantly to your TV launcher",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = extended.glowEnd.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, extended.glowEnd.copy(alpha = 0.45f))
            ) {
                Text(
                    text = "${config.enabledAddonIds.size}/${allModules.size} ON",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = extended.glowEnd,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Dynamic App-Reactive Glow quick setting
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, extended.glowStart.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = extended.glowStart,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "Dynamic App-Color Ambient Glow",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Shifts TV backdrop glow smoothly to focused app color",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Switch(
                    checked = config.dynamicAppGlowEnabled,
                    onCheckedChange = onToggleDynamicAppGlow,
                    modifier = Modifier.testTag("addons_dynamic_glow_switch")
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Category Filter Chips
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            FilterChip(
                selected = selectedCategoryName == "ALL",
                onClick = { selectedCategoryName = "ALL" },
                label = { Text("All (${allModules.size})", style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.testTag("addons_filter_all")
            )
            AddonCategory.entries.forEach { cat ->
                FilterChip(
                    selected = selectedCategoryName == cat.name,
                    onClick = { selectedCategoryName = cat.name },
                    label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("addons_filter_${cat.name.lowercase()}")
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            filteredModules.forEachIndexed { idx, addon ->
                val enabled = addon.id in config.enabledAddonIds
                AddonModuleRow(
                    addon = addon,
                    enabled = enabled,
                    isTvConnected = isTvConnected,
                    onToggle = { onToggleAddon(addon.id, it) },
                    onQuickAction = { onRunAddonQuickAction(addon.id) }
                )
                if (idx < filteredModules.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                }
            }
        }
    }
}

@Composable
private fun AddonModuleRow(
    addon: AddonModule,
    enabled: Boolean,
    isTvConnected: Boolean,
    onToggle: (Boolean) -> Unit,
    onQuickAction: () -> Unit
) {
    val extended = LocalMyTvColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .testTag("addon_row_${addon.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (enabled) extended.glowStart.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.size(38.dp)
        ) {
            Icon(
                imageVector = iconForAddon(addon.id),
                contentDescription = addon.title,
                tint = if (enabled) extended.glowStart else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(8.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = addon.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (enabled) extended.success.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = addon.badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (enabled) extended.success else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
            }
            Text(
                text = addon.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (addon.quickActionLabel != null && enabled) {
                Spacer(Modifier.height(4.dp))
                FilledTonalButton(
                    onClick = onQuickAction,
                    enabled = isTvConnected || !addon.requiresAdb,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    modifier = Modifier
                        .height(30.dp)
                        .testTag("addon_action_${addon.id}")
                ) {
                    Text(
                        text = if (addon.requiresAdb && !isTvConnected) "${addon.quickActionLabel} (Connect TV)" else addon.quickActionLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Switch(
            checked = enabled,
            onCheckedChange = onToggle,
            modifier = Modifier.testTag("addon_switch_${addon.id}")
        )
    }
}

private fun iconForAddon(addonId: String): ImageVector = when (addonId) {
    AddonRegistry.ID_ADGUARD_DNS -> Icons.Filled.Dns
    AddonRegistry.ID_RAM_CACHE_CLEANER -> Icons.Filled.CleaningServices
    AddonRegistry.ID_QUICK_INPUTS -> Icons.Filled.Input
    AddonRegistry.ID_PHOTO_SCREENSAVER -> Icons.Filled.PhotoLibrary
    AddonRegistry.ID_APP_SHORTCUTS_DOCK -> Icons.Filled.ViewCarousel
    AddonRegistry.ID_WALLPAPER_THEME_PACK -> Icons.Filled.Palette
    AddonRegistry.ID_ADB_REMOTE_TEXT -> Icons.Filled.Keyboard
    else -> Icons.Filled.Extension
}
