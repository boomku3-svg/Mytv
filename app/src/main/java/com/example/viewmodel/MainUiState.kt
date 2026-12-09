package com.example.viewmodel

import com.example.adb.AllCleanUiState
import com.example.adb.DebloatExecutionSummary
import com.example.adb.LauncherTakeoverResult
import com.example.ai.AiWallpaperUiState
import com.example.data.catalog.DebloatCatalog
import com.example.data.model.AdbLogEntry
import com.example.data.model.AiChatMessage
import com.example.data.model.AuditFinding
import com.example.data.model.BoostSessionRecord
import com.example.data.model.DiscoveredTv
import com.example.data.model.InstalledTvApp
import com.example.data.model.PrivateDnsPreset
import com.example.data.model.TvBrand
import com.example.data.model.TvHardwareTelemetry

enum class ConnectionStatus {
    DISCONNECTED,
    CONNECTING,
    AWAITING_TV_APPROVAL,
    CONNECTED
}

enum class RemoteInputMode(val label: String) {
    DPAD("D-Pad"),
    TOUCHPAD("Touchpad"),
    AIR_MOUSE("Air-Mouse")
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
    val isWifiConnected: Boolean = true,
    val connectedTvName: String = "",
    val connectedTvIp: String = "",
    val connectedTvPort: Int = 5555,
    val deviceBanner: String = "",
    val adbKeyFingerprint: String = "",
    val localWifiIp: String = "",
    val isScanning: Boolean = false,
    val autoConnectStatus: String = "",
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
    val latestBoostSession: BoostSessionRecord? = null,
    val boostHistory: List<BoostSessionRecord> = emptyList(),
    val lastLauncherResult: LauncherTakeoverResult? = null,
    val wifiTrapWarningVisible: Boolean = false,
    val showUsbPowerWarning: Boolean = true,
    val auditFindings: List<AuditFinding> = emptyList(),
    val hasRunAudit: Boolean = false,
    val installedTvApps: List<InstalledTvApp> = emptyList(),
    val selectedBatchApps: Set<String> = emptySet(),
    val extractingApkPkg: String? = null,
    val isLoadingTvApps: Boolean = false,
    val remoteInputMode: RemoteInputMode = RemoteInputMode.DPAD,
    val transferState: TransferState = TransferState(),
    val telemetry: TvHardwareTelemetry = TvHardwareTelemetry(),
    val isLoadingTelemetry: Boolean = false,
    val activeDnsPreset: PrivateDnsPreset = PrivateDnsPreset.OFF,
    val liveMirrorFrameBytes: ByteArray? = null,
    val liveMirrorPaused: Boolean = false,
    val liveMirrorUpdatedAt: String = "",
    val liveMirrorError: String? = null,
    val tvScreenshotBytes: ByteArray? = null,
    val isCapturingScreenshot: Boolean = false,
    val customShellOutput: String = "",
    val aiWallpaperState: AiWallpaperUiState = AiWallpaperUiState.Idle,
    val aiMessages: List<AiChatMessage> = listOf(
        AiChatMessage(
            id = 0L,
            isUser = false,
            text = "Hi! I'm your My TV AI Auto-Pilot. Tell me anything in English or Hinglish — like \"Install Aurora wallpaper on my TV\", \"Clean ads & turn on AdGuard DNS\", or \"Switch to Cartoon Bubblegum theme\" — and I'll apply it automatically!"
        )
    ),
    val isAiThinking: Boolean = false,
    val aiStatusText: String = "",
    val adbLogs: List<AdbLogEntry> = emptyList(),
    val allCleanState: AllCleanUiState = AllCleanUiState(),
    val statusBanner: String? = null,
    val isStatusError: Boolean = false
)
