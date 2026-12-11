package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        WaterIntakeEntity::class,
        AchievementEntity::class,
        FocusSessionEntity::class,
        PlantProgressEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AquaTrackDatabase : RoomDatabase() {
    abstract fun aquaTrackDao(): AquaTrackDao

    companion object {
        @Volatile
        private var INSTANCE: AquaTrackDatabase? = null

        fun getInstance(context: Context): AquaTrackDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AquaTrackDatabase::class.java,
                    "aquatrack_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
