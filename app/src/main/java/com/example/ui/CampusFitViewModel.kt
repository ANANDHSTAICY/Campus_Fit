package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.CampusFitSnapshot
import com.example.data.CampusFitStore
import com.example.data.SharedPreferencesCampusFitStore
import com.example.model.ActivityEntry
import com.example.model.ActivityType
import com.example.model.DEFAULT_DAILY_GOAL_MINUTES
import com.example.model.DaySummary
import com.example.model.InputValidators
import com.example.model.LocalDateHelper
import com.example.model.MinutesValidationResult
import com.example.model.WATER_STEP_ML
import com.example.model.WaterEntry
import java.util.TimeZone
import java.util.UUID
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class CampusFitTab {
    TODAY,
    WEEK,
}

data class CampusFitUiState(
    val selectedTab: CampusFitTab = CampusFitTab.TODAY,
    val todayDateKey: String = "",
    val todayFullDateLabel: String = "",
    val goalMinutes: Int = DEFAULT_DAILY_GOAL_MINUTES,
    val todayActiveMinutes: Int = 0,
    val todayWaterMl: Int = 0,
    val todayDrinkCount: Int = 0,
    val canUndoWaterToday: Boolean = false,
    val todayEntries: List<ActivityEntry> = emptyList(),
    val weekDays: List<DaySummary> = emptyList(),
    val selectedWeekDateKey: String = "",
    val weeklyActiveTotal: Int = 0,
    val weeklyWaterTotal: Int = 0,
    val hasAnyEntries: Boolean = false,
) {
    /** Progress ring fraction capped strictly at 100% (1.0f). */
    val ringProgressFraction: Float
        get() = if (goalMinutes <= 0) 0f else (todayActiveMinutes.toFloat() / goalMinutes.toFloat()).coerceIn(0f, 1f)

    /** Actual goal completion percentage, allowed to exceed 100%. */
    val goalPercent: Int
        get() = if (goalMinutes <= 0) 0 else ((todayActiveMinutes * 100f) / goalMinutes.toFloat()).toInt()

    val selectedDaySummary: DaySummary?
        get() = weekDays.firstOrNull { it.dateKey == selectedWeekDateKey } ?: weekDays.lastOrNull()
}

class CampusFitViewModel(
    private val store: CampusFitStore,
    private val nowMillisProvider: () -> Long = { System.currentTimeMillis() },
    private val timeZoneProvider: () -> TimeZone = { TimeZone.getDefault() },
    private val autoScheduleMidnight: Boolean = true,
) : ViewModel() {

    private var snapshot: CampusFitSnapshot = store.load()
    private var selectedTab: CampusFitTab = CampusFitTab.TODAY
    private var currentTodayKey: String = computeTodayKey()
    private var selectedWeekKey: String = currentTodayKey
    private var midnightJob: Job? = null

    private val _uiState = MutableStateFlow(buildUiState())
    val uiState: StateFlow<CampusFitUiState> = _uiState.asStateFlow()

    init {
        if (autoScheduleMidnight) {
            scheduleNextMidnightRefresh()
        }
    }

    fun selectTab(tab: CampusFitTab) {
        if (selectedTab == tab) return
        selectedTab = tab
        emitState()
    }

    fun selectWeekDay(dateKey: String) {
        if (_uiState.value.weekDays.any { it.dateKey == dateKey }) {
            selectedWeekKey = dateKey
            emitState()
        }
    }

    fun onResume() {
        refreshDateIfChanged()
        if (autoScheduleMidnight) {
            scheduleNextMidnightRefresh()
        }
    }

    fun refreshDateIfChanged(): Boolean {
        val latestToday = computeTodayKey()
        if (latestToday == currentTodayKey) {
            return false
        }
        val wasFollowingToday = selectedWeekKey == currentTodayKey
        currentTodayKey = latestToday
        val weekKeys = LocalDateHelper.lastSevenDateKeys(currentTodayKey, timeZoneProvider())
        if (wasFollowingToday || selectedWeekKey !in weekKeys) {
            selectedWeekKey = currentTodayKey
        }
        emitState()
        return true
    }

    fun addActivity(type: ActivityType, rawMinutes: String): MinutesValidationResult {
        val validation = InputValidators.validateMinutes(rawMinutes)
        if (validation !is MinutesValidationResult.Valid) {
            return validation
        }
        refreshDateIfChanged()
        val entry = ActivityEntry(
            id = UUID.randomUUID().toString(),
            dateKey = currentTodayKey,
            type = type,
            minutes = validation.minutes,
            createdAtMillis = nowMillisProvider(),
        )
        snapshot = snapshot.copy(activities = snapshot.activities + entry)
        persistAndEmit()
        return validation
    }

    fun deleteActivity(entryId: String): ActivityEntry? {
        val target = snapshot.activities.firstOrNull { it.id == entryId } ?: return null
        snapshot = snapshot.copy(activities = snapshot.activities.filterNot { it.id == entryId })
        persistAndEmit()
        return target
    }

    fun restoreActivity(entry: ActivityEntry) {
        if (snapshot.activities.any { it.id == entry.id }) return
        snapshot = snapshot.copy(activities = snapshot.activities + entry)
        persistAndEmit()
    }

    fun addWaterDrink() {
        refreshDateIfChanged()
        val entry = WaterEntry(
            id = UUID.randomUUID().toString(),
            dateKey = currentTodayKey,
            amountMl = WATER_STEP_ML,
            createdAtMillis = nowMillisProvider(),
        )
        snapshot = snapshot.copy(waterDrinks = snapshot.waterDrinks + entry)
        persistAndEmit()
    }

    fun undoLastWaterToday(): WaterEntry? {
        refreshDateIfChanged()
        val lastToday = snapshot.waterDrinks
            .withIndex()
            .filter { it.value.dateKey == currentTodayKey }
            .maxWithOrNull(compareBy({ it.value.createdAtMillis }, { it.index }))
            ?.value
            ?: return null
        snapshot = snapshot.copy(waterDrinks = snapshot.waterDrinks.filterNot { it.id == lastToday.id })
        persistAndEmit()
        return lastToday
    }

    fun updateDailyGoal(rawMinutes: String): MinutesValidationResult {
        val validation = InputValidators.validateMinutes(rawMinutes)
        if (validation !is MinutesValidationResult.Valid) {
            return validation
        }
        snapshot = snapshot.copy(goalMinutes = validation.minutes)
        persistAndEmit()
        return validation
    }

    fun clearAllEntries() {
        snapshot = snapshot.copy(
            activities = emptyList(),
            waterDrinks = emptyList(),
        )
        persistAndEmit()
    }

    private fun scheduleNextMidnightRefresh() {
        midnightJob?.cancel()
        midnightJob = viewModelScope.launch {
            while (true) {
                val waitMillis = LocalDateHelper.millisUntilNextLocalMidnight(
                    nowMillis = nowMillisProvider(),
                    timeZone = timeZoneProvider(),
                )
                // Add a small buffer so the clock is cleanly past 00:00:00 when waking.
                delay(waitMillis + 100L)
                refreshDateIfChanged()
            }
        }
    }

    private fun computeTodayKey(): String =
        LocalDateHelper.dateKeyForMillis(nowMillisProvider(), timeZoneProvider())

    private fun persistAndEmit() {
        store.save(snapshot)
        emitState()
    }

    private fun emitState() {
        _uiState.value = buildUiState()
    }

    private fun buildUiState(): CampusFitUiState {
        val tz = timeZoneProvider()
        val activitiesByDate = snapshot.activities.groupBy { it.dateKey }
        val waterByDate = snapshot.waterDrinks.groupBy { it.dateKey }

        val todayActivities = (activitiesByDate[currentTodayKey] ?: emptyList())
            .sortedByDescending { it.createdAtMillis }
        val todayWater = waterByDate[currentTodayKey] ?: emptyList()

        val weekKeys = LocalDateHelper.lastSevenDateKeys(currentTodayKey, tz)
        if (selectedWeekKey !in weekKeys) {
            selectedWeekKey = currentTodayKey
        }

        val weekDays = weekKeys.map { key ->
            val dayEntries = (activitiesByDate[key] ?: emptyList())
                .sortedByDescending { it.createdAtMillis }
            val dayWater = waterByDate[key] ?: emptyList()
            DaySummary(
                dateKey = key,
                shortDayLabel = LocalDateHelper.shortDayLabel(key, timeZone = tz),
                dayNumberLabel = LocalDateHelper.dayNumberLabel(key, timeZone = tz),
                fullDateLabel = LocalDateHelper.fullDateLabel(key, timeZone = tz),
                isToday = key == currentTodayKey,
                activeMinutes = dayEntries.sumOf { it.minutes },
                waterMl = dayWater.sumOf { it.amountMl },
                entries = dayEntries,
            )
        }

        return CampusFitUiState(
            selectedTab = selectedTab,
            todayDateKey = currentTodayKey,
            todayFullDateLabel = LocalDateHelper.fullDateLabel(currentTodayKey, timeZone = tz),
            goalMinutes = snapshot.goalMinutes,
            todayActiveMinutes = todayActivities.sumOf { it.minutes },
            todayWaterMl = todayWater.sumOf { it.amountMl },
            todayDrinkCount = todayWater.size,
            canUndoWaterToday = todayWater.isNotEmpty(),
            todayEntries = todayActivities,
            weekDays = weekDays,
            selectedWeekDateKey = selectedWeekKey,
            weeklyActiveTotal = weekDays.sumOf { it.activeMinutes },
            weeklyWaterTotal = weekDays.sumOf { it.waterMl },
            hasAnyEntries = snapshot.activities.isNotEmpty() || snapshot.waterDrinks.isNotEmpty(),
        )
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return CampusFitViewModel(
                        store = SharedPreferencesCampusFitStore(context),
                    ) as T
                }
            }
    }
}
