package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.AiWallpaperGenerator
import com.example.ai.AiWallpaperUiState
import com.example.data.model.BootTarget
import com.example.data.model.InstalledLauncherInfo
import com.example.data.model.SurfaceMode
import com.example.data.model.ThemeAndLauncherConfig
import com.example.data.model.TvAppSortOrder
import com.example.ui.components.CartoonPopCard
import com.example.ui.components.LauncherLookPreviewCard
import com.example.ui.components.TvHomeCustomizerSection
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LauncherLookCatalog
import com.example.ui.theme.LocalMyTvColors
import com.example.ui.theme.ThemeCatalog
import com.example.ui.theme.TvLauncherLook
import com.example.ui.theme.WallpaperBackdrop
import com.example.ui.theme.WallpaperCatalog
import com.example.ui.theme.WallpaperItem
import com.example.viewmodel.ConnectionStatus
import com.example.viewmodel.MainUiState

private val AI_WALLPAPER_IDEAS = listOf(
    "Obsidian gold theater glow over alpine peaks",
    "Cyberpunk Tokyo skyline in rain reflections",
    "Cozy vibrant cartoon living room at sunset",
    "Minimalist cosmos with glowing emerald aurora"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemeAndLauncherScreen(
    uiState: MainUiState,
    config: ThemeAndLauncherConfig,
    onSelectThemeId: (String) -> Unit,
    onSelectSurfaceMode: (SurfaceMode) -> Unit,
    onToggleCartoonUi: (Boolean) -> Unit,
    onApplyLauncherLook: (TvLauncherLook) -> Unit,
    onRunGitHubRepo: (repoUrl: String) -> Unit,
    onInspectGitHubRepo: (repoUrl: String) -> Unit,
    onSelectLocalLauncherApk: (uri: Uri?) -> Unit,
    onRefreshInstalledLaunchers: () -> Unit,
    onSwitchInstalledLauncher: (InstalledLauncherInfo) -> Unit,
    onExportUnifiedProfile: (Uri) -> Unit,
    onImportUnifiedProfile: (Uri) -> Unit,
    onSaveGitHubRepoUrl: (repoUrl: String) -> Unit,
    onPushCustomPhotoWallpaper: (uri: Uri, sharper4k: Boolean) -> Unit,
    onInstallWallpaper: (WallpaperItem) -> Unit,
    onGenerateAiWallpaper: (String) -> Unit,
    onInstallAiWallpaper: () -> Unit,
    onResetAiWallpaper: () -> Unit,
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
    onPushLauncherToTv: (disableStockAfterVerify: Boolean) -> Unit,
    onSyncConfigNow: () -> Unit,
    onPreviewTvLauncher: () -> Unit,
    selectedAiWallpaperModel: String = AiWallpaperGenerator.EXACT_5_WALLPAPER_MODELS.first(),
    onSelectAiWallpaperModel: (String) -> Unit = {},
    onSwitchTvToDefaultStockHome: () -> Unit = {},
    onPullTwoWaySync: () -> Unit = {},
    onSideloadApkFromUrl: (String) -> Unit = {},
    onSetBootAutoStartPkg: (String) -> Unit = {}
) {
    val extended = LocalMyTvColors.current
    val strings = LocalAppStrings.current
    val clipboard = LocalClipboardManager.current
    var activeSection by rememberSaveable { mutableIntStateOf(0) } // 0 = 29 Launchers, 1 = Customize, 2 = 55 Themes & AI, 3 = FOSS & URL APK
    var selectedLookCat by rememberSaveable { mutableStateOf("All") }
    var focusedLookId by rememberSaveable(config.launcherLookId) { mutableStateOf(config.launcherLookId) }
    var selectedThemeCat by rememberSaveable { mutableStateOf("All") }
    var selectedWpCat by rememberSaveable { mutableStateOf("All") }
    var aiPrompt by rememberSaveable { mutableStateOf("") }
    var sharper4kPhoto by rememberSaveable { mutableStateOf(true) }
    var githubRepoInput by rememberSaveable(config.githubRepoUrl) { mutableStateOf(config.githubRepoUrl) }
    var copiedGradleHint by remember { mutableStateOf(false) }
    var directApkUrlInput by rememberSaveable { mutableStateOf("") }
    var bootAutoStartInput by rememberSaveable { mutableStateOf("") }

    val customPhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPushCustomPhotoWallpaper(uri, sharper4kPhoto)
    }
    val localApkPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onSelectLocalLauncherApk(uri)
    }
    val profileExporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) onExportUnifiedProfile(uri)
    }
    val profileImporter = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportUnifiedProfile(uri)
    }

    val filteredLooks = remember(selectedLookCat) {
        if (selectedLookCat == "All") LauncherLookCatalog.ALL_LOOKS
        else LauncherLookCatalog.ALL_LOOKS.filter { it.category == selectedLookCat }
    }
    val focusedLook = remember(focusedLookId) { LauncherLookCatalog.byId(focusedLookId) }
    val filteredThemes = remember(selectedThemeCat) {
        if (selectedThemeCat == "All") ThemeCatalog.ALL_THEMES
        else ThemeCatalog.ALL_THEMES.filter { it.category == selectedThemeCat }
    }
    val filteredWallpapers = remember(selectedWpCat) {
        if (selectedWpCat == "All") WallpaperCatalog.ALL_WALLPAPERS
        else WallpaperCatalog.ALL_WALLPAPERS.filter { it.category == selectedWpCat }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = if (activeSection == 0) 92.dp else 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Mode Pill Switcher: 29 Launchers | Customize | 55 Themes & AI | FOSS & URL APK
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("29 Launchers", "Customize", "55 Themes & AI", "FOSS & URL APK").forEachIndexed { idx, label ->
                        FilterChip(
                            selected = activeSection == idx,
                            onClick = { activeSection = idx },
                            label = {
                                Text(
                                    text = label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = if (activeSection == idx) FontWeight.ExtraBold else FontWeight.Medium
                                )
                            },
                            modifier = Modifier.testTag("looks_tab_$idx")
                        )
                    }
                }
            }

            // 2-Way Live Sync Bar (Phone <-> TV Glass Home)
            item {
                CartoonPopCard(contentPadding = 12.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("2-Way Live TV Home Sync", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold)
                            Text("Pull changes made with your TV remote or push phone config to TV", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = onPullTwoWaySync, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                                Text("Pull TV")
                            }
                            Button(onClick = onSyncConfigNow, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                                Text("Push TV")
                            }
                        }
                    }
                }
            }

            when (activeSection) {
                0 -> {
                    // Safe Non-Destructive Default Home Switcher (always keeps original TV Home safe)
                    item {
                        CartoonPopCard(borderColor = extended.success.copy(alpha = 0.6f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Original Rescue MyTV Home (Stock Safe)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "Your Default/Stock TV Home is never deleted — switch back anytime.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = onSwitchTvToDefaultStockHome,
                                enabled = !uiState.isBusy,
                                modifier = Modifier.fillMaxWidth().testTag("looks_switch_default_stock_home_btn")
                            ) {
                                Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Switch Back to Default / Stock TV Home (Safe)")
                            }
                        }
                    }

                    // GitHub Repo A-to-Z TV Installer (Default: https://github.com/Gathin23/cleanyourtv.git)
                    item {
                        CartoonPopCard(borderColor = Color(0xFFE7C77E)) {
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
                                        Icons.Filled.Code,
                                        contentDescription = null,
                                        tint = Color(0xFFE7C77E),
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "GitHub Launcher Inspector & TV Installer",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = "Inspects Releases/Gradle/Manifest, pushes real APK over ADB, verifies foreground Home before touching stock launcher, then runs post-install tasks.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = githubRepoInput,
                                onValueChange = { githubRepoInput = it },
                                label = { Text("GitHub Repository URL") },
                                placeholder = { Text("https://github.com/gathin23/cleanyourtv") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("github_repo_url_input")
                            )
                            Spacer(Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFFE7C77E).copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, Color(0xFFE7C77E).copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .clickable {
                                            githubRepoInput = com.example.adb.CleanYourTvEngine.DEFAULT_GITHUB_REPO_URL
                                            onSaveGitHubRepoUrl(githubRepoInput)
                                        }
                                        .testTag("github_repo_reset_default_btn")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Filled.RestartAlt, contentDescription = null, tint = Color(0xFFE7C77E), modifier = Modifier.size(13.dp))
                                        Text(
                                            text = "Default: gathin23/cleanyourtv",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFE7C77E),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                listOf("Verify-Before-Disable", "Real Exit Codes", "150s Safe Undo").forEach { chip ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                    ) {
                                        Text(
                                            text = chip,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))

                            // Row of Inspect Repo + Pick Local Launcher APK
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val url = githubRepoInput.trim().ifBlank { com.example.adb.CleanYourTvEngine.DEFAULT_GITHUB_REPO_URL }
                                        githubRepoInput = url
                                        onSaveGitHubRepoUrl(url)
                                        onInspectGitHubRepo(url)
                                    },
                                    enabled = !uiState.isInspectingRepo && !uiState.allCleanState.isRunning,
                                    modifier = Modifier.weight(1f).testTag("github_repo_inspect_button")
                                ) {
                                    if (uiState.isInspectingRepo) {
                                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Inspecting...")
                                    } else {
                                        Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("Inspect Repo")
                                    }
                                }
                                OutlinedButton(
                                    onClick = { localApkPicker.launch(arrayOf("application/vnd.android.package-archive", "*/*")) },
                                    enabled = !uiState.allCleanState.isRunning,
                                    modifier = Modifier.weight(1f).testTag("github_pick_local_apk_button")
                                ) {
                                    Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(if (uiState.selectedLocalLauncherApkName != null) "Change APK" else "Local .apk")
                                }
                            }

                            // Selected Local APK pill
                            uiState.selectedLocalLauncherApkName?.let { localName ->
                                Spacer(Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = extended.success.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, extended.success.copy(alpha = 0.55f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Local APK Ready: $localName",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = extended.success,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(onClick = { onSelectLocalLauncherApk(null) }) {
                                            Text("Clear", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }

                            // Live Repo Inspection Summary + Gradle Build Command (if source-only)
                            uiState.repoInspection?.let { info ->
                                Spacer(Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    border = BorderStroke(1.dp, Color(0xFFE7C77E).copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth().testTag("github_repo_inspection_card")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "Repo: ${info.ownerRepo}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFFE7C77E)
                                        )
                                        Text(
                                            text = info.summary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (!info.detectedApplicationId.isNullOrBlank()) {
                                            Text(
                                                text = "applicationId: ${info.detectedApplicationId} • HOME=${info.hasHomeIntent} • LEANBACK=${info.hasLeanbackLauncherIntent}",
                                                fontFamily = JetBrainsMonoFamily,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (info.releaseApk == null && info.buildCommandHint.isNotBlank()) {
                                            Spacer(Modifier.height(4.dp))
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(Color(0xFF0A0D14))
                                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = info.buildCommandHint,
                                                    fontFamily = JetBrainsMonoFamily,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color(0xFF93C5FD),
                                                    modifier = Modifier.weight(1f)
                                                )
                                                TextButton(
                                                    onClick = {
                                                        clipboard.setText(AnnotatedString(info.buildCommandHint))
                                                        copiedGradleHint = true
                                                    }
                                                ) {
                                                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy build command", modifier = Modifier.size(13.dp))
                                                    Spacer(Modifier.width(3.dp))
                                                    Text(if (copiedGradleHint) "Copied" else "Copy", style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    val url = githubRepoInput.trim().ifBlank { com.example.adb.CleanYourTvEngine.DEFAULT_GITHUB_REPO_URL }
                                    githubRepoInput = url
                                    onSaveGitHubRepoUrl(url)
                                    onRunGitHubRepo(url)
                                },
                                enabled = !uiState.allCleanState.isRunning,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFE7C77E),
                                    contentColor = Color(0xFF07080B)
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("github_repo_run_button")
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (uiState.allCleanState.isRunning) "Running on TV (${uiState.allCleanState.progressPercent}%)..." else "Install & Activate Launcher on TV",
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    // Installed TV Launchers Switcher + Unified Profile Export/Import Card
                    item {
                        CartoonPopCard(borderColor = extended.glowEnd.copy(alpha = 0.6f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Filled.Home, contentDescription = null, tint = extended.glowEnd)
                                    Column {
                                        Text("Installed TV Launchers", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                                        Text(
                                            text = uiState.activeLauncherPackage?.let { "Current Home: $it" }
                                                ?: if (uiState.connectionStatus == ConnectionStatus.CONNECTED) "Tap Refresh to query TV HOME activities" else "Connect to TV to view/switch launchers",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = onRefreshInstalledLaunchers,
                                    enabled = uiState.connectionStatus == ConnectionStatus.CONNECTED && !uiState.isBusy,
                                    modifier = Modifier.testTag("refresh_installed_launchers_btn")
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Scan", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            if (uiState.installedLaunchers.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    uiState.installedLaunchers.forEach { launcher ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = launcher.label + if (launcher.isDefaultHome) " (Active)" else "",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (launcher.isDefaultHome) extended.success else MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = launcher.packageName,
                                                    fontFamily = JetBrainsMonoFamily,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (!launcher.isDefaultHome) {
                                                Button(
                                                    onClick = { onSwitchInstalledLauncher(launcher) },
                                                    enabled = !uiState.isBusy,
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                                    modifier = Modifier.testTag("switch_launcher_${launcher.packageName}")
                                                ) {
                                                    Text("Set Home", style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { profileExporter.launch("mytv_profile_v5.json") },
                                    modifier = Modifier.weight(1f).testTag("looks_export_profile_btn")
                                ) {
                                    Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Export JSON", style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(
                                    onClick = { profileImporter.launch(arrayOf("application/json", "*/*")) },
                                    modifier = Modifier.weight(1f).testTag("looks_import_profile_btn")
                                ) {
                                    Icon(Icons.Filled.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Import JSON", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }

                    // Featured Active Look Banner + Preview TV Button
                    item {
                        CartoonPopCard(borderColor = extended.glowStart) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(strings.looksTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                                    Text(
                                        "${focusedLook.name} • ${focusedLook.tagline}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 2
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                OutlinedButton(onClick = onPreviewTvLauncher, modifier = Modifier.testTag("studio_preview_tv_btn")) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Preview TV")
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(LauncherLookCatalog.CATEGORIES, key = { it }) { cat ->
                                    FilterChip(
                                        selected = selectedLookCat == cat,
                                        onClick = { selectedLookCat = cat },
                                        label = { Text(cat) }
                                    )
                                }
                            }
                        }
                    }

                    // Your Photo Background + Sharper 4K Photo Toggle (ClearTV / TidyTV Style)
                    item {
                        CartoonPopCard(borderColor = extended.glowEnd.copy(alpha = 0.7f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Your Photo Background", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                                    Text(
                                        "Pick any gallery photo to set live as your TV Home wallpaper",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        customPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    modifier = Modifier.testTag("looks_pick_custom_photo_btn")
                                ) {
                                    Icon(Icons.Filled.Wallpaper, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Pick Photo")
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (sharper4kPhoto) "Sharper 4K Photo (3840×2160)" else "Fast HD Photo (1920×1080)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = extended.glowStart,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Switch(
                                    checked = sharper4kPhoto,
                                    onCheckedChange = { sharper4kPhoto = it },
                                    modifier = Modifier.testTag("looks_sharper_4k_toggle")
                                )
                            }
                        }
                    }

                    // 2-Column Visual Grid of all 29 Launcher Looks (Apple TV & Projectivy first!)
                    val chunkedLooks = filteredLooks.chunked(2)
                    items(chunkedLooks.size) { rowIdx ->
                        val pair = chunkedLooks[rowIdx]
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { look ->
                                LauncherLookPreviewCard(
                                    look = look,
                                    isSelected = focusedLookId == look.id,
                                    isActiveOnTv = config.launcherLookId == look.id,
                                    onSelect = { focusedLookId = look.id },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }

                1 -> {
                    item {
                        Text(strings.customizeTvHome, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    }
                    item {
                        TvHomeCustomizerSection(
                            uiState = uiState,
                            config = config,
                            onSetTvInfoWidgets = onSetTvInfoWidgets,
                            onSetAppSortOrder = onSetAppSortOrder,
                            onTogglePinApp = onTogglePinApp,
                            onToggleHideApp = onToggleHideApp,
                            onRenameApp = onRenameApp,
                            onPushPhotoAlbum = onPushPhotoAlbum,
                            onDockCountChange = onDockCountChange,
                            onSelectBootTarget = onSelectBootTarget,
                            onToggleOledShift = onToggleOledShift,
                            onSetKidsMode = onSetKidsMode,
                            onPushLauncherToTv = onPushLauncherToTv,
                            onSyncConfigNow = onSyncConfigNow
                        )
                    }
                }

                2 -> {
                    // AI Custom 16:9 Wallpaper Studio
                    item {
                        CartoonPopCard(borderColor = extended.glowEnd) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = extended.glowEnd)
                                Text("AI 16:9 TV Wallpaper Generator", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                            }
                            Text(
                                "Choose your exact Gemini model, generate 16:9 / 4K-ready TV wallpapers, preview & save locally, and push straight to your Rescue MyTV Home over ADB.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Select AI Model (${AiWallpaperGenerator.EXACT_5_WALLPAPER_MODELS.size} Models):",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = extended.glowStart
                            )
                            Spacer(Modifier.height(4.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(AiWallpaperGenerator.EXACT_5_WALLPAPER_MODELS, key = { it }) { modelName ->
                                    FilterChip(
                                        selected = selectedAiWallpaperModel == modelName,
                                        onClick = { onSelectAiWallpaperModel(modelName) },
                                        label = {
                                            Text(
                                                text = modelName,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (selectedAiWallpaperModel == modelName) FontWeight.ExtraBold else FontWeight.Medium
                                            )
                                        },
                                        modifier = Modifier.testTag("ai_wp_model_$modelName")
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = aiPrompt,
                                onValueChange = { aiPrompt = it },
                                placeholder = { Text("e.g. Obsidian gold aurora over misty mountains...") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("ai_wallpaper_prompt_input")
                            )
                            Spacer(Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(AI_WALLPAPER_IDEAS) { idea ->
                                    FilterChip(
                                        selected = aiPrompt == idea,
                                        onClick = { aiPrompt = idea },
                                        label = { Text(idea, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            when (val wpState = uiState.aiWallpaperState) {
                                is AiWallpaperUiState.Idle -> {
                                    Button(
                                        onClick = { onGenerateAiWallpaper(aiPrompt) },
                                        enabled = aiPrompt.isNotBlank() && !uiState.isBusy,
                                        modifier = Modifier.fillMaxWidth().testTag("generate_ai_wallpaper_button")
                                    ) {
                                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Generate with $selectedAiWallpaperModel")
                                    }
                                }
                                is AiWallpaperUiState.Loading -> {
                                    Box(
                                        modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(16.dp)).background(Color(0xFF0A0F1A)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            CircularProgressIndicator(color = extended.glowEnd)
                                            Text("Painting 16:9 TV wallpaper (${wpState.modelName})...", style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                is AiWallpaperUiState.Success -> {
                                    Image(
                                        bitmap = wpState.bitmap.asImageBitmap(),
                                        contentDescription = "AI Generated Wallpaper",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(16.dp))
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "Model: ${wpState.modelUsed} • Saved locally & synced to Rescue MyTV Home",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = extended.success,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        Button(
                                            onClick = onInstallAiWallpaper,
                                            enabled = !uiState.isBusy,
                                            modifier = Modifier.weight(1.4f).testTag("install_ai_wallpaper_button")
                                        ) {
                                            Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Push to TV Home")
                                        }
                                        OutlinedButton(onClick = { onGenerateAiWallpaper(aiPrompt.ifBlank { wpState.prompt }) }, modifier = Modifier.weight(0.8f)) {
                                            Text("Remix")
                                        }
                                        TextButton(onClick = onResetAiWallpaper) { Text("Clear") }
                                    }
                                }
                                is AiWallpaperUiState.Error -> {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = extended.danger.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, extended.danger.copy(alpha = 0.6f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = extended.danger)
                                            Text(wpState.message, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Button(onClick = { onGenerateAiWallpaper(aiPrompt) }, enabled = aiPrompt.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                                        Text("Retry AI Generation")
                                    }
                                }
                            }
                        }
                    }

                    // Cartoon Pop UI & Surface Mode
                    item {
                        CartoonPopCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Cartoon Pop UI & Animations", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                                    Text("Toggle between Obsidian luxury dark and playful Cartoon UI", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Spacer(Modifier.width(12.dp))
                                Switch(checked = config.cartoonUiEnabled, onCheckedChange = onToggleCartoonUi, modifier = Modifier.testTag("cartoon_ui_switch"))
                            }
                            Spacer(Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SurfaceMode.entries.forEach { mode ->
                                    FilterChip(selected = config.surfaceMode == mode, onClick = { onSelectSurfaceMode(mode) }, label = { Text(mode.label, maxLines = 1) })
                                }
                            }
                        }
                    }

                    // 55 Custom Themes Gallery
                    item {
                        CartoonPopCard {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.Palette, contentDescription = null, tint = extended.glowStart)
                                Text("Custom App Themes (${ThemeCatalog.ALL_THEMES.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                            }
                            Spacer(Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(ThemeCatalog.CATEGORIES, key = { it }) { cat ->
                                    FilterChip(selected = selectedThemeCat == cat, onClick = { selectedThemeCat = cat }, label = { Text(cat) })
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(filteredThemes, key = { it.id }) { preset ->
                                    val selected = config.themeId == preset.id
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.width(86.dp).clip(RoundedCornerShape(14.dp)).clickable { onSelectThemeId(preset.id) }.padding(4.dp).testTag("theme_swatch_${preset.id}")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(54.dp)
                                                .clip(CircleShape)
                                                .background(Brush.linearGradient(listOf(preset.primary, preset.secondary, preset.tertiary)))
                                                .border(if (selected) 3.dp else 1.5.dp, if (selected) Color.White else Color.Black.copy(alpha = 0.4f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (selected) Icon(Icons.Filled.Check, contentDescription = "Selected", tint = Color(0xFF06080F))
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(preset.name, style = MaterialTheme.typography.labelSmall, fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }

                    // 54 HD Wallpapers Gallery
                    item {
                        CartoonPopCard {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.Wallpaper, contentDescription = null, tint = extended.glowEnd)
                                Text("54 HD Wallpapers — 1-Tap TV Install", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                            }
                            Spacer(Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(WallpaperCatalog.CATEGORIES, key = { it }) { cat ->
                                    FilterChip(selected = selectedWpCat == cat, onClick = { selectedWpCat = cat }, label = { Text(cat) })
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(filteredWallpapers, key = { it.id }) { wp ->
                                    val selected = config.wallpaperId == wp.id
                                    Column(
                                        modifier = Modifier
                                            .width(150.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .border(if (selected) 2.5.dp else 1.dp, if (selected) extended.glowStart else extended.cardBorder, RoundedCornerShape(16.dp))
                                            .clickable { onInstallWallpaper(wp) }
                                            .testTag("wallpaper_${wp.id}")
                                    ) {
                                        Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
                                            WallpaperBackdrop(wallpaper = wp, modifier = Modifier.fillMaxSize())
                                        }
                                        Text(wp.name, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(8.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    // Direct URL APK Sideloader
                    item {
                        CartoonPopCard(borderColor = extended.glowStart) {
                            Text("Direct URL APK Sideloader", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                            Text("Paste any direct .apk download URL to download & install straight onto your TV over ADB.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = directApkUrlInput,
                                onValueChange = { directApkUrlInput = it },
                                label = { Text("Direct .apk HTTP/HTTPS URL") },
                                placeholder = { Text("https://example.com/tv-app.apk") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    if (directApkUrlInput.isNotBlank()) {
                                        onSideloadApkFromUrl(directApkUrlInput.trim())
                                    }
                                },
                                enabled = directApkUrlInput.isNotBlank() && !uiState.isBusy,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Download & Install on TV")
                            }
                        }
                    }

                    // Curated Safe FOSS TV App Hub
                    item {
                        CartoonPopCard {
                            Text("Curated FOSS TV App Hub (Open-Source)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                            Text("Verified open-source Android TV utilities with 1-tap direct install over ADB.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                com.example.adb.TvProStudioEngine.CURATED_FOSS_TV_APPS.forEach { foss ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(foss.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.ExtraBold)
                                                Text("${foss.category} • ${foss.packageName}", style = MaterialTheme.typography.labelSmall, color = extended.glowStart)
                                                Text(foss.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            Button(
                                                onClick = { onSideloadApkFromUrl(foss.directApkUrl) },
                                                enabled = !uiState.isBusy
                                            ) {
                                                Text("Install")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Auto-Start on TV Boot App Picker
                    item {
                        CartoonPopCard {
                            Text("Auto-Start App on TV Boot", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                            Text("Choose which app opens automatically when your TV turns on (leave blank for My TV Glass Home).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = bootAutoStartInput,
                                    onValueChange = { bootAutoStartInput = it },
                                    placeholder = { Text("com.google.android.youtube.tv") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(onClick = { onSetBootAutoStartPkg(bootAutoStartInput.trim()) }) {
                                    Text("Save Boot App")
                                }
                            }
                        }
                    }
                }
            }
        }

        // ClearTV-Style Floating "Use this look" Gold CTA Bar on Looks Gallery
        if (activeSection == 0) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.primary,
                shadowElevation = 10.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 24.dp, vertical = 12.dp)
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .clickable { onApplyLauncherLook(focusedLook) }
                    .testTag("use_this_look_button")
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${strings.useThisLook}: ${focusedLook.name}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}
