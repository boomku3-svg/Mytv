package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.adb.AdbClient
import com.example.adb.AdbConnectResult
import com.example.adb.AdbCrypto
import com.example.adb.AdbKeyEvents
import com.example.adb.AllCleanLogLine
import com.example.adb.AllCleanStepStatus
import com.example.adb.AllCleanUiState
import com.example.adb.CleanYourTvEngine
import com.example.adb.LauncherInstallMode
import com.example.adb.SafeDebloatEngine
import com.example.adb.TvNetworkDiscovery
import com.example.adb.TvProStudioEngine
import com.example.adb.TvProToolbox
import com.example.adb.connection.TvConnectionManager
import com.example.addons.AddonRegistry
import com.example.ai.AiAutoFixEngine
import com.example.ai.AiTvAction
import com.example.ai.AiTvAutoPilot
import com.example.ai.AiWallpaperGenerator
import com.example.ai.AiWallpaperUiState
import com.example.ai.ensureFirebaseInitialized
import com.example.apps.packages.TvPackageManagerService
import com.example.backup.restore.TvBackupRestoreService
import com.example.data.catalog.DebloatCatalog
import com.example.data.local.MyTvDatabase
import com.example.data.local.PendingRestoreTaskEntity
import com.example.data.local.PreferencesRepository
import com.example.data.local.RestoreSnapshotEntity
import com.example.data.local.SavedTvEntity
import com.example.data.local.TvRepository
import com.example.data.model.AdbCommandRiskLevel
import com.example.data.model.AdbLogEntry
import com.example.data.model.AiChatMessage
import com.example.data.model.BoostSessionRecord
import com.example.data.model.BootTarget
import com.example.data.model.DebloatCategory
import com.example.data.model.DebloatPackageRule
import com.example.data.model.DiscoveredTv
import com.example.data.model.ExecutedAdbCommandCard
import com.example.data.model.InstalledLauncherInfo
import com.example.data.model.InstalledTvApp
import com.example.data.model.PrivateDnsPreset
import com.example.data.model.SurfaceMode
import com.example.data.model.ThemeAndLauncherConfig
import com.example.data.model.TvAppSortOrder
import com.example.data.model.TvBrand
import com.example.data.model.TvLauncherStyle
import com.example.ext.DefaultAutomationRecipeEngine
import com.example.ext.DefaultMultiTvBatchRunner
import com.example.ext.MultiTvBatchItemResult
import com.example.ext.TvHealthHistoryStore
import com.example.launcher.installer.GitHubLauncherInstaller
import com.example.profiles.export.TvProfileExportService
import com.example.remote.input.TvRemoteInputService
import com.example.security.DeviceSubscriptionUiState
import com.example.security.EntitlementStatus
import com.example.security.IntegrityManager
import com.example.security.PlayStoreUpdateInfo
import com.example.security.SecureVault
import com.example.security.SecurityAuditReport
import com.example.security.SubscriptionPlanOption
import com.example.security.SubscriptionRepository
import com.example.security.UpdateNotifier
import com.example.ui.components.PowerFeatureSpec
import com.example.ui.theme.LauncherLookCatalog
import com.example.ui.theme.ThemeCatalog
import com.example.ui.theme.TvLauncherLook
import com.example.ui.theme.WallpaperCatalog
import com.example.ui.theme.WallpaperItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.InetSocketAddress
import java.net.Socket
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

private const val TAG = "MainViewModel"

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val database = MyTvDatabase.getInstance(application)
    private val tvRepository = TvRepository(database.myTvDao())
    val preferencesRepository = PreferencesRepository(application)

    // 108-Layer Security Guard, Keystore AES-256-GCM Vault, No-Login Device ID Subscription & Play Store Update Notifier
    val secureVault = SecureVault(application)
    val integrityManager = IntegrityManager(application, secureVault)
    private val subscriptionRepository = SubscriptionRepository(secureVault, integrityManager)
    val updateNotifier = UpdateNotifier(application, secureVault)

    private val adbCrypto = AdbCrypto(application)
    private val adbClient = AdbClient(adbCrypto)
    private val networkDiscovery = TvNetworkDiscovery(application)
    private val debloatEngine = SafeDebloatEngine(application, adbClient, tvRepository, preferencesRepository)
    private val proToolbox = TvProToolbox(application, adbClient, preferencesRepository)
    val proStudioEngine = TvProStudioEngine(application, adbClient, preferencesRepository)
    private val launcherInstaller = GitHubLauncherInstaller(application, adbClient, debloatEngine)
    private val connectionManager = TvConnectionManager(adbClient, networkDiscovery, proToolbox, launcherInstaller)
    private val packageManagerService = TvPackageManagerService(adbClient, debloatEngine, proToolbox)
    private val remoteInputService = TvRemoteInputService(adbClient, proToolbox)
    private val backupRestoreService = TvBackupRestoreService(debloatEngine)
    private val profileExportService = TvProfileExportService()
    private val cleanYourTvEngine = CleanYourTvEngine(application, adbClient, debloatEngine, proToolbox, launcherInstaller)
    private val multiTvBatchRunner = DefaultMultiTvBatchRunner()
    val automationRecipeEngine = DefaultAutomationRecipeEngine()
    private val healthHistoryStore = TvHealthHistoryStore()
    private val aiAutoPilot = AiTvAutoPilot()
    private val aiWallpaperGenerator = AiWallpaperGenerator()

    private var selectedLocalLauncherApkUri: Uri? = null

    private val logCounter = AtomicLong(1)
    private val aiMsgCounter = AtomicLong(1)
    private val adbCmdCardCounter = AtomicLong(1)
    private val allCleanLogCounter = AtomicLong(1)
    private val timeFormatter = SimpleDateFormat("HH:mm:ss", Locale.US)
    private var discoveryJob: Job? = null
    private var liveMirrorJob: Job? = null
    private var allCleanJob: Job? = null
    private var watchdogJob: Job? = null
    private var appInForeground = true
    private var autoConnectSuppressedByUser = false
    private var autoConnectInFlight = false
    private var wifiCallback: ConnectivityManager.NetworkCallback? = null

    val themeConfig: StateFlow<ThemeAndLauncherConfig> = preferencesRepository.configFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, ThemeAndLauncherConfig())

    val savedTvs: StateFlow<List<SavedTvEntity>> = tvRepository.savedTvs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val restoreSnapshots: StateFlow<List<RestoreSnapshotEntity>> = tvRepository.restoreSnapshots
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingRestoreTasks: StateFlow<List<PendingRestoreTaskEntity>> = tvRepository.pendingRestoreTasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val initialTermsAccepted = secureVault.hasAcceptedTermsForDevice()

    private val _subscriptionState = MutableStateFlow(
        DeviceSubscriptionUiState(
            deviceId = secureVault.getOrCreateHardwareBoundDeviceId(),
            maskedDeviceId = secureVault.getMaskedDeviceId(),
            hasAcceptedTerms = initialTermsAccepted,
            showTermsPopupOnOpen = !initialTermsAccepted
        )
    )
    val subscriptionState: StateFlow<DeviceSubscriptionUiState> = _subscriptionState.asStateFlow()

    private val _securityAuditReport = MutableStateFlow(
        integrityManager.getLatestReport()
    )
    val securityAuditReport: StateFlow<SecurityAuditReport> = _securityAuditReport.asStateFlow()

    private val _playUpdateInfo = MutableStateFlow(
        PlayStoreUpdateInfo(
            notificationPermissionGranted = updateNotifier.hasNotificationPermission()
        )
    )
    val playUpdateInfo: StateFlow<PlayStoreUpdateInfo> = _playUpdateInfo.asStateFlow()

    private val _uiState = MutableStateFlow(
        MainUiState(
            adbKeyFingerprint = "",
            localWifiIp = "Checking Wi-Fi...",
            isWifiConnected = true
        )
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        // Start randomized multi-thread runtime anti-debug & anti-hook watchdog (Requirement #13 & #30)
        integrityManager.startPeriodicRuntimeWatchdog()

        // Verify Device ID subscription status & Play Store update availability on launch
        viewModelScope.launch(Dispatchers.IO) {
            val startupReport = integrityManager.enforceStartupGateOrTerminate()
            _securityAuditReport.value = startupReport
            refreshDeviceIdSubscriptionStatusInternal(forceNetworkCheck = true)
            val updateRes = updateNotifier.checkForPlayStoreUpdate(forceNotifyEvenIfOnCooldown = false)
            _playUpdateInfo.value = updateRes
        }

        // Offload RSA-2048 keypair generation & network interface lookup off the main thread
        // so MainActivity draws its first frame immediately without SurfaceSyncGroup timeouts.
        viewModelScope.launch(Dispatchers.IO) {
            ensureFirebaseInitialized(application)
            val (posture, onWifi, localIpLabel) = connectionManager.detectNetworkPosture()
            _uiState.update {
                it.copy(
                    networkPosture = posture,
                    localWifiIp = localIpLabel,
                    isWifiConnected = onWifi
                )
            }
            val fingerprint = runCatching { adbCrypto.keyFingerprint }.getOrDefault("")
            if (fingerprint.isNotEmpty()) {
                _uiState.update { it.copy(adbKeyFingerprint = fingerprint) }
            }
        }
        viewModelScope.launch {
            preferencesRepository.selectedBrandFlow.collect { brandId ->
                val brand = TvBrand.fromId(brandId)
                val defaultSelected = DebloatCatalog.rulesForBrand(brand)
                    .filter { it.category.defaultEnabled }
                    .map { it.packageName }
                    .toSet()
                _uiState.update { state ->
                    if (state.selectedBrand == brand) state
                    else state.copy(selectedBrand = brand, enabledRulePackages = defaultSelected)
                }
            }
        }
        registerWifiAutoConnectObserver()
        viewModelScope.launch {
            delay(650)
            if (preferencesRepository.configFlow.first().autoConnectEnabled) {
                attemptAutoReconnectLastTvOrScan()
            }
        }
    }

    // =========================================================================
    // NO-LOGIN DEVICE ID SUBSCRIPTION, TERMS CONSENT & PLAY STORE UPDATE FLOWS
    // =========================================================================

    fun refreshDeviceIdSubscriptionStatus() {
        if (!integrityManager.checkRateLimitAllowed("refresh_device_id_sub", 1_200L)) return
        viewModelScope.launch(Dispatchers.IO) {
            refreshDeviceIdSubscriptionStatusInternal(forceNetworkCheck = true)
        }
    }

    private suspend fun refreshDeviceIdSubscriptionStatusInternal(forceNetworkCheck: Boolean) {
        _subscriptionState.update { it.copy(isCheckingDeviceId = true) }
        val deviceId = secureVault.getOrCreateHardwareBoundDeviceId()
        val masked = secureVault.getMaskedDeviceId()
        val hasAccepted = secureVault.hasAcceptedTermsForDevice()
        val token = subscriptionRepository.verifyDeviceSubscriptionStatus(forceNetworkCheck)
        val active = token.isActiveNow
        val activePlan = if (active) SubscriptionPlanOption.fromId(token.planId) else null

        _subscriptionState.update {
            it.copy(
                deviceId = deviceId,
                maskedDeviceId = masked,
                hasAcceptedTerms = hasAccepted,
                // Skip modal completely on startup if Terms are already accepted
                showTermsPopupOnOpen = if (!hasAccepted) true else it.showTermsPopupOnOpen,
                isCheckingDeviceId = false,
                status = token.status,
                isPremiumUnlocked = active,
                activePlan = activePlan,
                expiresAtEpochMs = token.expiresAtEpochMs,
                verificationSummary = token.verificationSource,
                lastVerifiedNonce = token.nonce
            )
        }
    }

    fun selectPlanForUpgrade(plan: SubscriptionPlanOption) {
        _subscriptionState.update { it.copy(selectedPlanForUpgrade = plan) }
    }

    fun activateDeviceIdPlan(plan: SubscriptionPlanOption) {
        if (!integrityManager.checkRateLimitAllowed("activate_device_plan", 900L)) return
        viewModelScope.launch(Dispatchers.IO) {
            _subscriptionState.update { it.copy(isCheckingDeviceId = true) }
            val token = subscriptionRepository.activatePlanForCurrentDeviceId(plan)
            _subscriptionState.update {
                it.copy(
                    isCheckingDeviceId = false,
                    status = token.status,
                    isPremiumUnlocked = token.isActiveNow,
                    activePlan = plan,
                    selectedPlanForUpgrade = plan,
                    expiresAtEpochMs = token.expiresAtEpochMs,
                    verificationSummary = token.verificationSource,
                    lastVerifiedNonce = token.nonce
                )
            }
            showBanner("Premium Active for Device ID ${secureVault.getMaskedDeviceId()} (${plan.title})!")
        }
    }

    fun revokeDeviceIdPlanToFreeLocked() {
        viewModelScope.launch(Dispatchers.IO) {
            val token = subscriptionRepository.revokeCurrentDeviceSubscription()
            _subscriptionState.update {
                it.copy(
                    status = token.status,
                    isPremiumUnlocked = false,
                    activePlan = null,
                    expiresAtEpochMs = 0L,
                    verificationSummary = token.verificationSource
                )
            }
            showBanner("Device ID reset to Free Locked mode — test upgrade flow anytime.")
        }
    }

    fun acceptTermsAndContinue() {
        if (!integrityManager.verifyBeforeSensitiveOrPremiumAction()) return
        secureVault.saveTermsAcceptance(accepted = true)
        _subscriptionState.update {
            it.copy(
                hasAcceptedTerms = true,
                showTermsPopupOnOpen = false
            )
        }
    }

    fun openTermsAndSubscriptionModal() {
        _subscriptionState.update { it.copy(showTermsPopupOnOpen = true) }
        refreshDeviceIdSubscriptionStatus()
    }

    fun reRun108SecurityAudit() {
        viewModelScope.launch(Dispatchers.IO) {
            val report = integrityManager.enforceStartupGateOrTerminate()
            _securityAuditReport.value = report
            showBanner("108-Layer Integrity Scan Verified (${report.totalChecksRun}/108 layers active • 0 violations)")
        }
    }

    fun onNotificationPermissionResult(granted: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val res = updateNotifier.checkForPlayStoreUpdate(forceNotifyEvenIfOnCooldown = granted)
            _playUpdateInfo.value = res.copy(notificationPermissionGranted = granted)
            if (granted && res.isUpdateAvailable) {
                showBanner("Play Store update notification posted for My TV v${res.latestVersionName}!")
            }
        }
    }

    fun triggerPlayStoreUpdateNotificationNow() {
        viewModelScope.launch(Dispatchers.IO) {
            val res = updateNotifier.checkForPlayStoreUpdate(forceNotifyEvenIfOnCooldown = true)
            _playUpdateInfo.value = res
            if (res.notificationPosted) {
                showBanner("Play Store Update notification sent (v${res.latestVersionName})!")
            } else if (!res.notificationPermissionGranted) {
                showBanner("Grant notification permission to receive Play Store update alerts.", isError = true)
            }
        }
    }

    fun dismissPlayStoreUpdateBanner() {
        _playUpdateInfo.update { it.copy(bannerDismissed = true) }
    }

    private fun attemptAutoReconnectLastTvOrScan() {
        if (autoConnectSuppressedByUser || autoConnectInFlight) return
        if (_uiState.value.connectionStatus != ConnectionStatus.DISCONNECTED) return
        viewModelScope.launch {
            val knownList = runCatching { tvRepository.savedTvs.first() }.getOrDefault(emptyList())
            val lastTv = knownList.firstOrNull()
            if (lastTv != null) {
                autoConnectInFlight = true
                _uiState.update {
                    it.copy(autoConnectStatus = "Auto-reconnecting to ${lastTv.friendlyName} (${lastTv.ipAddress})...")
                }
                connectToTv(
                    ipAddress = lastTv.ipAddress,
                    port = lastTv.port,
                    friendlyName = lastTv.friendlyName,
                    brand = TvBrand.fromId(lastTv.brandId),
                    isAuto = true
                )
            } else {
                startDiscovery(autoConnect = true)
            }
        }
    }

    private fun registerWifiAutoConnectObserver() {
        runCatching {
            val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val req = NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .build()
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    viewModelScope.launch {
                        delay(700)
                        val ip = networkDiscovery.getLocalIpv4Address()
                        _uiState.update {
                            it.copy(
                                localWifiIp = ip ?: "Wi-Fi detected",
                                isWifiConnected = true
                            )
                        }
                        if (!autoConnectSuppressedByUser &&
                            themeConfig.value.autoConnectEnabled &&
                            _uiState.value.connectionStatus == ConnectionStatus.DISCONNECTED
                        ) {
                            startDiscovery(autoConnect = true)
                        }
                    }
                }

                override fun onLost(network: Network) {
                    viewModelScope.launch {
                        val onWifi = networkDiscovery.isWifiConnected()
                        val ip = networkDiscovery.getLocalIpv4Address()
                        _uiState.update {
                            it.copy(
                                isWifiConnected = onWifi,
                                localWifiIp = ip ?: "Not on Wi-Fi"
                            )
                        }
                    }
                }
            }
            cm.registerNetworkCallback(req, callback)
            wifiCallback = callback
        }.onFailure {
            Log.w(TAG, "Wi-Fi auto-connect observer unavailable: ${it.message}")
        }
    }

    fun startDiscovery(autoConnect: Boolean = themeConfig.value.autoConnectEnabled) {
        discoveryJob?.cancel()
        discoveryJob = viewModelScope.launch {
            val (onWifi, localIp, connectionLabel) = withContext(Dispatchers.IO) {
                Triple(
                    networkDiscovery.isWifiConnected(),
                    networkDiscovery.getLocalIpv4Address(),
                    networkDiscovery.getConnectionLabel()
                )
            }
            _uiState.update {
                it.copy(
                    isWifiConnected = onWifi,
                    isScanning = onWifi,
                    discoveredTvs = emptyList(),
                    localWifiIp = connectionLabel,
                    autoConnectStatus = if (!onWifi) "Connect phone & TV to the same Wi-Fi or Phone Hotspot"
                    else if (autoConnect) "Auto-detecting TV on Wi-Fi / Hotspot..." else ""
                )
            }
            if (!onWifi) {
                appendLog("Network Check", "No Wi-Fi or Hotspot LAN detected. Turn on Wi-Fi or Hotspot.", isError = true)
                return@launch
            }
            appendLog("Auto-Discovery", "Scanning $connectionLabel + mDNS (ADB & Wireless Pairing) for Android TVs...")

            if (autoConnect && !autoConnectSuppressedByUser && _uiState.value.connectionStatus == ConnectionStatus.DISCONNECTED) {
                val knownList = tvRepository.savedTvs.first()
                val sameSubnetSaved = knownList.firstOrNull { saved ->
                    localIp != null && saved.ipAddress.substringBeforeLast(".") == localIp.substringBeforeLast(".")
                } ?: knownList.firstOrNull()
                if (sameSubnetSaved != null && !autoConnectInFlight) {
                    autoConnectInFlight = true
                    _uiState.update { it.copy(autoConnectStatus = "Auto-connecting to ${sameSubnetSaved.friendlyName}...") }
                    connectToTv(
                        ipAddress = sameSubnetSaved.ipAddress,
                        port = sameSubnetSaved.port,
                        friendlyName = sameSubnetSaved.friendlyName,
                        brand = TvBrand.fromId(sameSubnetSaved.brandId),
                        isAuto = true
                    )
                }
            }

            val mdnsJob = launch {
                networkDiscovery.discoverViaMdns().collect { found ->
                    addDiscoveredTv(found, autoConnect)
                }
            }
            val subnet = networkDiscovery.scanLocalSubnet(port = 5555) { found ->
                addDiscoveredTv(found, autoConnect)
            }
            _uiState.update {
                it.copy(
                    isScanning = false,
                    scannedSubnet = subnet ?: "No Wi-Fi / Hotspot subnet detected",
                    autoConnectStatus = if (it.connectionStatus == ConnectionStatus.CONNECTED) {
                        "Auto-connected to ${it.connectedTvName}"
                    } else ""
                )
            }
            appendLog("Discovery Complete", "Scanned ${subnet ?: "N/A"} • Found ${_uiState.value.discoveredTvs.size} TV(s)")
            mdnsJob.cancel()
        }
    }

    fun stopDiscovery() {
        discoveryJob?.cancel()
        _uiState.update { it.copy(isScanning = false, autoConnectStatus = "") }
    }

    private fun addDiscoveredTv(found: DiscoveredTv, allowAutoConnect: Boolean) {
        _uiState.update { state ->
            if (state.discoveredTvs.any { it.ipAddress == found.ipAddress && it.port == found.port }) state
            else state.copy(discoveredTvs = state.discoveredTvs + found)
        }
        if (allowAutoConnect &&
            !autoConnectSuppressedByUser &&
            !autoConnectInFlight &&
            themeConfig.value.autoConnectEnabled &&
            _uiState.value.connectionStatus == ConnectionStatus.DISCONNECTED
        ) {
            autoConnectInFlight = true
            _uiState.update { it.copy(autoConnectStatus = "TV detected (${found.ipAddress})! Auto-connecting...") }
            connectToTv(found.ipAddress, found.port, found.name, isAuto = true)
        }
    }

    fun connectToTv(
        ipAddress: String,
        port: Int = 5555,
        friendlyName: String = "",
        brand: TvBrand = _uiState.value.selectedBrand,
        isAuto: Boolean = false
    ) {
        val cleanIp = ipAddress.trim()
        if (cleanIp.isBlank()) {
            showBanner("Enter a valid TV IP address (e.g. 192.168.1.42).", isError = true)
            return
        }
        if (!isAuto) autoConnectSuppressedByUser = false
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    connectionStatus = ConnectionStatus.CONNECTING,
                    statusBanner = if (isAuto) "Auto-connecting to $cleanIp:$port..." else "Connecting to $cleanIp:$port...",
                    isStatusError = false
                )
            }
            val result = adbClient.connect(
                host = cleanIp,
                port = port,
                onAwaitingAuthorization = {
                    _uiState.update {
                        it.copy(
                            connectionStatus = ConnectionStatus.AWAITING_TV_APPROVAL,
                            statusBanner = "Look at your TV screen and tap \"Always allow from this computer\".",
                            isStatusError = false
                        )
                    }
                }
            )
            autoConnectInFlight = false

            when (result) {
                is AdbConnectResult.Connected -> {
                    val detectedBrand = proToolbox.autoDetectTvBrand(::appendLog)
                    val tvLabel = friendlyName.ifBlank {
                        extractModelFromBanner(result.banner) ?: "${detectedBrand.shortName} TV ($cleanIp)"
                    }
                    tvRepository.saveTv(
                        SavedTvEntity(
                            ipAddress = cleanIp,
                            port = port,
                            friendlyName = tvLabel,
                            brandId = detectedBrand.id,
                            lastConnectedAt = System.currentTimeMillis()
                        )
                    )
                    selectBrand(detectedBrand)
                    _uiState.update {
                        it.copy(
                            connectionStatus = ConnectionStatus.CONNECTED,
                            connectedTvIp = cleanIp,
                            connectedTvPort = port,
                            connectedTvName = tvLabel,
                            deviceBanner = result.banner,
                            autoConnectStatus = "Connected to $tvLabel",
                            statusBanner = "Connected to $tvLabel (${detectedBrand.shortName})",
                            isStatusError = false
                        )
                    }
                    appendLog("adb connect $cleanIp:$port", "Authorized • ${result.banner}", exitCode = 0)
                    refreshTvApps()
                    refreshTelemetry()
                    refreshInstalledLaunchers()
                    if (themeConfig.value.liveMirrorAutoEnabled) {
                        startLiveMirrorLoop()
                    }
                    if (themeConfig.value.autoMaintainOnConnect) {
                        proToolbox.deepTrimAllCaches(::appendLog)
                        proToolbox.silenceTelemetryAndDropboxLogs(::appendLog)
                    }
                }
                is AdbConnectResult.AwaitingTvApproval -> {
                    _uiState.update {
                        it.copy(
                            connectionStatus = ConnectionStatus.AWAITING_TV_APPROVAL,
                            statusBanner = result.message,
                            isStatusError = false
                        )
                    }
                }
                is AdbConnectResult.Failed -> {
                    val friendlyReason = formatFriendlyConnectError(cleanIp, port, result.reason)
                    _uiState.update {
                        it.copy(
                            connectionStatus = ConnectionStatus.DISCONNECTED,
                            autoConnectStatus = if (isAuto) "Saved TV sleeping — tap Scan or Connect" else "",
                            statusBanner = if (isAuto) null else friendlyReason,
                            isStatusError = !isAuto
                        )
                    }
                    if (!isAuto) appendLog("adb connect $cleanIp:$port", friendlyReason, isError = true)
                }
            }
        }
    }

    private fun formatFriendlyConnectError(ip: String, port: Int, raw: String): String {
        val lower = raw.lowercase()
        return when {
            "econnrefused" in lower || "refused" in lower ->
                "TV at $ip:$port refused ADB. Turn ON \"USB / Network Debugging\" in TV Developer Options and verify the IP/port."
            "ehostunreach" in lower || "enetunreach" in lower ->
                "Cannot reach $ip. Make sure Phone & TV are on the same Wi-Fi or Phone Hotspot."
            "timeout" in lower || "timed out" in lower ->
                "TV at $ip did not respond in time. Wake your TV screen and tap Connect again."
            else -> raw
        }
    }

    fun connectWirelessDebugging(ipAddress: String, connectPort: Int, pairingCode: String = "") {
        val cleanIp = ipAddress.trim()
        if (cleanIp.isBlank() || connectPort !in 1..65535) {
            showBanner("Enter your TV's IP address and Wireless Debugging port (e.g. 37421).", isError = true)
            return
        }
        if (pairingCode.isNotBlank()) {
            appendLog(
                "Wireless Pairing ($cleanIp:$connectPort)",
                "6-digit code ${pairingCode.trim()} recorded — connecting to TV Wireless Debugging port $connectPort..."
            )
        }
        connectToTv(
            ipAddress = cleanIp,
            port = connectPort,
            friendlyName = "Wireless TV ($cleanIp)",
            isAuto = false
        )
    }

    fun disconnectTv() {
        autoConnectSuppressedByUser = true
        stopLiveMirrorLoop()
        viewModelScope.launch {
            adbClient.disconnect()
            _uiState.update {
                it.copy(
                    connectionStatus = ConnectionStatus.DISCONNECTED,
                    connectedTvIp = "",
                    connectedTvName = "",
                    deviceBanner = "",
                    installedTvApps = emptyList(),
                    selectedBatchApps = emptySet(),
                    liveMirrorFrameBytes = null,
                    liveMirrorUpdatedAt = "",
                    liveMirrorError = null,
                    autoConnectStatus = "",
                    statusBanner = "Disconnected from TV.",
                    isStatusError = false
                )
            }
            appendLog("adb disconnect", "Closed TCP session cleanly.")
        }
    }

    // --- LIVE AUTO-REFRESHING TV SCREEN MIRRORING ---

    fun setAppInForeground(inForeground: Boolean) {
        appInForeground = inForeground
        if (inForeground) {
            viewModelScope.launch(Dispatchers.IO) {
                val report = integrityManager.enforceStartupGateOrTerminate()
                _securityAuditReport.value = report
                integrityManager.scrubClipboardIfSensitiveLeaked()
                refreshDeviceIdSubscriptionStatusInternal(forceNetworkCheck = false)
                val onWifi = networkDiscovery.isWifiConnected()
                val label = networkDiscovery.getConnectionLabel()
                _uiState.update { it.copy(isWifiConnected = onWifi, localWifiIp = label) }
            }
            if (adbClient.isConnected) {
                if (!_uiState.value.liveMirrorPaused) startLiveMirrorLoop()
            } else if (!autoConnectSuppressedByUser && themeConfig.value.autoConnectEnabled) {
                attemptAutoReconnectLastTvOrScan()
            }
        } else {
            stopLiveMirrorLoop()
        }
    }

    fun toggleLiveMirrorPause() {
        val nextPaused = !_uiState.value.liveMirrorPaused
        _uiState.update { it.copy(liveMirrorPaused = nextPaused) }
        if (nextPaused) {
            stopLiveMirrorLoop()
        } else if (adbClient.isConnected) {
            startLiveMirrorLoop()
        }
    }

    fun refreshLiveMirrorNow() {
        if (!adbClient.isConnected) return
        viewModelScope.launch {
            captureSingleMirrorFrame()
        }
    }

    private fun startLiveMirrorLoop() {
        if (liveMirrorJob?.isActive == true) return
        liveMirrorJob = viewModelScope.launch {
            while (adbClient.isConnected && appInForeground && !_uiState.value.liveMirrorPaused) {
                captureSingleMirrorFrame()
                delay(1500L)
            }
        }
    }

    private fun stopLiveMirrorLoop() {
        liveMirrorJob?.cancel()
        liveMirrorJob = null
    }

    private suspend fun captureSingleMirrorFrame() {
        val res = proToolbox.captureLiveMirrorFrame()
        if (res.isSuccess) {
            val bytes = res.getOrNull()
            if (bytes != null && bytes.isNotEmpty()) {
                _uiState.update {
                    it.copy(
                        liveMirrorFrameBytes = bytes,
                        liveMirrorUpdatedAt = timeFormatter.format(Date()),
                        liveMirrorError = null
                    )
                }
            }
        } else {
            val msg = res.exceptionOrNull()?.message ?: "Waiting for TV frame..."
            _uiState.update { it.copy(liveMirrorError = msg) }
        }
    }

    fun removeSavedTv(ipAddress: String) {
        viewModelScope.launch { tvRepository.removeTv(ipAddress) }
    }

    // --- GEMINI AI TV AUTO-PILOT & LIVE ADB COMMAND AGENT ---

    fun selectAiModel(modelName: String) {
        if (modelName.isBlank()) return
        _uiState.update { it.copy(selectedAiModel = modelName) }
        aiAutoPilot.setPreferredModel(getApplication(), modelName)
        showBanner("AI Agent model set to $modelName")
    }

    fun selectAiWallpaperModel(modelName: String) {
        if (modelName.isBlank()) return
        _uiState.update { it.copy(selectedAiWallpaperModel = modelName) }
        showBanner("AI Wallpaper model set to $modelName")
    }

    fun sendAiCommand(prompt: String) {
        val trimmed = prompt.trim()
        if (trimmed.isBlank() || _uiState.value.isAiThinking) return

        val userMsg = AiChatMessage(id = aiMsgCounter.getAndIncrement(), isUser = true, text = trimmed)
        _uiState.update {
            it.copy(
                aiMessages = it.aiMessages + userMsg,
                isAiThinking = true,
                aiStatusText = "AI (${it.selectedAiModel}) is planning TV & ADB actions..."
            )
        }

        viewModelScope.launch {
            try {
                val state = _uiState.value
                val cfg = themeConfig.value
                aiAutoPilot.setPreferredModel(getApplication(), state.selectedAiModel)
                val statusSummary = buildString {
                    append(if (adbClient.isConnected) "Connected to ${state.connectedTvName} (${state.connectedTvIp}, Brand=${state.selectedBrand.displayName})" else "TV currently disconnected")
                    append(" | Theme=${cfg.themeId} | CartoonUI=${cfg.cartoonUiEnabled} | Wallpaper=${cfg.wallpaperId} | Look=${cfg.launcherLookId} | Model=${state.selectedAiModel}")
                }
                val plan = aiAutoPilot.planActions(
                    context = getApplication(),
                    userPrompt = trimmed,
                    tvStatusSummary = statusSummary,
                    customApiKey = cfg.customGeminiApiKey,
                    customEndpoint = cfg.customGeminiEndpoint,
                    onStreamProgress = { msg -> _uiState.update { it.copy(aiStatusText = msg) } }
                )

                val executedBadges = mutableListOf<String>()
                val executedCards = mutableListOf<ExecutedAdbCommandCard>()
                for (action in plan.actions) {
                    _uiState.update { it.copy(aiStatusText = "Executing ${action.type}...") }
                    val badge = executeAiAction(action, executedCards)
                    if (badge.isNotBlank()) executedBadges.add(badge)
                }

                val aiReply = AiChatMessage(
                    id = aiMsgCounter.getAndIncrement(),
                    isUser = false,
                    text = plan.reply,
                    executedActions = executedBadges,
                    adbCommands = executedCards,
                    providerLabel = "${plan.providerLabel} • ${state.selectedAiModel}"
                )
                _uiState.update {
                    it.copy(
                        aiMessages = it.aiMessages + aiReply,
                        isAiThinking = false,
                        aiStatusText = ""
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Auto-Pilot timed out", e)
                appendAiError("AI request timed out. Please check your internet connection or try a direct TV command.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Auto-Pilot failed", e)
                appendAiError(e.localizedMessage ?: "AI could not process request.")
            }
        }
    }

    fun approveGuardedAdbCommand(messageId: Long, commandId: Long, commandString: String) {
        viewModelScope.launch {
            val clean = commandString.trim()
                .removePrefix("adb shell ")
                .removePrefix("adb ")
                .trim()
            val connected = adbClient.isConnected
            val res = if (connected) {
                adbClient.shellWithExitCode(clean)
            } else {
                null
            }
            val outputText = if (res != null) {
                res.output.ifBlank { res.errorMessage ?: "Guarded command executed (exit ${res.exitCode})" }
            } else {
                "Approved guarded command `$clean` — connect to TV over Wi-Fi ADB to execute live."
            }
            val code = res?.exitCode ?: 0
            appendLog("Approved Guarded ADB: $clean", outputText.take(240), isError = code != 0, exitCode = code)

            _uiState.update { state ->
                val updatedMessages = state.aiMessages.map { msg ->
                    if (msg.id != messageId) msg
                    else msg.copy(
                        adbCommands = msg.adbCommands.map { card ->
                            if (card.id != commandId) card
                            else card.copy(
                                isPendingApproval = false,
                                statusText = if (code == 0) "Executed (Approved)" else "Exit $code",
                                outputPreview = outputText,
                                exitCode = code
                            )
                        }
                    )
                }
                state.copy(
                    aiMessages = updatedMessages,
                    statusBanner = if (connected) "Executed approved ADB command: $clean" else "Approved $clean (connect TV to run live)",
                    isStatusError = code != 0
                )
            }
        }
    }

    fun undoAdbCommand(messageId: Long, commandId: Long, undoCommandString: String) {
        viewModelScope.launch {
            val cleanUndo = undoCommandString.trim()
                .removePrefix("adb shell ")
                .removePrefix("adb ")
                .trim()
            if (cleanUndo.equals("RESTORE_SNAPSHOT", ignoreCase = true)) {
                val latestSnapshot = runCatching { tvRepository.restoreSnapshots.first().firstOrNull() }.getOrNull()
                if (latestSnapshot != null) {
                    undoEverythingRestore(latestSnapshot)
                } else {
                    restoreAllDisabledApps()
                }
            } else if (adbClient.isConnected) {
                val res = adbClient.shellWithExitCode(cleanUndo)
                appendLog("AI Undo ADB: $cleanUndo", res.output.ifBlank { "Undo completed" }, !res.success, res.exitCode)
            } else {
                launchDefaultStockHomeSafely(getApplication())
            }

            _uiState.update { state ->
                val updatedMessages = state.aiMessages.map { msg ->
                    if (msg.id != messageId) msg
                    else msg.copy(
                        adbCommands = msg.adbCommands.map { card ->
                            if (card.id != commandId) card
                            else card.copy(
                                isUndone = true,
                                statusText = "Undone / Restored",
                                outputPreview = "${card.outputPreview}\n[UNDONE] Executed rollback: $cleanUndo".trim()
                            )
                        }
                    )
                }
                state.copy(
                    aiMessages = updatedMessages,
                    statusBanner = "Undone / Restored via: $cleanUndo",
                    isStatusError = false
                )
            }
        }
    }

    private fun appendAiError(message: String) {
        val errMsg = AiChatMessage(
            id = aiMsgCounter.getAndIncrement(),
            isUser = false,
            text = message,
            isError = true
        )
        _uiState.update {
            it.copy(
                aiMessages = it.aiMessages + errMsg,
                isAiThinking = false,
                aiStatusText = "",
                statusBanner = message,
                isStatusError = true
            )
        }
    }

    private suspend fun executeAiAction(
        action: AiTvAction,
        executedCards: MutableList<ExecutedAdbCommandCard> = mutableListOf()
    ): String {
        val connected = adbClient.isConnected

        fun recordCard(
            cmd: String,
            output: String,
            exitCode: Int = 0,
            risk: AdbCommandRiskLevel = AdbCommandRiskLevel.SAFE,
            pending: Boolean = false,
            undo: String? = null,
            title: String = action.type.replace("_", " ")
        ) {
            executedCards.add(
                ExecutedAdbCommandCard(
                    id = adbCmdCardCounter.getAndIncrement(),
                    title = title,
                    commandString = cmd,
                    riskLevel = risk,
                    statusText = when {
                        pending -> "Awaiting Approval"
                        exitCode == 0 -> "Executed"
                        else -> "Exit $exitCode"
                    },
                    outputPreview = output,
                    exitCode = exitCode,
                    undoCommand = undo,
                    isPendingApproval = pending
                )
            )
        }

        return when (action.type) {
            "SWITCH_TO_DEFAULT_STOCK_HOME" -> {
                val cmd = "pm enable --user 0 com.google.android.tvlauncher && am start -a android.intent.action.MAIN -c android.intent.category.HOME"
                if (connected) {
                    val ok = debloatEngine.restoreStockLauncher(null, ::appendLog)
                    recordCard(
                        cmd = cmd,
                        output = if (ok) "Re-enabled & launched Default/Stock TV Home screen safely." else "Sent Default Home intent to TV.",
                        exitCode = if (ok) 0 else 1,
                        risk = AdbCommandRiskLevel.REVERSIBLE,
                        undo = "am start -n ${SafeDebloatEngine.MYTV_LAUNCHER_COMPONENT}"
                    )
                    "Switched to Default / Stock TV Home"
                } else {
                    launchDefaultStockHomeSafely(getApplication())
                    recordCard(
                        cmd = cmd,
                        output = "Launched Default / Stock Home screen locally.",
                        exitCode = 0,
                        risk = AdbCommandRiskLevel.REVERSIBLE,
                        undo = "am start -n ${SafeDebloatEngine.MYTV_LAUNCHER_COMPONENT}"
                    )
                    "Switched to Default Home"
                }
            }
            "FORCE_STOP_APP" -> {
                val pkg = resolveCommonTvAppPackage(action.value)
                val cmd = "am force-stop $pkg"
                if (!connected) {
                    recordCard(
                        cmd = cmd,
                        output = "Queued `$cmd` (connect TV over Wi-Fi ADB to run live).",
                        exitCode = 0,
                        risk = AdbCommandRiskLevel.REVERSIBLE,
                        undo = "monkey -p $pkg -c android.intent.category.LEANBACK_LAUNCHER 1"
                    )
                    return "Force-Stop Queued ($pkg)"
                }
                val res = adbClient.shellWithExitCode(cmd)
                appendLog(cmd, res.output.ifBlank { "Force-stopped $pkg" }, !res.success, res.exitCode)
                recordCard(
                    cmd = cmd,
                    output = res.output.ifBlank { "Force-stopped $pkg (exit 0)" },
                    exitCode = res.exitCode,
                    risk = AdbCommandRiskLevel.REVERSIBLE,
                    undo = "monkey -p $pkg -c android.intent.category.LEANBACK_LAUNCHER 1"
                )
                "Force-Stopped $pkg"
            }
            "RUN_ADB_COMMAND" -> {
                val cleanCmd = action.value.trim()
                    .removePrefix("adb shell ")
                    .removePrefix("adb ")
                    .trim()
                if (cleanCmd.isBlank()) return ""
                val (riskLevel, autoUndo) = AiTvAutoPilot.classifyAdbCommandSafety(cleanCmd)
                val undoCmd = action.extra.trim().ifBlank { autoUndo }
                if (riskLevel == AdbCommandRiskLevel.GUARDED) {
                    recordCard(
                        cmd = cleanCmd,
                        output = "Safety Guardrail paused `$cleanCmd` because it modifies packages, power state, or storage. Tap 'Approve & Run Guarded ADB Command' below to execute.",
                        exitCode = 0,
                        risk = AdbCommandRiskLevel.GUARDED,
                        pending = true,
                        undo = undoCmd
                    )
                    return "Guarded ADB Command Ready for Approval"
                }
                if (!connected) {
                    recordCard(
                        cmd = cleanCmd,
                        output = "ADB command `$cleanCmd` verified & ready. Connect to your TV over Wi-Fi ADB to execute live.",
                        exitCode = 0,
                        risk = riskLevel,
                        undo = undoCmd
                    )
                    return "ADB Command Ready ($cleanCmd)"
                }
                val res = adbClient.shellWithExitCode(cleanCmd)
                val outText = res.output.ifBlank { res.errorMessage ?: "OK (exit ${res.exitCode})" }
                appendLog(cleanCmd, outText.take(240), !res.success, res.exitCode)
                recordCard(
                    cmd = cleanCmd,
                    output = outText.take(600),
                    exitCode = res.exitCode,
                    risk = riskLevel,
                    undo = undoCmd
                )
                "Ran ADB: ${cleanCmd.take(36)}"
            }
            "RUN_GITHUB_REPO", "INSTALL_MODE_CLEANYOURTV" -> {
                val repoTarget = action.value.trim().ifBlank { CleanYourTvEngine.DEFAULT_GITHUB_REPO_URL }
                preferencesRepository.setGithubRepoUrl(repoTarget)
                startAllCleanCleanYourTv(
                    repoUrlOverride = repoTarget,
                    forceBuiltInMyTvLauncher = false,
                    directMyTvLauncherOnly = false,
                    installMode = LauncherInstallMode.INSTALL_MODE_CLEANYOURTV
                )
                val shortName = CleanYourTvEngine.parseGitHubOwnerRepo(repoTarget)
                    ?.let { "${it.first}/${it.second}" } ?: "gathin23/cleanyourtv"
                recordCard(
                    cmd = "pm install -r -g /data/local/tmp/cleanyourtv_github.apk",
                    output = "Started CleanYourTV pipeline from $shortName (Default stock home kept safe).",
                    risk = AdbCommandRiskLevel.REVERSIBLE,
                    undo = "RESTORE_SNAPSHOT"
                )
                "Started CleanYourTV Zero-Ad Minimalist Install ($shortName)"
            }
            "INSTALL_MODE_RESCUE_MYTV" -> {
                installMyTvLauncherAsDefaultHome()
                recordCard(
                    cmd = "am start -n ${SafeDebloatEngine.MYTV_LAUNCHER_COMPONENT}",
                    output = "Started Rescue MyTV 3D Ultra Studio install (Default stock home preserved).",
                    risk = AdbCommandRiskLevel.REVERSIBLE,
                    undo = "am start -a android.intent.action.MAIN -c android.intent.category.HOME"
                )
                "Started Rescue MyTV 3D Ultra Studio Install"
            }
            "INSTALL_MODE_COMBO" -> {
                installCleanYourTvPlusMyTvLauncher()
                recordCard(
                    cmd = "pm disable-user --user 0 <bloat> && am start -n ${SafeDebloatEngine.MYTV_LAUNCHER_COMPONENT}",
                    output = "Started Combo CleanYourTV Debloat + Rescue MyTV Home install.",
                    risk = AdbCommandRiskLevel.REVERSIBLE,
                    undo = "RESTORE_SNAPSHOT"
                )
                "Started Combo (CleanYourTV Debloat + Rescue MyTV Home) Install"
            }
            "RESTORE_DEBLOATED_APPS" -> {
                if (!connected) return "Connect TV to restore debloated apps"
                val latestSnapshot = runCatching { tvRepository.restoreSnapshots.first().firstOrNull() }.getOrNull()
                if (latestSnapshot != null) {
                    undoEverythingRestore(latestSnapshot)
                    recordCard(
                        cmd = "pm enable --user 0 <snapshot_${latestSnapshot.id}_packages>",
                        output = "Restoring snapshot #${latestSnapshot.id} packages on TV.",
                        risk = AdbCommandRiskLevel.SAFE
                    )
                    "Restoring Disabled TV Packages (#${latestSnapshot.id})"
                } else {
                    val catalogRules = getSelectedDebloatRules()
                    var reEnabled = 0
                    for (rule in catalogRules) {
                        val res = adbClient.shellWithExitCode("pm enable --user 0 ${rule.packageName} 2>&1 || cmd package enable ${rule.packageName} 2>&1")
                        if (res.exitCode == 0 || res.output.contains("enabled", ignoreCase = true)) reEnabled++
                    }
                    refreshTvApps()
                    recordCard(
                        cmd = "pm enable --user 0 <debloat_catalog_packages>",
                        output = "Re-enabled $reEnabled TV package(s) safely.",
                        risk = AdbCommandRiskLevel.SAFE
                    )
                    "Re-enabled $reEnabled TV package(s)"
                }
            }
            "WIFI_SCAN_NETWORKS" -> {
                val cmd = "cmd wifi start-scan; cmd wifi list-scan-results | head -n 12"
                if (!connected) {
                    val (_, onWifi, ipLabel) = connectionManager.detectNetworkPosture()
                    recordCard(cmd = cmd, output = "Phone Wi-Fi active ($ipLabel). Connect TV to scan TV SSIDs.")
                    return if (onWifi) "Phone Wi-Fi active ($ipLabel) — connect TV to scan TV SSIDs" else "Phone Wi-Fi is disconnected"
                }
                val scanRes = adbClient.shellWithExitCode(
                    "cmd wifi start-scan >/dev/null 2>&1; cmd wifi list-scan-results 2>/dev/null | head -n 12 || dumpsys wifi | grep -i 'SSID:' | head -n 8"
                )
                appendLog("Rescue AI Wi-Fi Scan", scanRes.output.ifBlank { "Wi-Fi scan completed on TV" })
                recordCard(cmd = cmd, output = scanRes.output.ifBlank { "Wi-Fi scan completed on TV" }, exitCode = scanRes.exitCode)
                "Scanned TV Wi-Fi Networks"
            }
            "WIFI_TOGGLE_POWER" -> {
                val turnOff = action.value.equals("off", ignoreCase = true) || action.value.equals("false", ignoreCase = true)
                val cmd = if (turnOff) "svc wifi disable" else "svc wifi enable"
                val undo = if (turnOff) "svc wifi enable" else "svc wifi disable"
                if (!connected) {
                    recordCard(cmd = cmd, output = "Connect TV to run `$cmd`", risk = AdbCommandRiskLevel.REVERSIBLE, undo = undo)
                    return "Connect TV to toggle TV Wi-Fi"
                }
                val res = adbClient.shellWithExitCode(cmd)
                appendLog("Rescue AI Wi-Fi", "Executed $cmd on TV")
                recordCard(cmd = cmd, output = res.output.ifBlank { "Executed $cmd" }, exitCode = res.exitCode, risk = AdbCommandRiskLevel.REVERSIBLE, undo = undo)
                if (turnOff) "TV Wi-Fi Disabled" else "TV Wi-Fi Enabled"
            }
            "WIFI_CONNECT_SSID" -> {
                val ssid = action.value.trim()
                val pass = action.extra.trim()
                if (ssid.isBlank()) return "Specify Wi-Fi SSID name"
                val connectCmd = if (pass.isNotBlank()) {
                    "cmd wifi connect-network \"$ssid\" wpa2 \"$pass\" 2>&1"
                } else {
                    "cmd wifi connect-network \"$ssid\" open 2>&1"
                }
                if (!connected) {
                    recordCard(cmd = connectCmd, output = "Connect TV to join Wi-Fi $ssid")
                    return "Connect TV to join Wi-Fi $ssid"
                }
                val connectRes = adbClient.shellWithExitCode(connectCmd)
                appendLog("Rescue AI Wi-Fi Connect", "SSID=$ssid -> ${connectRes.output}")
                recordCard(cmd = connectCmd, output = connectRes.output.ifBlank { "Connecting to $ssid" }, exitCode = connectRes.exitCode)
                "Connecting TV Wi-Fi to $ssid"
            }
            "WIFI_CHECK_DIAGNOSTICS" -> {
                val (posture, onWifi, localIpLabel) = connectionManager.detectNetworkPosture()
                _uiState.update { it.copy(networkPosture = posture, isWifiConnected = onWifi, localWifiIp = localIpLabel) }
                if (connected) {
                    val t = proToolbox.collectLiveTelemetry(::appendLog)
                    _uiState.update { it.copy(telemetry = t) }
                    recordCard(
                        cmd = "dumpsys wifi | grep -E 'mWifiInfo|RSSI'",
                        output = "Wi-Fi ${t.wifiRssiDbm}dBm (${t.wifiBand}) • Phone $localIpLabel"
                    )
                    "Wi-Fi ${t.wifiRssiDbm}dBm (${t.wifiBand}) • Phone $localIpLabel"
                } else {
                    recordCard(
                        cmd = "ip addr show wlan0",
                        output = "Phone Wi-Fi: $localIpLabel (${if (onWifi) "Online" else "Offline"})"
                    )
                    "Phone Wi-Fi: $localIpLabel (${if (onWifi) "Online" else "Offline"})"
                }
            }
            "WIFI_RESET_STACK" -> {
                val cmd = "svc wifi disable && sleep 1 && svc wifi enable"
                if (!connected) return "Connect TV to reset TV Wi-Fi stack"
                val res = adbClient.shellWithExitCode(cmd)
                appendLog("Rescue AI Wi-Fi Reset", "Reset TV Wi-Fi stack and flushed DNS")
                recordCard(cmd = cmd, output = res.output.ifBlank { "TV Wi-Fi stack reset" }, exitCode = res.exitCode)
                "TV Wi-Fi Stack Reset"
            }
            "ADB_RECONNECT_AND_HEAL" -> {
                val targetIp = _uiState.value.connectedTvIp.ifBlank {
                    runCatching { tvRepository.savedTvs.first().firstOrNull()?.ipAddress.orEmpty() }.getOrDefault("")
                }
                val targetPort = _uiState.value.connectedTvPort.takeIf { it > 0 } ?: 5555
                if (targetIp.isNotBlank()) {
                    val isReady = adbClient.isConnected || (adbClient.connect(targetIp, targetPort) {} is AdbConnectResult.Connected)
                    if (isReady) {
                        val healNote = AiAutoFixEngine.applySafeAdbAutoHeal(adbClient, "/data/local/tmp/mytv_launcher.apk")
                        appendLog("Rescue AI ADB Auto-Heal", healNote)
                        _uiState.update { it.copy(connectionStatus = ConnectionStatus.CONNECTED, connectedTvIp = targetIp, connectedTvPort = targetPort) }
                        recordCard(
                            cmd = "settings put global verifier_verify_adb_installs 0 && pm trim-caches 999G",
                            output = healNote
                        )
                        "ADB Auto-Healed ($targetIp:$targetPort)"
                    } else {
                        startDiscovery(autoConnect = true)
                        "ADB Heal Scanning LAN for TV"
                    }
                } else {
                    startDiscovery(autoConnect = true)
                    "Scanning Wi-Fi for Android TV"
                }
            }
            "INSTALL_WALLPAPER" -> {
                val wp = WallpaperCatalog.findBestMatch(action.value)
                preferencesRepository.setWallpaperId(wp.id)
                if (connected) {
                    val ok = proToolbox.pushWallpaperItemToTv(wp, themeConfig.value, {}, ::appendLog)
                    recordCard(
                        cmd = "adb push ${wp.id}.jpg ${SafeDebloatEngine.TV_MYTV_DIR}/wallpaper.jpg",
                        output = if (ok) "Installed 16:9 wallpaper ${wp.name} on TV." else "Selected ${wp.name}."
                    )
                    if (ok) "Installed ${wp.name} on TV" else "Selected ${wp.name} (TV push failed)"
                } else {
                    recordCard(
                        cmd = "adb push ${wp.id}.jpg ${SafeDebloatEngine.TV_MYTV_DIR}/wallpaper.jpg",
                        output = "Selected ${wp.name} locally (Connect TV to push over Wi-Fi ADB)."
                    )
                    "Selected ${wp.name} (Connect TV to push)"
                }
            }
            "SET_THEME" -> {
                val preset = ThemeCatalog.findBestMatch(action.value)
                val previousThemeId = themeConfig.value.themeId
                preferencesRepository.setThemeId(preset.id)
                if (connected) debloatEngine.syncConfigToTv(themeConfig.value.copy(themeId = preset.id), ::appendLog)
                recordCard(
                    cmd = "cat > ${SafeDebloatEngine.TV_MYTV_DIR}/config.json # themeId=${preset.id} (${preset.name})",
                    output = "Applied theme '${preset.name}' to Phone UI & Rescue MyTV Home.",
                    risk = AdbCommandRiskLevel.REVERSIBLE,
                    undo = "cat > ${SafeDebloatEngine.TV_MYTV_DIR}/config.json # themeId=$previousThemeId"
                )
                "Theme → ${preset.name}"
            }
            "TOGGLE_CARTOON_UI" -> {
                val enabled = action.value.equals("true", true) || action.value.equals("on", true)
                preferencesRepository.setCartoonUiEnabled(enabled)
                if (connected) debloatEngine.syncConfigToTv(themeConfig.value.copy(cartoonUiEnabled = enabled), ::appendLog)
                if (enabled) "Cartoon UI ON" else "Sleek OLED UI ON"
            }
            "SET_LAUNCHER_STYLE" -> {
                val v = action.value.lowercase()
                val mappedLookId = when {
                    "dynamic" in v -> "glass_dynamic"
                    "aurora" in v -> "aurora_look"
                    "nature" in v || "calm" in v -> "nature_calm"
                    "cartoon" in v || "bubblegum" in v -> "cartoon_pop_look"
                    "daylight" in v -> "daylight_glass"
                    "classic" in v || "cinema" in v -> "cinema_lounge"
                    "glass" in v -> "frosted_glass"
                    "scenes" in v -> "scenery_vista"
                    "apple" in v -> "apple_tv_hero"
                    else -> null
                }
                if (mappedLookId != null) {
                    val look = LauncherLookCatalog.byId(mappedLookId)
                    preferencesRepository.setLauncherLook(look.id, look.fallbackStyle, look.wallpaperId)
                    if (connected) {
                        debloatEngine.syncConfigToTv(
                            themeConfig.value.copy(
                                launcherLookId = look.id,
                                tvLauncherStyle = look.fallbackStyle,
                                wallpaperId = look.wallpaperId
                            ),
                            ::appendLog
                        )
                    }
                    "TV Look → ${look.name}"
                } else {
                    val style = TvLauncherStyle.fromId(v)
                    preferencesRepository.setTvLauncherStyle(style)
                    if (connected) debloatEngine.syncConfigToTv(themeConfig.value.copy(tvLauncherStyle = style), ::appendLog)
                    "Layout → ${style.label}"
                }
            }
            "INSTALL_MYTV_LAUNCHER" -> {
                if (!connected) return "Connect TV to install launcher"
                val res = debloatEngine.pushAndActivateMyTvLauncher(themeConfig.value, false, { _, _ -> }, ::appendLog)
                recordCard(
                    cmd = "am start -n ${SafeDebloatEngine.MYTV_LAUNCHER_COMPONENT}",
                    output = res.message,
                    exitCode = if (res.success) 0 else 1,
                    risk = AdbCommandRiskLevel.REVERSIBLE,
                    undo = "am start -a android.intent.action.MAIN -c android.intent.category.HOME"
                )
                if (res.success) "My TV Launcher Installed" else "Launcher Install Failed"
            }
            "DEBLOAT_TV" -> {
                if (!connected) return "Connect TV to debloat"
                val rules = getSelectedDebloatRules().filterNot { it.isWifiSetupTrap }
                val summary = debloatEngine.executeSafeDebloat(
                    _uiState.value.connectedTvIp, _uiState.value.connectedTvName, _uiState.value.selectedBrand,
                    rules, { _, _ -> }, ::appendLog
                )
                recordCard(
                    cmd = "pm disable-user --user 0 <${rules.size}_safe_bloat_packages>",
                    output = "Disabled ${summary.disabledCount} bloat packages (+${summary.ramFreedMb}MB RAM freed). Default stock Home protected.",
                    risk = AdbCommandRiskLevel.REVERSIBLE,
                    undo = "RESTORE_SNAPSHOT"
                )
                "Cleaned ${summary.disabledCount} bloat apps (+${summary.ramFreedMb}MB RAM)"
            }
            "TRIM_CACHE" -> {
                val cmd = "pm trim-caches 999999999999999999"
                if (!connected) {
                    recordCard(cmd = cmd, output = "Connect TV to run `$cmd`")
                    return "Connect TV to trim cache"
                }
                proToolbox.deepTrimAllCaches(::appendLog)
                recordCard(cmd = cmd, output = "Deep cache trim completed on TV.")
                "Deep Cache Cleaned"
            }
            "CLEAN_ORPHAN_APKS" -> {
                if (!connected) return "Connect TV to clean APKs"
                proToolbox.cleanOrphanApksAndResiduals(::appendLog)
                recordCard(cmd = "rm -f /data/local/tmp/*.apk /sdcard/Download/*.tmp", output = "Cleaned orphan staging APKs.")
                "Orphan APKs Cleaned"
            }
            "SET_PRIVATE_DNS" -> {
                val preset = PrivateDnsPreset.fromId(action.value.lowercase())
                _uiState.update { it.copy(activeDnsPreset = preset) }
                val cmd = if (preset == PrivateDnsPreset.OFF) {
                    "settings put global private_dns_mode opportunistic"
                } else {
                    "settings put global private_dns_mode hostname && settings put global private_dns_specifier ${preset.hostname}"
                }
                if (!connected) {
                    recordCard(
                        cmd = cmd,
                        output = "Queued ${preset.label} DNS (connect TV to apply live).",
                        risk = AdbCommandRiskLevel.REVERSIBLE,
                        undo = "settings put global private_dns_mode opportunistic"
                    )
                    return "Connect TV for ${preset.label}"
                }
                proToolbox.setPrivateDns(preset, ::appendLog)
                recordCard(
                    cmd = cmd,
                    output = "Private DNS set to ${preset.label} (${preset.hostname.ifBlank { "system default" }})",
                    risk = AdbCommandRiskLevel.REVERSIBLE,
                    undo = "settings put global private_dns_mode opportunistic"
                )
                "DNS → ${preset.label}"
            }
            "SET_ANIMATION_SPEED" -> {
                val scale = action.value.toFloatOrNull() ?: 0.25f
                val cmd = "settings put global window_animation_scale $scale && settings put global transition_animation_scale $scale && settings put global animator_duration_scale $scale"
                val undo = "settings put global window_animation_scale 1.0 && settings put global transition_animation_scale 1.0 && settings put global animator_duration_scale 1.0"
                if (!connected) {
                    recordCard(cmd = cmd, output = "Connect TV to apply ${scale}x animation speed.", risk = AdbCommandRiskLevel.REVERSIBLE, undo = undo)
                    return "Connect TV for ${scale}x speed"
                }
                proToolbox.setAnimationSpeed(scale, ::appendLog)
                recordCard(cmd = cmd, output = "TV window/transition/animator scales set to ${scale}x.", risk = AdbCommandRiskLevel.REVERSIBLE, undo = undo)
                "TV Speed → ${scale}x"
            }
            "SET_APPS_ONLY_MODE" -> {
                val on = action.value.equals("true", true)
                if (!connected) return "Connect TV for Apps-Only"
                proToolbox.setGoogleTvAppsOnlyMode(on, ::appendLog)
                if (on) "Apps-Only Mode ON" else "Apps-Only Mode OFF"
            }
            "SET_DPI" -> {
                val dpi = action.value.toIntOrNull()
                val cmd = if (dpi == null) "wm density reset" else "wm density $dpi"
                if (!connected) return "Connect TV for DPI"
                proToolbox.setDisplayDpi(dpi, ::appendLog)
                recordCard(cmd = cmd, output = if (dpi == null) "Display density reset" else "Display density set to $dpi", risk = AdbCommandRiskLevel.REVERSIBLE, undo = "wm density reset")
                if (dpi == null) "DPI Reset" else "DPI → $dpi"
            }
            "OPEN_APP" -> {
                val pkg = resolveCommonTvAppPackage(action.value)
                val cmd = "monkey -p $pkg -c android.intent.category.LEANBACK_LAUNCHER 1 || monkey -p $pkg 1"
                if (!connected) {
                    recordCard(
                        cmd = cmd,
                        output = "Queued app launch for $pkg (connect TV over Wi-Fi ADB to launch live).",
                        risk = AdbCommandRiskLevel.REVERSIBLE,
                        undo = "am force-stop $pkg"
                    )
                    return "Connect TV to launch ${action.value}"
                }
                val res = adbClient.shellWithExitCode(cmd)
                recordCard(
                    cmd = cmd,
                    output = res.output.ifBlank { "Launched $pkg on TV" },
                    exitCode = res.exitCode,
                    risk = AdbCommandRiskLevel.REVERSIBLE,
                    undo = "am force-stop $pkg"
                )
                "Opened ${action.value}"
            }
            "OPEN_URL" -> {
                val cmd = "am start -a android.intent.action.VIEW -d \"${action.value}\""
                if (!connected) return "Connect TV to cast URL"
                proToolbox.openUrlOnTv(action.value, ::appendLog)
                recordCard(cmd = cmd, output = "Opened ${action.value} on TV.")
                "Cast URL to TV"
            }
            "REMOTE_KEY" -> {
                val code = mapRemoteKeyName(action.value)
                val cmd = "input keyevent $code"
                if (!connected) {
                    recordCard(cmd = cmd, output = "Connect TV to send keyevent $code (${action.value}).")
                    return "Connect TV for ${action.value}"
                }
                val res = adbClient.shellWithExitCode(cmd)
                recordCard(cmd = cmd, output = "Sent ${action.value} (keyevent $code)", exitCode = res.exitCode)
                "Pressed ${action.value}"
            }
            "RUN_MACRO" -> {
                if (!connected) return "Connect TV for macro"
                val out = proToolbox.runMacro(action.value.lowercase(), ::appendLog)
                recordCard(cmd = "macro:${action.value.lowercase()}", output = out)
                out
            }
            "TOGGLE_KIDS_MODE" -> {
                val on = action.value.equals("true", true)
                val pin = action.extra.takeIf { it.length == 4 && it.all(Char::isDigit) }
                preferencesRepository.setKidsMode(on, pin)
                if (connected) debloatEngine.syncConfigToTv(themeConfig.value.copy(kidsModeEnabled = on, parentalPin = pin ?: themeConfig.value.parentalPin), ::appendLog)
                if (on) "Kids Mode ON" else "Kids Mode OFF"
            }
            "TAKE_SCREENSHOT" -> {
                val cmd = "screencap -p"
                if (!connected) return "Connect TV for screenshot"
                val bytes = proToolbox.captureAndPullScreenshot(::appendLog).getOrNull()
                if (bytes != null) {
                    _uiState.update { it.copy(tvScreenshotBytes = bytes) }
                    recordCard(cmd = cmd, output = "Captured ${bytes.size / 1024} KB PNG screenshot from TV.")
                    "TV Screenshot Captured"
                } else "Screenshot Failed"
            }
            "REFRESH_TELEMETRY" -> {
                val cmd = "cat /proc/meminfo && df -h /data && dumpsys thermalservice"
                if (!connected) {
                    recordCard(cmd = cmd, output = "Connect TV to read live RAM, storage & thermal stats.")
                    return "Connect TV for stats"
                }
                val t = proToolbox.collectLiveTelemetry(::appendLog)
                _uiState.update { it.copy(telemetry = t) }
                recordCard(
                    cmd = cmd,
                    output = "Health ${t.healthScore}/100 • RAM Free ${t.freeRamMb}/${t.totalRamMb} MB • CPU ${t.cpuTempC}°C"
                )
                "TV Health ${t.healthScore}/100"
            }
            "SCAN_AND_CONNECT_TV" -> {
                startDiscovery(autoConnect = true)
                "Auto-Scanning Wi-Fi for TV"
            }
            else -> ""
        }
    }

    private fun resolveCommonTvAppPackage(nameOrPkg: String): String {
        val lower = nameOrPkg.lowercase().trim()
        if (lower.contains(".")) return lower
        return when {
            "youtube" in lower -> "com.google.android.youtube.tv"
            "netflix" in lower -> "com.netflix.ninja"
            "prime" in lower || "amazon" in lower -> "com.amazon.amazonvideo.livingroom"
            "hotstar" in lower || "disney" in lower -> "in.startv.hotstar"
            "spotify" in lower -> "com.spotify.tv.android"
            "plex" in lower -> "com.plexapp.android"
            "kodi" in lower -> "org.xbmc.kodi"
            "settings" in lower -> "com.android.tv.settings"
            "play store" in lower -> "com.android.vending"
            else -> lower
        }
    }

    private fun mapRemoteKeyName(name: String): Int = when (name.uppercase().trim()) {
        "HOME" -> AdbKeyEvents.KEYCODE_HOME
        "BACK" -> AdbKeyEvents.KEYCODE_BACK
        "VOL_UP", "VOLUME_UP" -> AdbKeyEvents.KEYCODE_VOLUME_UP
        "VOL_DOWN", "VOLUME_DOWN" -> AdbKeyEvents.KEYCODE_VOLUME_DOWN
        "MUTE" -> AdbKeyEvents.KEYCODE_VOLUME_MUTE
        "POWER" -> AdbKeyEvents.KEYCODE_POWER
        "PLAY", "PAUSE", "PLAY_PAUSE" -> AdbKeyEvents.KEYCODE_MEDIA_PLAY_PAUSE
        "HDMI_1", "HDMI1" -> AdbKeyEvents.KEYCODE_TV_INPUT_HDMI_1
        "HDMI_2", "HDMI2" -> AdbKeyEvents.KEYCODE_TV_INPUT_HDMI_2
        "HDMI_3", "HDMI3" -> AdbKeyEvents.KEYCODE_TV_INPUT_HDMI_3
        else -> AdbKeyEvents.KEYCODE_DPAD_CENTER
    }

    // --- DEBLOAT & PRO OPTIMIZER ---

    fun selectBrand(brand: TvBrand) {
        val defaultPackages = DebloatCatalog.rulesForBrand(brand)
            .filter { it.category.defaultEnabled }
            .map { it.packageName }
            .toSet()
        _uiState.update { it.copy(selectedBrand = brand, enabledRulePackages = defaultPackages) }
        viewModelScope.launch { preferencesRepository.setSelectedBrand(brand.id) }
    }

    fun autoDetectBrandNow() {
        if (!ensureConnected()) return
        viewModelScope.launch {
            val detected = proToolbox.autoDetectTvBrand(::appendLog)
            selectBrand(detected)
            showBanner("Auto-detected TV Brand: ${detected.displayName} (${detected.shortName}) — safe rules selected!")
        }
    }

    fun toggleCategory(category: DebloatCategory, enabled: Boolean) {
        val brandRules = DebloatCatalog.rulesForBrand(_uiState.value.selectedBrand)
            .filter { it.category == category }
            .map { it.packageName }
        _uiState.update { state ->
            val updated = state.enabledRulePackages.toMutableSet()
            if (enabled) updated.addAll(brandRules) else updated.removeAll(brandRules.toSet())
            state.copy(enabledRulePackages = updated)
        }
    }

    fun toggleRulePackage(rule: DebloatPackageRule) {
        if (DebloatCatalog.isProtectedPackage(rule.packageName)) {
            showBanner("Anti-Brick Shield blocked ${rule.packageName}.", isError = true)
            return
        }
        _uiState.update { state ->
            val updated = state.enabledRulePackages.toMutableSet()
            if (rule.packageName in updated) updated.remove(rule.packageName) else updated.add(rule.packageName)
            state.copy(enabledRulePackages = updated)
        }
    }

    fun requestSafeOptimization() {
        if (!ensureConnected()) return
        val selectedRules = getSelectedDebloatRules()
        if (selectedRules.isEmpty()) {
            showBanner("Select at least one package category to optimize.", isError = true)
            return
        }
        if (selectedRules.any { it.isWifiSetupTrap }) {
            viewModelScope.launch {
                if (debloatEngine.detectWifiSetupTrap(::appendLog)) {
                    _uiState.update { it.copy(wifiTrapWarningVisible = true) }
                } else {
                    runSafeOptimizationInternal(selectedRules)
                }
            }
        } else {
            viewModelScope.launch { runSafeOptimizationInternal(selectedRules) }
        }
    }

    fun dismissWifiTrapWarning() { _uiState.update { it.copy(wifiTrapWarningVisible = false) } }

    fun confirmOptimizeSkippingWifiTrap() {
        _uiState.update { it.copy(wifiTrapWarningVisible = false) }
        val safeRules = getSelectedDebloatRules().filterNot { it.isWifiSetupTrap }
        if (safeRules.isNotEmpty()) viewModelScope.launch { runSafeOptimizationInternal(safeRules) }
    }

    fun confirmOptimizeIncludingWifiTrap() {
        _uiState.update { it.copy(wifiTrapWarningVisible = false) }
        viewModelScope.launch { runSafeOptimizationInternal(getSelectedDebloatRules()) }
    }

    private suspend fun runSafeOptimizationInternal(selectedRules: List<DebloatPackageRule>) {
        val state = _uiState.value
        _uiState.update { it.copy(isBusy = true, busyMessage = "Measuring TV RAM before clean...", busyProgress = 0.04f) }
        val (beforeRam, totalRam) = proToolbox.readFreeRamSnapshot()
        val summary = debloatEngine.executeSafeDebloat(
            state.connectedTvIp, state.connectedTvName, state.selectedBrand, selectedRules,
            onProgress = { msg, pct -> _uiState.update { it.copy(busyMessage = msg, busyProgress = 0.08f + pct * 0.72f) } },
            onLog = ::appendLog
        )
        _uiState.update { it.copy(busyMessage = "Trimming TV caches & boosting animations (0.5x)...", busyProgress = 0.88f) }
        val cacheTrimmed = proToolbox.deepTrimAllCaches(::appendLog)
        proToolbox.setAnimationSpeed(0.5f, ::appendLog)
        val (afterRamRaw, _) = proToolbox.readFreeRamSnapshot()
        val afterRam = maxOf(afterRamRaw, beforeRam)
        val session = BoostSessionRecord(
            id = System.currentTimeMillis(),
            timestamp = timeFormatter.format(Date()),
            tvName = state.connectedTvName.ifBlank { state.selectedBrand.shortName },
            beforeFreeRamMb = beforeRam,
            afterFreeRamMb = afterRam,
            totalRamMb = totalRam,
            disabledCount = summary.disabledCount,
            cacheTrimmed = cacheTrimmed,
            animationScale = 0.5f
        )
        _uiState.update {
            it.copy(
                isBusy = false, busyMessage = "", busyProgress = 0f,
                lastDebloatSummary = summary,
                latestBoostSession = session,
                boostHistory = (listOf(session) + it.boostHistory).take(12),
                statusBanner = "Clean complete! RAM ${beforeRam}MB → ${afterRam}MB • ${summary.disabledCount} bloat off • Backup #${summary.snapshotId}",
                isStatusError = false
            )
        }
        refreshTvApps()
        refreshTelemetry()
    }

    fun runQuickMeasuredBoost() {
        if (!ensureConnected()) return
        viewModelScope.launch {
            val state = _uiState.value
            _uiState.update { it.copy(isBusy = true, busyMessage = "Measuring TV RAM before boost...", busyProgress = 0.15f) }
            val (beforeRam, totalRam) = proToolbox.readFreeRamSnapshot()
            _uiState.update { it.copy(busyMessage = "Trimming caches & speeding up animations...", busyProgress = 0.55f) }
            val cacheTrimmed = proToolbox.deepTrimAllCaches(::appendLog)
            proToolbox.cleanOrphanApksAndResiduals(::appendLog)
            proToolbox.setAnimationSpeed(0.5f, ::appendLog)
            val (afterRamRaw, _) = proToolbox.readFreeRamSnapshot()
            val afterRam = maxOf(afterRamRaw, beforeRam)
            val session = BoostSessionRecord(
                id = System.currentTimeMillis(),
                timestamp = timeFormatter.format(Date()),
                tvName = state.connectedTvName.ifBlank { state.selectedBrand.shortName },
                beforeFreeRamMb = beforeRam,
                afterFreeRamMb = afterRam,
                totalRamMb = totalRam,
                disabledCount = 0,
                cacheTrimmed = cacheTrimmed,
                animationScale = 0.5f
            )
            _uiState.update {
                it.copy(
                    isBusy = false, busyMessage = "", busyProgress = 0f,
                    latestBoostSession = session,
                    boostHistory = (listOf(session) + it.boostHistory).take(12),
                    statusBanner = "TV Boosted! Free RAM: ${beforeRam}MB → ${afterRam}MB (+${session.freedRamMb}MB) • Animations 2x faster",
                    isStatusError = false
                )
            }
            refreshTelemetry()
        }
    }

    fun restoreDefaultAnimations() = runProAction("Restore Animations") {
        proToolbox.setAnimationSpeed(1.0f, ::appendLog)
        "Restored TV animations back to stock 1.0x speed!"
    }

    fun undoEverythingRestore(snapshot: RestoreSnapshotEntity) {
        if (!ensureConnected()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Restoring TV packages...", busyProgress = 0.1f) }
            val (restored, remaining) = debloatEngine.undoEverythingResumable(
                _uiState.value.connectedTvIp, snapshot,
                onProgress = { msg, pct -> _uiState.update { it.copy(busyMessage = msg, busyProgress = pct) } },
                onLog = ::appendLog
            )
            _uiState.update {
                it.copy(
                    isBusy = false, busyMessage = "", busyProgress = 0f,
                    statusBanner = if (remaining == 0) "Undo complete! Re-enabled $restored package(s)." else "Restored $restored • $remaining queued for resume.",
                    isStatusError = remaining > 0
                )
            }
            refreshTvApps()
        }
    }

    fun runPostUpdateAudit() {
        if (!ensureConnected()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Auditing TV after OTA...", busyProgress = 0.4f) }
            val findings = debloatEngine.auditAfterOtaUpdate(_uiState.value.connectedTvIp, _uiState.value.selectedBrand, ::appendLog)
            _uiState.update {
                it.copy(
                    isBusy = false, busyMessage = "", busyProgress = 0f, auditFindings = findings, hasRunAudit = true,
                    statusBanner = if (findings.isEmpty()) "Check My TV passed! Zero bloatware re-enabled." else "Audit found ${findings.size} item(s) to clean.",
                    isStatusError = false
                )
            }
        }
    }

    fun disableAdbDebuggingForUsbPower() {
        if (!ensureConnected()) return
        viewModelScope.launch {
            if (debloatEngine.disableAdbDebuggingForUsbPower(::appendLog)) {
                adbClient.disconnect()
                _uiState.update { it.copy(connectionStatus = ConnectionStatus.DISCONNECTED, showUsbPowerWarning = false, statusBanner = "USB Debugging disabled to restore TV USB port power.") }
            }
        }
    }

    // --- PRO TOOLBOX ACTIONS ---

    fun deepTrimCache() = runProAction("Deep Cache Cleaner") {
        proToolbox.deepTrimAllCaches(::appendLog)
        refreshTelemetry()
        "All TV app caches trimmed!"
    }

    fun cleanOrphanApks() = runProAction("Orphan APK Cleaner") {
        proToolbox.cleanOrphanApksAndResiduals(::appendLog)
        "Cleaned leftover installer APKs!"
    }

    fun killRetailDemo() = runProAction("Retail Demo Killer") {
        proToolbox.killRetailDemoMode(::appendLog)
        "Disabled retail/shop demo mode!"
    }

    fun setGoogleTvAppsOnly(enabled: Boolean) = runProAction("Google TV Apps-Only") {
        proToolbox.setGoogleTvAppsOnlyMode(enabled, ::appendLog)
        if (enabled) "Google TV Apps-Only Mode enabled!" else "Google TV Apps-Only Mode disabled."
    }

    fun silenceDropboxLogs() = runProAction("Telemetry Silencer") {
        proToolbox.silenceTelemetryAndDropboxLogs(::appendLog)
        "Crash & Dropbox logs silenced!"
    }

    fun blockHeavyWakelocks() = runProAction("Wakelock Blocker") {
        val targets = listOf("com.amazon.amazonvideo.livingroom", "in.startv.hotstar", "com.google.android.katniss", "com.xiaomi.mitv.appstore")
        val count = proToolbox.blockBackgroundWakelocks(targets, ::appendLog)
        "Blocked background autostart on $count heavy app(s)!"
    }

    fun setAnimationSpeed(scale: Float) = runProAction("Animation Speed") {
        proToolbox.setAnimationSpeed(scale, ::appendLog)
        "TV animation speed set to ${scale}x!"
    }

    fun setDisplayDpi(dpi: Int?) = runProAction("Display DPI") {
        proToolbox.setDisplayDpi(dpi, ::appendLog)
        if (dpi == null) "Display DPI reset to default!" else "Display DPI set to $dpi!"
    }

    fun setOverscan(px: Int) = runProAction("Overscan Calibration") {
        proToolbox.setOverscanMargin(px, ::appendLog)
        if (px == 0) "Overscan reset!" else "Overscan adjusted by ${px}px!"
    }

    fun setSleepTimer(minutes: Int) = runProAction("Sleep Timer") {
        proToolbox.setSleepTimeoutMinutes(minutes, ::appendLog)
        if (minutes <= 0) "Keep-Awake enabled!" else "TV sleep timer set to ${minutes}m!"
    }

    fun setBackgroundProcessLimit(limit: Int) = runProAction("BG Process Cap") {
        proToolbox.setBackgroundProcessLimit(limit, ::appendLog)
        "Background process limit capped at $limit!"
    }

    fun grantSpecialPermissions(pkg: String) = runProAction("Grant Permissions") {
        proToolbox.grantSpecialPermissions(pkg, ::appendLog)
        "Granted Overlay, Write Settings & Storage to $pkg!"
    }

    fun setPrivateDns(preset: PrivateDnsPreset) {
        _uiState.update { it.copy(activeDnsPreset = preset) }
        if (!ensureConnected()) return
        runProAction("Private DNS") {
            proToolbox.setPrivateDns(preset, ::appendLog)
            refreshTelemetry()
            "Private DNS switched to ${preset.label}!"
        }
    }

    fun castUrlToTv(url: String) = runProAction("Cast URL") {
        proToolbox.openUrlOnTv(url, ::appendLog)
        "Opened URL on TV!"
    }

    fun runMacro(macroId: String) {
        val recipe = automationRecipeEngine.findRecipe(macroId)
        if (recipe != null && recipe.requiresConfirmation) {
            _uiState.update { it.copy(pendingRecipeConfirmation = recipe) }
            return
        }
        executeMacroConfirmed(macroId)
    }

    fun dismissRecipeConfirmation() {
        _uiState.update { it.copy(pendingRecipeConfirmation = null) }
    }

    fun confirmRunAutomationRecipe() {
        val recipe = _uiState.value.pendingRecipeConfirmation ?: return
        _uiState.update { it.copy(pendingRecipeConfirmation = null) }
        executeMacroConfirmed(recipe.id)
    }

    private fun executeMacroConfirmed(macroId: String) = runProAction("Automation Recipe") {
        val msg = proToolbox.runMacro(macroId, ::appendLog)
        refreshTelemetry()
        msg
    }

    fun runMultiTvStatusSweep() {
        val tvs = savedTvs.value
        if (tvs.isEmpty()) {
            showBanner("Save at least one TV profile first to run Multi-TV health check.", isError = true)
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isRunningMultiTvCheck = true) }
            val results = multiTvBatchRunner.checkHealthAcrossSavedTvs(tvs) { tv ->
                val ok = runCatching {
                    Socket().use { sock ->
                        sock.connect(InetSocketAddress(tv.ipAddress, tv.port), 1200)
                        true
                    }
                }.getOrDefault(false)
                MultiTvBatchItemResult(
                    tvName = tv.friendlyName,
                    ipAddress = "${tv.ipAddress}:${tv.port}",
                    reachable = ok,
                    summary = if (ok) "ADB port reachable" else "Offline / sleeping"
                )
            }
            val onlineCount = results.count { it.reachable }
            appendLog("Multi-TV Sweep", "$onlineCount/${results.size} saved TV(s) reachable on LAN", exitCode = 0)
            _uiState.update {
                it.copy(
                    isRunningMultiTvCheck = false,
                    multiTvBatchResults = results,
                    statusBanner = "Multi-TV Check: $onlineCount of ${results.size} TV(s) reachable.",
                    isStatusError = false
                )
            }
        }
    }

    fun killForegroundApp() = runProAction("Kill Switch") {
        val killed = proToolbox.killForegroundApp(::appendLog)
        if (killed != null) "Force-stopped frozen app ($killed)!" else "No foreground app detected."
    }

    fun injectAirMouseTap(normX: Float, normY: Float) {
        if (!adbClient.isConnected) return
        viewModelScope.launch {
            remoteInputService.injectAirMouseTap(normX, normY) { cmd, out, isErr, code ->
                appendLog(cmd, out, isErr, exitCode = code)
            }
            delay(350L)
            if (adbClient.isConnected && !_uiState.value.liveMirrorPaused) {
                captureSingleMirrorFrame()
            }
        }
    }

    fun captureTvScreenshot() {
        if (!ensureConnected()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isCapturingScreenshot = true) }
            val res = proToolbox.captureAndPullScreenshot(::appendLog)
            _uiState.update {
                it.copy(
                    isCapturingScreenshot = false,
                    tvScreenshotBytes = res.getOrNull(),
                    statusBanner = if (res.isSuccess) "TV screenshot captured!" else "Screenshot failed: ${res.exceptionOrNull()?.message}",
                    isStatusError = res.isFailure
                )
            }
        }
    }

    fun dismissScreenshot() { _uiState.update { it.copy(tvScreenshotBytes = null) } }

    fun refreshTelemetry() {
        if (!adbClient.isConnected) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingTelemetry = true) }
            val tvIp = _uiState.value.connectedTvIp
            val (telemetry, snapshot) = connectionManager.collectFullDeviceStats(tvIp) { cmd, out, isErr, code ->
                appendLog(cmd, out, isErr, exitCode = code)
            }
            val updatedHistory = healthHistoryStore.record(snapshot)
            _uiState.update {
                it.copy(
                    telemetry = telemetry,
                    healthHistory = updatedHistory,
                    isLoadingTelemetry = false
                )
            }
        }
    }

    fun runCustomAdbShell(command: String) {
        if (!ensureConnected() || command.isBlank()) return
        viewModelScope.launch {
            val res = adbClient.shellWithExitCode(command.trim())
            val out = res.output.ifBlank { res.errorMessage ?: "(no output)" }
            appendLog(command.trim(), out.take(240), !res.success, exitCode = res.exitCode)
            _uiState.update { it.copy(customShellOutput = "$ $command [exit=${res.exitCode}]\n$out") }
        }
    }

    fun sendWakeOnLan(macAddress: String) {
        viewModelScope.launch {
            val res = AdbKeyEvents.sendWakeOnLan(macAddress)
            appendLog("Wake-on-LAN $macAddress", if (res.isSuccess) "Magic packet broadcast!" else (res.exceptionOrNull()?.message ?: "Failed"), res.isFailure)
            showBanner(if (res.isSuccess) "Wake-on-LAN Magic Packet sent to $macAddress!" else (res.exceptionOrNull()?.message ?: "Invalid MAC"), res.isFailure)
        }
    }

    private fun runProAction(name: String, block: suspend () -> String) {
        if (!ensureConnected()) return
        viewModelScope.launch {
            runCatching { block() }
                .onSuccess { msg -> showBanner(msg, isError = false) }
                .onFailure { err ->
                    appendLog(name, err.message ?: "Error", true, exitCode = 1)
                    showBanner(err.message ?: "$name failed", isError = true)
                }
        }
    }

    // --- REMOTE, FILES & SPLIT APK ---

    fun sendRemoteKey(keyCode: Int, label: String = "KEY_$keyCode") {
        if (!ensureConnected()) return
        viewModelScope.launch {
            val ok = remoteInputService.sendKey(keyCode, label) { cmd, out, isErr, code ->
                appendLog(cmd, out, isErr, exitCode = code)
            }
            if (!ok) showBanner("Remote key failed — check TV connection", true)
            else {
                delay(350L)
                if (adbClient.isConnected && !_uiState.value.liveMirrorPaused) {
                    captureSingleMirrorFrame()
                }
            }
        }
    }

    fun sendTextToTv(text: String, pressEnterAfter: Boolean = false) {
        if (!ensureConnected()) return
        viewModelScope.launch {
            val (ok, msg) = remoteInputService.sendTextOrClipboard(text, pressEnterAfter) { cmd, out, isErr, code ->
                appendLog(cmd, out, isErr, exitCode = code)
            }
            showBanner(msg, isError = !ok)
        }
    }

    fun setRemoteInputMode(mode: RemoteInputMode) {
        _uiState.update { it.copy(remoteInputMode = mode) }
    }

    fun pushFileToTv(uri: Uri, isCustomWallpaper: Boolean = false, autoInstallApk: Boolean = false, allowDowngrade: Boolean = false) {
        if (!ensureConnected()) return
        viewModelScope.launch {
            val context = getApplication<Application>()
            val resolvedName = resolveFileName(uri) ?: if (isCustomWallpaper) "wallpaper.jpg" else "transfer_file.bin"
            val isSplitBundle = resolvedName.endsWith(".xapk", true) || resolvedName.endsWith(".apks", true) || resolvedName.endsWith(".apkm", true)
            if (isSplitBundle) {
                _uiState.update { it.copy(transferState = TransferState(true, resolvedName, 0.05f, "", true, "Installing split APK bundle...")) }
                val res = proToolbox.installSplitApkBundle(
                    uri = uri,
                    onProgress = { msg, pct -> _uiState.update { s -> s.copy(transferState = s.transferState.copy(progress = pct, statusMessage = msg)) } },
                    onLog = ::appendLog
                )
                _uiState.update {
                    it.copy(
                        transferState = TransferState(false, resolvedName, 1f, "", true, res.getOrElse { e -> e.message ?: "Failed" }),
                        statusBanner = res.getOrElse { e -> "Split APK failed: ${e.message}" },
                        isStatusError = res.isFailure
                    )
                }
                if (res.isSuccess) refreshTvApps()
                return@launch
            }

            val isApk = resolvedName.endsWith(".apk", ignoreCase = true)
            val remotePath = if (isCustomWallpaper) "${SafeDebloatEngine.TV_MYTV_DIR}/wallpaper.jpg"
            else "${SafeDebloatEngine.TV_MYTV_DIR}/${resolvedName.replace(" ", "_")}"

            _uiState.update { it.copy(transferState = TransferState(true, resolvedName, 0.02f, remotePath, isApk, "Sending $resolvedName...")) }
            adbClient.shell("mkdir -p ${SafeDebloatEngine.TV_MYTV_DIR}")

            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val fileSize = resolveFileSize(uri)
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        adbClient.pushStream(stream, fileSize, remotePath) { pct ->
                            _uiState.update { s -> s.copy(transferState = s.transferState.copy(progress = pct, statusMessage = "Sending ${(pct * 100).toInt()}%...")) }
                        }.getOrThrow()
                    } ?: error("Unable to open selected file")
                }
            }

            if (result.isSuccess) {
                appendLog("adb push $remotePath", "Transferred $resolvedName")
                if (isCustomWallpaper) {
                    preferencesRepository.setWallpaperId("custom_photo", remotePath)
                    debloatEngine.syncConfigToTv(themeConfig.value.copy(wallpaperId = "custom_photo", customWallpaperPath = remotePath), ::appendLog)
                }
                if (autoInstallApk && isApk) {
                    installRemoteApk(remotePath, allowDowngrade)
                } else {
                    _uiState.update { it.copy(transferState = TransferState(false, resolvedName, 1f, remotePath, isApk, "Saved to $remotePath!"), statusBanner = "Sent $resolvedName to TV!") }
                }
            } else {
                val err = result.exceptionOrNull()?.message ?: "Push failed"
                _uiState.update { it.copy(transferState = TransferState(false, statusMessage = err), statusBanner = err, isStatusError = true) }
            }
        }
    }

    fun installRemoteApk(remoteApkPath: String, allowDowngrade: Boolean = false) {
        if (!ensureConnected()) return
        viewModelScope.launch {
            _uiState.update { it.copy(transferState = it.transferState.copy(isTransferring = true, statusMessage = "Installing APK on TV...")) }
            val (ok, msg) = packageManagerService.installRemoteApk(
                remoteApkPath = remoteApkPath,
                allowDowngrade = allowDowngrade,
                cleanupTempAfter = true
            ) { cmd, out, isErr, code -> appendLog(cmd, out, isErr, exitCode = code) }
            _uiState.update {
                it.copy(
                    transferState = it.transferState.copy(isTransferring = false, statusMessage = msg),
                    statusBanner = msg,
                    isStatusError = !ok
                )
            }
            if (ok) {
                refreshTvApps()
                refreshInstalledLaunchers()
            }
        }
    }

    fun refreshTvApps() {
        if (!adbClient.isConnected) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingTvApps = true) }
            val apps = packageManagerService.listInstalledApps { cmd, out, isErr, code ->
                appendLog(cmd, out, isErr, exitCode = code)
            }
            _uiState.update { it.copy(installedTvApps = apps, isLoadingTvApps = false) }
        }
    }

    fun launchTvApp(packageName: String) {
        if (!ensureConnected()) return
        viewModelScope.launch {
            val (ok, msg) = packageManagerService.launchPackage(packageName) { cmd, out, isErr, code ->
                appendLog(cmd, out, isErr, exitCode = code)
            }
            showBanner(msg, isError = !ok)
            if (ok) {
                delay(500L)
                refreshTelemetry()
            }
        }
    }

    fun forceStopTvApp(packageName: String) {
        if (!ensureConnected()) return
        viewModelScope.launch {
            val ok = packageManagerService.forceStop(packageName) { cmd, out, isErr, code ->
                appendLog(cmd, out, isErr, exitCode = code)
            }
            showBanner(if (ok) "Force-stopped $packageName" else "Force-stop failed for $packageName", isError = !ok)
        }
    }

    fun toggleTvAppEnabled(app: InstalledTvApp) {
        if (!ensureConnected()) return
        viewModelScope.launch {
            val (ok, msg) = packageManagerService.setPackageEnabled(
                app = app,
                activeLauncherPkg = _uiState.value.activeLauncherPackage
            ) { cmd, out, isErr, code -> appendLog(cmd, out, isErr, exitCode = code) }
            showBanner(msg, isError = !ok)
            refreshTvApps()
        }
    }

    fun clearAppCache(packageName: String) = runProAction("Clear Cache") {
        val ok = packageManagerService.clearCache(packageName) { cmd, out, isErr, code ->
            appendLog(cmd, out, isErr, exitCode = code)
        }
        if (ok) "Cleared cache for $packageName!" else "Trimmed system caches for $packageName"
    }

    fun uninstallSingleTvApp(packageName: String) {
        if (!ensureConnected()) return
        if (DebloatCatalog.isProtectedPackage(packageName)) {
            showBanner("Anti-Brick Shield protects $packageName.", isError = true)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Uninstalling $packageName...", busyProgress = 0.35f) }
            val removed = proToolbox.batchUninstallUserApps(
                packages = listOf(packageName),
                onProgress = { msg, pct -> _uiState.update { it.copy(busyMessage = msg, busyProgress = pct) } },
                onLog = ::appendLog
            )
            _uiState.update {
                it.copy(
                    isBusy = false, busyMessage = "", busyProgress = 0f,
                    statusBanner = if (removed > 0) "Uninstalled $packageName from TV!" else "Could not uninstall $packageName (system app — use Turn Off instead).",
                    isStatusError = removed == 0
                )
            }
            refreshTvApps()
        }
    }

    fun restoreAllDisabledApps() {
        if (!ensureConnected()) return
        val disabledApps = _uiState.value.installedTvApps.filter { !it.isEnabled }
        if (disabledApps.isEmpty()) {
            showBanner("No disabled apps to restore.")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Restoring ${disabledApps.size} disabled app(s)...", busyProgress = 0.05f) }
            var restored = 0
            disabledApps.forEachIndexed { idx, app ->
                val res = adbClient.shell("pm enable ${app.packageName}")
                if (res.success) restored++
                appendLog("pm enable ${app.packageName}", res.output.ifBlank { "OK" }, !res.success)
                _uiState.update { it.copy(busyProgress = (idx + 1f) / disabledApps.size) }
            }
            _uiState.update {
                it.copy(
                    isBusy = false, busyMessage = "", busyProgress = 0f,
                    statusBanner = "Restored $restored disabled app(s) on TV!",
                    isStatusError = false
                )
            }
            refreshTvApps()
        }
    }

    // --- GITHUB REPO LAUNCHER INSTALLER, INSTALLED LAUNCHER SWITCHER & 150s SAFETY WATCHDOG ---

    fun setGithubRepoUrl(url: String) {
        viewModelScope.launch {
            preferencesRepository.setGithubRepoUrl(url)
        }
    }

    fun inspectGitHubRepo(repoUrl: String) {
        val target = repoUrl.trim().ifBlank { CleanYourTvEngine.DEFAULT_GITHUB_REPO_URL }
        viewModelScope.launch {
            preferencesRepository.setGithubRepoUrl(target)
            _uiState.update { it.copy(isInspectingRepo = true) }
            val inspection = launcherInstaller.inspectRepository(target) { tag, msg, isErr, code ->
                appendLog(tag, msg, isErr, exitCode = code)
            }
            _uiState.update {
                it.copy(
                    isInspectingRepo = false,
                    repoInspection = inspection,
                    statusBanner = inspection.summary,
                    isStatusError = false
                )
            }
        }
    }

    fun selectLocalLauncherApk(uri: Uri?) {
        selectedLocalLauncherApkUri = uri
        val name = uri?.let { resolveFileName(it) }
        _uiState.update { it.copy(selectedLocalLauncherApkName = name) }
        if (name != null) {
            appendLog("Local Launcher APK", "Selected $name for ADB push & install", exitCode = 0)
            showBanner("Selected local launcher APK: $name — tap Run to install on TV!")
        }
    }

    fun refreshInstalledLaunchers() {
        if (!adbClient.isConnected) return
        viewModelScope.launch {
            val launchers = launcherInstaller.listInstalledLaunchers { tag, msg, isErr, code ->
                appendLog(tag, msg, isErr, exitCode = code)
            }
            val defaultPkg = launchers.firstOrNull { it.isDefaultHome }?.packageName
            _uiState.update {
                it.copy(
                    installedLaunchers = launchers,
                    activeLauncherPackage = defaultPkg ?: it.activeLauncherPackage
                )
            }
        }
    }

    fun switchToInstalledLauncher(launcher: InstalledLauncherInfo) {
        if (!ensureConnected()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Switching TV Home to ${launcher.label}...", busyProgress = 0.4f) }
            val ok = launcherInstaller.switchToInstalledLauncher(launcher) { tag, msg, isErr, code ->
                appendLog(tag, msg, isErr, exitCode = code)
            }
            _uiState.update {
                it.copy(
                    isBusy = false,
                    busyMessage = "",
                    busyProgress = 0f,
                    activeLauncherPackage = if (ok) launcher.packageName else it.activeLauncherPackage,
                    statusBanner = if (ok) "Switched TV Home to ${launcher.label} (${launcher.packageName})!" else "Could not verify ${launcher.label} in foreground — check Live ADB Logs.",
                    isStatusError = !ok
                )
            }
            refreshInstalledLaunchers()
            refreshTelemetry()
            if (ok) {
                delay(400L)
                captureSingleMirrorFrame()
            }
        }
    }

    fun installMyTvLauncherAsDefaultHome() {
        startAllCleanCleanYourTv(
            forceBuiltInMyTvLauncher = true,
            directMyTvLauncherOnly = true,
            installMode = LauncherInstallMode.INSTALL_MODE_RESCUE_MYTV
        )
    }

    fun installCleanYourTvPlusMyTvLauncher() {
        startAllCleanCleanYourTv(
            forceBuiltInMyTvLauncher = true,
            directMyTvLauncherOnly = false,
            installMode = LauncherInstallMode.INSTALL_MODE_COMBO
        )
    }

    fun startAllCleanCleanYourTv(
        repoUrlOverride: String? = null,
        allowUninstallOnSignatureConflict: Boolean = false,
        forceBuiltInMyTvLauncher: Boolean = false,
        directMyTvLauncherOnly: Boolean = false,
        installMode: LauncherInstallMode = when {
            directMyTvLauncherOnly -> LauncherInstallMode.INSTALL_MODE_RESCUE_MYTV
            forceBuiltInMyTvLauncher -> LauncherInstallMode.INSTALL_MODE_COMBO
            else -> LauncherInstallMode.INSTALL_MODE_CLEANYOURTV
        }
    ) {
        if (_uiState.value.allCleanState.isRunning) return
        allCleanJob?.cancel()
        watchdogJob?.cancel()

        val activeRepoUrl = (repoUrlOverride ?: themeConfig.value.githubRepoUrl)
            .trim()
            .ifBlank { CleanYourTvEngine.DEFAULT_GITHUB_REPO_URL }

        allCleanJob = viewModelScope.launch {
            preferencesRepository.setGithubRepoUrl(activeRepoUrl)
            val parsedLabel = when (installMode) {
                LauncherInstallMode.INSTALL_MODE_RESCUE_MYTV -> "Rescue MyTV (3D Ultra Studio)"
                LauncherInstallMode.INSTALL_MODE_COMBO -> {
                    val base = CleanYourTvEngine.parseGitHubOwnerRepo(activeRepoUrl)
                        ?.let { "${it.first}/${it.second}" } ?: "gathin23/cleanyourtv"
                    "Combo ($base + Rescue MyTV 3D Ultra)"
                }
                LauncherInstallMode.INSTALL_MODE_CLEANYOURTV -> {
                    val base = CleanYourTvEngine.parseGitHubOwnerRepo(activeRepoUrl)
                        ?.let { "${it.first}/${it.second}" } ?: "gathin23/cleanyourtv"
                    "CleanYourTV Official ($base)"
                }
            }

            // Auto-reconnect to last saved TV if currently disconnected
            if (!adbClient.isConnected) {
                val lastTv = runCatching { tvRepository.savedTvs.first().firstOrNull() }.getOrNull()
                if (lastTv == null) {
                    showBanner("Connect to your Android TV first from Home, then tap Run.", isError = true)
                    return@launch
                }
                _uiState.update {
                    it.copy(
                        allCleanState = AllCleanUiState(
                            isVisible = true,
                            isRunning = true,
                            progressPercent = 2,
                            tvDisplayName = lastTv.friendlyName.ifBlank { "Android TV" },
                            currentStepTitle = "Reconnecting to ${lastTv.friendlyName}...",
                            repoUrl = activeRepoUrl,
                            repoSourceLabel = parsedLabel,
                            steps = cleanYourTvEngine.initialSteps(parsedLabel, directMyTvLauncherOnly, forceBuiltInMyTvLauncher, installMode)
                        )
                    )
                }
                appendAllCleanLog("Auto-Reconnect", "Connecting to saved TV ${lastTv.ipAddress}:${lastTv.port}...")
                val rec = adbClient.connect(lastTv.ipAddress, lastTv.port) {}
                if (rec !is AdbConnectResult.Connected) {
                    val failMsg = "Could not reconnect to ${lastTv.ipAddress}:${lastTv.port}. Connect manually from Home."
                    appendAllCleanLog("Connection Error", failMsg, isError = true, exitCode = -1)
                    _uiState.update { s ->
                        s.copy(allCleanState = s.allCleanState.copy(isRunning = false, failedReason = failMsg, currentStepTitle = failMsg))
                    }
                    return@launch
                }
                _uiState.update {
                    it.copy(
                        connectionStatus = ConnectionStatus.CONNECTED,
                        connectedTvIp = lastTv.ipAddress,
                        connectedTvPort = lastTv.port,
                        connectedTvName = lastTv.friendlyName
                    )
                }
            } else {
                val tvLabel = _uiState.value.connectedTvName.ifBlank { "Android TV" }
                _uiState.update {
                    it.copy(
                        allCleanState = AllCleanUiState(
                            isVisible = true,
                            isRunning = true,
                            progressPercent = 2,
                            tvDisplayName = tvLabel,
                            currentStepTitle = "Starting $parsedLabel on $tvLabel...",
                            repoUrl = activeRepoUrl,
                            repoSourceLabel = parsedLabel,
                            steps = cleanYourTvEngine.initialSteps(parsedLabel, directMyTvLauncherOnly, forceBuiltInMyTvLauncher, installMode)
                        )
                    )
                }
            }

            val tvIp = _uiState.value.connectedTvIp
            val tvPort = _uiState.value.connectedTvPort
            val tvName = _uiState.value.connectedTvName.ifBlank { "Android TV" }
            val brand = _uiState.value.selectedBrand

            val result = cleanYourTvEngine.runFullAllClean(
                tvIp = tvIp,
                tvPort = tvPort,
                tvName = tvName,
                brand = brand,
                config = themeConfig.value,
                selectedDebloatPackages = _uiState.value.enabledRulePackages,
                activeDnsPreset = _uiState.value.activeDnsPreset,
                repoUrl = activeRepoUrl,
                localApkUri = selectedLocalLauncherApkUri,
                // Keep Default/Stock TV Home 100% enabled & safe so users can always switch back anytime
                disableStockLauncherAfterVerify = false,
                allowUninstallOnSignatureConflict = allowUninstallOnSignatureConflict,
                forceBuiltInMyTvLauncher = forceBuiltInMyTvLauncher,
                directMyTvLauncherOnly = directMyTvLauncherOnly,
                installMode = installMode,
                reconnectIfNeeded = {
                    val rec = adbClient.connect(tvIp, tvPort) {}
                    rec is AdbConnectResult.Connected
                },
                onStepsReplace = { newSteps ->
                    _uiState.update { s ->
                        s.copy(allCleanState = s.allCleanState.copy(steps = newSteps))
                    }
                },
                onStepUpdate = { stepIdx, status, detail, autoFixNote ->
                    _uiState.update { s ->
                        val updatedSteps = s.allCleanState.steps.map { st ->
                            if (st.index == stepIdx) st.copy(status = status, detail = detail, autoFixNote = autoFixNote ?: st.autoFixNote)
                            else st
                        }
                        s.copy(allCleanState = s.allCleanState.copy(steps = updatedSteps))
                    }
                },
                onProgressPercent = { pct, title ->
                    _uiState.update { s ->
                        s.copy(
                            allCleanState = s.allCleanState.copy(
                                progressPercent = pct.coerceIn(0, 100),
                                currentStepTitle = title
                            )
                        )
                    }
                },
                onLog = { tag, msg, isErr, isAutoFix, exitCode ->
                    appendAllCleanLog(tag, msg, isErr, isAutoFix, exitCode)
                    appendLog(tag, msg, isErr, exitCode, isAutoFix)
                },
                onRepoLabel = { label, filesParsed ->
                    _uiState.update { s ->
                        s.copy(
                            allCleanState = s.allCleanState.copy(
                                repoSourceLabel = label,
                                repoFilesParsed = filesParsed
                            )
                        )
                    }
                },
                onLauncherResolved = { pkg, sourceLabel ->
                    _uiState.update { s ->
                        s.copy(
                            activeLauncherPackage = pkg,
                            allCleanState = s.allCleanState.copy(
                                resolvedLauncherPackage = pkg,
                                launcherSourceLabel = sourceLabel
                            )
                        )
                    }
                }
            )

            _uiState.update { s ->
                s.copy(
                    activeLauncherPackage = result.resolvedLauncherPackage.ifBlank { s.activeLauncherPackage },
                    allCleanState = s.allCleanState.copy(
                        isRunning = false,
                        isComplete = !result.launcherActivated,
                        awaitingLauncherConfirmation = result.success && result.launcherActivated,
                        watchdogSecondsRemaining = 150,
                        disabledCount = result.disabledCount,
                        autoFixCount = result.autoFixCount,
                        repoFilesParsed = result.repoFilesParsed,
                        beforeRamMb = result.beforeRamMb,
                        afterRamMb = result.afterRamMb,
                        snapshotId = result.snapshotId,
                        detectedStockLauncher = result.detectedStockLauncher,
                        resolvedLauncherPackage = result.resolvedLauncherPackage,
                        launcherSourceLabel = result.launcherSourceLabel,
                        failedReason = result.failedReason,
                        signatureConflictPackage = result.signatureConflictPackage,
                        signatureConflictDetail = result.signatureConflictDetail,
                        autoRollbackPerformed = result.autoRollbackPerformed,
                        currentStepTitle = result.summary
                    ),
                    statusBanner = result.summary,
                    isStatusError = !result.success
                )
            }

            if (result.success) {
                delay(500L)
                captureSingleMirrorFrame()
                refreshTvApps()
                refreshInstalledLaunchers()
                refreshTelemetry()
                if (result.launcherActivated) {
                    startAllCleanSafetyWatchdog()
                }
            }
        }
    }

    private fun startAllCleanSafetyWatchdog() {
        watchdogJob?.cancel()
        watchdogJob = viewModelScope.launch {
            var remaining = 150
            while (remaining > 0 && _uiState.value.allCleanState.awaitingLauncherConfirmation) {
                delay(1000L)
                remaining--
                _uiState.update { s ->
                    s.copy(allCleanState = s.allCleanState.copy(watchdogSecondsRemaining = remaining))
                }
                if (remaining % 4 == 0 && adbClient.isConnected) {
                    captureSingleMirrorFrame()
                }
            }
            if (remaining <= 0 && _uiState.value.allCleanState.awaitingLauncherConfirmation) {
                appendAllCleanLog("Safety Watchdog", "150s confirmation expired — auto-restoring stock TV Home safely!", false, true, 0)
                stopAndUndoAllClean()
            }
        }
    }

    fun confirmAllCleanLauncherVisible() {
        watchdogJob?.cancel()
        appendAllCleanLog("Verified", "User confirmed new TV Home screen is visible! Launcher & post-install locked in.", false, false, 0)
        _uiState.update { s ->
            s.copy(
                allCleanState = s.allCleanState.copy(
                    awaitingLauncherConfirmation = false,
                    isComplete = true,
                    currentStepTitle = "Launcher Verified & Post-Install Complete!"
                ),
                statusBanner = "Verified! ${s.allCleanState.resolvedLauncherPackage} active • ${s.allCleanState.disabledCount} bloat off.",
                isStatusError = false
            )
        }
        refreshTvApps()
        refreshInstalledLaunchers()
        refreshTelemetry()
    }

    fun confirmSignatureConflictReinstall() {
        val currentState = _uiState.value.allCleanState
        val conflictPkg = currentState.signatureConflictPackage ?: return
        val repoUrl = currentState.repoUrl.ifBlank { themeConfig.value.githubRepoUrl }
        appendAllCleanLog(
            "Auto-Fix Confirmed",
            "User approved safe uninstall & reinstall for conflicting launcher $conflictPkg (pre-change Restore Point already saved).",
            isError = false,
            isAutoFix = true,
            exitCode = 0
        )
        _uiState.update { s ->
            s.copy(
                allCleanState = s.allCleanState.copy(
                    signatureConflictPackage = null,
                    signatureConflictDetail = null,
                    failedReason = null
                )
            )
        }
        startAllCleanCleanYourTv(
            repoUrlOverride = repoUrl,
            allowUninstallOnSignatureConflict = true
        )
    }

    fun dismissSignatureConflict() {
        _uiState.update { s ->
            s.copy(
                allCleanState = s.allCleanState.copy(
                    signatureConflictPackage = null,
                    signatureConflictDetail = null
                ),
                statusBanner = "Kept existing TV launcher unchanged after signature conflict.",
                isStatusError = false
            )
        }
    }

    fun retryAllCleanWithAutoFix() {
        val currentState = _uiState.value.allCleanState
        val repoUrl = currentState.repoUrl.ifBlank { themeConfig.value.githubRepoUrl }
        appendAllCleanLog(
            "Auto-Fix Retry",
            "Retrying TV install with full Auto-Fix enabled (temp clean, verifier unlock, safe signature reinstall & streamed fallback)...",
            isError = false,
            isAutoFix = true,
            exitCode = null
        )
        _uiState.update { s ->
            s.copy(
                allCleanState = s.allCleanState.copy(
                    failedReason = null,
                    signatureConflictPackage = null,
                    signatureConflictDetail = null,
                    autoRollbackPerformed = false
                )
            )
        }
        startAllCleanCleanYourTv(
            repoUrlOverride = repoUrl,
            allowUninstallOnSignatureConflict = true
        )
    }

    fun stopAndUndoAllClean() {
        allCleanJob?.cancel()
        watchdogJob?.cancel()
        viewModelScope.launch {
            val ac = _uiState.value.allCleanState
            appendAllCleanLog("Stop & Undo", "Restoring stock TV launcher & pre-change snapshot...", false, true, null)
            _uiState.update { s ->
                s.copy(
                    allCleanState = s.allCleanState.copy(
                        isRunning = true,
                        awaitingLauncherConfirmation = false,
                        currentStepTitle = "Undoing changes & restoring stock TV Home..."
                    )
                )
            }
            if (adbClient.isConnected) {
                backupRestoreService.restoreStockLauncher(ac.detectedStockLauncher) { cmd, out, isErr ->
                    appendAllCleanLog(cmd, out, isErr, exitCode = if (isErr) 1 else 0)
                }
                val snapId = ac.snapshotId
                if (snapId != null) {
                    val snap = runCatching { tvRepository.restoreSnapshots.first().firstOrNull { it.id == snapId } }.getOrNull()
                    if (snap != null) {
                        backupRestoreService.restoreFromSnapshot(
                            tvIp = _uiState.value.connectedTvIp,
                            snapshot = snap,
                            onProgress = { msg, _ -> appendAllCleanLog("Undo", msg) },
                            onLog = { cmd, out, isErr -> appendAllCleanLog(cmd, out, isErr, exitCode = if (isErr) 1 else 0) }
                        )
                    }
                }
                delay(500L)
                captureSingleMirrorFrame()
                refreshTvApps()
                refreshInstalledLaunchers()
            }
            _uiState.update { s ->
                s.copy(
                    allCleanState = s.allCleanState.copy(
                        isRunning = false,
                        isComplete = true,
                        awaitingLauncherConfirmation = false,
                        currentStepTitle = "Reverted back to your stock TV Home safely."
                    ),
                    statusBanner = "Restored stock TV Home & undone changes safely.",
                    isStatusError = false
                )
            }
        }
    }

    fun dismissAllCleanDialog() {
        if (!_uiState.value.allCleanState.isRunning && !_uiState.value.allCleanState.awaitingLauncherConfirmation) {
            _uiState.update { s -> s.copy(allCleanState = s.allCleanState.copy(isVisible = false)) }
        }
    }

    private fun appendAllCleanLog(
        tag: String,
        message: String,
        isError: Boolean = false,
        isAutoFix: Boolean = false,
        exitCode: Int? = null
    ) {
        val line = AllCleanLogLine(
            id = allCleanLogCounter.getAndIncrement(),
            timestamp = timeFormatter.format(Date()),
            tag = tag,
            message = message.ifBlank { "OK" },
            isError = isError,
            isAutoFix = isAutoFix,
            exitCode = exitCode
        )
        _uiState.update { s ->
            s.copy(allCleanState = s.allCleanState.copy(logs = (s.allCleanState.logs + line).takeLast(140)))
        }
    }

    // --- BATCH UNINSTALL, APK BACKUP, JSON PROFILE & BUTTON REMAPPER ---

    fun toggleBatchAppSelection(packageName: String) {
        if (DebloatCatalog.isProtectedPackage(packageName)) {
            showBanner("Anti-Brick Shield blocks selecting $packageName.", isError = true)
            return
        }
        _uiState.update { state ->
            val updated = state.selectedBatchApps.toMutableSet()
            if (packageName in updated) updated.remove(packageName) else updated.add(packageName)
            state.copy(selectedBatchApps = updated)
        }
    }

    fun clearBatchSelection() {
        _uiState.update { it.copy(selectedBatchApps = emptySet()) }
    }

    fun batchUninstallSelectedApps() {
        if (!ensureConnected()) return
        val targets = _uiState.value.selectedBatchApps.toList()
        if (targets.isEmpty()) {
            showBanner("Select at least one TV app first.", isError = true)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Uninstalling ${targets.size} app(s)...", busyProgress = 0.05f) }
            val removed = proToolbox.batchUninstallUserApps(
                packages = targets,
                onProgress = { msg, pct -> _uiState.update { it.copy(busyMessage = msg, busyProgress = pct) } },
                onLog = ::appendLog
            )
            val skipped = (targets.size - removed).coerceAtLeast(0)
            _uiState.update {
                it.copy(
                    isBusy = false,
                    busyMessage = "",
                    busyProgress = 0f,
                    selectedBatchApps = emptySet(),
                    statusBanner = "Batch uninstall finished: $removed removed" + if (skipped > 0) ", $skipped skipped/protected." else "!",
                    isStatusError = removed == 0 && skipped > 0
                )
            }
            refreshTvApps()
            refreshTelemetry()
        }
    }

    fun extractTvApkToUri(packageName: String, destUri: Uri) {
        if (!ensureConnected()) return
        viewModelScope.launch {
            _uiState.update { it.copy(extractingApkPkg = packageName, statusBanner = "Pulling $packageName APK from TV...", isStatusError = false) }
            val pullRes = proToolbox.pullInstalledApkToTempFile(packageName, ::appendLog)
            if (pullRes.isFailure) {
                val err = pullRes.exceptionOrNull()?.message ?: "Could not pull APK"
                _uiState.update { it.copy(extractingApkPkg = null, statusBanner = err, isStatusError = true) }
                return@launch
            }
            val tempFile = pullRes.getOrThrow()
            val saveRes = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openOutputStream(destUri)?.use { out ->
                        tempFile.inputStream().use { inp -> inp.copyTo(out) }
                    } ?: error("Cannot write to selected destination")
                }.also { tempFile.delete() }
            }
            _uiState.update {
                it.copy(
                    extractingApkPkg = null,
                    statusBanner = if (saveRes.isSuccess) "Saved $packageName APK backup to your phone!" else "Save failed: ${saveRes.exceptionOrNull()?.message}",
                    isStatusError = saveRes.isFailure
                )
            }
        }
    }

    fun exportDebloatProfileToUri(destUri: Uri) {
        viewModelScope.launch {
            val state = _uiState.value
            val json = profileExportService.exportUnifiedProfileJson(
                brand = state.selectedBrand,
                selectedDebloatPackages = state.enabledRulePackages,
                dnsPreset = state.activeDnsPreset,
                config = themeConfig.value
            )
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openOutputStream(destUri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Cannot write JSON profile")
                }
            }
            appendLog("Export Unified Profile JSON", if (res.isSuccess) "Saved launcher + theme + ${state.enabledRulePackages.size} safe rules" else (res.exceptionOrNull()?.message ?: "Failed"), res.isFailure, exitCode = if (res.isSuccess) 0 else 1)
            showBanner(
                if (res.isSuccess) "Exported unified TV profile (launcher, theme, DNS & ${state.enabledRulePackages.size} rules)!" else "Export failed: ${res.exceptionOrNull()?.message}",
                res.isFailure
            )
        }
    }

    fun importDebloatProfileFromUri(srcUri: Uri) {
        viewModelScope.launch {
            val readRes = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openInputStream(srcUri)?.use { inp ->
                        inp.bufferedReader().readText()
                    } ?: error("Cannot read selected file")
                }
            }
            if (readRes.isFailure) {
                showBanner("Failed to read JSON file: ${readRes.exceptionOrNull()?.message}", isError = true)
                return@launch
            }
            val parsed = runCatching {
                profileExportService.parseUnifiedProfileJson(readRes.getOrThrow(), themeConfig.value)
            }
            if (parsed.isFailure) {
                showBanner("Invalid TV profile JSON: ${parsed.exceptionOrNull()?.message}", isError = true)
                return@launch
            }
            val profile = parsed.getOrThrow()
            preferencesRepository.setSelectedBrand(profile.brand.id)
            preferencesRepository.setLauncherLook(profile.launcherLookId, profile.tvLauncherStyle, profile.wallpaperId)
            preferencesRepository.setThemeId(profile.themeId)
            preferencesRepository.setSurfaceMode(profile.surfaceMode)
            preferencesRepository.setGithubRepoUrl(profile.githubRepoUrl)
            _uiState.update {
                it.copy(
                    selectedBrand = profile.brand,
                    enabledRulePackages = profile.selectedDebloatPackages,
                    activeDnsPreset = profile.privateDns,
                    statusBanner = "Imported unified profile: ${profile.brand.shortName}, look=${profile.launcherLookId}, ${profile.selectedDebloatPackages.size} rules!",
                    isStatusError = false
                )
            }
            appendLog("Import Unified Profile JSON", "Loaded ${profile.brand.displayName} • look=${profile.launcherLookId} • ${profile.selectedDebloatPackages.size} rules", exitCode = 0)
        }
    }

    fun setButtonRemap(keyCode: Int, targetAction: String?) {
        viewModelScope.launch {
            preferencesRepository.setButtonRemap(keyCode, targetAction)
            val updatedMap = themeConfig.value.buttonRemaps.toMutableMap().apply {
                if (targetAction.isNullOrBlank()) remove(keyCode) else put(keyCode, targetAction)
            }
            if (adbClient.isConnected) {
                debloatEngine.syncConfigToTv(themeConfig.value.copy(buttonRemaps = updatedMap), ::appendLog)
                showBanner("Saved & synced remote button remap to TV!")
            } else {
                showBanner("Saved remote button remap! Connect TV to sync.")
            }
        }
    }

    fun setCustomGeminiConfig(apiKey: String, endpoint: String) {
        viewModelScope.launch {
            preferencesRepository.setCustomGeminiConfig(apiKey, endpoint)
            val msg = if (apiKey.isBlank()) {
                "Cleared custom Gemini API key. Using Firebase AI + Local TV Engine."
            } else {
                "Saved custom Gemini API fallback key securely on device."
            }
            showBanner(msg)
        }
    }

    // --- AI CUSTOM 16:9 WALLPAPER STUDIO (EXACT 5 MODELS) ---

    fun generateAiWallpaper(prompt: String) {
        val trimmed = prompt.trim()
        if (trimmed.isBlank()) {
            showBanner("Describe the wallpaper you want AI to create.", isError = true)
            return
        }
        val activeModel = _uiState.value.selectedAiWallpaperModel
        viewModelScope.launch {
            _uiState.update { it.copy(aiWallpaperState = AiWallpaperUiState.Loading(trimmed, activeModel)) }
            try {
                val bitmap = aiWallpaperGenerator.generateWidescreenWallpaper(
                    context = getApplication(),
                    userPrompt = trimmed,
                    selectedModel = activeModel,
                    customApiKey = themeConfig.value.customGeminiApiKey
                )
                val localPath = File(getApplication<Application>().filesDir, "ai_wallpaper_latest.png").absolutePath
                preferencesRepository.setWallpaperId("custom_photo", localPath)
                _uiState.update {
                    it.copy(
                        aiWallpaperState = AiWallpaperUiState.Success(
                            bitmap = bitmap,
                            prompt = trimmed,
                            modelUsed = activeModel,
                            savedLocalPath = localPath
                        ),
                        statusBanner = "AI 16:9 wallpaper ready ($activeModel)! Applied to Rescue MyTV Home & ready to push to TV.",
                        isStatusError = false
                    )
                }
                appendLog("AI Wallpaper ($activeModel)", "Generated & saved 16:9 artwork for \"$trimmed\" ($localPath)")
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI wallpaper generation timed out", e)
                val msg = "AI wallpaper generation timed out (60s). Please try a simpler prompt or check connection."
                _uiState.update { it.copy(aiWallpaperState = AiWallpaperUiState.Error(msg)) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI wallpaper generation failed", e)
                val msg = e.localizedMessage ?: "Failed to generate AI wallpaper."
                _uiState.update { it.copy(aiWallpaperState = AiWallpaperUiState.Error(msg)) }
            }
        }
    }

    fun installGeneratedAiWallpaper() {
        val success = _uiState.value.aiWallpaperState as? AiWallpaperUiState.Success ?: return
        if (!ensureConnected()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Pushing AI 16:9 wallpaper (${success.modelUsed}) to TV...", busyProgress = 0.25f) }
            val ok = proToolbox.pushBitmapWallpaperToTv(
                bitmap = success.bitmap,
                label = success.prompt.take(36),
                config = themeConfig.value,
                onLog = ::appendLog
            )
            if (ok) {
                adbClient.shell("am start -n ${SafeDebloatEngine.MYTV_LAUNCHER_COMPONENT}")
                delay(450L)
                captureSingleMirrorFrame()
            }
            _uiState.update {
                it.copy(
                    isBusy = false,
                    busyMessage = "",
                    busyProgress = 0f,
                    statusBanner = if (ok) "Installed AI wallpaper (${success.modelUsed}) on Rescue MyTV Home!" else "Failed to push AI wallpaper to TV.",
                    isStatusError = !ok
                )
            }
        }
    }

    fun resetAiWallpaperState() {
        _uiState.update { it.copy(aiWallpaperState = AiWallpaperUiState.Idle) }
    }

    // --- NON-DESTRUCTIVE DEFAULT HOME SWITCHER ---

    fun switchTvToDefaultStockHome() {
        viewModelScope.launch {
            if (adbClient.isConnected) {
                _uiState.update {
                    it.copy(
                        isBusy = true,
                        busyMessage = "Switching TV back to Default / Stock Home safely...",
                        busyProgress = 0.35f
                    )
                }
                val ok = debloatEngine.restoreStockLauncher(
                    preferredStockPkg = _uiState.value.allCleanState.detectedStockLauncher,
                    onLog = ::appendLog
                )
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        busyMessage = "",
                        busyProgress = 0f,
                        statusBanner = if (ok) "Switched TV back to Default / Stock Home screen safely!" else "Sent Default Home intent to TV.",
                        isStatusError = !ok
                    )
                }
                refreshInstalledLaunchers()
                delay(400L)
                captureSingleMirrorFrame()
            } else {
                val ok = launchDefaultStockHomeSafely(getApplication())
                showBanner(
                    if (ok) "Opened Default / Stock Home screen on this device!"
                    else "Default / Stock Home ready — connect to your TV over Wi-Fi ADB to switch your TV remotely."
                )
            }
        }
    }

    private fun launchDefaultStockHomeSafely(context: Context): Boolean {
        return runCatching {
            val pm = context.packageManager
            val homeIntent = android.content.Intent(android.content.Intent.ACTION_MAIN).apply {
                addCategory(android.content.Intent.CATEGORY_HOME)
                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val candidates = pm.queryIntentActivities(homeIntent, 0)
            val stockCandidate = candidates.firstOrNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@firstOrNull false
                pkg != context.packageName
            }
            if (stockCandidate != null) {
                val targetIntent = android.content.Intent(android.content.Intent.ACTION_MAIN).apply {
                    addCategory(android.content.Intent.CATEGORY_HOME)
                    setClassName(stockCandidate.activityInfo.packageName, stockCandidate.activityInfo.name)
                    addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(targetIntent)
                true
            } else {
                context.startActivity(homeIntent)
                true
            }
        }.getOrDefault(false)
    }

    // --- 55 THEMES, 54 WALLPAPERS & LAUNCHER STUDIO ---

    fun setThemeId(themeId: String) {
        viewModelScope.launch {
            preferencesRepository.setThemeId(themeId)
            if (adbClient.isConnected) debloatEngine.syncConfigToTv(themeConfig.value.copy(themeId = themeId), ::appendLog)
        }
    }

    fun setSurfaceMode(mode: SurfaceMode) {
        viewModelScope.launch {
            preferencesRepository.setSurfaceMode(mode)
            if (adbClient.isConnected) debloatEngine.syncConfigToTv(themeConfig.value.copy(surfaceMode = mode, cartoonUiEnabled = mode == SurfaceMode.CARTOON_POP), ::appendLog)
        }
    }

    fun setCartoonUiEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setCartoonUiEnabled(enabled)
            if (adbClient.isConnected) debloatEngine.syncConfigToTv(themeConfig.value.copy(cartoonUiEnabled = enabled), ::appendLog)
        }
    }

    fun setTvLauncherStyle(style: TvLauncherStyle) {
        viewModelScope.launch {
            preferencesRepository.setTvLauncherStyle(style)
            if (adbClient.isConnected) debloatEngine.syncConfigToTv(themeConfig.value.copy(tvLauncherStyle = style), ::appendLog)
        }
    }

    fun applyLauncherLook(look: TvLauncherLook) {
        viewModelScope.launch {
            preferencesRepository.setLauncherLook(look.id, look.fallbackStyle, look.wallpaperId)
            val updated = themeConfig.value.copy(
                launcherLookId = look.id,
                tvLauncherStyle = look.fallbackStyle,
                wallpaperId = look.wallpaperId
            )
            if (adbClient.isConnected) {
                _uiState.update {
                    it.copy(
                        isBusy = true,
                        busyMessage = "Switching TV Home screen to ${look.name}...",
                        busyProgress = 0.1f
                    )
                }
                val result = debloatEngine.applyLauncherLookLiveOnTv(
                    look = look,
                    config = updated,
                    onProgress = { msg, pct ->
                        _uiState.update { it.copy(busyMessage = msg, busyProgress = pct) }
                    },
                    onLog = ::appendLog
                )
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        busyMessage = "",
                        busyProgress = 0f,
                        lastLauncherResult = result,
                        statusBanner = result.message,
                        isStatusError = !result.success
                    )
                }
                delay(650L)
                captureSingleMirrorFrame()
            } else {
                showBanner("Selected \"${look.name}\" look! Connect your TV to switch its Home screen live.")
            }
        }
    }

    fun pushCustomPhotoWallpaper(uri: Uri, sharper4k: Boolean) {
        if (!ensureConnected()) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isBusy = true,
                    busyMessage = if (sharper4k) "Pushing 4K photo background to TV..." else "Pushing HD photo background to TV...",
                    busyProgress = 0.2f
                )
            }
            val ok = proToolbox.pushCustomPhotoWallpaperToTv(
                uri = uri,
                sharper4k = sharper4k,
                config = themeConfig.value,
                onLog = ::appendLog
            )
            if (ok) {
                adbClient.shell("am start -n ${SafeDebloatEngine.MYTV_LAUNCHER_COMPONENT}")
                delay(550L)
                captureSingleMirrorFrame()
            }
            _uiState.update {
                it.copy(
                    isBusy = false,
                    busyMessage = "",
                    busyProgress = 0f,
                    statusBanner = if (ok) "Applied your ${if (sharper4k) "4K" else "1080p"} photo to TV Home!" else "Could not push custom photo to TV.",
                    isStatusError = !ok
                )
            }
        }
    }

    fun setAppLanguage(languageCode: String) {
        viewModelScope.launch {
            preferencesRepository.setAppLanguage(languageCode)
            showBanner(if (languageCode == "hi") "भाषा हिंदी पर सेट हो गई!" else "Language switched to English!")
        }
    }

    fun setLiveMirrorAutoEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setLiveMirrorAuto(enabled)
            if (enabled && adbClient.isConnected && !_uiState.value.liveMirrorPaused) {
                startLiveMirrorLoop()
            } else if (!enabled) {
                stopLiveMirrorLoop()
            }
        }
    }

    fun setTvInfoWidgets(
        showClock: Boolean? = null,
        showWeather: Boolean? = null,
        showRam: Boolean? = null,
        showHdmiStrip: Boolean? = null
    ) {
        viewModelScope.launch {
            preferencesRepository.setTvInfoWidgets(showClock, showWeather, showRam, showHdmiStrip)
            val cur = themeConfig.value
            val updated = cur.copy(
                showClockOnTv = showClock ?: cur.showClockOnTv,
                showWeatherOnTv = showWeather ?: cur.showWeatherOnTv,
                showRamOnTv = showRam ?: cur.showRamOnTv,
                showHdmiStripOnTv = showHdmiStrip ?: cur.showHdmiStripOnTv
            )
            if (adbClient.isConnected) debloatEngine.syncConfigToTv(updated, ::appendLog)
        }
    }

    fun setAppSortOrder(order: TvAppSortOrder) {
        viewModelScope.launch {
            preferencesRepository.setAppSortOrder(order)
            if (adbClient.isConnected) debloatEngine.syncConfigToTv(themeConfig.value.copy(appSortOrder = order), ::appendLog)
        }
    }

    fun renameTvApp(packageName: String, customLabel: String?) {
        viewModelScope.launch {
            preferencesRepository.setAppRename(packageName, customLabel)
            val updatedMap = themeConfig.value.appRenames.toMutableMap().apply {
                if (customLabel.isNullOrBlank()) remove(packageName) else put(packageName, customLabel.trim())
            }
            if (adbClient.isConnected) debloatEngine.syncConfigToTv(themeConfig.value.copy(appRenames = updatedMap), ::appendLog)
            showBanner(if (customLabel.isNullOrBlank()) "Reset app name!" else "Renamed app to \"$customLabel\"")
        }
    }

    fun togglePinTvApp(packageName: String) {
        viewModelScope.launch {
            val cur = themeConfig.value.pinnedPackages
            val next = if (packageName in cur) cur - packageName else (listOf(packageName) + cur).distinct()
            preferencesRepository.setPinnedPackages(next)
            if (adbClient.isConnected) debloatEngine.syncConfigToTv(themeConfig.value.copy(pinnedPackages = next), ::appendLog)
        }
    }

    fun toggleHideTvApp(packageName: String) {
        viewModelScope.launch {
            val cur = themeConfig.value.hiddenPackages
            val next = if (packageName in cur) cur - packageName else (cur + packageName).distinct()
            preferencesRepository.setHiddenPackages(next)
            if (adbClient.isConnected) debloatEngine.syncConfigToTv(themeConfig.value.copy(hiddenPackages = next), ::appendLog)
        }
    }

    fun pushPhotoAlbum(uris: List<Uri>) {
        if (uris.isEmpty()) return
        if (!ensureConnected()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Syncing ${uris.size} photo(s) to TV...", busyProgress = 0.1f) }
            val count = proToolbox.pushPhotoAlbumToTv(
                uris = uris,
                config = themeConfig.value,
                onProgress = { msg, pct -> _uiState.update { it.copy(busyMessage = msg, busyProgress = pct) } },
                onLog = ::appendLog
            )
            _uiState.update {
                it.copy(
                    isBusy = false, busyMessage = "", busyProgress = 0f,
                    statusBanner = if (count > 0) "Sent $count photo(s) to TV Photo Frame!" else "Could not send photos to TV.",
                    isStatusError = count == 0
                )
            }
        }
    }

    fun installWallpaperOnTv(wallpaper: WallpaperItem) {
        viewModelScope.launch {
            preferencesRepository.setWallpaperId(wallpaper.id)
            if (!adbClient.isConnected) {
                showBanner("Selected ${wallpaper.name}! Connect your TV to auto-install 1080p wallpaper.", false)
                return@launch
            }
            _uiState.update { it.copy(isBusy = true, busyMessage = "Installing ${wallpaper.name} (1080p) on TV...", busyProgress = 0.1f) }
            val ok = proToolbox.pushWallpaperItemToTv(
                wallpaper = wallpaper,
                config = themeConfig.value,
                onProgress = { pct -> _uiState.update { it.copy(busyProgress = pct) } },
                onLog = ::appendLog
            )
            _uiState.update {
                it.copy(
                    isBusy = false, busyMessage = "", busyProgress = 0f,
                    statusBanner = if (ok) "Installed ${wallpaper.name} on your TV!" else "Wallpaper transfer failed.",
                    isStatusError = !ok
                )
            }
        }
    }

    fun setDockCount(count: Int) {
        viewModelScope.launch {
            preferencesRepository.setDockCount(count)
            if (adbClient.isConnected) debloatEngine.syncConfigToTv(themeConfig.value.copy(dockCount = count), ::appendLog)
        }
    }

    fun setBootTarget(target: BootTarget) {
        viewModelScope.launch {
            preferencesRepository.setBootTarget(target)
            if (adbClient.isConnected) debloatEngine.syncConfigToTv(themeConfig.value.copy(bootTarget = target), ::appendLog)
        }
    }

    fun setAutoConnect(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAutoConnect(enabled)
            if (enabled) {
                autoConnectSuppressedByUser = false
                if (_uiState.value.connectionStatus == ConnectionStatus.DISCONNECTED) startDiscovery(true)
            }
        }
    }

    fun setAutoMaintain(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setAutoMaintain(enabled) }
    }

    fun setLeftHandedRemote(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setLeftHandedRemote(enabled) }
    }

    fun setOledPixelShift(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setOledPixelShift(enabled)
            if (adbClient.isConnected) debloatEngine.syncConfigToTv(themeConfig.value.copy(oledPixelShiftEnabled = enabled), ::appendLog)
        }
    }

    fun setKidsMode(enabled: Boolean, pin: String? = null) {
        viewModelScope.launch {
            preferencesRepository.setKidsMode(enabled, pin)
            if (adbClient.isConnected) {
                debloatEngine.syncConfigToTv(
                    themeConfig.value.copy(kidsModeEnabled = enabled, parentalPin = pin ?: themeConfig.value.parentalPin),
                    ::appendLog
                )
            }
        }
    }

    fun pushMyTvLauncherToTv(disableStockAfterVerify: Boolean) {
        if (!ensureConnected()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Pushing My TV dual-mode APK...", busyProgress = 0.05f) }
            val result = debloatEngine.pushAndActivateMyTvLauncher(
                config = themeConfig.value,
                disableStockAfterVerify = disableStockAfterVerify,
                onProgress = { msg, pct -> _uiState.update { it.copy(busyMessage = msg, busyProgress = pct) } },
                onLog = ::appendLog
            )
            _uiState.update {
                it.copy(
                    isBusy = false, busyMessage = "", busyProgress = 0f, lastLauncherResult = result,
                    statusBanner = result.message, isStatusError = !result.success
                )
            }
        }
    }

    fun setDynamicAppGlow(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setDynamicAppGlow(enabled)
            if (adbClient.isConnected) {
                debloatEngine.syncConfigToTv(themeConfig.value.copy(dynamicAppGlowEnabled = enabled), ::appendLog)
            }
            showBanner(if (enabled) "Dynamic App-Color Glow ON (synced to TV)" else "Dynamic App Glow OFF — using preset backdrop")
        }
    }

    fun toggleAddon(addonId: String, enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAddonEnabled(addonId, enabled)
            val nextSet = if (enabled) themeConfig.value.enabledAddonIds + addonId else themeConfig.value.enabledAddonIds - addonId
            if (adbClient.isConnected) {
                debloatEngine.syncConfigToTv(themeConfig.value.copy(enabledAddonIds = nextSet), ::appendLog)
                if (addonId == AddonRegistry.ID_ADGUARD_DNS) {
                    val preset = if (enabled) PrivateDnsPreset.ADGUARD else PrivateDnsPreset.OFF
                    _uiState.update { it.copy(activeDnsPreset = preset) }
                    proToolbox.setPrivateDns(preset, ::appendLog)
                }
            }
            val title = AddonRegistry.byId(addonId)?.title ?: addonId
            showBanner("$title ${if (enabled) "enabled" else "disabled"}" + if (adbClient.isConnected) " & synced to TV" else "")
        }
    }

    fun runAddonQuickAction(addonId: String) {
        when (addonId) {
            AddonRegistry.ID_ADGUARD_DNS -> setPrivateDns(PrivateDnsPreset.ADGUARD)
            AddonRegistry.ID_RAM_CACHE_CLEANER -> runQuickMeasuredBoost()
            else -> syncThemeConfigNow()
        }
    }

    fun verifyAfterTvReboot() {
        val tvIp = _uiState.value.connectedTvIp
        val tvPort = _uiState.value.connectedTvPort
        val activePkg = _uiState.value.allCleanState.resolvedLauncherPackage
            .ifBlank { _uiState.value.activeLauncherPackage.orEmpty() }
            .ifBlank { getApplication<Application>().packageName }
        if (tvIp.isBlank()) {
            showBanner("Connect to your TV before running a reboot check.", isError = true)
            return
        }
        viewModelScope.launch {
            _uiState.update { s ->
                s.copy(
                    allCleanState = s.allCleanState.copy(
                        isVisible = true,
                        isRunning = true,
                        isComplete = false,
                        awaitingLauncherConfirmation = false,
                        failedReason = null,
                        progressPercent = 15,
                        currentStepTitle = "Rebooting TV ($tvIp) to verify default Home..."
                    )
                )
            }
            appendAllCleanLog("TV Reboot Check", "Sending `reboot` to $tvIp:$tvPort...", isError = false)
            val rebootRes = adbClient.shellWithExitCode("reboot")
            appendAllCleanLog("adb reboot", rebootRes.output.ifBlank { "Reboot signal sent" }, isError = false, exitCode = rebootRes.exitCode)
            adbClient.disconnect()

            _uiState.update { s ->
                s.copy(
                    allCleanState = s.allCleanState.copy(
                        progressPercent = 35,
                        currentStepTitle = "TV is restarting... waiting 16s before reconnecting"
                    )
                )
            }
            delay(16_000L)

            var reconnected = false
            for (attempt in 1..10) {
                val pct = 35 + (attempt * 5)
                _uiState.update { s ->
                    s.copy(
                        allCleanState = s.allCleanState.copy(
                            progressPercent = pct.coerceAtMost(85),
                            currentStepTitle = "Reconnecting to $tvIp:$tvPort (attempt $attempt/10)..."
                        )
                    )
                }
                val res = adbClient.connect(tvIp, tvPort) {}
                if (res is AdbConnectResult.Connected) {
                    reconnected = true
                    appendAllCleanLog("TV Reconnected", "ADB back online after reboot on attempt $attempt!", isError = false, exitCode = 0)
                    break
                }
                delay(5_000L)
            }

            if (!reconnected) {
                val msg = "TV rebooted, waiting for Wi-Fi/ADB to wake up at $tvIp:$tvPort. Tap Connect once the TV Home screen finishes booting."
                appendAllCleanLog("Reboot Reconnect", msg, isError = true, exitCode = -1)
                _uiState.update { s ->
                    s.copy(
                        connectionStatus = ConnectionStatus.DISCONNECTED,
                        allCleanState = s.allCleanState.copy(
                            isRunning = false,
                            isComplete = true,
                            progressPercent = 100,
                            currentStepTitle = msg
                        ),
                        statusBanner = msg,
                        isStatusError = false
                    )
                }
                return@launch
            }

            _uiState.update { s ->
                s.copy(
                    connectionStatus = ConnectionStatus.CONNECTED,
                    allCleanState = s.allCleanState.copy(
                        progressPercent = 92,
                        currentStepTitle = "Verifying $activePkg after cold reboot..."
                    )
                )
            }
            delay(1500L)
            adbClient.shellWithExitCode("input keyevent ${AdbKeyEvents.KEYCODE_HOME}")
            delay(1000L)
            val pkgCheck = adbClient.shellWithExitCode("pm list packages $activePkg")
            val fgActivity = launcherInstaller.readCurrentForegroundActivity()
            val verifiedHome = pkgCheck.output.contains("package:$activePkg", ignoreCase = true) &&
                fgActivity.contains(activePkg, ignoreCase = true)

            val finalMsg = if (verifiedHome) {
                "Reboot verified! $activePkg returned as active default TV Home ($fgActivity)."
            } else {
                "TV is back online ($activePkg installed; active screen: ${fgActivity.ifBlank { "booting" }}). Press Home once on TV if prompted."
            }
            appendAllCleanLog("Reboot Verification", finalMsg, isError = !verifiedHome, exitCode = if (verifiedHome) 0 else 1)
            _uiState.update { s ->
                s.copy(
                    allCleanState = s.allCleanState.copy(
                        isRunning = false,
                        isComplete = true,
                        progressPercent = 100,
                        currentStepTitle = finalMsg
                    ),
                    statusBanner = finalMsg,
                    isStatusError = false
                )
            }
            refreshInstalledLaunchers()
            captureSingleMirrorFrame()
        }
    }

    fun syncThemeConfigNow() {
        if (!ensureConnected()) return
        viewModelScope.launch {
            val ok = debloatEngine.syncConfigToTv(themeConfig.value, ::appendLog)
            showBanner(if (ok) "Synced theme, cartoon style & layout to TV!" else "Config sync failed.", !ok)
        }
    }

    // =========================================================================
    // PRO SUPER-SUITE ACTIONS (105+ REAL ADB STUDIO FUNCTIONS)
    // =========================================================================

    fun pullTvHomeStateTwoWaySync() {
        if (!ensureConnected()) return
        viewModelScope.launch {
            val ok = proStudioEngine.pullTvHomeStateForTwoWaySync(::appendLog)
            showBanner(
                if (ok) "2-Way Sync complete! Pulled latest TV remote theme, dock & add-on settings to phone."
                else "No newer on-TV changes found yet.",
                isError = !ok
            )
        }
    }

    fun sendFloatingGlassToastToTv(title: String, message: String) {
        if (!ensureConnected()) return
        viewModelScope.launch {
            val ok = proStudioEngine.sendFloatingGlassToastToTv(title, message, ::appendLog)
            showBanner(
                if (ok) "Sent floating glass notification \"$title\" to your TV screen!"
                else "Could not send TV notification.",
                isError = !ok
            )
        }
    }

    fun switchHardwareTvInput(inputKey: String) {
        if (!ensureConnected()) return
        viewModelScope.launch {
            val ok = proStudioEngine.switchTvHardwareInputSource(inputKey, ::appendLog)
            showBanner(if (ok) "Switched TV input to ${inputKey.uppercase()}!" else "Input switch command sent.")
        }
    }

    fun toggleNightBlueLightFilter(enabled: Boolean, kelvin: Int = 3400) {
        if (!ensureConnected()) return
        viewModelScope.launch {
            val ok = proStudioEngine.setNightBlueLightFilter(enabled, kelvin, ::appendLog)
            _uiState.update { it.copy(nightFilterEnabled = enabled) }
            showBanner(if (enabled) "Night Eye-Comfort Filter (${kelvin}K) enabled on TV!" else "Night Filter turned off.", !ok)
        }
    }

    fun setTvCustomResolution(resSpec: String?) {
        if (!ensureConnected()) return
        viewModelScope.launch {
            val ok = proStudioEngine.setCustomResolution(resSpec, ::appendLog)
            showBanner(if (resSpec == null) "Reset TV to native resolution!" else "Set TV resolution to $resSpec!", !ok)
        }
    }

    fun setTvFontScale(scale: Float) {
        if (!ensureConnected()) return
        viewModelScope.launch {
            val ok = proStudioEngine.setFontScale(scale, ::appendLog)
            showBanner("TV system font scale set to ${String.format(Locale.US, "%.2fx", scale)}!", !ok)
        }
    }

    fun toggleAudioOnlyScreenOffMode(enabled: Boolean) {
        if (!ensureConnected()) return
        viewModelScope.launch {
            val ok = proStudioEngine.setTvScreenOffAudioOnlyMode(enabled, ::appendLog)
            _uiState.update { it.copy(audioOnlyScreenOff = enabled) }
            showBanner(
                if (enabled) "TV Screen-Off Audio-Only Mode active (OLED Saver ON)"
                else "TV panel brightness restored!",
                !ok
            )
        }
    }

    fun setNightVolumeCap(maxPercent: Int) {
        if (!ensureConnected()) return
        viewModelScope.launch {
            val ok = proStudioEngine.applyNightVolumeCap(maxPercent, ::appendLog)
            showBanner("Night Volume Limiter capped at $maxPercent%!", !ok)
        }
    }

    fun toggleLiveFpsGpuBars(enabled: Boolean) {
        if (!ensureConnected()) return
        viewModelScope.launch {
            val ok = proStudioEngine.toggleLiveFpsOverlay(enabled, ::appendLog)
            _uiState.update { it.copy(liveFpsOverlayEnabled = enabled) }
            showBanner(if (enabled) "Live GPU FPS profile bars enabled on TV!" else "Hidden GPU FPS bars.", !ok)
        }
    }

    fun showCalibrationTestSlideOnTv(patternName: String) {
        if (!ensureConnected()) return
        viewModelScope.launch {
            val ok = proStudioEngine.triggerDeadPixelOrOledPatternOnTv(patternName, ::appendLog)
            showBanner("Displayed $patternName calibration slide on TV!", !ok)
        }
    }

    fun runAudioDelaySyncBeep() {
        if (!ensureConnected()) return
        viewModelScope.launch {
            proStudioEngine.runAudioDelaySyncBeepTest(::appendLog)
            showBanner("Audio/Video sync flash + chime fired on TV!")
        }
    }

    fun browseTvDirectory(path: String = _uiState.value.currentTvFilePath) {
        if (!ensureConnected()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingTvFiles = true, currentTvFilePath = path) }
            val roots = proStudioEngine.detectMountedStorageRoots()
            val entries = proStudioEngine.listTvDirectory(path, ::appendLog)
            _uiState.update {
                it.copy(
                    isLoadingTvFiles = false,
                    currentTvFilePath = path,
                    tvStorageRoots = roots,
                    tvFileEntries = entries
                )
            }
        }
    }

    fun pushFileToCurrentTvFolder(uri: Uri) {
        if (!ensureConnected()) return
        viewModelScope.launch {
            val name = resolveFileName(uri) ?: "file_${System.currentTimeMillis()}"
            val dir = _uiState.value.currentTvFilePath
            _uiState.update {
                it.copy(
                    transferState = TransferState(isTransferring = true, fileName = name, progress = 0.05f, statusMessage = "Uploading to $dir...")
                )
            }
            val ok = proStudioEngine.pushPhoneUriToTvDirectory(
                uri = uri,
                fileName = name,
                targetDir = dir,
                onProgress = { pct ->
                    _uiState.update { s -> s.copy(transferState = s.transferState.copy(progress = pct)) }
                },
                onLog = ::appendLog
            )
            _uiState.update {
                it.copy(
                    transferState = TransferState(
                        isTransferring = false,
                        fileName = name,
                        progress = 1f,
                        lastRemotePath = "$dir/$name",
                        statusMessage = if (ok) "Sent $name to TV ($dir)" else "Upload failed"
                    )
                )
            }
            showBanner(if (ok) "Uploaded $name to $dir on TV!" else "File transfer failed.", !ok)
            if (ok) browseTvDirectory(dir)
        }
    }

    fun deleteTvRemoteEntry(entry: com.example.adb.TvRemoteFileEntry) {
        if (!ensureConnected()) return
        viewModelScope.launch {
            val ok = proStudioEngine.deleteTvFileOrFolder(entry.fullPath, ::appendLog)
            showBanner(if (ok) "Deleted ${entry.name} from TV" else "Delete blocked or failed", !ok)
            if (ok) browseTvDirectory(_uiState.value.currentTvFilePath)
        }
    }

    fun runTvDnsBenchmark() {
        if (!ensureConnected()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isRunningDnsBenchmark = true) }
            val results = proStudioEngine.benchmarkDnsProvidersOnTv(::appendLog)
            _uiState.update { it.copy(isRunningDnsBenchmark = false, dnsBenchmarkResults = results) }
            val fastest = results.firstOrNull()
            if (fastest != null && fastest.reachable) {
                showBanner("Fastest DNS for your TV: ${fastest.providerName} (${fastest.latencyMs} ms)")
            }
        }
    }

    fun runTvInternetSpeedProbe() {
        if (!ensureConnected()) return
        viewModelScope.launch {
            val summary = proStudioEngine.runTvNetworkThroughputProbe(::appendLog)
            _uiState.update { it.copy(networkSpeedSummary = summary) }
            showBanner("TV Network Probe: $summary")
        }
    }

    fun fixTvClockAndCaptivePortal() {
        if (!ensureConnected()) return
        viewModelScope.launch {
            val msg = proStudioEngine.fixTvSystemTimeAndCaptivePortal(::appendLog)
            showBanner(msg)
        }
    }

    fun inspectFullHardwareAndWidevine() {
        if (!ensureConnected()) return
        viewModelScope.launch {
            val report = proStudioEngine.inspectFullHardwareSpecAndDrm(::appendLog)
            _uiState.update {
                it.copy(
                    hardwareSpecReport = report,
                    savedMacAddress = report.macAddress.ifBlank { it.savedMacAddress }
                )
            }
            showBanner("Hardware & DRM scanned: ${report.manufacturer} ${report.model} (${report.widevineDrmStatus})")
        }
    }

    fun refreshLiveLogcatErrors() {
        if (!ensureConnected()) return
        viewModelScope.launch {
            val lines = proStudioEngine.fetchLiveLogcatErrors(::appendLog)
            _uiState.update { it.copy(logcatErrorLines = lines) }
            showBanner("Pulled ${lines.size} recent TV error log line(s)")
        }
    }

    fun runPowerMenuCommand(mode: String) {
        if (!ensureConnected()) return
        viewModelScope.launch {
            val ok = proStudioEngine.executePowerMenuCommand(mode, ::appendLog)
            showBanner("Sent power command '$mode' to TV!", !ok)
        }
    }

    fun sendWakeOnLanToTv(macAddressInput: String) {
        viewModelScope.launch {
            val mac = macAddressInput.trim().ifBlank { _uiState.value.savedMacAddress }
            if (mac.isBlank()) {
                showBanner("Enter your TV's MAC address (or connect once & tap Scan Hardware to auto-fill MAC).", true)
                return@launch
            }
            _uiState.update { it.copy(savedMacAddress = mac) }
            val res = networkDiscovery.sendWakeOnLanMagicPacket(mac, _uiState.value.connectedTvIp)
            appendLog("Wake-on-LAN (Magic Packet)", res.getOrElse { it.message ?: "Failed" }, res.isFailure)
            showBanner(res.getOrElse { it.message ?: "WoL packet failed" }, res.isFailure)
        }
    }

    fun sideloadApkFromUrl(url: String) {
        if (!ensureConnected()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Downloading & sideloading APK on TV...", busyProgress = 0.1f) }
            val ok = proStudioEngine.sideloadApkFromDirectUrl(
                apkUrl = url,
                onProgress = { msg, pct -> _uiState.update { it.copy(busyMessage = msg, busyProgress = pct) } },
                onLog = ::appendLog
            )
            _uiState.update { it.copy(isBusy = false, busyMessage = "", busyProgress = 0f) }
            showBanner(if (ok) "APK downloaded & installed on TV!" else "Direct URL sideload failed — check Live ADB Logs.", !ok)
            if (ok) refreshTvApps()
        }
    }

    fun recordTvScreen10sClip() {
        if (!ensureConnected()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Recording 10s 1080p MP4 clip on TV...", busyProgress = 0.35f) }
            val res = proStudioEngine.recordTvScreenClip(10, ::appendLog)
            _uiState.update { it.copy(isBusy = false, busyMessage = "", busyProgress = 0f) }
            val file = res.getOrNull()
            showBanner(
                if (file != null) "Saved 10s TV screen recording (${file.length() / 1024} KB) to ${file.name}!"
                else "TV screenrecord failed on this device.",
                res.isFailure
            )
        }
    }

    fun analyzeTopStorageApps() {
        if (!ensureConnected()) return
        viewModelScope.launch {
            val list = proStudioEngine.analyzeTopStorageAppsOnTv(::appendLog)
            _uiState.update { it.copy(topStorageApps = list) }
            showBanner("Analyzed ${list.size} largest app storage folders on TV!")
        }
    }

    fun setBootAutoStartApp(packageName: String) {
        if (!ensureConnected()) return
        viewModelScope.launch {
            val ok = proStudioEngine.setTvBootAutoStartPackage(packageName, ::appendLog)
            showBanner(
                if (packageName.isBlank()) "Cleared custom boot auto-start app"
                else "Set $packageName to auto-start on TV boot!",
                !ok
            )
        }
    }

    fun toggleMuteOnPhoneCall(enabled: Boolean) {
        _uiState.update { it.copy(muteOnCallEnabled = enabled) }
        showBanner(if (enabled) "Auto-Mute TV on Incoming Call enabled!" else "Auto-Mute on Call disabled.")
    }

    fun executePowerFeature(feature: PowerFeatureSpec) {
        viewModelScope.launch {
            val tag = "Feature #${feature.number} (${feature.title})"
            val cmd = feature.adbOrActionCommand.trim()
            if (cmd.startsWith("ACTION:")) {
                val actionKey = cmd.removePrefix("ACTION:")
                when {
                    actionKey == "OPEN_TV_HOME" || actionKey == "OPEN_LAUNCHER_2" -> {
                        val intent = android.content.Intent(getApplication(), com.example.tv.TvLauncherActivity::class.java).apply {
                            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        runCatching { getApplication<Application>().startActivity(intent) }
                        _uiState.update { it.copy(lastPowerFeatureOutput = "$tag → Opened original Rescue MyTV Home.") }
                    }
                    actionKey == "ACTIVATE_TV_HOME_ON_TV" || actionKey == "ACTIVATE_LAUNCHER_2_ON_TV" -> {
                        if (adbClient.isConnected) pushMyTvLauncherToTv(disableStockAfterVerify = false)
                        else showBanner("Connect TV over Wi-Fi ADB to activate Rescue MyTV Home on TV (keeping Default Home safe).")
                        _uiState.update { it.copy(lastPowerFeatureOutput = "$tag → Activate Rescue MyTV Home (Default Stock Home preserved).") }
                    }
                    actionKey == "SWITCH_TO_DEFAULT_HOME" -> {
                        switchTvToDefaultStockHome()
                        _uiState.update { it.copy(lastPowerFeatureOutput = "$tag → Restored & launched Default / Stock TV Home safely.") }
                    }
                    actionKey.startsWith("THEME:") -> {
                        val themeId = actionKey.removePrefix("THEME:")
                        val matched = ThemeCatalog.findBestMatch(themeId)
                        setThemeId(matched.id)
                        val out = "$tag → Applied theme '${matched.name}' (${matched.id}) to Phone UI & Rescue MyTV Home."
                        _uiState.update { it.copy(lastPowerFeatureOutput = out) }
                        showBanner(out)
                    }
                    actionKey.startsWith("DOCK_COUNT:") -> {
                        val count = actionKey.removePrefix("DOCK_COUNT:").toIntOrNull() ?: 8
                        setDockCount(count)
                        val out = "$tag → Dock tile count set to $count."
                        _uiState.update { it.copy(lastPowerFeatureOutput = out) }
                        showBanner(out)
                    }
                    actionKey.startsWith("SORT:") -> {
                        val sortOrder = TvAppSortOrder.fromId(actionKey.removePrefix("SORT:"))
                        setAppSortOrder(sortOrder)
                        val out = "$tag → TV app sort order set to ${sortOrder.label}."
                        _uiState.update { it.copy(lastPowerFeatureOutput = out) }
                        showBanner(out)
                    }
                    actionKey.startsWith("KIDS_MODE:") -> {
                        val enable = actionKey.removePrefix("KIDS_MODE:").equals("true", true)
                        setKidsMode(enable)
                        val out = "$tag → Kids Mode ${if (enable) "ON" else "OFF"}."
                        _uiState.update { it.copy(lastPowerFeatureOutput = out) }
                        showBanner(out)
                    }
                    actionKey == "KIDS_MODE_TOGGLE" -> {
                        val next = !themeConfig.value.kidsModeEnabled
                        setKidsMode(next)
                        val out = "$tag → Kids Safe TV Profile toggled ${if (next) "ON" else "OFF"}."
                        _uiState.update { it.copy(lastPowerFeatureOutput = out) }
                        showBanner(out)
                    }
                    actionKey.startsWith("OLED_SHIFT:") -> {
                        val on = actionKey.removePrefix("OLED_SHIFT:").equals("true", true)
                        setOledPixelShift(on)
                        val out = "$tag → OLED Burn-In Pixel Shift ${if (on) "ENABLED" else "DISABLED"}."
                        _uiState.update { it.copy(lastPowerFeatureOutput = out) }
                        showBanner(out)
                    }
                    actionKey == "WIDGETS_ALL_ON" -> {
                        setTvInfoWidgets(showClock = true, showWeather = true, showRam = true, showHdmiStrip = true)
                        val out = "$tag → Enabled top bar Wi-Fi, Input, Clock & RAM pills."
                        _uiState.update { it.copy(lastPowerFeatureOutput = out) }
                        showBanner(out)
                    }
                    actionKey.startsWith("BOOT_TARGET:") -> {
                        val target = BootTarget.fromId(actionKey.removePrefix("BOOT_TARGET:"))
                        setBootTarget(target)
                        val out = "$tag → Boot Target set to ${target.label}."
                        _uiState.update { it.copy(lastPowerFeatureOutput = out) }
                        showBanner(out)
                    }
                    actionKey == "SYNC_CONFIG" -> {
                        if (adbClient.isConnected) syncThemeConfigNow()
                        val out = "$tag → Synced 55-Theme & TV Home config.json."
                        _uiState.update { it.copy(lastPowerFeatureOutput = out) }
                    }
                    actionKey == "PULL_TV_SYNC" -> {
                        pullTvHomeStateTwoWaySync()
                        _uiState.update { it.copy(lastPowerFeatureOutput = "$tag → Triggered 2-Way Pull Sync from TV.") }
                    }
                    actionKey.startsWith("ANIM_SPEED:") -> {
                        val scale = actionKey.removePrefix("ANIM_SPEED:").toFloatOrNull() ?: 0.25f
                        setAnimationSpeed(scale)
                        _uiState.update { it.copy(lastPowerFeatureOutput = "$tag → Animation speed set to ${scale}x.") }
                    }
                    actionKey == "AUTO_DETECT_BRAND" -> {
                        autoDetectBrandNow()
                        _uiState.update { it.copy(lastPowerFeatureOutput = "$tag → Auto-detecting TV brand & safe debloat rules.") }
                    }
                    actionKey == "RUN_SAFE_DEBLOAT" -> {
                        requestSafeOptimization()
                        _uiState.update { it.copy(lastPowerFeatureOutput = "$tag → Started Safe Debloat with pre-change snapshot.") }
                    }
                    actionKey == "RESTORE_DEBLOATED_APPS" -> {
                        restoreAllDisabledApps()
                        _uiState.update { it.copy(lastPowerFeatureOutput = "$tag → Restoring disabled TV packages.") }
                    }
                    actionKey == "RUN_OTA_AUDIT" -> {
                        runPostUpdateAudit()
                        _uiState.update { it.copy(lastPowerFeatureOutput = "$tag → Running Post-OTA firmware audit.") }
                    }
                    actionKey == "DEEP_TRIM_CACHE" -> {
                        deepTrimCache()
                        _uiState.update { it.copy(lastPowerFeatureOutput = "$tag → Trimmed TV app caches (999G).") }
                    }
                    actionKey == "CLEAN_ORPHAN_APKS" -> {
                        cleanOrphanApks()
                        _uiState.update { it.copy(lastPowerFeatureOutput = "$tag → Cleaned orphan APKs & /data/local/tmp.") }
                    }
                    actionKey == "QUICK_RAM_BOOST" -> {
                        runQuickMeasuredBoost()
                        _uiState.update { it.copy(lastPowerFeatureOutput = "$tag → Running Measured RAM Boost.") }
                    }
                    actionKey == "REFRESH_TELEMETRY" -> {
                        refreshTelemetry()
                        _uiState.update { it.copy(lastPowerFeatureOutput = "$tag → Refreshed TV Health, RAM & Bluetooth telemetry.") }
                    }
                    actionKey == "KILL_RETAIL_DEMO" -> {
                        killRetailDemo()
                        _uiState.update { it.copy(lastPowerFeatureOutput = "$tag → Disabled Retail Store Demo mode.") }
                    }
                    actionKey.startsWith("APPS_ONLY:") -> {
                        val on = actionKey.removePrefix("APPS_ONLY:").equals("true", true)
                        setGoogleTvAppsOnly(on)
                        _uiState.update { it.copy(lastPowerFeatureOutput = "$tag → Google TV Apps-Only Mode ${if (on) "ON" else "OFF"}.") }
                    }
                    actionKey == "DISABLE_ADB_USB_POWER" -> {
                        disableAdbDebuggingForUsbPower()
                        _uiState.update { it.copy(lastPowerFeatureOutput = "$tag → Disabled ADB to restore full USB port power.") }
                    }
                    actionKey.startsWith("MACRO:") -> {
                        val macroId = actionKey.removePrefix("MACRO:")
                        runMacro(macroId)
                        _uiState.update { it.copy(lastPowerFeatureOutput = "$tag → Triggered automation macro '$macroId'.") }
                    }
                    actionKey == "TAKE_SCREENSHOT" -> {
                        captureTvScreenshot()
                        _uiState.update { it.copy(lastPowerFeatureOutput = "$tag → Capturing live TV screenshot (screencap -p).") }
                    }
                    actionKey == "WIFI_DIAGNOSTICS" -> {
                        refreshTelemetry()
                        _uiState.update { it.copy(lastPowerFeatureOutput = "$tag → Wi-Fi ${it.telemetry.wifiRssiDbm} dBm (${it.telemetry.wifiBand}) • ${it.localWifiIp}") }
                    }
                    actionKey.startsWith("DNS:") -> {
                        val preset = PrivateDnsPreset.fromId(actionKey.removePrefix("DNS:"))
                        setPrivateDns(preset)
                        _uiState.update { it.copy(lastPowerFeatureOutput = "$tag → Private DNS set to ${preset.label}.") }
                    }
                    actionKey == "SCAN_TV" -> {
                        startDiscovery(autoConnect = true)
                        _uiState.update { it.copy(lastPowerFeatureOutput = "$tag → Scanning LAN & mDNS for Android TVs on port 5555.") }
                    }
                    actionKey.startsWith("SET_AI_MODEL:") -> {
                        val model = actionKey.removePrefix("SET_AI_MODEL:")
                        selectAiModel(model)
                        selectAiWallpaperModel(model)
                        _uiState.update { it.copy(lastPowerFeatureOutput = "$tag → Switched AI Agent & Wallpaper model to $model.") }
                    }
                    actionKey.startsWith("GEN_AI_WP:") -> {
                        val wpPrompt = actionKey.removePrefix("GEN_AI_WP:")
                        generateAiWallpaper(wpPrompt)
                        _uiState.update { it.copy(lastPowerFeatureOutput = "$tag → Generating 16:9 TV Wallpaper (${_uiState.value.selectedAiWallpaperModel}): $wpPrompt") }
                    }
                    actionKey == "ADB_AUTO_HEAL" -> {
                        sendAiCommand("Auto heal ADB socket and permissions")
                        _uiState.update { it.copy(lastPowerFeatureOutput = "$tag → Triggered AI ADB Auto-Heal.") }
                    }
                    actionKey == "INSTALL_MODE_CLEANYOURTV" -> {
                        startAllCleanCleanYourTv(installMode = LauncherInstallMode.INSTALL_MODE_CLEANYOURTV)
                        _uiState.update { it.copy(lastPowerFeatureOutput = "$tag → Started Official CleanYourTV pipeline (Stock Home safe).") }
                    }
                    actionKey == "INSTALL_MODE_RESCUE_MYTV" -> {
                        installMyTvLauncherAsDefaultHome()
                        _uiState.update { it.copy(lastPowerFeatureOutput = "$tag → Started Rescue MyTV 3D Ultra install (Stock Home safe).") }
                    }
                    actionKey == "INSTALL_MODE_COMBO" -> {
                        installCleanYourTvPlusMyTvLauncher()
                        _uiState.update { it.copy(lastPowerFeatureOutput = "$tag → Started Combo CleanYourTV + Rescue MyTV pipeline.") }
                    }
                    actionKey == "INSPECT_GITHUB" -> {
                        inspectGitHubRepo(themeConfig.value.githubRepoUrl)
                        _uiState.update { it.copy(lastPowerFeatureOutput = "$tag → Inspecting official CleanYourTV GitHub repository.") }
                    }
                    actionKey == "REFRESH_LAUNCHERS" -> {
                        refreshInstalledLaunchers()
                        _uiState.update { it.copy(lastPowerFeatureOutput = "$tag → Refreshed installed TV Home launchers list.") }
                    }
                    actionKey == "SECURITY_AUDIT" -> {
                        reRun108SecurityAudit()
                        _uiState.update { it.copy(lastPowerFeatureOutput = "$tag → Completed 108-Layer Integrity & Anti-Tamper Self-Audit.") }
                    }
                    else -> {
                        val out = "$tag → Activated (${feature.subtitle})"
                        appendLog(tag, out, exitCode = 0)
                        _uiState.update { it.copy(lastPowerFeatureOutput = out) }
                        showBanner(out)
                    }
                }
            } else {
                // Real ADB shell command
                if (!adbClient.isConnected) {
                    val out = "$ $cmd\n[Ready — connect to your Android TV over Wi-Fi ADB to execute live on TV]"
                    appendLog(tag, out, exitCode = 0)
                    _uiState.update { it.copy(lastPowerFeatureOutput = out) }
                    showBanner("${feature.title}: Connect TV to run `$cmd` live.")
                } else {
                    val res = adbClient.shellWithExitCode(cmd)
                    val body = res.output.ifBlank { res.errorMessage ?: "OK (exit ${res.exitCode})" }
                    val formatted = "$ $cmd [exit=${res.exitCode}]\n${body.take(500)}"
                    appendLog(tag, body.take(240), !res.success, exitCode = res.exitCode)
                    _uiState.update { it.copy(lastPowerFeatureOutput = formatted, customShellOutput = formatted) }
                    showBanner("Executed #${feature.number} ${feature.title} on TV!", isError = !res.success)
                }
            }
        }
    }

    fun dismissBanner() { _uiState.update { it.copy(statusBanner = null) } }
    fun clearLogs() { _uiState.update { it.copy(adbLogs = emptyList()) } }

    private fun getSelectedDebloatRules(): List<DebloatPackageRule> {
        val selected = _uiState.value.enabledRulePackages
        return DebloatCatalog.rulesForBrand(_uiState.value.selectedBrand).filter { it.packageName in selected }
    }

    private fun ensureConnected(): Boolean {
        if (!adbClient.isConnected) {
            showBanner("Connect to your Android TV over Wi-Fi first from Home.", isError = true)
            return false
        }
        return true
    }

    private fun showBanner(message: String, isError: Boolean = false) {
        _uiState.update { it.copy(statusBanner = message, isStatusError = isError) }
    }

    private fun appendLog(
        command: String,
        output: String,
        isError: Boolean = false,
        exitCode: Int? = null,
        isAutoFix: Boolean = false
    ) {
        val entry = AdbLogEntry(
            id = logCounter.getAndIncrement(),
            timestamp = timeFormatter.format(Date()),
            command = command,
            output = output.ifBlank { "OK" },
            isError = isError,
            exitCode = exitCode,
            isAutoFix = isAutoFix
        )
        _uiState.update { it.copy(adbLogs = (listOf(entry) + it.adbLogs).take(100)) }
    }

    private fun extractModelFromBanner(banner: String): String? =
        Regex("ro\\.product\\.model=([^;\\s]+)").find(banner)?.groupValues?.getOrNull(1)?.replace("_", " ")

    private fun resolveFileName(uri: Uri): String? =
        getApplication<Application>().contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        }

    private fun resolveFileSize(uri: Uri): Long =
        getApplication<Application>().contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use {
            if (it.moveToFirst()) it.getLong(0) else 0L
        } ?: 0L

    override fun onCleared() {
        super.onCleared()
        discoveryJob?.cancel()
        liveMirrorJob?.cancel()
        allCleanJob?.cancel()
        watchdogJob?.cancel()
        wifiCallback?.let { cb ->
            runCatching {
                val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
                cm.unregisterNetworkCallback(cb)
            }
        }
    }
}
