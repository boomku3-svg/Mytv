package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_tvs")
data class SavedTvEntity(
    @PrimaryKey val ipAddress: String,
    val port: Int = 5555,
    val friendlyName: String,
    val brandId: String = "google_tv",
    val lastConnectedAt: Long = System.currentTimeMillis(),
    val stockLauncherPkg: String = "com.google.android.apps.tv.launcherx",
    val customLauncherInstalled: Boolean = false
)

@Entity(tableName = "restore_snapshots")
data class RestoreSnapshotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tvIp: String,
    val tvName: String,
    val brandId: String,
    val createdAt: Long = System.currentTimeMillis(),
    val enabledPackagesJson: String,
    val disabledPackagesJson: String,
    val settingsSnapshotJson: String,
    val stockLauncherPkg: String,
    val disabledByMyTvJson: String
)

@Entity(tableName = "pending_restore_tasks")
data class PendingRestoreTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val snapshotId: Long,
    val tvIp: String,
    val packageName: String,
    val orderIndex: Int,
    val isCompleted: Boolean = false
)
