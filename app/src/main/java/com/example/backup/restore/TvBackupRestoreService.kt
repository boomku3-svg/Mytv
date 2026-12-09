package com.example.backup.restore

import com.example.adb.SafeDebloatEngine
import com.example.data.local.RestoreSnapshotEntity
import com.example.data.model.TvBrand

/**
 * Modular Backup & Restore Service (`backup/restore`).
 * Coordinates pre-change snapshots, resumable rollback queues, and stock launcher restoration.
 */
class TvBackupRestoreService(
    private val debloatEngine: SafeDebloatEngine
) {
    suspend fun createSnapshot(
        tvIp: String,
        tvName: String,
        brand: TvBrand,
        plannedDisables: List<String>,
        onLog: (String, String, Boolean) -> Unit
    ): Long = debloatEngine.createPreFlightSnapshot(tvIp, tvName, brand, plannedDisables, onLog)

    suspend fun restoreFromSnapshot(
        tvIp: String,
        snapshot: RestoreSnapshotEntity,
        onProgress: (String, Float) -> Unit,
        onLog: (String, String, Boolean) -> Unit
    ): Pair<Int, Int> = debloatEngine.undoEverythingResumable(tvIp, snapshot, onProgress, onLog)

    suspend fun restoreStockLauncher(
        preferredStockPkg: String?,
        onLog: (String, String, Boolean) -> Unit
    ): Boolean = debloatEngine.restoreStockLauncher(preferredStockPkg, onLog)
}
