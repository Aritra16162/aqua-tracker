package com.example.domain

import com.example.domain.model.AchievementItem
import com.example.domain.model.HydrationAnalytics
import com.example.domain.model.HydrationChallenge
import com.example.domain.model.PlantProgress
import com.example.domain.model.PlantStage
import com.example.domain.model.WaterIntakeEntry
import kotlin.math.min

object AchievementEngine {

    fun evaluateAchievements(
        entries: List<WaterIntakeEntry>,
        analytics: HydrationAnalytics,
        previouslyUnlockedDates: Map<String, String?>,
        todayDate: String
    ): List<AchievementItem> {
        val validEntries = entries.filter { it.quantityMl > 0 }
        val distinctLoggedDays = validEntries.map { it.date }.distinct().size
        val weeklyGoalDays = analytics.weeklySeries.count { it.goalCompleted }

        val defs = listOf(
            Triple("first_drop", "First Drop", "Record your very first water intake.") to Triple(
                25,
                validEntries.isNotEmpty(),
                if (validEntries.isNotEmpty()) 1f else 0f
            ) to "${min(1, validEntries.size)} / 1 log",

            Triple("hydration_hero", "Hydration Hero", "Complete 100% of your daily hydration goal.") to Triple(
                50,
                analytics.completedDaysCount >= 1 || analytics.todaySummary.goalCompleted,
                min(1f, analytics.todaySummary.progress)
            ) to "${min(100, analytics.todaySummary.percentage)}%",

            Triple("streak_3_day", "3-Day Streak", "Hit your daily goal 3 days in a row.") to Triple(
                100,
                analytics.currentStreakDays >= 3 || previouslyUnlockedDates.containsKey("streak_3_day"),
                min(1f, analytics.currentStreakDays / 3f)
            ) to "${min(3, analytics.currentStreakDays)} / 3 days",

            Triple("consistency_champion", "Consistency Champion", "Log hydration on 7 different days.") to Triple(
                150,
                distinctLoggedDays >= 7 || previouslyUnlockedDates.containsKey("consistency_champion"),
                min(1f, distinctLoggedDays / 7f)
            ) to "${min(7, distinctLoggedDays)} / 7 days",

            Triple("weekly_warrior", "Weekly Warrior", "Complete your daily goal at least 5 days in a week.") to Triple(
                200,
                weeklyGoalDays >= 5 || previouslyUnlockedDates.containsKey("weekly_warrior"),
                min(1f, weeklyGoalDays / 5f)
            ) to "${min(5, weeklyGoalDays)} / 5 goal days"
        )

        return defs.map { (meta, progressLabel) ->
            val (identity, status) = meta
            val (id, name, desc) = identity
            val (points, unlockedNow, fraction) = status
            val existingDate = previouslyUnlockedDates[id]
            val unlocked = unlockedNow || existingDate != null
            AchievementItem(
                id = id,
                name = name,
                description = desc,
                points = points,
                unlocked = unlocked,
                unlockedDate = existingDate ?: if (unlocked) todayDate else null,
                progressFraction = if (unlocked) 1f else fraction,
                progressLabel = if (unlocked) "Unlocked" else progressLabel
            )
        }
    }

    fun buildChallenges(
        analytics: HydrationAnalytics
    ): List<HydrationChallenge> {
        val todayPct = min(100, analytics.todaySummary.percentage)
        val weeklyGoalDays = analytics.weeklySeries.count { it.goalCompleted }
        val todayLogs = analytics.todaySummary.entryCount
        return listOf(
            HydrationChallenge(
                id = "daily_goal",
                title = "Daily Goal Sprint",
                description = "Reach 100% of your hydration target today",
                current = todayPct,
                target = 100,
                rewardPoints = 50,
                completed = analytics.todaySummary.goalCompleted
            ),
            HydrationChallenge(
                id = "daily_steady",
                title = "Steady Sipper",
                description = "Log at least 4 hydration entries today",
                current = min(4, todayLogs),
                target = 4,
                rewardPoints = 30,
                completed = todayLogs >= 4
            ),
            HydrationChallenge(
                id = "weekly_5_days",
                title = "Weekly Hydration Rhythm",
                description = "Complete your daily goal 5 times this week",
                current = min(5, weeklyGoalDays),
                target = 5,
                rewardPoints = 150,
                completed = weeklyGoalDays >= 5
            )
        )
    }

    fun calculatePlantProgress(
        entries: List<WaterIntakeEntry>,
        goalMl: Int,
        unlockedAchievementPoints: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): PlantProgress {
        val validEntries = entries.filter { it.quantityMl > 0 }
        val logPoints = validEntries.size * 15
        val completedDays = validEntries.groupBy { it.date }.count { (date, list) ->
            HydrationCalculator.summarizeDay(date, list, goalMl).goalCompleted
        }
        val goalBonusPoints = completedDays * 60
        val totalPoints = logPoints + goalBonusPoints + unlockedAchievementPoints
        val stage = PlantStage.fromPoints(totalPoints)
        return PlantProgress(
            currentStage = stage,
            growthPoints = totalPoints,
            lastUpdatedMillis = nowMillis
        )
    }
}
