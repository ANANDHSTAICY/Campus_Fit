package com.example.model

import androidx.annotation.StringRes
import com.example.R
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

const val DEFAULT_DAILY_GOAL_MINUTES = 30
const val MIN_MINUTES = 1
const val MAX_MINUTES = 1440
const val WATER_STEP_ML = 250

enum class ActivityType(
    val storageKey: String,
    @param:StringRes val labelRes: Int,
) {
    WALKING("walking", R.string.activity_walking),
    CYCLING("cycling", R.string.activity_cycling),
    BADMINTON("badminton", R.string.activity_badminton),
    GYM("gym", R.string.activity_gym),
    OTHER("other", R.string.activity_other);

    companion object {
        fun fromStorageKey(key: String?): ActivityType =
            entries.firstOrNull { it.storageKey.equals(key, ignoreCase = true) } ?: OTHER
    }
}

data class ActivityEntry(
    val id: String,
    val dateKey: String, // Local calendar ISO date: yyyy-MM-dd
    val type: ActivityType,
    val minutes: Int,
    val createdAtMillis: Long,
)

data class WaterEntry(
    val id: String,
    val dateKey: String, // Local calendar ISO date: yyyy-MM-dd
    val amountMl: Int = WATER_STEP_ML,
    val createdAtMillis: Long,
)

data class DaySummary(
    val dateKey: String,
    val shortDayLabel: String, // e.g., "Mon"
    val dayNumberLabel: String, // e.g., "31"
    val fullDateLabel: String, // e.g., "Thursday, Dec 31"
    val isToday: Boolean,
    val activeMinutes: Int,
    val waterMl: Int,
    val entries: List<ActivityEntry>,
)

sealed class MinutesValidationResult {
    data class Valid(val minutes: Int) : MinutesValidationResult()
    data class Invalid(val reason: MinutesValidationError) : MinutesValidationResult()
}

enum class MinutesValidationError {
    EMPTY,
    NOT_WHOLE_NUMBER,
    OUT_OF_RANGE,
}

object InputValidators {
    private val wholeDigitsRegex = Regex("^\\d+$")

    fun validateMinutes(rawInput: String): MinutesValidationResult {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            return MinutesValidationResult.Invalid(MinutesValidationError.EMPTY)
        }
        if (!wholeDigitsRegex.matches(trimmed)) {
            return MinutesValidationResult.Invalid(MinutesValidationError.NOT_WHOLE_NUMBER)
        }
        val value = trimmed.toIntOrNull()
            ?: return MinutesValidationResult.Invalid(MinutesValidationError.OUT_OF_RANGE)
        if (value !in MIN_MINUTES..MAX_MINUTES) {
            return MinutesValidationResult.Invalid(MinutesValidationError.OUT_OF_RANGE)
        }
        return MinutesValidationResult.Valid(value)
    }
}

/**
 * API 24-safe local calendar date utilities using [Calendar].
 */
object LocalDateHelper {
    fun dateKeyForMillis(
        millis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): String {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = millis }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
    }

    fun lastSevenDateKeys(
        todayKey: String,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): List<String> {
        val cal = parseDateKeyToNoonCalendar(todayKey, timeZone)
        val result = ArrayList<String>(7)
        cal.add(Calendar.DAY_OF_MONTH, -6)
        repeat(7) {
            result.add(dateKeyForMillis(cal.timeInMillis, timeZone))
            cal.add(Calendar.DAY_OF_MONTH, 1)
        }
        return result
    }

    fun shortDayLabel(
        dateKey: String,
        locale: Locale = Locale.getDefault(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): String {
        val cal = parseDateKeyToNoonCalendar(dateKey, timeZone)
        return SimpleDateFormat("EEE", locale).apply { this.timeZone = timeZone }.format(cal.time)
    }

    fun dayNumberLabel(
        dateKey: String,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): String {
        val cal = parseDateKeyToNoonCalendar(dateKey, timeZone)
        return cal.get(Calendar.DAY_OF_MONTH).toString()
    }

    fun fullDateLabel(
        dateKey: String,
        locale: Locale = Locale.getDefault(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): String {
        val cal = parseDateKeyToNoonCalendar(dateKey, timeZone)
        return SimpleDateFormat("EEEE, MMM d", locale)
            .apply { this.timeZone = timeZone }
            .format(cal.time)
    }

    fun millisUntilNextLocalMidnight(
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): Long {
        val next = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_MONTH, 1)
        }
        return (next.timeInMillis - nowMillis).coerceAtLeast(1_000L)
    }

    private fun parseDateKeyToNoonCalendar(
        dateKey: String,
        timeZone: TimeZone,
    ): Calendar {
        val parts = dateKey.split("-")
        val year = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val month = ((parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1).coerceIn(0, 11)
        val day = (parts.getOrNull(2)?.toIntOrNull() ?: 1).coerceIn(1, 31)
        return Calendar.getInstance(timeZone).apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, 12)
        }
    }
}
