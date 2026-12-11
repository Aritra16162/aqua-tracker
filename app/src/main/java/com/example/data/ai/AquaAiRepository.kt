package com.example.data.ai

import android.util.Log
import com.example.domain.HydrationCalculator
import com.example.domain.model.AchievementItem
import com.example.domain.model.HydrationAnalytics
import com.example.domain.model.PlantProgress
import com.example.domain.model.UserSettings
import com.example.domain.model.WaterIntakeEntry
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "AquaAiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class AquaChatMessage(
    val id: String,
    val isFromUser: Boolean,
    val text: String,
    val isFallbackSummary: Boolean = false
)

class AquaAiRepository {

    private fun buildSystemInstruction(): Content = content {
        text(
            """
            You are Aqua AI, the friendly hydration companion inside AquaTrack.
            Strict rules:
            1. Use ONLY the live hydration statistics provided in the user's context block. Never invent, guess, or extrapolate consumption figures.
            2. Answer clearly, concisely, and warmly in plain language. Use the user's preferred unit when helpful, and include exact ml figures when appropriate.
            3. Never diagnose medical conditions or prescribe personalized medical treatments. Remind users gently when asked medical questions that AquaTrack provides general wellness support only.
            4. If the user has 0 ml logged today or no history yet, state that accurately and encourage them warmly without inventing numbers.
            """.trimIndent()
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = buildSystemInstruction()
        )

    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun buildLiveStatsContext(
        settings: UserSettings,
        analytics: HydrationAnalytics,
        entries: List<WaterIntakeEntry>,
        plant: PlantProgress,
        achievements: List<AchievementItem>
    ): String {
        val today = analytics.todaySummary
        val unit = settings.preferredUnit
        val latestToday = entries.filter { it.date == today.date }.maxByOrNull { it.timestampMillis }
        val lastDrinkStr = latestToday?.let {
            "${HydrationCalculator.formatVolume(it.quantityMl, unit)} at ${HydrationCalculator.formatTime(it.timestampMillis)}"
        } ?: "No intake recorded today"
        val highestStr = analytics.highestDay?.takeIf { it.totalMl > 0 }?.let {
            "${HydrationCalculator.formatReadableDate(it.date)} (${HydrationCalculator.formatVolume(it.totalMl, unit)})"
        } ?: "No recorded days this week"
        val lowestStr = analytics.lowestDay?.let {
            "${HydrationCalculator.formatReadableDate(it.date)} (${HydrationCalculator.formatVolume(it.totalMl, unit)})"
        } ?: "No recorded days this week"
        val unlockedList = achievements.filter { it.unlocked }.joinToString { it.name }.ifBlank { "None yet" }

        return """
            [LIVE USER HYDRATION DATA — USE THESE EXACT NUMBERS]
            User name: ${settings.userName}
            Preferred display unit: ${unit.label}
            Today's date: ${today.date}
            Today's water consumed: ${today.totalMl} ml (${HydrationCalculator.formatVolume(today.totalMl, unit)})
            Daily goal: ${today.goalMl} ml (${HydrationCalculator.formatVolume(today.goalMl, unit)})
            Remaining today: ${today.remainingMl} ml (${HydrationCalculator.formatVolume(today.remainingMl, unit)})
            Today's completion percentage: ${today.percentage}%
            Last drink today: $lastDrinkStr
            Current hydration streak: ${analytics.currentStreakDays} days
            Total goal-completed days (all time): ${analytics.completedDaysCount} days
            Weekly total (last 7 days): ${analytics.weeklyTotalMl} ml (${HydrationCalculator.formatVolume(analytics.weeklyTotalMl, unit)})
            Weekly daily average: ${analytics.weeklyAverageMl} ml (${HydrationCalculator.formatVolume(analytics.weeklyAverageMl, unit)})
            Highest intake day (last 7 days): $highestStr
            Lowest active intake day (last 7 days): $lowestStr
            Virtual garden stage: Stage ${plant.currentStage.stageNumber} (${plant.currentStage.title}, ${plant.growthPoints} growth points)
            Unlocked achievements: $unlockedList
        """.trimIndent()
    }

    suspend fun streamReply(
        userPrompt: String,
        statsContext: String,
        priorHistory: List<AquaChatMessage>,
        onStreamingChunk: (String) -> Unit
    ): Result<String> {
        return try {
            val chatHistory = priorHistory.takeLast(8).map { msg ->
                content(if (msg.isFromUser) "user" else "model") {
                    text(msg.text)
                }
            }
            val contextualPrompt = "$statsContext\n\nUser question: $userPrompt"
            val fullReply = runWithFallback { model ->
                val chat = model.startChat(history = chatHistory)
                val buffer = StringBuilder()
                chat.sendMessageStream(contextualPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        onStreamingChunk(buffer.toString())
                    }
                }
                buffer.toString()
            }
            if (fullReply.isBlank()) {
                Result.failure(IllegalStateException("Gemini returned an empty response."))
            } else {
                Result.success(fullReply.trim())
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Aqua AI timed out after fallback", e)
            Result.failure(Exception("Aqua AI timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Aqua AI inference failed", e)
            Result.failure(e)
        }
    }

    fun generateLocalRuleBasedFallback(
        userPrompt: String,
        settings: UserSettings,
        analytics: HydrationAnalytics
    ): String {
        val q = userPrompt.lowercase()
        val unit = settings.preferredUnit
        val today = analytics.todaySummary
        val consumedStr = HydrationCalculator.formatVolume(today.totalMl, unit)
        val goalStr = HydrationCalculator.formatVolume(today.goalMl, unit)
        val remainingStr = HydrationCalculator.formatVolume(today.remainingMl, unit)
        val avgStr = HydrationCalculator.formatVolume(analytics.weeklyAverageMl, unit)

        return when {
            "remain" in q || "left" in q ->
                "You have $remainingStr remaining toward today's goal of $goalStr ($consumedStr consumed, ${today.percentage}% complete)."
            "today" in q || "consumed" in q || "much" in q ->
                "Today you have consumed $consumedStr out of your $goalStr goal (${today.percentage}% complete), with $remainingStr remaining."
            "average" in q || "weekly" in q ->
                "Your 7-day daily average is $avgStr, with a weekly total of ${HydrationCalculator.formatVolume(analytics.weeklyTotalMl, unit)}."
            "highest" in q || "best" in q || "most" in q -> {
                val high = analytics.highestDay?.takeIf { it.totalMl > 0 }
                if (high != null) {
                    "Your highest intake day this week was ${HydrationCalculator.formatReadableDate(high.date)} with ${HydrationCalculator.formatVolume(high.totalMl, unit)}."
                } else {
                    "You haven't recorded any water intake over the past 7 days yet."
                }
            }
            "streak" in q ->
                "Your current hydration streak is ${analytics.currentStreakDays} consecutive day(s) meeting your daily goal."
            "goal" in q || "complete" in q || "days" in q ->
                "You have completed your daily hydration goal on ${analytics.completedDaysCount} day(s) total."
            else ->
                "Here is your live hydration summary: $consumedStr consumed today (${today.percentage}% of $goalStr), $remainingStr remaining, ${analytics.currentStreakDays}-day streak, and a $avgStr weekly daily average."
        }
    }
}
