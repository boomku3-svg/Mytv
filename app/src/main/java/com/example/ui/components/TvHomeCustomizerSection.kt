package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Slider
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BootTarget
import com.example.data.model.InstalledTvApp
import com.example.data.model.ThemeAndLauncherConfig
import com.example.data.model.TvAppSortOrder
import com.example.ui.theme.LocalMyTvColors
import com.example.viewmodel.MainUiState
import kotlin.math.roundToInt

/**
 * ClearTV-inspired "Customize the TV's home screen" suite:
 * Info on screen, Organize apps (Sort/Pin/Hide/Rename), Photo Album (Photo Picker), Child Lock & Boot Target.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TvHomeCustomizerSection(
    uiState: MainUiState,
    config: ThemeAndLauncherConfig,
    onSetTvInfoWidgets: (Boolean?, Boolean?, Boolean?, Boolean?) -> Unit,
    onSetAppSortOrder: (TvAppSortOrder) -> Unit,
    onTogglePinApp: (String) -> Unit,
    onToggleHideApp: (String) -> Unit,
    onRenameApp: (String, String?) -> Unit,
    onPushPhotoAlbum: (List<Uri>) -> Unit,
    onDockCountChange: (Int) -> Unit,
    onSelectBootTarget: (BootTarget) -> Unit,
    onToggleOledShift: (Boolean) -> Unit,
    onSetKidsMode: (Boolean, String?) -> Unit,
    onPushLauncherToTv: (Boolean) -> Unit,
    onSyncConfigNow: () -> Unit
) {
    val extended = LocalMyTvColors.current
    var disableStockLauncher by rememberSaveable { mutableStateOf(false) }
    var pinInput by rememberSaveable(config.parentalPin) { mutableStateOf(config.parentalPin) }
    var renameTarget by remember { mutableStateOf<InstalledTvApp?>(null) }
    var renameText by remember { mutableStateOf("") }

    val photoAlbumPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 8)
    ) { uris ->
        if (uris.isNotEmpty()) onPushPhotoAlbum(uris)
    }

    renameTarget?.let { app ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename TV App") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text("Custom Name on TV") },
                    placeholder = { Text(app.label) },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    onRenameApp(app.packageName, renameText.ifBlank { null })
                    renameTarget = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = {
                    onRenameApp(app.packageName, null)
                    renameTarget = null
                }) { Text("Reset") }
            }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. Info on Screen Widgets
        CartoonPopCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Tune, contentDescription = null, tint = extended.glowStart)
                Text("Info on TV Screen", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
            }
            Text("Choose which live widgets appear on your TV home screen.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            WidgetToggleRow("Live Digital Clock", config.showClockOnTv) { onSetTvInfoWidgets(it, null, null, null) }
            WidgetToggleRow("Weather & Forecast Badge", config.showWeatherOnTv) { onSetTvInfoWidgets(null, it, null, null) }
            WidgetToggleRow("Live Free RAM Pill", config.showRamOnTv) { onSetTvInfoWidgets(null, null, it, null) }
            WidgetToggleRow("Quick HDMI Input Strip", config.showHdmiStripOnTv) { onSetTvInfoWidgets(null, null, null, it) }
            WidgetToggleRow("OLED Burn-In Pixel Shift", config.oledPixelShiftEnabled, onToggleOledShift)
        }

        // 2. Organize TV Apps (Sort, Dock Count, Pin, Hide, Rename)
        CartoonPopCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Apps, contentDescription = null, tint = extended.glowEnd)
                Text("Organize TV Apps", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
            }
            Spacer(Modifier.height(8.dp))
            Text("App Sort Order", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TvAppSortOrder.entries.forEach { order ->
                    FilterChip(
                        selected = config.appSortOrder == order,
                        onClick = { onSetAppSortOrder(order) },
                        label = { Text(order.label) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Dock Favorites Count: ${config.dockCount}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Slider(
                value = config.dockCount.toFloat(),
                onValueChange = { onDockCountChange(it.roundToInt()) },
                valueRange = 4f..7f,
                steps = 2
            )

            val appsList = remember(uiState.installedTvApps) {
                val user = uiState.installedTvApps.filter { it.isEnabled && !it.isSystem }
                if (user.isNotEmpty()) user.take(10) else TvAppVisualCatalog.POPULAR_QUICK_APPS.take(6)
            }
            Spacer(Modifier.height(4.dp))
            Text("Pin, Hide or Rename on TV", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            appsList.forEach { app ->
                val isPinned = app.packageName in config.pinnedPackages
                val isHidden = app.packageName in config.hiddenPackages
                val displayName = config.appRenames[app.packageName] ?: app.label
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = { onTogglePinApp(app.packageName) }) {
                        Icon(
                            Icons.Filled.PushPin,
                            contentDescription = "Pin app",
                            tint = if (isPinned) extended.glowStart else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = {
                        renameText = config.appRenames[app.packageName] ?: app.label
                        renameTarget = app
                    }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Rename app", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { onToggleHideApp(app.packageName) }) {
                        Icon(
                            if (isHidden) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = "Hide app",
                            tint = if (isHidden) extended.danger else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // 3. Photo Album Ambient Slideshow (Zero-Permission Photo Picker)
        CartoonPopCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = extended.tertiaryAccent)
                Text("TV Photo Album Slideshow", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
            }
            Text(
                if (config.photoAlbumCount > 0) "${config.photoAlbumCount} photo(s) synced for Photo Frame look on TV."
                else "Pick up to 8 family or travel photos to cycle on the Photo Frame TV look.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            FilledTonalButton(
                onClick = {
                    photoAlbumPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.fillMaxWidth().testTag("pick_photo_album_button")
            ) {
                Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Select Photos for TV Album")
            }
        }

        // 4. Child Lock & Boot Target
        CartoonPopCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.ChildCare, contentDescription = null, tint = extended.warning)
                    Column {
                        Text("Child Lock & Parental PIN", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text("Locks TV Settings & chosen apps behind 4-digit PIN", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Switch(
                    checked = config.kidsModeEnabled,
                    onCheckedChange = { onSetKidsMode(it, pinInput.takeIf { p -> p.length == 4 }) },
                    modifier = Modifier.testTag("kids_mode_switch")
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { pinInput = it.filter(Char::isDigit).take(4) },
                    label = { Text("4-Digit PIN") },
                    singleLine = true,
                    modifier = Modifier.width(130.dp)
                )
                FilledTonalButton(onClick = { onSetKidsMode(config.kidsModeEnabled, pinInput) }) {
                    Text("Save PIN")
                }
            }
            Spacer(Modifier.height(10.dp))
            Text("Boot-on-Startup Action", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BootTarget.entries.forEach { target ->
                    FilterChip(
                        selected = config.bootTarget == target,
                        onClick = { onSelectBootTarget(target) },
                        label = { Text(target.label) }
                    )
                }
            }
        }

        // 5. Push & Activate My TV Dual-Mode Launcher on TV
        CartoonPopCard(borderColor = extended.glowStart) {
            Text("Install & Activate My TV Launcher on TV", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
            Text(
                "Installs this dual-mode APK onto your TV over Wi-Fi, syncs your selected look, theme & wallpaper, and activates My TV as Home.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = disableStockLauncher, onCheckedChange = { disableStockLauncher = it })
                Text("Disable stock ad launcher after verification", style = MaterialTheme.typography.bodySmall)
            }
            if (uiState.isBusy) {
                Spacer(Modifier.height(6.dp))
                Text(uiState.busyMessage, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                LinearProgressIndicator(progress = { uiState.busyProgress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { onPushLauncherToTv(disableStockLauncher) },
                    enabled = !uiState.isBusy,
                    modifier = Modifier.weight(1.3f).testTag("push_launcher_to_tv_button")
                ) {
                    Icon(Icons.Filled.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Install on TV")
                }
                OutlinedButton(onClick = onSyncConfigNow, modifier = Modifier.weight(0.9f).testTag("sync_theme_now_button")) {
                    Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Sync Now")
                }
            }
        }
    }
}

@Composable
private fun WidgetToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
