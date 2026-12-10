package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import com.example.cleanyourtv.AdbUnifiedState
import com.example.cleanyourtv.CleanTvActiveHomeMode
import com.example.cleanyourtv.CleanTvDraftConfig
import com.example.data.local.RestoreSnapshotEntity
import com.example.data.local.SavedTvEntity
import com.example.data.model.TvBrand
import com.example.ui.screens.cleanyourtv.CleanBg
import com.example.ui.screens.cleanyourtv.CleanTopGlow
import com.example.ui.screens.cleanyourtv.CleanTvQuickSectionPills
import com.example.ui.screens.cleanyourtv.CleanTvSection
import com.example.ui.screens.cleanyourtv.CleanTvTopStatusBar
import com.example.ui.screens.cleanyourtv.CleanTvUnsavedChangesBanner
import com.example.ui.screens.cleanyourtv.CleanYourTvAppsAndDockView
import com.example.ui.screens.cleanyourtv.CleanYourTvBackupView
import com.example.ui.screens.cleanyourtv.CleanYourTvMakeItYoursView
import com.example.ui.screens.cleanyourtv.CleanYourTvMakingItCleanView
import com.example.ui.screens.cleanyourtv.CleanYourTvOverviewView
import com.example.ui.screens.cleanyourtv.CleanYourTvSettingsSecurityView
import com.example.ui.screens.cleanyourtv.CleanYourTvSetupView
import com.example.viewmodel.MainUiState

/**
 * Dedicated 6th Tab ("CleanTV") hosting the full CleanYourTV 0.5.0-beta1 6-module suite
 * (Overview, Setup & Live 17-Step "Making it clean", Make it yours Look & Theme,
 * Apps & max-4 Dock, Backup & Recovery, and App Settings & Security)
 * with smooth crossfade transitions (zero black-screen flash — Bug #5 Fix).
 */
@Composable
fun CleanYourTvTabScreen(
    uiState: MainUiState,
    savedTvs: List<SavedTvEntity>,
    snapshots: List<RestoreSnapshotEntity>,
    onRefreshWifiAndScan: () -> Unit,
    onConnectTv: (ip: String, port: Int, name: String) -> Unit,
    onSelectBrand: (TvBrand) -> Unit,
    onSelectLocalCleanYourTvApk: (Uri?) -> Unit,
    onInspectOfficialGitHub: () -> Unit,
    onUpdateCleanTvDraft: ((CleanTvDraftConfig) -> CleanTvDraftConfig) -> Unit,
    onAddDockApp: (String) -> Unit,
    onRemoveDockApp: (String) -> Unit,
    onMoveDockApp: (String, Boolean) -> Unit,
    onToggleHiddenApp: (String) -> Unit,
    onRenameApp: (String, String) -> Unit,
    onToggleModule: (String, Boolean) -> Unit,
    onSetActiveHomeMode: (CleanTvActiveHomeMode) -> Unit,
    onSendLookToTv: () -> Unit,
    onPutBackEarlierLook: () -> Unit,
    onStartSeventeenStepSetup: () -> Unit,
    onStopAndUndoSetup: () -> Unit,
    onDismissPipelineScreen: () -> Unit,
    onCreateRestorePoint: () -> Unit,
    onRestoreSnapshot: (RestoreSnapshotEntity) -> Unit,
    onPutEverythingBack: () -> Unit,
    onScanLeftovers: () -> Unit,
    onCleanLeftovers: () -> Unit,
    onRefreshDisabledApps: () -> Unit,
    onReEnableApp: (String) -> Unit,
    onCheckUpdates: () -> Unit,
    onBuildDiagnosticReport: () -> String,
    onResetPhoneKey: () -> Unit,
    onDeleteEverything: () -> Unit
) {
    val context = LocalContext.current
    val hub = uiState.cleanYourTvState
    val draft = hub.draft
    val pipeline = hub.pipeline

    val hasAnyTv = uiState.connectedTvIp.isNotBlank() || savedTvs.isNotEmpty()
    var activeSection by rememberSaveable {
        mutableStateOf(if (hasAnyTv) CleanTvSection.OVERVIEW else CleanTvSection.SETUP)
    }

    val localApkPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onSelectLocalCleanYourTvApk(uri)
    }

    // Auto-check Wi-Fi when opening the CleanTV tab
    LaunchedEffect(Unit) {
        if (uiState.unifiedConnectionState == AdbUnifiedState.DISCONNECTED && !uiState.isScanning) {
            onRefreshWifiAndScan()
        }
    }

    if (activeSection != CleanTvSection.OVERVIEW && !pipeline.isActive) {
        BackHandler { activeSection = CleanTvSection.OVERVIEW }
    }

    fun openAndroidWifiSettings() {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_WIFI_SETTINGS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            )
        }
    }

    val activeDeviceLabel = uiState.connectedTvName.ifBlank {
        savedTvs.firstOrNull()?.friendlyName ?: "Android TV"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(CleanTopGlow, CleanBg, CleanBg)))
    ) {
        if (pipeline.isActive) {
            CleanYourTvMakingItCleanView(
                pipeline = pipeline,
                unifiedState = uiState.unifiedConnectionState,
                hapticsEnabled = draft.hapticsEnabled,
                liveMirrorBytes = uiState.liveMirrorFrameBytes,
                onStopAndUndo = onStopAndUndoSetup,
                onRetrySetup = onStartSeventeenStepSetup,
                onDismiss = onDismissPipelineScreen
            )
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                CleanTvTopStatusBar(
                    deviceName = activeDeviceLabel,
                    unifiedState = uiState.unifiedConnectionState,
                    onOpenSettings = { activeSection = CleanTvSection.SETTINGS },
                    onTapStatusPill = {
                        if (uiState.unifiedConnectionState == AdbUnifiedState.CONNECTED_READY) {
                            activeSection = CleanTvSection.OVERVIEW
                        } else {
                            activeSection = CleanTvSection.SETUP
                        }
                    }
                )

                CleanTvQuickSectionPills(
                    activeSection = activeSection,
                    onSelectSection = { activeSection = it }
                )

                CleanTvUnsavedChangesBanner(
                    visible = draft.hasUnsavedChanges && (activeSection == CleanTvSection.LOOK || activeSection == CleanTvSection.APPS || activeSection == CleanTvSection.OVERVIEW),
                    isSending = hub.isSendingLook,
                    onSendToTv = onSendLookToTv
                )

                // Smooth crossfade transitions eliminate black-screen flash between sections (Bug #5 Fix)
                AnimatedContent(
                    targetState = activeSection,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                    label = "cleantv_section_transition",
                    modifier = Modifier.weight(1f)
                ) { section ->
                    when (section) {
                        CleanTvSection.OVERVIEW -> {
                            CleanYourTvOverviewView(
                                uiState = uiState,
                                savedTvs = savedTvs,
                                snapshots = snapshots,
                                onRunSetupAgain = {
                                    if (uiState.unifiedConnectionState == AdbUnifiedState.CONNECTED_READY || savedTvs.isNotEmpty()) {
                                        onStartSeventeenStepSetup()
                                    } else {
                                        activeSection = CleanTvSection.SETUP
                                    }
                                },
                                onHelpAddThisTv = {
                                    onBuildDiagnosticReport()
                                    activeSection = CleanTvSection.SETTINGS
                                },
                                onOpenMakeItYours = { activeSection = CleanTvSection.LOOK },
                                onOpenCardsAndModules = { activeSection = CleanTvSection.BACKUP },
                                onOpenSwitchedOff = {
                                    onRefreshDisabledApps()
                                    activeSection = CleanTvSection.BACKUP
                                },
                                onOpenCheckLeftovers = {
                                    onScanLeftovers()
                                    activeSection = CleanTvSection.BACKUP
                                },
                                onOpenRestorePoint = { activeSection = CleanTvSection.BACKUP },
                                onOpenTvSettings = { activeSection = CleanTvSection.SETTINGS },
                                onSetupAnotherTv = { activeSection = CleanTvSection.SETUP }
                            )
                        }

                        CleanTvSection.SETUP -> {
                            CleanYourTvSetupView(
                                uiState = uiState,
                                savedTvs = savedTvs,
                                onOpenWifiSettings = ::openAndroidWifiSettings,
                                onLookAgain = onRefreshWifiAndScan,
                                onSelectBrand = onSelectBrand,
                                onConnectTv = onConnectTv,
                                onPickLocalApk = {
                                    localApkPicker.launch(arrayOf("application/vnd.android.package-archive", "*/*"))
                                },
                                onInspectGitHub = onInspectOfficialGitHub,
                                onToggleShowProgressOnTv = { v -> onUpdateCleanTvDraft { it.copy(showProgressOnTv = v) } },
                                onToggleHomeButtonHelper = { v -> onUpdateCleanTvDraft { it.copy(homeButtonHelper = v) } },
                                onToggleKeepDebuggingOn = { v -> onUpdateCleanTvDraft { it.copy(keepDebuggingOn = v) } },
                                onSwitchHomeScreen = onStartSeventeenStepSetup,
                                onOpenCustomise = { activeSection = CleanTvSection.LOOK }
                            )
                        }

                        CleanTvSection.LOOK -> {
                            CleanYourTvMakeItYoursView(
                                deviceName = activeDeviceLabel,
                                draft = draft,
                                hasEarlierLookBackup = hub.hasEarlierLookBackup,
                                isSendingLook = hub.isSendingLook,
                                onUpdateDraft = onUpdateCleanTvDraft,
                                onOpenAppsAndDock = { activeSection = CleanTvSection.APPS },
                                onSendLookToTv = onSendLookToTv,
                                onPutBackEarlierLook = onPutBackEarlierLook
                            )
                        }

                        CleanTvSection.APPS -> {
                            CleanYourTvAppsAndDockView(
                                draft = draft,
                                installedTvApps = uiState.installedTvApps,
                                onAddDockApp = onAddDockApp,
                                onRemoveDockApp = onRemoveDockApp,
                                onMoveDockApp = onMoveDockApp,
                                onToggleMoveWithRemote = { v -> onUpdateCleanTvDraft { it.copy(moveAppsWithRemote = v) } },
                                onToggleAppLibrary = { v -> onUpdateCleanTvDraft { it.copy(appLibraryEnabled = v) } },
                                onToggleHiddenApp = onToggleHiddenApp,
                                onRenameApp = onRenameApp,
                                onSetActiveHomeMode = onSetActiveHomeMode,
                                onDoneSave = {
                                    if (uiState.unifiedConnectionState == AdbUnifiedState.CONNECTED_READY) {
                                        onSendLookToTv()
                                    }
                                    activeSection = CleanTvSection.LOOK
                                }
                            )
                        }

                        CleanTvSection.BACKUP -> {
                            CleanYourTvBackupView(
                                uiState = uiState,
                                snapshots = snapshots,
                                onCreateRestorePoint = onCreateRestorePoint,
                                onRestoreSnapshot = onRestoreSnapshot,
                                onPutEverythingBack = onPutEverythingBack,
                                onScanLeftovers = onScanLeftovers,
                                onCleanLeftovers = onCleanLeftovers,
                                onRefreshDisabledApps = onRefreshDisabledApps,
                                onReEnableApp = onReEnableApp,
                                onToggleModule = onToggleModule
                            )
                        }

                        CleanTvSection.SETTINGS -> {
                            CleanYourTvSettingsSecurityView(
                                uiState = uiState,
                                onToggleLargeText = { v -> onUpdateCleanTvDraft { it.copy(largeTextFollowsSystem = v) } },
                                onToggleHaptics = { v -> onUpdateCleanTvDraft { it.copy(hapticsEnabled = v) } },
                                onCheckForUpdates = onCheckUpdates,
                                onBuildDiagnosticReport = onBuildDiagnosticReport,
                                onResetPhoneKey = onResetPhoneKey,
                                onDeleteEverything = onDeleteEverything
                            )
                        }
                    }
                }
            }
        }
    }
}
