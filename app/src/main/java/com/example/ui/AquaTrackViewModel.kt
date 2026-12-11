package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AquaAiRepository
import com.example.data.ai.AquaChatMessage
import com.example.data.repository.HydrationRepository
import com.example.data.weather.WeatherRepository
import com.example.domain.AchievementEngine
import com.example.domain.HydrationCalculator
import com.example.domain.model.AchievementItem
import com.example.domain.model.FocusModeType
import com.example.domain.model.FocusSession
import com.example.domain.model.HydrationAnalytics
import com.example.domain.model.HydrationChallenge
import com.example.domain.model.PlantProgress
import com.example.domain.model.UserSettings
import com.example.domain.model.WaterIntakeEntry
import com.example.domain.model.WeatherInfo
import com.example.notifications.HydrationReminderScheduler
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface DataLoadState {
    data object Loading : DataLoadState
    data object Ready : DataLoadState
    data class Error(val message: String) : DataLoadState
}

sealed interface AiStreamState {
    data object Idle : AiStreamState
    data object Loading : AiStreamState
    data class Streaming(val partialText: String) : AiStreamState
    data class Error(val message: String, val fallbackReply: String) : AiStreamState
}

data class ActiveFocusState(
    val session: FocusSession,
    val remainingSeconds: Int,
    val paused: Boolean
)

data class AquaTrackUiState(
    val loadState: DataLoadState = DataLoadState.Loading,
    val settings: UserSettings = UserSettings(),
    val entries: List<WaterIntakeEntry> = emptyList(),
    val analytics: HydrationAnalytics = HydrationCalculator.calculateAnalytics(emptyList(), 2200),
    val achievements: List<AchievementItem> = emptyList(),
    val challenges: List<HydrationChallenge> = emptyList(),
    val plantProgress: PlantProgress = PlantProgress(),
    val focusSessions: List<FocusSession> = emptyList(),
    val activeFocus: ActiveFocusState? = null,
    val weatherInfo: WeatherInfo = WeatherInfo(available = false),
    val lastAddedEntry: WaterIntakeEntry? = null,
    val bannerMessage: String? = null,
    val errorMessage: String? = null,
    val aiMessages: List<AquaChatMessage> = emptyList(),
    val aiStreamState: AiStreamState = AiStreamState.Idle,
    val isWeatherConfigured: Boolean = false
)

class AquaTrackViewModel(
    private val appContext: Context,
    private val repository: HydrationRepository,
    private val aquaAiRepository: AquaAiRepository = AquaAiRepository(),
    private val weatherRepository: WeatherRepository = WeatherRepository()
) : ViewModel() {

    private val _selectedDate = MutableStateFlow(HydrationCalculator.todayDateString())
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    private val _activeFocus = MutableStateFlow<ActiveFocusState?>(null)
    private val _weatherInfo = MutableStateFlow(
        WeatherInfo(
            available = false,
            unavailableReason = if (weatherRepository.isWeatherConfigured()) {
                "Enter a city in Settings to load local weather."
            } else {
                "Weather API credentials are not configured. Set WEATHER_API_KEY in AI Studio Secrets to enable temperature-based tips."
            }
        )
    )
    private val _lastAddedEntry = MutableStateFlow<WaterIntakeEntry?>(null)
    private val _bannerMessage = MutableStateFlow<String?>(null)
    private val _errorMessage = MutableStateFlow<String?>(null)
    private val _aiMessages = MutableStateFlow<List<AquaChatMessage>>(
        listOf(
            AquaChatMessage(
                id = "welcome",
                isFromUser = false,
                text = "Hi! I'm Aqua AI. Ask me about your water intake today, weekly average, streak, or goal progress."
            )
        )
    )
    private val _aiStreamState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)

    private var focusTimerJob: Job? = null

    private data class CoreSnapshot(
        val entries: List<WaterIntakeEntry>,
        val settings: UserSettings,
        val unlockedDates: Map<String, String?>,
        val focusSessions: List<FocusSession>,
        val plantProgress: PlantProgress
    )

    private val coreFlow = combine(
        repository.observeWaterIntakes(),
        repository.observeUserSettings(),
        repository.observePersistedAchievements(),
        repository.observeFocusSessions(),
        repository.observePlantProgress()
    ) { entries, settings, unlockedDates, focusSessions, plantProgress ->
        CoreSnapshot(entries, settings, unlockedDates, focusSessions, plantProgress)
    }

    val uiState: StateFlow<AquaTrackUiState> = combine(
        coreFlow,
        _activeFocus,
        _weatherInfo,
        _lastAddedEntry,
        combine(_bannerMessage, _errorMessage, _aiMessages, _aiStreamState) { b, e, m, s ->
            Quadruple(b, e, m, s)
        }
    ) { core, focus, weather, lastAdded, extras ->
        val today = HydrationCalculator.todayDateString()
        val analytics = HydrationCalculator.calculateAnalytics(
            entries = core.entries,
            goalMl = core.settings.dailyGoalMl,
            todayDate = today
        )
        val achievements = AchievementEngine.evaluateAchievements(
            entries = core.entries,
            analytics = analytics,
            previouslyUnlockedDates = core.unlockedDates,
            todayDate = today
        )
        val challenges = AchievementEngine.buildChallenges(analytics)
        val unlockedPoints = achievements.filter { it.unlocked }.sumOf { it.points }
        val computedPlant = AchievementEngine.calculatePlantProgress(
            entries = core.entries,
            goalMl = core.settings.dailyGoalMl,
            unlockedAchievementPoints = unlockedPoints
        )

        AquaTrackUiState(
            loadState = DataLoadState.Ready,
            settings = core.settings,
            entries = core.entries,
            analytics = analytics,
            achievements = achievements,
            challenges = challenges,
            plantProgress = if (computedPlant.growthPoints >= core.plantProgress.growthPoints) {
                computedPlant
            } else {
                core.plantProgress
            },
            focusSessions = core.focusSessions,
            activeFocus = focus,
            weatherInfo = weather,
            lastAddedEntry = lastAdded,
            bannerMessage = extras.first,
            errorMessage = extras.second,
            aiMessages = extras.third,
            aiStreamState = extras.fourth,
            isWeatherConfigured = weatherRepository.isWeatherConfigured()
        )
    }.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.w(TAG, "Error observing hydration state", root)
        emit(
            AquaTrackUiState(
                loadState = DataLoadState.Error(root.localizedMessage ?: "Failed to load hydration data"),
                isWeatherConfigured = weatherRepository.isWeatherConfigured()
            )
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = AquaTrackUiState(isWeatherConfigured = weatherRepository.isWeatherConfigured())
    )

    init {
        viewModelScope.launch {
            repository.observeUserSettings()
                .catch { error ->
                    if (error is CancellationException) throw error
                    Log.w(TAG, "Settings observer error", error)
                }
                .collect { settings ->
                    HydrationReminderScheduler.scheduleReminders(
                        context = appContext,
                        intervalMinutes = settings.reminderIntervalMinutes,
                        enabled = settings.reminderEnabled,
                        paused = settings.reminderPaused
                    )
                    if (settings.weatherCity.isNotBlank() && weatherRepository.isWeatherConfigured()) {
                        _weatherInfo.value = weatherRepository.fetchWeather(settings.weatherCity)
                    }
                }
        }
    }

    fun selectDate(dateStr: String) {
        _selectedDate.value = dateStr
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun addWater(
        amountMl: Int,
        date: String = HydrationCalculator.todayDateString(),
        note: String? = null
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val entryTimestamp = if (date == HydrationCalculator.todayDateString()) {
                now
            } else {
                // Noon on historical date or current time-of-day mapped safely
                now
            }
            val result = repository.addWaterIntake(
                quantityMl = amountMl,
                date = date,
                timestampMillis = entryTimestamp,
                note = note
            )
            result.onSuccess { added ->
                _lastAddedEntry.value = added
                val current = uiState.value
                val updatedEntries = current.entries + added
                repository.syncDerivedProgress(
                    entries = updatedEntries,
                    settings = current.settings,
                    previouslyUnlockedDates = current.achievements
                        .filter { it.unlocked }
                        .associate { it.id to it.unlockedDate }
                )
                val unit = current.settings.preferredUnit
                _bannerMessage.value = "Added ${HydrationCalculator.formatVolume(added.quantityMl, unit)}"
            }.onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: "Could not add water intake."
            }
        }
    }

    fun undoLastAdd() {
        val last = _lastAddedEntry.value ?: return
        _lastAddedEntry.value = null
        deleteWater(last.id)
    }

    fun updateWater(entry: WaterIntakeEntry) {
        viewModelScope.launch {
            val result = repository.updateWaterIntake(entry)
            result.onSuccess {
                val current = uiState.value
                val updatedEntries = current.entries.map { if (it.id == entry.id) entry else it }
                repository.syncDerivedProgress(
                    entries = updatedEntries,
                    settings = current.settings,
                    previouslyUnlockedDates = current.achievements
                        .filter { it.unlocked }
                        .associate { it.id to it.unlockedDate }
                )
                _bannerMessage.value = "Updated intake record."
            }.onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: "Could not update record."
            }
        }
    }

    fun deleteWater(entryId: String) {
        viewModelScope.launch {
            val result = repository.deleteWaterIntake(entryId)
            result.onSuccess {
                val current = uiState.value
                val updatedEntries = current.entries.filterNot { it.id == entryId }
                repository.syncDerivedProgress(
                    entries = updatedEntries,
                    settings = current.settings,
                    previouslyUnlockedDates = current.achievements
                        .filter { it.unlocked }
                        .associate { it.id to it.unlockedDate }
                )
                _bannerMessage.value = "Entry removed."
            }.onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: "Could not delete record."
            }
        }
    }

    fun saveSettings(updated: UserSettings) {
        viewModelScope.launch {
            val result = repository.saveUserSettings(updated)
            result.onSuccess {
                HydrationReminderScheduler.scheduleReminders(
                    context = appContext,
                    intervalMinutes = updated.reminderIntervalMinutes,
                    enabled = updated.reminderEnabled,
                    paused = updated.reminderPaused
                )
                val current = uiState.value
                repository.syncDerivedProgress(
                    entries = current.entries,
                    settings = updated,
                    previouslyUnlockedDates = current.achievements
                        .filter { it.unlocked }
                        .associate { it.id to it.unlockedDate }
                )
                _bannerMessage.value = "Preferences saved."
            }.onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: "Failed to save settings."
            }
        }
    }

    fun refreshWeather() {
        viewModelScope.launch {
            val city = uiState.value.settings.weatherCity
            _weatherInfo.value = weatherRepository.fetchWeather(city)
        }
    }

    fun startFocusSession(mode: FocusModeType, durationMinutes: Int) {
        val safeMinutes = durationMinutes.coerceIn(5, 240)
        val start = System.currentTimeMillis()
        val end = start + safeMinutes * 60_000L
        val session = FocusSession(
            id = "f_${UUID.randomUUID().toString().replace("-", "").take(14)}",
            mode = mode,
            durationMinutes = safeMinutes,
            startTimeMillis = start,
            endTimeMillis = end,
            completed = false
        )
        viewModelScope.launch {
            repository.saveFocusSession(session)
        }
        _activeFocus.value = ActiveFocusState(
            session = session,
            remainingSeconds = safeMinutes * 60,
            paused = false
        )
        startFocusTicker()
    }

    fun toggleFocusPause() {
        val current = _activeFocus.value ?: return
        _activeFocus.value = current.copy(paused = !current.paused)
    }

    fun stopFocusSession(markCompleted: Boolean = false) {
        focusTimerJob?.cancel()
        val current = _activeFocus.value ?: return
        _activeFocus.value = null
        val finished = current.session.copy(
            endTimeMillis = System.currentTimeMillis(),
            completed = markCompleted
        )
        viewModelScope.launch {
            repository.saveFocusSession(finished)
        }
        if (markCompleted) {
            HydrationReminderScheduler.showHydrationNotification(
                context = appContext,
                title = "${finished.mode.title} Complete!",
                body = "Great focus! Take a refreshing sip of water."
            )
            _bannerMessage.value = "${finished.mode.title} completed — great time for a hydration break!"
        }
    }

    private fun startFocusTicker() {
        focusTimerJob?.cancel()
        focusTimerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val current = _activeFocus.value ?: break
                if (current.paused) continue
                val next = current.remainingSeconds - 1
                if (next <= 0) {
                    stopFocusSession(markCompleted = true)
                    break
                } else {
                    _activeFocus.value = current.copy(remainingSeconds = next)
                }
            }
        }
    }

    fun sendAiMessage(userPrompt: String) {
        val trimmed = userPrompt.trim()
        if (trimmed.isBlank()) return
        if (_aiStreamState.value is AiStreamState.Loading || _aiStreamState.value is AiStreamState.Streaming) return

        val snapshot = uiState.value
        val priorHistory = _aiMessages.value
        val userMsg = AquaChatMessage(
            id = "u_${System.currentTimeMillis()}",
            isFromUser = true,
            text = trimmed
        )
        _aiMessages.value = priorHistory + userMsg
        _aiStreamState.value = AiStreamState.Loading

        viewModelScope.launch {
            val statsContext = aquaAiRepository.buildLiveStatsContext(
                settings = snapshot.settings,
                analytics = snapshot.analytics,
                entries = snapshot.entries,
                plant = snapshot.plantProgress,
                achievements = snapshot.achievements
            )
            val result = aquaAiRepository.streamReply(
                userPrompt = trimmed,
                statsContext = statsContext,
                priorHistory = priorHistory,
                onStreamingChunk = { partial ->
                    _aiStreamState.value = AiStreamState.Streaming(partial)
                }
            )
            result.onSuccess { reply ->
                _aiMessages.value = _aiMessages.value + AquaChatMessage(
                    id = "a_${System.currentTimeMillis()}",
                    isFromUser = false,
                    text = reply
                )
                _aiStreamState.value = AiStreamState.Idle
            }.onFailure { err ->
                val fallback = aquaAiRepository.generateLocalRuleBasedFallback(
                    userPrompt = trimmed,
                    settings = snapshot.settings,
                    analytics = snapshot.analytics
                )
                val errMsg = err.localizedMessage ?: "Cloud AI unavailable."
                _aiStreamState.value = AiStreamState.Error(errMsg, fallback)
                _aiMessages.value = _aiMessages.value + AquaChatMessage(
                    id = "f_${System.currentTimeMillis()}",
                    isFromUser = false,
                    text = "$fallback\n\n(Local summary fallback — Gemini unavailable: $errMsg)",
                    isFallbackSummary = true
                )
            }
        }
    }

    fun dismissAiError() {
        if (_aiStreamState.value is AiStreamState.Error) {
            _aiStreamState.value = AiStreamState.Idle
        }
    }

    fun buildCsvContent(): String = repository.buildCsvExport(uiState.value.entries)

    fun resetAllData() {
        viewModelScope.launch {
            focusTimerJob?.cancel()
            _activeFocus.value = null
            _lastAddedEntry.value = null
            val result = repository.resetAllData()
            result.onSuccess {
                _bannerMessage.value = "All hydration records have been cleared."
            }.onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: "Failed to reset data."
            }
        }
    }

    private data class Quadruple<A, B, C, D>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D
    )

    private companion object {
        const val TAG = "AquaTrackVM"
    }
}
