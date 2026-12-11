package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AquaTrackDao {
    @Query("SELECT * FROM water_intake ORDER BY timestampMillis DESC")
    fun observeAllWaterIntake(): Flow<List<WaterIntakeEntity>>

    @Query("SELECT * FROM water_intake ORDER BY timestampMillis DESC")
    suspend fun getAllWaterIntakeOnce(): List<WaterIntakeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWaterIntake(entry: WaterIntakeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWaterIntakes(entries: List<WaterIntakeEntity>)

    @Query("DELETE FROM water_intake WHERE id = :id")
    suspend fun deleteWaterIntakeById(id: String)

    @Query("DELETE FROM water_intake")
    suspend fun clearWaterIntake()

    @Query("SELECT * FROM achievements")
    fun observeAchievements(): Flow<List<AchievementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAchievements(items: List<AchievementEntity>)

    @Query("DELETE FROM achievements")
    suspend fun clearAchievements()

    @Query("SELECT * FROM focus_sessions ORDER BY startTimeMillis DESC")
    fun observeFocusSessions(): Flow<List<FocusSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFocusSession(session: FocusSessionEntity)

    @Query("DELETE FROM focus_sessions")
    suspend fun clearFocusSessions()

    @Query("SELECT * FROM plant_progress WHERE id = 1")
    fun observePlantProgress(): Flow<PlantProgressEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlantProgress(progress: PlantProgressEntity)

    @Query("DELETE FROM plant_progress")
    suspend fun clearPlantProgress()
}
