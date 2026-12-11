package com.example.domain.model

enum class VolumeUnit(val label: String) {
    ML("ml"),
    FL_OZ("fl oz")
}

enum class ThemeMode(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
    SYSTEM("System Default")
}

enum class FocusModeType(val title: String, val defaultMinutes: Int, val reminderTip: String) {
    STUDY("Study Mode", 45, "Sip gently between study blocks without breaking concentration."),
    WORK("Work Mode", 60, "Hydrate during deep work transitions every hour."),
    MEETING("Meeting Mode", 30, "Reminders pause during your meeting and prompt right after.")
}

enum class PlantStage(
    val stageNumber: Int,
    val title: String,
    val minPoints: Int,
    val subtitle: String
) {
    SEED(1, "Seed", 0, "Your hydration journey begins with a hopeful seed."),
    SMALL_SPROUT(2, "Small Sprout", 100, "Tiny green shoots emerge from consistent sips."),
    YOUNG_PLANT(3, "Young Plant", 250, "Fresh leaves unfurl as daily habits take root."),
    GROWING_PLANT(4, "Growing Plant", 500, "Strong stems and lush foliage thrive."),
    FLOWERING_PLANT(5, "Flowering Plant", 900, "Radiant blossoms reward your steady rhythm."),
    MATURE_GARDEN(6, "Mature Garden", 1500, "A flourishing botanical oasis of lasting wellness.");

    companion object {
        fun fromPoints(points: Int): PlantStage =
            entries.lastOrNull { points >= it.minPoints } ?: SEED

        fun nextStage(current: PlantStage): PlantStage? =
            entries.firstOrNull { it.stageNumber == current.stageNumber + 1 }
    }
}

data class WaterIntakeEntry(
    val id: String,
    val quantityMl: Int,
    val date: String, // YYYY-MM-DD
    val timestampMillis: Long,
    val note: String? = null
)

data class UserSettings(
    val userName: String = "Hydration Friend",
    val dailyGoalMl: Int = 2200,
    val preferredUnit: VolumeUnit = VolumeUnit.ML,
    val reminderEnabled: Boolean = true,
    val reminderPaused: Boolean = false,
    val reminderStartTime: String = "08:00",
    val reminderEndTime: String = "21:00",
    val reminderIntervalMinutes: Int = 90,
    val wakeUpTime: String = "07:00",
    val sleepTime: String = "22:30",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val weatherCity: String = ""
)

data class AchievementItem(
    val id: String,
    val name: String,
    val description: String,
    val points: Int,
    val unlocked: Boolean,
    val unlockedDate: String? = null,
    val progressFraction: Float = 0f,
    val progressLabel: String = ""
)

data class FocusSession(
    val id: String,
    val mode: FocusModeType,
    val durationMinutes: Int,
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val completed: Boolean
)

data class PlantProgress(
    val currentStage: PlantStage = PlantStage.SEED,
    val growthPoints: Int = 0,
    val lastUpdatedMillis: Long = System.currentTimeMillis()
)

data class DailyHydrationSummary(
    val date: String,
    val totalMl: Int,
    val goalMl: Int,
    val progress: Float,
    val percentage: Int,
    val remainingMl: Int,
    val goalCompleted: Boolean,
    val entryCount: Int
)

data class HydrationAnalytics(
    val todaySummary: DailyHydrationSummary,
    val currentStreakDays: Int,
    val completedDaysCount: Int,
    val weeklyTotalMl: Int,
    val weeklyAverageMl: Int,
    val highestDay: DailyHydrationSummary?,
    val lowestDay: DailyHydrationSummary?,
    val weeklySeries: List<DailyHydrationSummary>,
    val monthlySeries: List<DailyHydrationSummary>,
    val hourlyTodaySeries: List<Pair<Int, Int>>
)

data class WeatherInfo(
    val available: Boolean,
    val city: String = "",
    val temperatureCelsius: Double? = null,
    val condition: String = "",
    val suggestion: String = "",
    val unavailableReason: String = ""
)

data class HydrationChallenge(
    val id: String,
    val title: String,
    val description: String,
    val current: Int,
    val target: Int,
    val rewardPoints: Int,
    val completed: Boolean
)
