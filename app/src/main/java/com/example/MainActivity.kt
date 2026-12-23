package com.example

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Process
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SettingsRemote
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.configureAppCheck
import com.example.data.model.SurfaceMode
import com.example.security.SecurityRuntime
import com.example.tv.TvLauncherActivity
import com.example.ui.components.AllCleanProgressDialog
import com.example.ui.components.FloatingPillBottomNav
import com.example.ui.components.PillNavTab
import com.example.ui.components.PlayStoreUpdateBannerCard
import com.example.ui.components.QuickSettingsBottomSheet
import com.example.ui.components.SecurityShield108AuditSheet
import com.example.ui.components.TermsAndSubscriptionModal
import com.example.ui.i18n.AppStringsCatalog
import com.example.ui.i18n.LocalAppStrings
import com.example.adb.CleanYourTvEngine
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.CleanYourTvTabScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DebloatScreen
import com.example.ui.screens.RemoteScreen
import com.example.ui.screens.SetupGuideScreen
import com.example.ui.screens.ThemeAndLauncherScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.theme.LocalMyTvColors
import com.example.ui.theme.MyTvTheme
import com.example.viewmodel.ConnectionStatus
import com.example.viewmodel.MainViewModel
import kotlin.system.exitProcess

private const val ROUTE_DASHBOARD = "dashboard"
private const val ROUTE_DEBLOAT = "debloat"
private const val ROUTE_THEMES = "themes"
private const val ROUTE_REMOTE = "remote"
private const val ROUTE_TOOLS = "tools"
private const val ROUTE_CLEANYOURTV = "cleanyourtv"
private const val ROUTE_SETUP_GUIDE = "setup_guide"
private const val ROUTE_AI_ASSISTANT = "ai_assistant"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Requirement #14, #15, #31, #52, #53, #54, #64, #65:
        // Enforce FLAG_SECURE and sub-millisecond package/debugger/intent gate before frame 1,
        // then run the full 108-layer integrity gate immediately on Dispatchers.IO without stalling
        // ViewRootImpl's initial SurfaceSyncGroup transaction.
        val startupGuard = SecurityRuntime.integrityManager(applicationContext)
        startupGuard.applyWindowFlagSecure(this, enabled = true)
        startupGuard.performFastPreFrameGateOrTerminate(intent)
        startupGuard.enforceStartupGateAsync()

        // REQUIRED: Initialize Firebase App Check BEFORE setContent, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        val sharedUrl = if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            intent.getStringExtra(Intent.EXTRA_TEXT)
        } else null

        setContent {
            val viewModel: MainViewModel = viewModel()
            val themeConfig by viewModel.themeConfig.collectAsStateWithLifecycle()

            LaunchedEffect(sharedUrl) {
                if (!sharedUrl.isNullOrBlank()) {
                    viewModel.castUrlToTv(sharedUrl)
                }
            }

            val useLightBars = themeConfig.surfaceMode == SurfaceMode.DAYLIGHT
            var lastAppliedLightBars by remember { mutableStateOf(false) }
            LaunchedEffect(useLightBars) {
                if (useLightBars != lastAppliedLightBars) {
                    lastAppliedLightBars = useLightBars
                    enableEdgeToEdge(
                        statusBarStyle = if (useLightBars) {
                            SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                        } else {
                            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                        },
                        navigationBarStyle = if (useLightBars) {
                            SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                        } else {
                            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                        }
                    )
                }
            }

            val strings = remember(themeConfig.appLanguage) {
                AppStringsCatalog.forCode(themeConfig.appLanguage)
            }

            CompositionLocalProvider(LocalAppStrings provides strings) {
                MyTvTheme(
                    themeId = themeConfig.themeId,
                    surfaceMode = themeConfig.surfaceMode,
                    cartoonUiEnabled = themeConfig.cartoonUiEnabled
                ) {
                    MyTvControllerShell(viewModel = viewModel)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MyTvControllerShell(viewModel: MainViewModel) {
    val context = LocalContext.current
    val activity = context as? Activity
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_DASHBOARD

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val themeConfig by viewModel.themeConfig.collectAsStateWithLifecycle()
    val savedTvs by viewModel.savedTvs.collectAsStateWithLifecycle()
    val snapshots by viewModel.restoreSnapshots.collectAsStateWithLifecycle()
    val pendingTasks by viewModel.pendingRestoreTasks.collectAsStateWithLifecycle()
    val subscriptionState by viewModel.subscriptionState.collectAsStateWithLifecycle()
    val securityReport by viewModel.securityAuditReport.collectAsStateWithLifecycle()
    val playUpdateInfo by viewModel.playUpdateInfo.collectAsStateWithLifecycle()

    val extended = LocalMyTvColors.current
    val strings = LocalAppStrings.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var showQuickSettings by rememberSaveable { mutableStateOf(false) }
    var showSecurityShieldSheet by rememberSaveable { mutableStateOf(false) }
    var hasRequestedNotifPermission by rememberSaveable { mutableStateOf(false) }

    // Requirement #2 & #93: Android 13+ (API 33+) runtime notification permission launcher
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onNotificationPermissionResult(granted)
    }

    // Request POST_NOTIFICATIONS cleanly once the user accepts the Terms & enters the app
    LaunchedEffect(subscriptionState.hasAcceptedTerms, subscriptionState.showTermsPopupOnOpen) {
        if (subscriptionState.hasAcceptedTerms &&
            !subscriptionState.showTermsPopupOnOpen &&
            !hasRequestedNotifPermission &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !viewModel.updateNotifier.hasNotificationPermission()
        ) {
            hasRequestedNotifPermission = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val pillTabs = remember(strings) {
        listOf(
            PillNavTab(ROUTE_DASHBOARD, strings.tabHome, Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
            PillNavTab(ROUTE_DEBLOAT, strings.tabClean, Icons.Filled.CleaningServices, Icons.Outlined.CleaningServices),
            PillNavTab(ROUTE_THEMES, strings.tabLooks, Icons.Filled.GridView, Icons.Outlined.GridView),
            PillNavTab(ROUTE_REMOTE, strings.tabRemote, Icons.Filled.SettingsRemote, Icons.Outlined.SettingsRemote),
            PillNavTab(ROUTE_TOOLS, strings.tabTools, Icons.Filled.Build, Icons.Outlined.Build),
            PillNavTab(ROUTE_CLEANYOURTV, "CleanTV", Icons.Filled.Tv, Icons.Outlined.Tv)
        )
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.setAppInForeground(true)
                Lifecycle.Event.ON_PAUSE -> viewModel.setAppInForeground(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun launchTvMode() {
        context.startActivity(Intent(context, TvLauncherActivity::class.java))
    }

    // Requirement #1 & #84–#86: First-Launch / App-Open Terms & No-Login Device ID Subscription Popup
    TermsAndSubscriptionModal(
        state = subscriptionState,
        onRefreshDeviceIdStatus = viewModel::refreshDeviceIdSubscriptionStatus,
        onSelectPlan = viewModel::selectPlanForUpgrade,
        onUpgradeOrActivateDeviceId = viewModel::activateDeviceIdPlan,
        onRevokeToFreeLockedMode = viewModel::revokeDeviceIdPlanToFreeLocked,
        onAgreeAndContinue = viewModel::acceptTermsAndContinue,
        onDeclineAndExitApp = {
            // Requirement #1 & #84: Decline immediately exits/closes the app without saving consent
            viewModel.secureVault.saveTermsAcceptance(accepted = false)
            activity?.finishAffinity()
            Process.killProcess(Process.myPid())
            exitProcess(0)
        }
    )

    // 108-Layer Anti-Tamper Security Shield & Production Checklist Modal
    if (showSecurityShieldSheet) {
        SecurityShield108AuditSheet(
            report = securityReport,
            subscriptionState = subscriptionState,
            onDismiss = { showSecurityShieldSheet = false },
            onReRunAudit = viewModel::reRun108SecurityAudit,
            onOpenTermsAndSubscriptionModal = {
                showSecurityShieldSheet = false
                viewModel.openTermsAndSubscriptionModal()
            },
            onTriggerPlayStoreUpdateAlert = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !viewModel.updateNotifier.hasNotificationPermission()
                ) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    viewModel.triggerPlayStoreUpdateNotificationNow()
                }
            }
        )
    }

    if (showQuickSettings) {
        QuickSettingsBottomSheet(
            config = themeConfig,
            savedTvs = savedTvs,
            connectedIp = uiState.connectedTvIp,
            onDismiss = { showQuickSettings = false },
            onSelectLanguage = viewModel::setAppLanguage,
            onToggleLiveMirrorAuto = viewModel::setLiveMirrorAutoEnabled,
            onConnectSavedTv = { tv -> viewModel.connectToTv(tv.ipAddress, tv.port, tv.friendlyName) },
            onSaveCustomGeminiConfig = viewModel::setCustomGeminiConfig,
            onOpenSetupGuide = { navController.navigate(ROUTE_SETUP_GUIDE) }
        )
    }

    AllCleanProgressDialog(
        state = uiState.allCleanState,
        liveMirrorBytes = uiState.liveMirrorFrameBytes,
        onConfirmLauncherVisible = viewModel::confirmAllCleanLauncherVisible,
        onStopAndUndo = viewModel::stopAndUndoAllClean,
        onRefreshPreview = viewModel::refreshLiveMirrorNow,
        onConfirmSignatureReinstall = viewModel::confirmSignatureConflictReinstall,
        onDismissSignatureConflict = viewModel::dismissSignatureConflict,
        onRetryWithAutoFix = viewModel::retryAllCleanWithAutoFix,
        onVerifyAfterReboot = viewModel::verifyAfterTvReboot,
        onDismiss = viewModel::dismissAllCleanDialog
    )

    uiState.pendingRecipeConfirmation?.let { recipe ->
        AlertDialog(
            onDismissRequest = viewModel::dismissRecipeConfirmation,
            title = { Text("Run ${recipe.title} on TV?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(recipe.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    recipe.steps.forEachIndexed { idx, step ->
                        Text(
                            text = "${idx + 1}. ${step.title}" + if (step.modifiesSystemSettings) " (modifies TV setting)" else "",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (step.modifiesSystemSettings) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = viewModel::confirmRunAutomationRecipe,
                    modifier = Modifier.testTag("confirm_recipe_run_btn")
                ) { Text("Run Recipe") }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissRecipeConfirmation) { Text("Cancel") }
            }
        )
    }

    val isFullScreenRoute = currentRoute == ROUTE_SETUP_GUIDE || currentRoute == ROUTE_AI_ASSISTANT

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        when {
            currentRoute == ROUTE_SETUP_GUIDE -> {
                BackHandler { navController.popBackStack() }
                SetupGuideScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onJumpToScan = {
                        navController.popBackStack()
                        navigateToTab(ROUTE_DASHBOARD)
                        viewModel.startDiscovery(true)
                    },
                    onJumpToLauncherPush = {
                        navController.popBackStack()
                        navigateToTab(ROUTE_THEMES)
                    }
                )
            }

            currentRoute == ROUTE_AI_ASSISTANT -> {
                BackHandler { navController.popBackStack() }
                AiAssistantScreen(
                    uiState = uiState,
                    onNavigateBack = { navController.popBackStack() },
                    onSendPrompt = viewModel::sendAiCommand
                )
            }

            else -> {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    topBar = {
                        TopAppBar(
                            title = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.app_name),
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    val connected = uiState.connectionStatus == ConnectionStatus.CONNECTED
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(
                                                if (connected) extended.success.copy(alpha = 0.18f)
                                                else MaterialTheme.colorScheme.surfaceVariant
                                            )
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(if (connected) extended.success else MaterialTheme.colorScheme.primary)
                                            )
                                            Text(
                                                text = if (connected) uiState.connectedTvIp else "Wi-Fi",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (connected) extended.success else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            },
                            actions = {
                                FilledTonalButton(
                                    onClick = { showSecurityShieldSheet = true },
                                    modifier = Modifier.testTag("topbar_security_shield_button")
                                ) {
                                    Icon(
                                        Icons.Filled.Security,
                                        contentDescription = "Open 108-Layer Security Shield & Device ID Subscription",
                                        tint = if (subscriptionState.isPremiumUnlocked) extended.success else extended.glowStart,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (subscriptionState.isPremiumUnlocked) "PRO • 108" else "108",
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Spacer(Modifier.width(4.dp))
                                FilledTonalButton(
                                    onClick = { navController.navigate(ROUTE_AI_ASSISTANT) },
                                    modifier = Modifier.testTag("topbar_ai_button")
                                ) {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = "Open AI TV Auto-Pilot", modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("AI", fontWeight = FontWeight.ExtraBold)
                                }
                                IconButton(
                                    onClick = { showQuickSettings = true },
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("topbar_quick_settings_button")
                                ) {
                                    Icon(Icons.Outlined.Settings, contentDescription = strings.settingsTitle)
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
                        )
                    },
                    bottomBar = {
                        if (!useNavRail && !isFullScreenRoute) {
                            FloatingPillBottomNav(
                                tabs = pillTabs,
                                currentRoute = currentRoute,
                                onSelectTab = ::navigateToTab
                            )
                        }
                    }
                ) { innerPadding ->
                    Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                        if (useNavRail) {
                            NavigationRail(containerColor = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxHeight()) {
                                pillTabs.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateToTab(tab.route) },
                                        icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = tab.label) },
                                        label = { Text(tab.label) },
                                        modifier = Modifier.testTag("rail_tab_${tab.route}")
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.fillMaxSize().weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Play Store In-App Update Prompt & Notification Trigger Banner (Requirement #2 & #93–#100)
                            Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                                PlayStoreUpdateBannerCard(
                                    updateInfo = playUpdateInfo,
                                    onOpenPlayStore = {
                                        viewModel.updateNotifier.openPlayStoreListingSafely(context)
                                    },
                                    onTriggerPlayUpdateNotification = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                            !viewModel.updateNotifier.hasNotificationPermission()
                                        ) {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            viewModel.triggerPlayStoreUpdateNotificationNow()
                                        }
                                    },
                                    onDismissBanner = viewModel::dismissPlayStoreUpdateBanner
                                )
                            }

                            AnimatedVisibility(visible = !uiState.statusBanner.isNullOrBlank()) {
                                Surface(
                                    color = if (uiState.isStatusError) extended.danger.copy(alpha = 0.16f) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                    border = BorderStroke(1.dp, if (uiState.isStatusError) extended.danger.copy(alpha = 0.6f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = uiState.statusBanner.orEmpty(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        IconButton(onClick = viewModel::dismissBanner, modifier = Modifier.size(32.dp)) {
                                            Icon(Icons.Filled.Close, contentDescription = "Dismiss", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }

                            Box(modifier = Modifier.fillMaxSize().widthIn(max = 760.dp)) {
                                NavHost(navController = navController, startDestination = ROUTE_DASHBOARD) {
                                    composable(ROUTE_DASHBOARD) {
                                        DashboardScreen(
                                            uiState = uiState,
                                            config = themeConfig,
                                            savedTvs = savedTvs,
                                            onStartScan = { viewModel.startDiscovery(themeConfig.autoConnectEnabled) },
                                            onStopScan = viewModel::stopDiscovery,
                                            onConnectTv = { ip, port, name -> viewModel.connectToTv(ip, port, name) },
                                            onConnectWireless = viewModel::connectWirelessDebugging,
                                            onDisconnectTv = viewModel::disconnectTv,
                                            onRemoveSavedTv = viewModel::removeSavedTv,
                                            onToggleAutoConnect = viewModel::setAutoConnect,
                                            onToggleAutoMaintain = viewModel::setAutoMaintain,
                                            onToggleLiveMirrorPause = viewModel::toggleLiveMirrorPause,
                                            onRefreshLiveMirror = viewModel::refreshLiveMirrorNow,
                                            onLiveMirrorTap = viewModel::injectAirMouseTap,
                                            onSendRemoteKey = viewModel::sendRemoteKey,
                                            onRunMacro = viewModel::runMacro,
                                            onRefreshTelemetry = viewModel::refreshTelemetry,
                                            onOpenAiAutoPilot = { navController.navigate(ROUTE_AI_ASSISTANT) },
                                            onOpenSetupGuide = { navController.navigate(ROUTE_SETUP_GUIDE) },
                                            onOpenCleanTab = { navigateToTab(ROUTE_DEBLOAT) },
                                            onOpenRemoteTab = { navigateToTab(ROUTE_REMOTE) },
                                            onOpenToolsTab = { navigateToTab(ROUTE_TOOLS) },
                                            onOpenThemeStudio = { navigateToTab(ROUTE_THEMES) },
                                            onRunQuickOtaAudit = viewModel::runPostUpdateAudit,
                                            onStartAllClean = { viewModel.startAllCleanCleanYourTv() },
                                            onInstallMyTvLauncherDefault = viewModel::installMyTvLauncherAsDefaultHome,
                                            onInstallCleanYourTvPlusMyTv = viewModel::installCleanYourTvPlusMyTvLauncher,
                                            onLaunchTvPreview = ::launchTvMode,
                                            onLaunchTvApp = viewModel::launchTvApp,
                                            onRunMultiTvCheck = viewModel::runMultiTvStatusSweep,
                                            onClearLogs = viewModel::clearLogs
                                        )
                                    }
                                    composable(ROUTE_DEBLOAT) {
                                        DebloatScreen(
                                            uiState = uiState,
                                            snapshots = snapshots,
                                            pendingTasks = pendingTasks,
                                            onSelectBrand = viewModel::selectBrand,
                                            onToggleCategory = viewModel::toggleCategory,
                                            onToggleRule = viewModel::toggleRulePackage,
                                            onRunOptimize = viewModel::requestSafeOptimization,
                                            onRunQuickBoost = viewModel::runQuickMeasuredBoost,
                                            onRestoreAnimations = viewModel::restoreDefaultAnimations,
                                            onDismissWifiTrap = viewModel::dismissWifiTrapWarning,
                                            onConfirmSkipWifiTrap = viewModel::confirmOptimizeSkippingWifiTrap,
                                            onConfirmIncludeWifiTrap = viewModel::confirmOptimizeIncludingWifiTrap,
                                            onRunOtaAudit = viewModel::runPostUpdateAudit,
                                            onUndoRestore = viewModel::undoEverythingRestore,
                                            onExportProfileJson = viewModel::exportDebloatProfileToUri,
                                            onImportProfileJson = viewModel::importDebloatProfileFromUri,
                                            onDisableUsbDebugging = viewModel::disableAdbDebuggingForUsbPower,
                                            onDeepTrimCache = viewModel::deepTrimCache,
                                            onCleanOrphanApks = viewModel::cleanOrphanApks,
                                            onKillRetailDemo = viewModel::killRetailDemo,
                                            onSetAppsOnlyMode = viewModel::setGoogleTvAppsOnly,
                                            onSilenceDropboxLogs = viewModel::silenceDropboxLogs,
                                            onBlockWakelocks = viewModel::blockHeavyWakelocks,
                                            onSetAnimationSpeed = viewModel::setAnimationSpeed,
                                            onSetDisplayDpi = viewModel::setDisplayDpi,
                                            onSetOverscan = viewModel::setOverscan,
                                            onSetSleepTimer = viewModel::setSleepTimer,
                                            onSetBgProcessLimit = viewModel::setBackgroundProcessLimit,
                                            onAutoDetectBrand = viewModel::autoDetectBrandNow,
                                            onRunDnsBenchmark = viewModel::runTvDnsBenchmark,
                                            onAnalyzeTopStorage = viewModel::analyzeTopStorageApps
                                        )
                                    }
                                    composable(ROUTE_THEMES) {
                                        ThemeAndLauncherScreen(
                                            uiState = uiState,
                                            config = themeConfig,
                                            onSelectThemeId = viewModel::setThemeId,
                                            onSelectSurfaceMode = viewModel::setSurfaceMode,
                                            onToggleCartoonUi = viewModel::setCartoonUiEnabled,
                                            onApplyLauncherLook = viewModel::applyLauncherLook,
                                            onRunGitHubRepo = { repoUrl -> viewModel.startAllCleanCleanYourTv(repoUrl) },
                                            onInspectGitHubRepo = viewModel::inspectGitHubRepo,
                                            onSelectLocalLauncherApk = viewModel::selectLocalLauncherApk,
                                            onRefreshInstalledLaunchers = viewModel::refreshInstalledLaunchers,
                                            onSwitchInstalledLauncher = viewModel::switchToInstalledLauncher,
                                            onExportUnifiedProfile = viewModel::exportDebloatProfileToUri,
                                            onImportUnifiedProfile = viewModel::importDebloatProfileFromUri,
                                            onSaveGitHubRepoUrl = viewModel::setGithubRepoUrl,
                                            onPushCustomPhotoWallpaper = viewModel::pushCustomPhotoWallpaper,
                                            onInstallWallpaper = viewModel::installWallpaperOnTv,
                                            onGenerateAiWallpaper = viewModel::generateAiWallpaper,
                                            onInstallAiWallpaper = viewModel::installGeneratedAiWallpaper,
                                            onResetAiWallpaper = viewModel::resetAiWallpaperState,
                                            onSetTvInfoWidgets = viewModel::setTvInfoWidgets,
                                            onSetAppSortOrder = viewModel::setAppSortOrder,
                                            onTogglePinApp = viewModel::togglePinTvApp,
                                            onToggleHideApp = viewModel::toggleHideTvApp,
                                            onRenameApp = viewModel::renameTvApp,
                                            onPushPhotoAlbum = viewModel::pushPhotoAlbum,
                                            onDockCountChange = viewModel::setDockCount,
                                            onSelectBootTarget = viewModel::setBootTarget,
                                            onToggleOledShift = viewModel::setOledPixelShift,
                                            onSetKidsMode = viewModel::setKidsMode,
                                            onPushLauncherToTv = viewModel::pushMyTvLauncherToTv,
                                            onSyncConfigNow = viewModel::syncThemeConfigNow,
                                            onPreviewTvLauncher = ::launchTvMode,
                                            onPullTwoWaySync = viewModel::pullTvHomeStateTwoWaySync,
                                            onSideloadApkFromUrl = viewModel::sideloadApkFromUrl,
                                            onSetBootAutoStartPkg = viewModel::setBootAutoStartApp
                                        )
                                    }
                                    composable(ROUTE_REMOTE) {
                                        RemoteScreen(
                                            uiState = uiState,
                                            leftHanded = themeConfig.leftHandedRemote,
                                            onToggleLeftHanded = viewModel::setLeftHandedRemote,
                                            onSetInputMode = viewModel::setRemoteInputMode,
                                            onSendKey = viewModel::sendRemoteKey,
                                            onSendText = { text, pressEnter -> viewModel.sendTextToTv(text, pressEnter) },
                                            onAirMouseTap = viewModel::injectAirMouseTap,
                                            onToggleLiveMirrorPause = viewModel::toggleLiveMirrorPause,
                                            onRefreshLiveMirror = viewModel::refreshLiveMirrorNow,
                                            onKillForegroundApp = viewModel::killForegroundApp,
                                            onCaptureScreenshot = viewModel::captureTvScreenshot,
                                            onDismissScreenshot = viewModel::dismissScreenshot,
                                            onSendWakeOnLan = viewModel::sendWakeOnLan,
                                            onLaunchTvApp = viewModel::launchTvApp,
                                            onPickTv = { navigateToTab(ROUTE_DASHBOARD) },
                                            appRenames = themeConfig.appRenames,
                                            onRunMacro = viewModel::runMacro,
                                            onCastUrlToTv = viewModel::castUrlToTv,
                                            onRecordTvClip = viewModel::recordTvScreen10sClip,
                                            onSendTvAlertToast = viewModel::sendFloatingGlassToastToTv,
                                            onSwitchHardwareInput = viewModel::switchHardwareTvInput
                                        )
                                    }
                                    composable(ROUTE_TOOLS) {
                                        ToolsScreen(
                                            uiState = uiState,
                                            config = themeConfig,
                                            onStartAllClean = { viewModel.startAllCleanCleanYourTv() },
                                            onPushFile = viewModel::pushFileToTv,
                                            onInstallRemoteApk = viewModel::installRemoteApk,
                                            onSetPrivateDns = viewModel::setPrivateDns,
                                            onSetButtonRemap = viewModel::setButtonRemap,
                                            onCastUrl = viewModel::castUrlToTv,
                                            onRunShell = viewModel::runCustomAdbShell,
                                            onRefreshApps = viewModel::refreshTvApps,
                                            onLaunchApp = viewModel::launchTvApp,
                                            onForceStopApp = viewModel::forceStopTvApp,
                                            onClearAppCache = viewModel::clearAppCache,
                                            onGrantPermissions = viewModel::grantSpecialPermissions,
                                            onToggleAppEnabled = viewModel::toggleTvAppEnabled,
                                            onUninstallSingleApp = viewModel::uninstallSingleTvApp,
                                            onRestoreAllDisabledApps = viewModel::restoreAllDisabledApps,
                                            onToggleBatchApp = viewModel::toggleBatchAppSelection,
                                            onClearBatchSelection = viewModel::clearBatchSelection,
                                            onBatchUninstallSelected = viewModel::batchUninstallSelectedApps,
                                            onExtractApkToUri = viewModel::extractTvApkToUri,
                                            onToggleDynamicAppGlow = viewModel::setDynamicAppGlow,
                                            onToggleAddon = viewModel::toggleAddon,
                                            onRunAddonQuickAction = viewModel::runAddonQuickAction,
                                            onToggleNightBlueLightFilter = viewModel::toggleNightBlueLightFilter,
                                            onToggleAudioOnlyScreenOff = viewModel::toggleAudioOnlyScreenOffMode,
                                            onToggleLiveFpsOverlay = viewModel::toggleLiveFpsGpuBars,
                                            onSetCustomResolution = viewModel::setTvCustomResolution,
                                            onSetFontScale = viewModel::setTvFontScale,
                                            onSetNightVolumeCap = viewModel::setNightVolumeCap,
                                            onShowCalibrationSlide = viewModel::showCalibrationTestSlideOnTv,
                                            onRunAudioDelaySyncBeep = viewModel::runAudioDelaySyncBeep,
                                            onSwitchHardwareInput = viewModel::switchHardwareTvInput,
                                            onBrowseTvDirectory = viewModel::browseTvDirectory,
                                            onUploadFileToCurrentTvFolder = viewModel::pushFileToCurrentTvFolder,
                                            onDeleteTvRemoteEntry = viewModel::deleteTvRemoteEntry,
                                            onRunSpeedProbe = viewModel::runTvInternetSpeedProbe,
                                            onRunDnsBenchmark = viewModel::runTvDnsBenchmark,
                                            onFixClockAndCaptivePortal = viewModel::fixTvClockAndCaptivePortal,
                                            onSendWakeOnLan = viewModel::sendWakeOnLanToTv,
                                            onSendFloatingToast = viewModel::sendFloatingGlassToastToTv,
                                            onInspectHardwareAndWidevine = viewModel::inspectFullHardwareAndWidevine,
                                            onInspectLocalWidevine = viewModel::inspectLocalDeviceWidevine,
                                            onWidevineReportCopied = viewModel::onWidevineReportCopied,
                                            onRefreshLogcatErrors = viewModel::refreshLiveLogcatErrors,
                                            onRunPowerCommand = viewModel::runPowerMenuCommand
                                        )
                                    }
                                    composable(ROUTE_CLEANYOURTV) {
                                        CleanYourTvTabScreen(
                                            uiState = uiState,
                                            savedTvs = savedTvs,
                                            snapshots = snapshots,
                                            onRefreshWifiAndScan = viewModel::refreshWifiAndScanForCleanYourTv,
                                            onConnectTv = { ip, port, name -> viewModel.connectToTv(ip, port, name) },
                                            onSelectBrand = viewModel::selectBrand,
                                            onSelectLocalCleanYourTvApk = viewModel::selectLocalLauncherApk,
                                            onInspectOfficialGitHub = {
                                                viewModel.inspectGitHubRepo(CleanYourTvEngine.DEFAULT_GITHUB_REPO_URL)
                                            },
                                            onUpdateCleanTvDraft = { transform -> viewModel.updateCleanTvDraft(transform = transform) },
                                            onAddDockApp = viewModel::addCleanTvDockApp,
                                            onRemoveDockApp = viewModel::removeCleanTvDockApp,
                                            onMoveDockApp = viewModel::moveCleanTvDockApp,
                                            onToggleHiddenApp = viewModel::toggleCleanTvHiddenApp,
                                            onRenameApp = viewModel::setCleanTvCustomAppName,
                                            onToggleModule = viewModel::toggleCleanTvModule,
                                            onSetActiveHomeMode = viewModel::setCleanTvActiveHomeMode,
                                            onSendLookToTv = viewModel::sendCleanTvLookToTv,
                                            onPutBackEarlierLook = viewModel::putBackEarlierCleanTvLook,
                                            onStartSeventeenStepSetup = viewModel::startCleanYourTvSeventeenStepSetup,
                                            onStopAndUndoSetup = viewModel::stopAndUndoCleanYourTvSetup,
                                            onDismissPipelineScreen = viewModel::dismissCleanYourTvPipelineScreen,
                                            onCreateRestorePoint = viewModel::createCleanYourTvRestorePointNow,
                                            onRestoreSnapshot = viewModel::undoEverythingRestore,
                                            onPutEverythingBack = viewModel::restoreEverythingForCleanYourTvTab,
                                            onScanLeftovers = viewModel::scanCleanYourTvLeftovers,
                                            onCleanLeftovers = viewModel::cleanCleanYourTvLeftovers,
                                            onRefreshDisabledApps = viewModel::refreshCleanYourTvDisabledApps,
                                            onReEnableApp = viewModel::reEnableCleanYourTvApp,
                                            onCheckUpdates = viewModel::checkCleanYourTvUpdates,
                                            onBuildDiagnosticReport = viewModel::buildCleanYourTvDiagnosticReport,
                                            onResetPhoneKey = viewModel::resetCleanYourTvPhoneKey,
                                            onDeleteEverything = viewModel::deleteEverythingCleanYourTv
                                        )
                                    }
                                    composable(ROUTE_SETUP_GUIDE) {}
                                    composable(ROUTE_AI_ASSISTANT) {}
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
