package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MyTvDao {

    @Query("SELECT * FROM saved_tvs ORDER BY lastConnectedAt DESC")
    fun observeSavedTvs(): Flow<List<SavedTvEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavedTv(tv: SavedTvEntity)

    @Query("DELETE FROM saved_tvs WHERE ipAddress = :ipAddress")
    suspend fun deleteSavedTv(ipAddress: String)

    @Query("SELECT * FROM restore_snapshots ORDER BY createdAt DESC")
    fun observeSnapshots(): Flow<List<RestoreSnapshotEntity>>

    @Query("SELECT * FROM restore_snapshots WHERE tvIp = :tvIp ORDER BY createdAt DESC LIMIT 1")
    suspend fun getLatestSnapshotForTv(tvIp: String): RestoreSnapshotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSnapshot(snapshot: RestoreSnapshotEntity): Long

    @Query("DELETE FROM restore_snapshots WHERE id = :id")
    suspend fun deleteSnapshot(id: Long)

    @Query("SELECT * FROM pending_restore_tasks WHERE isCompleted = 0 ORDER BY orderIndex ASC")
    fun observePendingRestoreTasks(): Flow<List<PendingRestoreTaskEntity>>

    @Query("SELECT * FROM pending_restore_tasks WHERE tvIp = :tvIp AND isCompleted = 0 ORDER BY orderIndex ASC")
    suspend fun getPendingRestoreTasksForTv(tvIp: String): List<PendingRestoreTaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRestoreTasks(tasks: List<PendingRestoreTaskEntity>)

    @Query("UPDATE pending_restore_tasks SET isCompleted = 1 WHERE id = :taskId")
    suspend fun markRestoreTaskCompleted(taskId: Long)

    @Query("DELETE FROM pending_restore_tasks WHERE tvIp = :tvIp")
    suspend fun clearRestoreTasksForTv(tvIp: String)
}
