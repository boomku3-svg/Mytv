package com.example.viewmodel

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.adb.AdbClient
import com.example.adb.AdbConnectResult
import com.example.adb.AdbCrypto
import com.example.adb.AdbKeyEvents
import com.example.adb.DebloatExecutionSummary
import com.example.adb.LauncherTakeoverResult
import com.example.adb.SafeDebloatEngine
import com.example.adb.TvNetworkDiscovery
import com.example.data.catalog.DebloatCatalog
import com.example.data.local.MyTvDatabase
import com.example.data.local.PendingRestoreTaskEntity
import com.example.data.local.PreferencesRepository
import com.example.data.local.RestoreSnapshotEntity
import com.example.data.local.SavedTvEntity
import com.example.data.local.TvRepository
import com.example.data.model.AdbLogEntry
import com.example.data.model.AppThemeAccent
import com.example.data.model.AuditFinding
import com.example.data.model.BootTarget
import com.example.data.model.DebloatCategory
import com.example.data.model.DebloatPackageRule
import com.example.data.model.DiscoveredTv
import com.example.data.model.InstalledTvApp
import com.example.data.model.SurfaceMode
import com.example.data.model.ThemeAndLauncherConfig
import com.example.data.model.TvBrand
import com.example.data.model.TvLauncherStyle
import com.example.data.model.TvWallpaperPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

enum class ConnectionStatus {
    DISCONNECTED,
    CONNECTING,
    AWAITING_TV_APPROVAL,
    CONNECTED
}

data class TransferState(
    val isTransferring: Boolean = false,
    val fileName: String = "",
    val progress: Float = 0f,
    val lastRemotePath: String = "",
    val isApk: Boolean = false,
    val statusMessage: String = ""
)

data class MainUiState(
    val connectionStatus: ConnectionStatus = ConnectionStatus.DISCONNECTED,
    val connectedTvName: String = "",
    val connectedTvIp: String = "",
    val connectedTvPort: Int = 5555,
    val deviceBanner: String = "",
    val adbKeyFingerprint: String = "",
    val localWifiIp: String = "",
    val isScanning: Boolean = false,
    val scannedSubnet: String = "",
    val discoveredTvs: List<DiscoveredTv> = emptyList(),
    val selectedBrand: TvBrand = TvBrand.GOOGLE_TV,
    val enabledRulePackages: Set<String> = DebloatCatalog.rulesForBrand(TvBrand.GOOGLE_TV)
        .filter { it.category.defaultEnabled }
        .map { it.packageName }
        .toSet(),
    val isBusy: Boolean = false,
    val busyMessage: String = "",
    val busyProgress: Float = 0f,
    val lastDebloatSummary: DebloatExecutionSummary? = null,
    val lastLauncherResult: LauncherTakeoverResult? = null,
    val wifiTrapWarningVisible: Boolean = false,
    val showUsbPowerWarning: Boolean = true,
    val auditFindings: List<AuditFinding> = emptyList(),
    val hasRunAudit: Boolean = false,
    val installedTvApps: List<InstalledTvApp> = emptyList(),
    val isLoadingTvApps: Boolean = false,
    val remoteTouchpadMode: Boolean = false,
    val transferState: TransferState = TransferState(),
    val adbLogs: List<AdbLogEntry> = emptyList(),
    val statusBanner: String? = null,
    val isStatusError: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val database = MyTvDatabase.getInstance(application)
    private val tvRepository = TvRepository(database.myTvDao())
    val preferencesRepository = PreferencesRepository(application)

    private val adbCrypto = AdbCrypto(application)
    private val adbClient = AdbClient(adbCrypto)
    private val networkDiscovery = TvNetworkDiscovery(application)
    private val debloatEngine = SafeDebloatEngine(
        context = application,
        adbClient = adbClient,
        tvRepository = tvRepository,
        preferencesRepository = preferencesRepository
    )

    private val logCounter = AtomicLong(1)
    private val timeFormatter = SimpleDateFormat("HH:mm:ss", Locale.US)
    private var discoveryJob: Job? = null

    val themeConfig: StateFlow<ThemeAndLauncherConfig> = preferencesRepository.configFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ThemeAndLauncherConfig()
        )

    val savedTvs: StateFlow<List<SavedTvEntity>> = tvRepository.savedTvs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val restoreSnapshots: StateFlow<List<RestoreSnapshotEntity>> = tvRepository.restoreSnapshots
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingRestoreTasks: StateFlow<List<PendingRestoreTaskEntity>> = tvRepository.pendingRestoreTasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _uiState = MutableStateFlow(
        MainUiState(
            adbKeyFingerprint = adbCrypto.keyFingerprint,
            localWifiIp = networkDiscovery.getLocalIpv4Address() ?: "Wi-Fi not detected"
        )
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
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
    }

    fun startDiscovery() {
        discoveryJob?.cancel()
        val localIp = networkDiscovery.getLocalIpv4Address()
        _uiState.update {
            it.copy(
                isScanning = true,
                discoveredTvs = emptyList(),
                localWifiIp = localIp ?: "Not on Wi-Fi",
                statusBanner = null
            )
        }
        appendLog("Discovery", "Starting mDNS (_adb._tcp, _adb-tls-connect._tcp) + port 5555 subnet scan...")

        discoveryJob = viewModelScope.launch {
            // Concurrent mDNS discovery
            val mdnsJob = launch {
                networkDiscovery.discoverViaMdns().collect { found ->
                    addDiscoveredTv(found)
                }
            }
            // Fast parallel subnet fallback scan
            val subnet = networkDiscovery.scanLocalSubnet(port = 5555) { found ->
                addDiscoveredTv(found)
            }
            _uiState.update {
                it.copy(
                    isScanning = false,
                    scannedSubnet = subnet ?: "No local Wi-Fi subnet detected"
                )
            }
            appendLog(
                "Discovery Complete",
                "Scanned ${subnet ?: "N/A"} — found ${_uiState.value.discoveredTvs.size} ADB endpoint(s)."
            )
            // Keep mDNS listening briefly only during scan; stop once subnet scan concludes
            mdnsJob.cancel()
        }
    }

    fun stopDiscovery() {
        discoveryJob?.cancel()
        _uiState.update { it.copy(isScanning = false) }
    }

    private fun addDiscoveredTv(found: DiscoveredTv) {
        _uiState.update { state ->
            if (state.discoveredTvs.any { it.ipAddress == found.ipAddress && it.port == found.port }) {
                state
            } else {
                state.copy(discoveredTvs = state.discoveredTvs + found)
            }
        }
    }

    fun connectToTv(
        ipAddress: String,
        port: Int = 5555,
        friendlyName: String = "",
        brand: TvBrand = _uiState.value.selectedBrand
    ) {
        val cleanIp = ipAddress.trim()
        if (cleanIp.isBlank()) {
            showBanner("Enter a valid TV IP address (e.g. 192.168.1.42).", isError = true)
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    connectionStatus = ConnectionStatus.CONNECTING,
                    statusBanner = "Connecting to $cleanIp:$port over Wi-Fi ADB...",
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

            when (result) {
                is AdbConnectResult.Connected -> {
                    val tvLabel = friendlyName.ifBlank {
                        extractModelFromBanner(result.banner) ?: "${brand.shortName} TV ($cleanIp)"
                    }
                    tvRepository.saveTv(
                        SavedTvEntity(
                            ipAddress = cleanIp,
                            port = port,
                            friendlyName = tvLabel,
                            brandId = brand.id,
                            lastConnectedAt = System.currentTimeMillis()
                        )
                    )
                    _uiState.update {
                        it.copy(
                            connectionStatus = ConnectionStatus.CONNECTED,
                            connectedTvIp = cleanIp,
                            connectedTvPort = port,
                            connectedTvName = tvLabel,
                            deviceBanner = result.banner,
                            statusBanner = "Connected to $tvLabel ($cleanIp:$port)",
                            isStatusError = false
                        )
                    }
                    appendLog("adb connect $cleanIp:$port", "Authorized • ${result.banner}")
                    refreshTvApps()
                }
                is AdbConnectResult.AwaitingTvApproval -> {
                    _uiState.update {
                        it.copy(
                            connectionStatus = ConnectionStatus.AWAITING_TV_APPROVAL,
                            statusBanner = result.message,
                            isStatusError = false
                        )
                    }
                    appendLog("adb connect $cleanIp:$port", result.message, isError = false)
                }
                is AdbConnectResult.Failed -> {
                    _uiState.update {
                        it.copy(
                            connectionStatus = ConnectionStatus.DISCONNECTED,
                            statusBanner = result.reason,
                            isStatusError = true
                        )
                    }
                    appendLog("adb connect $cleanIp:$port", result.reason, isError = true)
                }
            }
        }
    }

    fun disconnectTv() {
        viewModelScope.launch {
            adbClient.disconnect()
            _uiState.update {
                it.copy(
                    connectionStatus = ConnectionStatus.DISCONNECTED,
                    connectedTvIp = "",
                    connectedTvName = "",
                    deviceBanner = "",
                    installedTvApps = emptyList(),
                    statusBanner = "Disconnected from TV.",
                    isStatusError = false
                )
            }
            appendLog("adb disconnect", "Closed TCP session cleanly.")
        }
    }

    fun removeSavedTv(ipAddress: String) {
        viewModelScope.launch {
            tvRepository.removeTv(ipAddress)
        }
    }

    // --- DEBLOAT & SAFETY ENGINE ---

    fun selectBrand(brand: TvBrand) {
        val defaultPackages = DebloatCatalog.rulesForBrand(brand)
            .filter { it.category.defaultEnabled }
            .map { it.packageName }
            .toSet()
        _uiState.update {
            it.copy(
                selectedBrand = brand,
                enabledRulePackages = defaultPackages
            )
        }
        viewModelScope.launch {
            preferencesRepository.setSelectedBrand(brand.id)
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
        val includesWifiTrap = selectedRules.any { it.isWifiSetupTrap }
        if (includesWifiTrap) {
            viewModelScope.launch {
                val trapDetected = debloatEngine.detectWifiSetupTrap(::appendLog)
                if (trapDetected) {
                    _uiState.update { it.copy(wifiTrapWarningVisible = true) }
                    return@launch
                }
                runSafeOptimizationInternal(selectedRules)
            }
        } else {
            viewModelScope.launch { runSafeOptimizationInternal(selectedRules) }
        }
    }

    fun dismissWifiTrapWarning() {
        _uiState.update { it.copy(wifiTrapWarningVisible = false) }
    }

    fun confirmOptimizeSkippingWifiTrap() {
        _uiState.update { it.copy(wifiTrapWarningVisible = false) }
        val safeRules = getSelectedDebloatRules().filterNot { it.isWifiSetupTrap }
        if (safeRules.isEmpty()) return
        viewModelScope.launch { runSafeOptimizationInternal(safeRules) }
    }

    fun confirmOptimizeIncludingWifiTrap() {
        _uiState.update { it.copy(wifiTrapWarningVisible = false) }
        val rules = getSelectedDebloatRules()
        viewModelScope.launch { runSafeOptimizationInternal(rules) }
    }

    private suspend fun runSafeOptimizationInternal(selectedRules: List<DebloatPackageRule>) {
        val state = _uiState.value
        _uiState.update { it.copy(isBusy = true, busyMessage = "Starting safe debloat...", busyProgress = 0.05f) }
        val summary = debloatEngine.executeSafeDebloat(
            tvIp = state.connectedTvIp,
            tvName = state.connectedTvName,
            brand = state.selectedBrand,
            selectedRules = selectedRules,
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
                lastDebloatSummary = summary,
                statusBanner = "Backup #${summary.snapshotId} saved • Disabled ${summary.disabledCount} package(s) (~${summary.ramFreedMb} MB RAM freed).",
                isStatusError = false
            )
        }
        refreshTvApps()
    }

    fun undoEverythingRestore(snapshot: RestoreSnapshotEntity) {
        if (!ensureConnected()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Restoring TV packages...", busyProgress = 0.1f) }
            val (restored, remaining) = debloatEngine.undoEverythingResumable(
                tvIp = _uiState.value.connectedTvIp,
                snapshot = snapshot,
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
                    statusBanner = if (remaining == 0) {
                        "Undo complete! Re-enabled $restored package(s) and restored stock launcher."
                    } else {
                        "Wi-Fi dropped after restoring $restored package(s). $remaining task(s) saved in resumable queue — reconnect to finish."
                    },
                    isStatusError = remaining > 0
                )
            }
            refreshTvApps()
        }
    }

    fun runPostUpdateAudit() {
        if (!ensureConnected()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Auditing TV for post-OTA changes...", busyProgress = 0.4f) }
            val findings = debloatEngine.auditAfterOtaUpdate(
                tvIp = _uiState.value.connectedTvIp,
                brand = _uiState.value.selectedBrand,
                onLog = ::appendLog
            )
            _uiState.update {
                it.copy(
                    isBusy = false,
                    busyMessage = "",
                    busyProgress = 0f,
                    auditFindings = findings,
                    hasRunAudit = true,
                    statusBanner = if (findings.isEmpty()) {
                        "Check My TV passed! Zero re-enabled bloatware or launcher reverts detected."
                    } else {
                        "Audit found ${findings.size} item(s) to clean up on your TV."
                    },
                    isStatusError = false
                )
            }
        }
    }

    fun disableAdbDebuggingForUsbPower() {
        if (!ensureConnected()) return
        viewModelScope.launch {
            val ok = debloatEngine.disableAdbDebuggingForUsbPower(::appendLog)
            if (ok) {
                adbClient.disconnect()
                _uiState.update {
                    it.copy(
                        connectionStatus = ConnectionStatus.DISCONNECTED,
                        showUsbPowerWarning = false,
                        statusBanner = "USB Debugging turned off on TV to restore full USB port power."
                    )
                }
            }
        }
    }

    // --- VIRTUAL REMOTE & KEYBOARD ---

    fun sendRemoteKey(keyCode: Int, label: String = "KEY_$keyCode") {
        if (!ensureConnected()) return
        viewModelScope.launch {
            val res = adbClient.shell("input keyevent $keyCode")
            if (!res.success) {
                showBanner("Remote key failed: ${res.errorMessage}", isError = true)
            } else {
                appendLog("input keyevent $keyCode ($label)", "OK")
            }
        }
    }

    fun sendTextToTv(text: String) {
        if (!ensureConnected()) return
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val escaped = AdbKeyEvents.escapeForInputText(trimmed)
            val res = adbClient.shell("input text \"$escaped\"")
            appendLog("input text", if (res.success) "Sent ${trimmed.length} char(s)" else (res.errorMessage ?: "Failed"), !res.success)
            if (!res.success) showBanner("Could not send text to TV.", isError = true)
        }
    }

    fun toggleTouchpadMode() {
        _uiState.update { it.copy(remoteTouchpadMode = !it.remoteTouchpadMode) }
    }

    // --- WIRELESS FILE SENDER & TV APP MANAGER ---

    fun pushFileToTv(uri: Uri, isCustomWallpaper: Boolean = false, autoInstallApk: Boolean = false) {
        if (!ensureConnected()) return
        viewModelScope.launch {
            val context = getApplication<Application>()
            val resolvedName = resolveFileName(uri) ?: if (isCustomWallpaper) "wallpaper.jpg" else "transfer_file.bin"
            val isApk = resolvedName.endsWith(".apk", ignoreCase = true)
            val remotePath = if (isCustomWallpaper) {
                "${SafeDebloatEngine.TV_MYTV_DIR}/wallpaper.jpg"
            } else {
                "${SafeDebloatEngine.TV_MYTV_DIR}/${resolvedName.replace(" ", "_")}"
            }

            _uiState.update {
                it.copy(
                    transferState = TransferState(
                        isTransferring = true,
                        fileName = resolvedName,
                        progress = 0.02f,
                        lastRemotePath = remotePath,
                        isApk = isApk,
                        statusMessage = "Preparing $remotePath..."
                    )
                )
            }

            adbClient.shell("mkdir -p ${SafeDebloatEngine.TV_MYTV_DIR}")

            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val fileSize = resolveFileSize(uri)
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        adbClient.pushStream(
                            inputStream = stream,
                            totalBytes = fileSize,
                            remotePath = remotePath,
                            onProgress = { pct ->
                                _uiState.update { s ->
                                    s.copy(transferState = s.transferState.copy(progress = pct, statusMessage = "Sending ${(pct * 100).toInt()}%..."))
                                }
                            }
                        ).getOrThrow()
                    } ?: error("Unable to open selected file stream")
                }
            }

            if (result.isSuccess) {
                appendLog("adb push $remotePath", "Transferred $resolvedName successfully")
                if (isCustomWallpaper) {
                    preferencesRepository.setWallpaperPreset(TvWallpaperPreset.CUSTOM_PHOTO, remotePath)
                    debloatEngine.syncConfigToTv(themeConfig.value.copy(wallpaperPreset = TvWallpaperPreset.CUSTOM_PHOTO, customWallpaperPath = remotePath), ::appendLog)
                }
                if (autoInstallApk && isApk) {
                    installRemoteApk(remotePath)
                } else {
                    _uiState.update {
                        it.copy(
                            transferState = TransferState(
                                isTransferring = false,
                                fileName = resolvedName,
                                progress = 1f,
                                lastRemotePath = remotePath,
                                isApk = isApk,
                                statusMessage = "Saved to $remotePath on TV!"
                            ),
                            statusBanner = "Transferred $resolvedName to TV ($remotePath)"
                        )
                    }
                }
            } else {
                val err = result.exceptionOrNull()?.message ?: "File push failed"
                appendLog("adb push $remotePath", err, isError = true)
                _uiState.update {
                    it.copy(
                        transferState = TransferState(isTransferring = false, statusMessage = err),
                        statusBanner = err,
                        isStatusError = true
                    )
                }
            }
        }
    }

    fun installRemoteApk(remoteApkPath: String) {
        if (!ensureConnected()) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(transferState = it.transferState.copy(isTransferring = true, statusMessage = "Installing APK on TV..."))
            }
            val res = adbClient.shell("pm install -r \"$remoteApkPath\"")
            appendLog("pm install -r $remoteApkPath", res.output.ifBlank { res.errorMessage ?: "Done" }, !res.success)
            val ok = res.success && res.output.contains("Success", ignoreCase = true)
            _uiState.update {
                it.copy(
                    transferState = it.transferState.copy(
                        isTransferring = false,
                        statusMessage = if (ok) "APK installed on TV!" else "Install result: ${res.output.ifBlank { res.errorMessage }}"
                    ),
                    statusBanner = if (ok) "Installed APK on TV successfully!" else "Install output: ${res.output}",
                    isStatusError = !ok
                )
            }
            if (ok) refreshTvApps()
        }
    }

    fun refreshTvApps() {
        if (!adbClient.isConnected) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingTvApps = true) }
            val apps = debloatEngine.fetchInstalledPackages(::appendLog)
            _uiState.update { it.copy(installedTvApps = apps, isLoadingTvApps = false) }
        }
    }

    fun launchTvApp(packageName: String) {
        if (!ensureConnected()) return
        viewModelScope.launch {
            val res = adbClient.shell("monkey -p $packageName -c android.intent.category.LEANBACK_LAUNCHER 1 || monkey -p $packageName 1")
            appendLog("launch $packageName", res.output.take(100), !res.success)
            showBanner("Launched $packageName on TV", isError = !res.success)
        }
    }

    fun forceStopTvApp(packageName: String) {
        if (!ensureConnected()) return
        viewModelScope.launch {
            val res = adbClient.shell("am force-stop $packageName")
            appendLog("am force-stop $packageName", res.output.ifBlank { "Stopped" }, !res.success)
            showBanner("Force-stopped $packageName", isError = !res.success)
        }
    }

    fun toggleTvAppEnabled(app: InstalledTvApp) {
        if (!ensureConnected()) return
        if (app.isEnabled && DebloatCatalog.isProtectedPackage(app.packageName)) {
            showBanner("Anti-Brick Shield protects ${app.packageName} from being disabled.", isError = true)
            return
        }
        viewModelScope.launch {
            val cmd = if (app.isEnabled) "pm disable-user --user 0 ${app.packageName}" else "pm enable ${app.packageName}"
            val res = adbClient.shell(cmd)
            appendLog(cmd, res.output, !res.success)
            refreshTvApps()
        }
    }

    // --- THEME STUDIO & TV LAUNCHER TAKEOVER ---

    fun setAccent(accent: AppThemeAccent) {
        viewModelScope.launch {
            preferencesRepository.setAccent(accent)
            if (adbClient.isConnected) {
                debloatEngine.syncConfigToTv(themeConfig.value.copy(accent = accent), ::appendLog)
            }
        }
    }

    fun setSurfaceMode(mode: SurfaceMode) {
        viewModelScope.launch {
            preferencesRepository.setSurfaceMode(mode)
            if (adbClient.isConnected) {
                debloatEngine.syncConfigToTv(themeConfig.value.copy(surfaceMode = mode), ::appendLog)
            }
        }
    }

    fun setTvLauncherStyle(style: TvLauncherStyle) {
        viewModelScope.launch {
            preferencesRepository.setTvLauncherStyle(style)
            if (adbClient.isConnected) {
                debloatEngine.syncConfigToTv(themeConfig.value.copy(tvLauncherStyle = style), ::appendLog)
            }
        }
    }

    fun setWallpaperPreset(preset: TvWallpaperPreset) {
        viewModelScope.launch {
            preferencesRepository.setWallpaperPreset(preset)
            if (adbClient.isConnected) {
                debloatEngine.syncConfigToTv(themeConfig.value.copy(wallpaperPreset = preset), ::appendLog)
            }
        }
    }

    fun setDockCount(count: Int) {
        viewModelScope.launch {
            preferencesRepository.setDockCount(count)
            if (adbClient.isConnected) {
                debloatEngine.syncConfigToTv(themeConfig.value.copy(dockCount = count), ::appendLog)
            }
        }
    }

    fun setBootTarget(target: BootTarget) {
        viewModelScope.launch {
            preferencesRepository.setBootTarget(target)
            if (adbClient.isConnected) {
                debloatEngine.syncConfigToTv(themeConfig.value.copy(bootTarget = target), ::appendLog)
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
        }
    }

    fun syncThemeConfigNow() {
        if (!ensureConnected()) return
        viewModelScope.launch {
            val ok = debloatEngine.syncConfigToTv(themeConfig.value, ::appendLog)
            showBanner(
                if (ok) "Pushed custom theme & layout config to TV!" else "Failed to sync config to TV.",
                isError = !ok
            )
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    fun clearLogs() {
        _uiState.update { it.copy(adbLogs = emptyList()) }
    }

    private fun getSelectedDebloatRules(): List<DebloatPackageRule> {
        val selected = _uiState.value.enabledRulePackages
        return DebloatCatalog.rulesForBrand(_uiState.value.selectedBrand)
            .filter { it.packageName in selected }
    }

    private fun ensureConnected(): Boolean {
        if (!adbClient.isConnected) {
            showBanner("Connect to your Android TV over Wi-Fi first from the Dashboard.", isError = true)
            return false
        }
        return true
    }

    private fun showBanner(message: String, isError: Boolean = false) {
        _uiState.update { it.copy(statusBanner = message, isStatusError = isError) }
    }

    private fun appendLog(command: String, output: String, isError: Boolean = false) {
        val entry = AdbLogEntry(
            id = logCounter.getAndIncrement(),
            timestamp = timeFormatter.format(Date()),
            command = command,
            output = output.ifBlank { "OK" },
            isError = isError
        )
        _uiState.update { state ->
            state.copy(adbLogs = (listOf(entry) + state.adbLogs).take(60))
        }
    }

    private fun extractModelFromBanner(banner: String): String? {
        val modelMatch = Regex("ro\\.product\\.model=([^;\\s]+)").find(banner)
        return modelMatch?.groupValues?.getOrNull(1)?.replace("_", " ")
    }

    private fun resolveFileName(uri: Uri): String? {
        val resolver = getApplication<Application>().contentResolver
        return resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }

    private fun resolveFileSize(uri: Uri): Long {
        val resolver = getApplication<Application>().contentResolver
        return resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getLong(0) else 0L
        } ?: 0L
    }

    override fun onCleared() {
        super.onCleared()
        discoveryJob?.cancel()
    }
}
