package com.example.data.local

import kotlinx.coroutines.flow.Flow

class TvRepository(private val dao: MyTvDao) {
    val savedTvs: Flow<List<SavedTvEntity>> = dao.observeSavedTvs()
    val restoreSnapshots: Flow<List<RestoreSnapshotEntity>> = dao.observeSnapshots()
    val pendingRestoreTasks: Flow<List<PendingRestoreTaskEntity>> = dao.observePendingRestoreTasks()

    suspend fun saveTv(tv: SavedTvEntity) = dao.upsertSavedTv(tv)

    suspend fun removeTv(ipAddress: String) = dao.deleteSavedTv(ipAddress)

    suspend fun saveSnapshot(snapshot: RestoreSnapshotEntity): Long = dao.insertSnapshot(snapshot)

    suspend fun getLatestSnapshotForTv(tvIp: String): RestoreSnapshotEntity? =
        dao.getLatestSnapshotForTv(tvIp)

    suspend fun deleteSnapshot(id: Long) = dao.deleteSnapshot(id)

    suspend fun queueResumableRestore(
        snapshotId: Long,
        tvIp: String,
        packagesInReverseOrder: List<String>
    ) {
        dao.clearRestoreTasksForTv(tvIp)
        val tasks = packagesInReverseOrder.mapIndexed { index, pkg ->
            PendingRestoreTaskEntity(
                snapshotId = snapshotId,
                tvIp = tvIp,
                packageName = pkg,
                orderIndex = index,
                isCompleted = false
            )
        }
        dao.insertRestoreTasks(tasks)
    }

    suspend fun getPendingRestoreTasks(tvIp: String): List<PendingRestoreTaskEntity> =
        dao.getPendingRestoreTasksForTv(tvIp)

    suspend fun completeRestoreTask(taskId: Long) = dao.markRestoreTaskCompleted(taskId)

    suspend fun clearRestoreTasks(tvIp: String) = dao.clearRestoreTasksForTv(tvIp)
}
