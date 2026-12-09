package com.example.adb.connection

import com.example.adb.AdbClient
import com.example.adb.TvNetworkDiscovery
import com.example.adb.TvProToolbox
import com.example.data.model.NetworkPosture
import com.example.data.model.TvHardwareTelemetry
import com.example.data.model.TvHealthSnapshot
import com.example.launcher.installer.GitHubLauncherInstaller
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Modular Multi-TV & Connection Manager (`adb/connection`).
 * Detects real Wi-Fi / Hotspot / Offline posture and collects live Android TV stats
 * (RAM, storage, Android release, SDK integer, foreground top activity) without fabricating values.
 */
class TvConnectionManager(
    private val adbClient: AdbClient,
    private val networkDiscovery: TvNetworkDiscovery,
    private val proToolbox: TvProToolbox,
    private val launcherInstaller: GitHubLauncherInstaller
) {
    fun detectNetworkPosture(): Triple<NetworkPosture, Boolean, String> {
        val onLan = networkDiscovery.isWifiConnected()
        val label = networkDiscovery.getConnectionLabel()
        val posture = when {
            !onLan -> NetworkPosture.OFFLINE
            label.contains("Hotspot", ignoreCase = true) -> NetworkPosture.HOTSPOT
            else -> NetworkPosture.WIFI
        }
        return Triple(posture, onLan, label)
    }

    suspend fun collectFullDeviceStats(
        tvIp: String,
        onLog: (String, String, Boolean, Int?) -> Unit
    ): Pair<TvHardwareTelemetry, TvHealthSnapshot> = withContext(Dispatchers.IO) {
        val baseTelemetry = proToolbox.collectLiveTelemetry { cmd, out, isErr ->
            onLog(cmd, out, isErr, if (isErr) 1 else 0)
        }
        val releaseRes = adbClient.shellWithExitCode("getprop ro.build.version.release")
        val sdkRes = adbClient.shellWithExitCode("getprop ro.build.version.sdk")
        val androidRelease = releaseRes.output.trim().ifBlank { "--" }
        val sdkInt = sdkRes.output.trim().toIntOrNull() ?: 0
        val fgActivity = launcherInstaller.readCurrentForegroundActivity().ifBlank { "--" }

        onLog(
            "Device Diagnostics",
            "Android $androidRelease (SDK $sdkInt) • Foreground: $fgActivity",
            false,
            0
        )

        val enriched = baseTelemetry.copy(
            androidVersion = androidRelease,
            sdkInt = sdkInt,
            foregroundActivity = fgActivity
        )
        val snapshot = TvHealthSnapshot(
            timestamp = enriched.lastUpdatedAt,
            tvIp = tvIp,
            freeRamMb = enriched.freeRamMb,
            totalRamMb = enriched.totalRamMb,
            storageFreeText = enriched.storageFreeText,
            storageUsedPercent = enriched.storageUsedPercent,
            androidVersion = androidRelease,
            sdkInt = sdkInt,
            foregroundActivity = fgActivity,
            healthScore = enriched.healthScore
        )
        enriched to snapshot
    }
}
