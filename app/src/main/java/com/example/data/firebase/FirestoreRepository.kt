package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.domain.model.AchievementItem
import com.example.domain.model.FocusModeType
import com.example.domain.model.FocusSession
import com.example.domain.model.PlantProgress
import com.example.domain.model.PlantStage
import com.example.domain.model.ThemeMode
import com.example.domain.model.UserSettings
import com.example.domain.model.VolumeUnit
import com.example.domain.model.WaterIntakeEntry
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUid: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        if (expectedUid != null && uid != expectedUid) {
            throw IllegalStateException("Signed-in user changed; refusing cross-user access.")
        }
        return uid
    }

    fun observeWaterIntakes(userId: String): Flow<List<WaterIntakeEntry>> = flow {
        requireUserId(userId)
        val path = "users/$userId/water_intake"
        emitAll(
            db.collection("users").document(userId).collection("water_intake")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WaterIntakeDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { doc ->
                        WaterIntakeEntry(
                            id = doc.id,
                            quantityMl = doc.quantityMl.toInt().coerceAtLeast(1),
                            date = doc.date,
                            timestampMillis = doc.timestampMillis,
                            note = doc.note
                        )
                    }.sortedByDescending { it.timestampMillis }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeUserSettings(userId: String): Flow<UserSettings?> = flow {
        requireUserId(userId)
        val docRef = db.collection("users").document(userId).collection("settings").document("preferences")
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) return@map null
                    val doc = snapshot.toObject(
                        UserSettingsDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: return@map null
                    UserSettings(
                        userName = doc.userName.ifBlank { "Hydration Friend" },
                        dailyGoalMl = doc.dailyGoalMl.toInt().coerceIn(500, 10000),
                        preferredUnit = VolumeUnit.entries.firstOrNull { it.name == doc.preferredUnit } ?: VolumeUnit.ML,
                        reminderEnabled = doc.reminderEnabled,
                        reminderPaused = doc.reminderPaused,
                        reminderStartTime = doc.reminderStartTime,
                        reminderEndTime = doc.reminderEndTime,
                        reminderIntervalMinutes = doc.reminderIntervalMinutes.toInt().coerceIn(15, 360),
                        wakeUpTime = doc.wakeUpTime,
                        sleepTime = doc.sleepTime,
                        themeMode = ThemeMode.entries.firstOrNull { it.name == doc.themeMode } ?: ThemeMode.SYSTEM,
                        weatherCity = doc.weatherCity.orEmpty()
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeAchievements(userId: String): Flow<List<AchievementItem>> = flow {
        requireUserId(userId)
        val path = "users/$userId/achievements"
        emitAll(
            db.collection("users").document(userId).collection("achievements")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AchievementDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { doc ->
                        AchievementItem(
                            id = doc.id,
                            name = doc.achievementName,
                            description = doc.description,
                            points = doc.points.toInt().coerceAtLeast(0),
                            unlocked = doc.unlocked,
                            unlockedDate = doc.unlockedDate
                        )
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeFocusSessions(userId: String): Flow<List<FocusSession>> = flow {
        requireUserId(userId)
        val path = "users/$userId/focus_sessions"
        emitAll(
            db.collection("users").document(userId).collection("focus_sessions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FocusSessionDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { doc ->
                        FocusSession(
                            id = doc.id,
                            mode = FocusModeType.entries.firstOrNull { it.name == doc.mode } ?: FocusModeType.WORK,
                            durationMinutes = doc.durationMinutes.toInt().coerceIn(5, 240),
                            startTimeMillis = doc.startTimeMillis,
                            endTimeMillis = doc.endTimeMillis,
                            completed = doc.completed
                        )
                    }.sortedByDescending { it.startTimeMillis }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePlantProgress(userId: String): Flow<PlantProgress?> = flow {
        requireUserId(userId)
        val docRef = db.collection("users").document(userId).collection("plant").document("progress")
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) return@map null
                    val doc = snapshot.toObject(
                        PlantProgressDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: return@map null
                    val pts = doc.growthPoints.toInt().coerceAtLeast(0)
                    PlantProgress(
                        currentStage = PlantStage.fromPoints(pts),
                        growthPoints = pts,
                        lastUpdatedMillis = doc.lastUpdatedMillis
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertWaterIntake(userId: String, entry: WaterIntakeEntry, isNew: Boolean): Result<Unit> {
        var docPath = "users/$userId/water_intake/${entry.id}"
        return try {
            val uid = requireUserId(userId)
            require(entry.id.isNotBlank()) { "Entry ID cannot be blank" }
            require(entry.quantityMl in 1..10000) { "Quantity must be between 1 and 10,000 ml" }
            val cleanNote = entry.note?.trim()?.take(240)?.takeIf { it.isNotEmpty() }
            val docRef = db.collection("users").document(uid).collection("water_intake").document(entry.id)
            docPath = docRef.path

            val exists = if (isNew) false else docRef.get().await().exists()
            if (!exists) {
                val payload = mapOf(
                    "userId" to uid,
                    "quantityMl" to entry.quantityMl.toLong(),
                    "date" to entry.date,
                    "timestampMillis" to entry.timestampMillis,
                    "note" to cleanNote,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val updatePayload = mutableMapOf<String, Any>(
                    "quantityMl" to entry.quantityMl.toLong(),
                    "date" to entry.date,
                    "timestampMillis" to entry.timestampMillis,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanNote != null) {
                    updatePayload["note"] = cleanNote
                } else {
                    updatePayload["note"] = FieldValue.delete()
                }
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteWaterIntake(userId: String, entryId: String): Result<Unit> {
        var docPath = "users/$userId/water_intake/$entryId"
        return try {
            val uid = requireUserId(userId)
            require(entryId.isNotBlank()) { "Entry ID must not be blank" }
            val docRef = db.collection("users").document(uid).collection("water_intake").document(entryId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveUserSettings(userId: String, settings: UserSettings): Result<Unit> {
        var docPath = "users/$userId/settings/preferences"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("settings").document("preferences")
            docPath = docRef.path
            val cleanCity = settings.weatherCity.trim().take(80).takeIf { it.isNotEmpty() }
            val cleanName = settings.userName.trim().ifBlank { "Hydration Friend" }.take(60)
            val exists = docRef.get().await().exists()
            if (!exists) {
                val payload = mapOf(
                    "userId" to uid,
                    "userName" to cleanName,
                    "dailyGoalMl" to settings.dailyGoalMl.coerceIn(500, 10000).toLong(),
                    "preferredUnit" to settings.preferredUnit.name,
                    "reminderEnabled" to settings.reminderEnabled,
                    "reminderPaused" to settings.reminderPaused,
                    "reminderStartTime" to settings.reminderStartTime,
                    "reminderEndTime" to settings.reminderEndTime,
                    "reminderIntervalMinutes" to settings.reminderIntervalMinutes.coerceIn(15, 360).toLong(),
                    "wakeUpTime" to settings.wakeUpTime,
                    "sleepTime" to settings.sleepTime,
                    "themeMode" to settings.themeMode.name,
                    "weatherCity" to cleanCity,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val updateMap = mutableMapOf<String, Any>(
                    "userName" to cleanName,
                    "dailyGoalMl" to settings.dailyGoalMl.coerceIn(500, 10000).toLong(),
                    "preferredUnit" to settings.preferredUnit.name,
                    "reminderEnabled" to settings.reminderEnabled,
                    "reminderPaused" to settings.reminderPaused,
                    "reminderStartTime" to settings.reminderStartTime,
                    "reminderEndTime" to settings.reminderEndTime,
                    "reminderIntervalMinutes" to settings.reminderIntervalMinutes.coerceIn(15, 360).toLong(),
                    "wakeUpTime" to settings.wakeUpTime,
                    "sleepTime" to settings.sleepTime,
                    "themeMode" to settings.themeMode.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanCity != null) {
                    updateMap["weatherCity"] = cleanCity
                } else {
                    updateMap["weatherCity"] = FieldValue.delete()
                }
                docRef.update(updateMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveAchievements(userId: String, items: List<AchievementItem>): Result<Unit> {
        var docPath = "users/$userId/achievements"
        return try {
            val uid = requireUserId(userId)
            val collection = db.collection("users").document(uid).collection("achievements")
            val existingDocs = collection.get().await().documents.associateBy { it.id }
            for (item in items) {
                val docRef = collection.document(item.id)
                docPath = docRef.path
                val existingDoc = existingDocs[item.id]
                if (existingDoc == null) {
                    val payload = mapOf(
                        "userId" to uid,
                        "achievementName" to item.name.take(80),
                        "description" to item.description.take(240),
                        "points" to item.points.toLong(),
                        "unlocked" to item.unlocked,
                        "unlockedDate" to item.unlockedDate,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }
                    docRef.set(payload).await()
                } else {
                    val wasUnlocked = existingDoc.getBoolean("unlocked") ?: false
                    if (wasUnlocked != item.unlocked) {
                        val updateMap = mutableMapOf<String, Any>(
                            "achievementName" to item.name.take(80),
                            "description" to item.description.take(240),
                            "points" to item.points.toLong(),
                            "unlocked" to item.unlocked,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        if (item.unlockedDate != null) {
                            updateMap["unlockedDate"] = item.unlockedDate
                        }
                        docRef.update(updateMap).await()
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertFocusSession(userId: String, session: FocusSession): Result<Unit> {
        var docPath = "users/$userId/focus_sessions/${session.id}"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("focus_sessions").document(session.id)
            docPath = docRef.path
            val exists = docRef.get().await().exists()
            if (!exists) {
                val payload = mapOf(
                    "userId" to uid,
                    "mode" to session.mode.name,
                    "durationMinutes" to session.durationMinutes.coerceIn(5, 240).toLong(),
                    "startTimeMillis" to session.startTimeMillis,
                    "endTimeMillis" to session.endTimeMillis.coerceAtLeast(session.startTimeMillis),
                    "completed" to session.completed,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "endTimeMillis" to session.endTimeMillis.coerceAtLeast(session.startTimeMillis),
                        "completed" to session.completed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun savePlantProgress(userId: String, progress: PlantProgress): Result<Unit> {
        var docPath = "users/$userId/plant/progress"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("plant").document("progress")
            docPath = docRef.path
            val exists = docRef.get().await().exists()
            if (!exists) {
                val payload = mapOf(
                    "userId" to uid,
                    "currentStage" to progress.currentStage.stageNumber.toLong(),
                    "growthPoints" to progress.growthPoints.toLong().coerceAtLeast(0L),
                    "lastUpdatedMillis" to progress.lastUpdatedMillis,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "currentStage" to progress.currentStage.stageNumber.toLong(),
                        "growthPoints" to progress.growthPoints.toLong().coerceAtLeast(0L),
                        "lastUpdatedMillis" to progress.lastUpdatedMillis,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearAllUserData(userId: String): Result<Unit> {
        var docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val userDoc = db.collection("users").document(uid)
            listOf("water_intake", "achievements", "focus_sessions").forEach { sub ->
                docPath = "users/$uid/$sub"
                val docs = userDoc.collection(sub).get().await().documents
                docs.forEach { it.reference.delete().await() }
            }
            docPath = "users/$uid/plant/progress"
            userDoc.collection("plant").document("progress").delete().await()
            docPath = "users/$uid/settings/preferences"
            userDoc.collection("settings").document("preferences").delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
