package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        SavedTvEntity::class,
        RestoreSnapshotEntity::class,
        PendingRestoreTaskEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class MyTvDatabase : RoomDatabase() {
    abstract fun myTvDao(): MyTvDao

    companion object {
        @Volatile
        private var INSTANCE: MyTvDatabase? = null

        fun getInstance(context: Context): MyTvDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    MyTvDatabase::class.java,
                    "mytv_local.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
