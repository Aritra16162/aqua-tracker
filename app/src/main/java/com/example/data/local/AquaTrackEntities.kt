package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "water_intake")
data class WaterIntakeEntity(
    @PrimaryKey val id: String,
    val quantityMl: Int,
    val date: String,
    val timestampMillis: Long,
    val note: String? = null
)

@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val points: Int,
    val unlocked: Boolean,
    val unlockedDate: String? = null
)

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey val id: String,
    val mode: String,
    val durationMinutes: Int,
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val completed: Boolean
)

@Entity(tableName = "plant_progress")
data class PlantProgressEntity(
    @PrimaryKey val id: Int = 1,
    val currentStage: Int,
    val growthPoints: Int,
    val lastUpdatedMillis: Long
)
