package com.example.data.repository

import android.content.Context
import com.example.data.firebase.FirestoreRepository
import com.example.data.local.AchievementEntity
import com.example.data.local.AquaTrackDao
import com.example.data.local.AquaTrackDatabase
import com.example.data.local.FocusSessionEntity
import com.example.data.local.PlantProgressEntity
import com.example.data.local.PreferencesDataStore
import com.example.data.local.WaterIntakeEntity
import com.example.domain.AchievementEngine
import com.example.domain.HydrationCalculator
import com.example.domain.model.AchievementItem
import com.example.domain.model.FocusModeType
import com.example.domain.model.FocusSession
import com.example.domain.model.PlantProgress
import com.example.domain.model.PlantStage
import com.example.domain.model.UserSettings
import com.example.domain.model.WaterIntakeEntry
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.util.UUID

class HydrationRepository(
    private val dao: AquaTrackDao,
    private val prefs: PreferencesDataStore,
    private val firestoreRepo: FirestoreRepository,
    private val currentUserId: String?
) {
    constructor(context: Context, currentUserId: String?) : this(
        dao = AquaTrackDatabase.getInstance(context).aquaTrackDao(),
        prefs = PreferencesDataStore(context),
        firestoreRepo = FirestoreRepository(context),
        currentUserId = currentUserId
    )

    val onboardingCompletedFlow: Flow<Boolean> = prefs.onboardingCompletedFlow
    val guestModeActiveFlow: Flow<Boolean> = prefs.guestModeActiveFlow

    fun observeWaterIntakes(): Flow<List<WaterIntakeEntry>> {
        val uid = currentUserId
        return if (!uid.isNullOrBlank()) {
            firestoreRepo.observeWaterIntakes(uid)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    throw (firestoreError ?: error)
                }
        } else {
            dao.observeAllWaterIntake().map { list ->
                list.map {
                    WaterIntakeEntry(
                        id = it.id,
                        quantityMl = it.quantityMl,
                        date = it.date,
                        timestampMillis = it.timestampMillis,
                        note = it.note
                    )
                }
            }
        }
    }

    fun observeUserSettings(): Flow<UserSettings> {
        val uid = currentUserId
        return if (!uid.isNullOrBlank()) {
            firestoreRepo.observeUserSettings(uid)
                .map { it ?: UserSettings() }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    throw (firestoreError ?: error)
                }
        } else {
            prefs.userSettingsFlow
        }
    }

    fun observePersistedAchievements(): Flow<Map<String, String?>> {
        val uid = currentUserId
        return if (!uid.isNullOrBlank()) {
            firestoreRepo.observeAchievements(uid)
                .map { list ->
                    list.filter { it.unlocked }.associate { it.id to it.unlockedDate }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    throw (firestoreError ?: error)
                }
        } else {
            dao.observeAchievements().map { list ->
                list.filter { it.unlocked }.associate { it.id to it.unlockedDate }
            }
        }
    }

    fun observeFocusSessions(): Flow<List<FocusSession>> {
        val uid = currentUserId
        return if (!uid.isNullOrBlank()) {
            firestoreRepo.observeFocusSessions(uid)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    throw (firestoreError ?: error)
                }
        } else {
            dao.observeFocusSessions().map { list ->
                list.map {
                    FocusSession(
                        id = it.id,
                        mode = FocusModeType.entries.firstOrNull { m -> m.name == it.mode } ?: FocusModeType.WORK,
                        durationMinutes = it.durationMinutes,
                        startTimeMillis = it.startTimeMillis,
                        endTimeMillis = it.endTimeMillis,
                        completed = it.completed
                    )
                }
            }
        }
    }

    fun observePlantProgress(): Flow<PlantProgress> {
        val uid = currentUserId
        return if (!uid.isNullOrBlank()) {
            firestoreRepo.observePlantProgress(uid)
                .map { it ?: PlantProgress() }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    throw (firestoreError ?: error)
                }
        } else {
            dao.observePlantProgress().map { entity ->
                if (entity == null) {
                    PlantProgress()
                } else {
                    PlantProgress(
                        currentStage = PlantStage.fromPoints(entity.growthPoints),
                        growthPoints = entity.growthPoints,
                        lastUpdatedMillis = entity.lastUpdatedMillis
                    )
                }
            }
        }
    }

    suspend fun addWaterIntake(
        quantityMl: Int,
        date: String,
        timestampMillis: Long = System.currentTimeMillis(),
        note: String? = null
    ): Result<WaterIntakeEntry> {
        val validated = HydrationCalculator.validateWaterAmountMl(quantityMl)
        if (validated.isFailure) return Result.failure(validated.exceptionOrNull()!!)

        val entry = WaterIntakeEntry(
            id = "w_${UUID.randomUUID().toString().replace("-", "").take(16)}",
            quantityMl = quantityMl,
            date = date,
            timestampMillis = timestampMillis,
            note = note?.trim()?.take(240)?.takeIf { it.isNotEmpty() }
        )

        dao.upsertWaterIntake(
            WaterIntakeEntity(
                id = entry.id,
                quantityMl = entry.quantityMl,
                date = entry.date,
                timestampMillis = entry.timestampMillis,
                note = entry.note
            )
        )

        val uid = currentUserId
        if (!uid.isNullOrBlank()) {
            val cloudResult = firestoreRepo.upsertWaterIntake(uid, entry, isNew = true)
            if (cloudResult.isFailure) return Result.failure(cloudResult.exceptionOrNull()!!)
        }
        return Result.success(entry)
    }

    suspend fun updateWaterIntake(entry: WaterIntakeEntry): Result<Unit> {
        val validated = HydrationCalculator.validateWaterAmountMl(entry.quantityMl)
        if (validated.isFailure) return Result.failure(validated.exceptionOrNull()!!)

        val cleanEntry = entry.copy(
            note = entry.note?.trim()?.take(240)?.takeIf { it.isNotEmpty() }
        )
        dao.upsertWaterIntake(
            WaterIntakeEntity(
                id = cleanEntry.id,
                quantityMl = cleanEntry.quantityMl,
                date = cleanEntry.date,
                timestampMillis = cleanEntry.timestampMillis,
                note = cleanEntry.note
            )
        )

        val uid = currentUserId
        if (!uid.isNullOrBlank()) {
            return firestoreRepo.upsertWaterIntake(uid, cleanEntry, isNew = false)
        }
        return Result.success(Unit)
    }

    suspend fun deleteWaterIntake(entryId: String): Result<Unit> {
        dao.deleteWaterIntakeById(entryId)
        val uid = currentUserId
        if (!uid.isNullOrBlank()) {
            return firestoreRepo.deleteWaterIntake(uid, entryId)
        }
        return Result.success(Unit)
    }

    suspend fun saveUserSettings(settings: UserSettings): Result<Unit> {
        prefs.saveUserSettings(settings)
        val uid = currentUserId
        if (!uid.isNullOrBlank()) {
            return firestoreRepo.saveUserSettings(uid, settings)
        }
        return Result.success(Unit)
    }

    suspend fun syncDerivedProgress(
        entries: List<WaterIntakeEntry>,
        settings: UserSettings,
        previouslyUnlockedDates: Map<String, String?>
    ) {
        val today = HydrationCalculator.todayDateString()
        val analytics = HydrationCalculator.calculateAnalytics(entries, settings.dailyGoalMl, today)
        val achievements = AchievementEngine.evaluateAchievements(
            entries = entries,
            analytics = analytics,
            previouslyUnlockedDates = previouslyUnlockedDates,
            todayDate = today
        )
        val unlockedPts = achievements.filter { it.unlocked }.sumOf { it.points }
        val plant = AchievementEngine.calculatePlantProgress(entries, settings.dailyGoalMl, unlockedPts)

        dao.upsertAchievements(
            achievements.map {
                AchievementEntity(
                    id = it.id,
                    name = it.name,
                    description = it.description,
                    points = it.points,
                    unlocked = it.unlocked,
                    unlockedDate = it.unlockedDate
                )
            }
        )
        dao.upsertPlantProgress(
            PlantProgressEntity(
                id = 1,
                currentStage = plant.currentStage.stageNumber,
                growthPoints = plant.growthPoints,
                lastUpdatedMillis = plant.lastUpdatedMillis
            )
        )

        val uid = currentUserId
        if (!uid.isNullOrBlank()) {
            firestoreRepo.saveAchievements(uid, achievements)
            firestoreRepo.savePlantProgress(uid, plant)
        }
    }

    suspend fun saveFocusSession(session: FocusSession): Result<Unit> {
        dao.upsertFocusSession(
            FocusSessionEntity(
                id = session.id,
                mode = session.mode.name,
                durationMinutes = session.durationMinutes,
                startTimeMillis = session.startTimeMillis,
                endTimeMillis = session.endTimeMillis,
                completed = session.completed
            )
        )
        val uid = currentUserId
        if (!uid.isNullOrBlank()) {
            return firestoreRepo.upsertFocusSession(uid, session)
        }
        return Result.success(Unit)
    }

    suspend fun setOnboardingCompleted(done: Boolean) {
        prefs.setOnboardingCompleted(done)
    }

    suspend fun setGuestModeActive(active: Boolean) {
        prefs.setGuestModeActive(active)
    }

    suspend fun resetAllData(): Result<Unit> {
        dao.clearWaterIntake()
        dao.clearAchievements()
        dao.clearFocusSessions()
        dao.clearPlantProgress()
        prefs.resetPreferences()
        val uid = currentUserId
        if (!uid.isNullOrBlank()) {
            return firestoreRepo.clearAllUserData(uid)
        }
        return Result.success(Unit)
    }

    fun buildCsvExport(entries: List<WaterIntakeEntry>): String {
        val header = "id,date,time,quantity_ml,note"
        val rows = entries.sortedByDescending { it.timestampMillis }.map { entry ->
            val timeStr = HydrationCalculator.formatTime(entry.timestampMillis)
            val escapedNote = (entry.note ?: "").replace("\"", "\"\"")
            "\"${entry.id}\",\"${entry.date}\",\"$timeStr\",${entry.quantityMl},\"$escapedNote\""
        }
        return (listOf(header) + rows).joinToString(separator = "\n")
    }
}
