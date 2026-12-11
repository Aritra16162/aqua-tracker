package com.example.domain

import com.example.domain.model.DailyHydrationSummary
import com.example.domain.model.HydrationAnalytics
import com.example.domain.model.VolumeUnit
import com.example.domain.model.WaterIntakeEntry
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

object HydrationCalculator {
    const val ML_PER_FL_OZ = 29.5735

    private val dateFormatter: SimpleDateFormat
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private val timeFormatter: SimpleDateFormat
        get() = SimpleDateFormat("hh:mm a", Locale.getDefault())

    private val readableDateFormatter: SimpleDateFormat
        get() = SimpleDateFormat("EEE, MMM d", Locale.getDefault())

    fun todayDateString(nowMillis: Long = System.currentTimeMillis()): String =
        dateFormatter.format(Date(nowMillis))

    fun dateStringOffsetDays(daysOffset: Int, nowMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, daysOffset)
        }
        return dateFormatter.format(cal.time)
    }

    fun formatReadableDate(dateStr: String): String {
        return try {
            val parsed = dateFormatter.parse(dateStr) ?: return dateStr
            readableDateFormatter.format(parsed)
        } catch (_: Exception) {
            dateStr
        }
    }

    fun formatTime(timestampMillis: Long): String =
        timeFormatter.format(Date(timestampMillis))

    fun formatVolume(ml: Int, unit: VolumeUnit): String {
        val safeMl = max(0, ml)
        return when (unit) {
            VolumeUnit.ML -> "$safeMl ml"
            VolumeUnit.FL_OZ -> {
                val oz = safeMl / ML_PER_FL_OZ
                String.format(Locale.US, "%.1f fl oz", oz)
            }
        }
    }

    fun toMillilitres(displayValue: Double, unit: VolumeUnit): Int {
        if (displayValue <= 0.0) return 0
        return when (unit) {
            VolumeUnit.ML -> displayValue.roundToInt()
            VolumeUnit.FL_OZ -> (displayValue * ML_PER_FL_OZ).roundToInt()
        }
    }

    fun summarizeDay(
        date: String,
        entries: List<WaterIntakeEntry>,
        goalMl: Int
    ): DailyHydrationSummary {
        val safeGoal = max(1, goalMl)
        val dayEntries = entries.filter { it.date == date && it.quantityMl > 0 }
        val total = dayEntries.sumOf { it.quantityMl }
        val rawProgress = total.toFloat() / safeGoal.toFloat()
        val percentage = (rawProgress * 100f).roundToInt()
        val remaining = max(0, safeGoal - total)
        return DailyHydrationSummary(
            date = date,
            totalMl = total,
            goalMl = safeGoal,
            progress = rawProgress,
            percentage = percentage,
            remainingMl = remaining,
            goalCompleted = total >= safeGoal,
            entryCount = dayEntries.size
        )
    }

    fun calculateAnalytics(
        entries: List<WaterIntakeEntry>,
        goalMl: Int,
        todayDate: String = todayDateString(),
        nowMillis: Long = System.currentTimeMillis()
    ): HydrationAnalytics {
        val safeGoal = max(1, goalMl)
        val validEntries = entries.filter { it.quantityMl > 0 }
        val byDate = validEntries.groupBy { it.date }

        val todaySummary = summarizeDay(todayDate, validEntries, safeGoal)

        val weeklyDates = (-6..0).map { offset -> dateStringOffsetDays(offset, nowMillis) }
        val weeklySeries = weeklyDates.map { date ->
            summarizeDay(date, byDate[date].orEmpty(), safeGoal)
        }

        val monthlyDates = (-29..0).map { offset -> dateStringOffsetDays(offset, nowMillis) }
        val monthlySeries = monthlyDates.map { date ->
            summarizeDay(date, byDate[date].orEmpty(), safeGoal)
        }

        val weeklyTotalMl = weeklySeries.sumOf { it.totalMl }
        val weeklyAverageMl = (weeklyTotalMl / 7.0).roundToInt()

        val activeWeeklyDays = weeklySeries.filter { it.totalMl > 0 }
        val highestDay = (if (activeWeeklyDays.isNotEmpty()) activeWeeklyDays else weeklySeries)
            .maxByOrNull { it.totalMl }
        val lowestDay = activeWeeklyDays.minByOrNull { it.totalMl }

        // Streak calculation: consecutive days ending today (or yesterday if today not completed yet)
        val streak = calculateStreak(byDate, safeGoal, todayDate, nowMillis)
        val completedDaysCount = byDate.keys.count { date ->
            summarizeDay(date, byDate[date].orEmpty(), safeGoal).goalCompleted
        }

        val cal = Calendar.getInstance()
        val hourlyTotals = IntArray(24)
        byDate[todayDate].orEmpty().forEach { entry ->
            cal.timeInMillis = entry.timestampMillis
            val hour = cal.get(Calendar.HOUR_OF_DAY).coerceIn(0, 23)
            hourlyTotals[hour] += entry.quantityMl
        }
        val hourlyTodaySeries = (0..23).map { hour -> hour to hourlyTotals[hour] }

        return HydrationAnalytics(
            todaySummary = todaySummary,
            currentStreakDays = streak,
            completedDaysCount = completedDaysCount,
            weeklyTotalMl = weeklyTotalMl,
            weeklyAverageMl = weeklyAverageMl,
            highestDay = highestDay,
            lowestDay = lowestDay,
            weeklySeries = weeklySeries,
            monthlySeries = monthlySeries,
            hourlyTodaySeries = hourlyTodaySeries
        )
    }

    fun calculateStreak(
        byDate: Map<String, List<WaterIntakeEntry>>,
        goalMl: Int,
        todayDate: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Int {
        val safeGoal = max(1, goalMl)
        val todayComplete = summarizeDay(todayDate, byDate[todayDate].orEmpty(), safeGoal).goalCompleted
        var offset = if (todayComplete) 0 else -1
        var streak = 0
        while (offset >= -365) {
            val d = dateStringOffsetDays(offset, nowMillis)
            val summary = summarizeDay(d, byDate[d].orEmpty(), safeGoal)
            if (summary.goalCompleted) {
                streak++
                offset--
            } else {
                break
            }
        }
        return streak
    }

    fun validateWaterAmountMl(amountMl: Int): Result<Int> {
        return when {
            amountMl <= 0 -> Result.failure(IllegalArgumentException("Please enter a positive water amount."))
            amountMl > 10000 -> Result.failure(IllegalArgumentException("Single entry cannot exceed 10,000 ml."))
            else -> Result.success(amountMl)
        }
    }
}
