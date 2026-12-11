package com.example.data.firebase

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class WaterIntakeDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val quantityMl: Long = 0L,
    val date: String = "",
    val timestampMillis: Long = 0L,
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserSettingsDoc(
    val userId: String = "",
    val userName: String = "Hydration Friend",
    val dailyGoalMl: Long = 2200L,
    val preferredUnit: String = "ML",
    val reminderEnabled: Boolean = true,
    val reminderPaused: Boolean = false,
    val reminderStartTime: String = "08:00",
    val reminderEndTime: String = "21:00",
    val reminderIntervalMinutes: Long = 90L,
    val wakeUpTime: String = "07:00",
    val sleepTime: String = "22:30",
    val themeMode: String = "SYSTEM",
    val weatherCity: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AchievementDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val achievementName: String = "",
    val description: String = "",
    val points: Long = 0L,
    val unlocked: Boolean = false,
    val unlockedDate: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FocusSessionDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mode: String = "WORK",
    val durationMinutes: Long = 45L,
    val startTimeMillis: Long = 0L,
    val endTimeMillis: Long = 0L,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlantProgressDoc(
    val userId: String = "",
    val currentStage: Long = 1L,
    val growthPoints: Long = 0L,
    val lastUpdatedMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
