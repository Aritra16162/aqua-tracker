package com.example

import com.example.data.ai.AquaAiRepository
import com.example.domain.AchievementEngine
import com.example.domain.HydrationCalculator
import com.example.domain.model.PlantStage
import com.example.domain.model.UserSettings
import com.example.domain.model.VolumeUnit
import com.example.domain.model.WaterIntakeEntry
import com.example.notifications.HydrationReminderScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class HydrationDomainTest {

    @Test
    fun `summarizeDay computes totals, progress, and clamps remaining at zero`() {
        val entries = listOf(
            WaterIntakeEntry("1", 500, "2026-12-11", 1000L),
            WaterIntakeEntry("2", 750, "2026-12-11", 2000L),
            WaterIntakeEntry("3", 250, "2026-12-10", 500L)
        )
        val half = HydrationCalculator.summarizeDay("2026-12-11", entries, 2500)
        assertEquals(1250, half.totalMl)
        assertEquals(50, half.percentage)
        assertEquals(1250, half.remainingMl)
        assertFalse(half.goalCompleted)

        val exceeded = HydrationCalculator.summarizeDay("2026-12-11", entries, 1000)
        assertEquals(1250, exceeded.totalMl)
        assertEquals(125, exceeded.percentage)
        assertEquals(0, exceeded.remainingMl)
        assertTrue(exceeded.goalCompleted)
    }

    @Test
    fun `validateWaterAmountMl rejects zero, negative, and excessive entries`() {
        assertTrue(HydrationCalculator.validateWaterAmountMl(0).isFailure)
        assertTrue(HydrationCalculator.validateWaterAmountMl(-250).isFailure)
        assertTrue(HydrationCalculator.validateWaterAmountMl(15000).isFailure)
        assertTrue(HydrationCalculator.validateWaterAmountMl(500).isSuccess)
    }

    @Test
    fun `unit formatting converts ml to fl oz without mutating stored ml`() {
        val mlLabel = HydrationCalculator.formatVolume(500, VolumeUnit.ML)
        val ozLabel = HydrationCalculator.formatVolume(500, VolumeUnit.FL_OZ)
        assertEquals("500 ml", mlLabel)
        assertTrue(ozLabel.contains("16.9 fl oz"))
    }

    @Test
    fun `analytics computes 3-day streak, weekly average, and achievements accurately`() {
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 11, 12, 0, 0)
        }.timeInMillis
        val d0 = HydrationCalculator.dateStringOffsetDays(0, now)
        val d1 = HydrationCalculator.dateStringOffsetDays(-1, now)
        val d2 = HydrationCalculator.dateStringOffsetDays(-2, now)

        val entries = listOf(
            WaterIntakeEntry("a", 2000, d0, now),
            WaterIntakeEntry("b", 2200, d1, now - 86_400_000L),
            WaterIntakeEntry("c", 2500, d2, now - 172_800_000L)
        )
        val analytics = HydrationCalculator.calculateAnalytics(entries, 2000, d0, now)
        assertEquals(3, analytics.currentStreakDays)
        assertEquals(3, analytics.completedDaysCount)
        assertEquals(6700, analytics.weeklyTotalMl)
        assertEquals(d2, analytics.highestDay?.date)

        val achievements = AchievementEngine.evaluateAchievements(entries, analytics, emptyMap(), d0)
        assertTrue(achievements.first { it.id == "first_drop" }.unlocked)
        assertTrue(achievements.first { it.id == "hydration_hero" }.unlocked)
        assertTrue(achievements.first { it.id == "streak_3_day" }.unlocked)

        val plant = AchievementEngine.calculatePlantProgress(entries, 2000, 175, now)
        assertTrue(plant.growthPoints >= 250)
        assertTrue(plant.currentStage.stageNumber >= PlantStage.YOUNG_PLANT.stageNumber)
    }

    @Test
    fun `reminder window respects sleep hours`() {
        assertTrue(
            HydrationReminderScheduler.isWithinActiveWindow(
                nowHour = 14, nowMinute = 30,
                startStr = "08:00", endStr = "21:00",
                wakeStr = "07:00", sleepStr = "22:30"
            )
        )
        assertFalse(
            HydrationReminderScheduler.isWithinActiveWindow(
                nowHour = 23, nowMinute = 15,
                startStr = "08:00", endStr = "21:00",
                wakeStr = "07:00", sleepStr = "22:30"
            )
        )
    }

    @Test
    fun `local AI fallback uses real calculated stats`() {
        val entries = listOf(WaterIntakeEntry("1", 750, "2026-12-11", 1000L))
        val analytics = HydrationCalculator.calculateAnalytics(entries, 2000, "2026-12-11")
        val reply = AquaAiRepository().generateLocalRuleBasedFallback(
            userPrompt = "How much water have I consumed today?",
            settings = UserSettings(dailyGoalMl = 2000),
            analytics = analytics
        )
        assertTrue(reply.contains("750 ml"))
        assertTrue(reply.contains("2000 ml"))
    }
}
