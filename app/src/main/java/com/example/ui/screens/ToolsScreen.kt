package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.catalog.DebloatCatalog
import com.example.data.model.InstalledTvApp
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMyTvColors
import com.example.viewmodel.MainUiState

@Composable
fun ToolsScreen(
    uiState: MainUiState,
    onPushFile: (Uri, Boolean, Boolean) -> Unit,
    onInstallRemoteApk: (String) -> Unit,
    onRefreshApps: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onForceStopApp: (String) -> Unit,
    onToggleAppEnabled: (InstalledTvApp) -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = LocalMyTvColors.current
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var appFilter by rememberSaveable { mutableStateOf("user") } // all, user, system, disabled

    // Zero-permission Photo Picker for custom TV wallpapers
    val wallpaperPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPushFile(uri, true, false)
        }
    }

    // Zero-permission SAF OpenDocument for APKs, videos, and files
    val apkPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onPushFile(uri, false, true)
        }
    }

    val genericFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onPushFile(uri, false, false)
        }
    }

    val filteredApps = remember(uiState.installedTvApps, searchQuery, appFilter) {
        uiState.installedTvApps.filter { app ->
            val matchesFilter = when (appFilter) {
                "user" -> !app.isSystem && app.isEnabled
                "system" -> app.isSystem && app.isEnabled
                "disabled" -> !app.isEnabled
                else -> true
            }
            val matchesQuery = searchQuery.isBlank() ||
                app.label.contains(searchQuery, ignoreCase = true) ||
                app.packageName.contains(searchQuery, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Wireless File Sender & Sideloader (ADB Push)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, extended.cardBorder),
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CloudUpload,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column {
                            Text("Wireless File Sender & Sideloader", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Push APKs, wallpapers & media over Wi-Fi to /sdcard/Download/MyTV/",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                apkPicker.launch(arrayOf("application/vnd.android.package-archive", "*/*"))
                            },
                            enabled = !uiState.transferState.isTransferring,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("sideload_apk_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(Icons.Filled.Android, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sideload APK", maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = {
                                wallpaperPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !uiState.transferState.isTransferring,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("push_wallpaper_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(Icons.Filled.Wallpaper, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("TV Wallpaper", maxLines = 1)
                        }
                    }

                    OutlinedButton(
                        onClick = { genericFilePicker.launch(arrayOf("*/*")) },
                        enabled = !uiState.transferState.isTransferring,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("push_any_file_button"),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Text("Send Video, Photo, or Document to TV")
                    }

                    if (uiState.transferState.isTransferring || uiState.transferState.statusMessage.isNotBlank()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (uiState.transferState.fileName.isNotBlank()) {
                                Text(
                                    text = uiState.transferState.fileName,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (uiState.transferState.isTransferring) {
                                LinearProgressIndicator(
                                    progress = { uiState.transferState.progress.coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )
                            }
                            Text(
                                text = uiState.transferState.statusMessage,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (!uiState.transferState.isTransferring &&
                                uiState.transferState.isApk &&
                                uiState.transferState.lastRemotePath.isNotBlank()
                            ) {
                                Button(
                                    onClick = { onInstallRemoteApk(uiState.transferState.lastRemotePath) },
                                    modifier = Modifier.testTag("install_pushed_apk_button")
                                ) {
                                    Icon(Icons.Filled.InstallMobile, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Install APK on TV")
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. TV App Manager Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TV App Manager (${filteredApps.size})",
                    style = MaterialTheme.typography.titleMedium
                )
                IconButton(
                    onClick = onRefreshApps,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("refresh_tv_apps_button")
                ) {
                    if (uiState.isLoadingTvApps) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh TV installed apps")
                    }
                }
            }
        }

        // 3. Search & Filter Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search TV apps or package name...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tv_apps_search_input")
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val filters = listOf(
                        "user" to "User Apps",
                        "all" to "All Apps",
                        "system" to "System",
                        "disabled" to "Disabled"
                    )
                    items(filters, key = { it.first }) { (key, label) ->
                        FilterChip(
                            selected = appFilter == key,
                            onClick = { appFilter = key },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        // 4. Installed TV Apps List
        if (filteredApps.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, extended.cardBorder),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Apps,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = if (uiState.installedTvApps.isEmpty()) {
                                "Connect your Android TV to view, launch, force-stop, or manage installed TV apps."
                            } else {
                                "No TV apps match your current filter."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filteredApps.take(80), key = { it.packageName }) { app ->
                val isProtected = DebloatCatalog.isProtectedPackage(app.packageName)
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, extended.cardBorder),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = app.packageName,
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (app.isEnabled) {
                            IconButton(
                                onClick = { onLaunchApp(app.packageName) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    Icons.Filled.PlayArrow,
                                    contentDescription = "Launch ${app.label} on TV",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = { onForceStopApp(app.packageName) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    Icons.Filled.StopCircle,
                                    contentDescription = "Force stop ${app.label}",
                                    tint = extended.warning
                                )
                            }
                        }
                        if (!isProtected) {
                            IconButton(
                                onClick = { onToggleAppEnabled(app) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = if (app.isEnabled) Icons.Filled.Block else Icons.Filled.CheckCircle,
                                    contentDescription = if (app.isEnabled) "Disable ${app.label}" else "Enable ${app.label}",
                                    tint = if (app.isEnabled) extended.danger else extended.success
                                )
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}
