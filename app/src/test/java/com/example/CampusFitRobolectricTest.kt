package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.SharedPreferencesCampusFitStore
import com.example.model.ActivityType
import com.example.model.InputValidators
import com.example.model.MinutesValidationError
import com.example.model.MinutesValidationResult
import com.example.ui.CampusFitViewModel
import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CampusFitRobolectricTest {

    private lateinit var context: Context
    private lateinit var store: SharedPreferencesCampusFitStore
    private val utc: TimeZone = TimeZone.getTimeZone("UTC")
    private var fakeNowMillis: Long = 0L

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        val prefs = context.getSharedPreferences(SharedPreferencesCampusFitStore.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        store = SharedPreferencesCampusFitStore(prefs)
        fakeNowMillis = millisAt(2026, 12, 31, 10, 0)
    }

    private fun newViewModel(): CampusFitViewModel = CampusFitViewModel(
        store = store,
        nowMillisProvider = { fakeNowMillis },
        timeZoneProvider = { utc },
        autoScheduleMidnight = false,
    )

    private fun millisAt(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long {
        return Calendar.getInstance(utc).apply {
            clear()
            set(year, month - 1, day, hour, minute, 0)
        }.timeInMillis
    }

    @Test
    fun `walking 12 plus badminton 18 reaches 30 and deleting walk leaves 18`() {
        val vm = newViewModel()
        assertEquals(0, vm.uiState.value.todayActiveMinutes)
        assertEquals(30, vm.uiState.value.goalMinutes)

        assertTrue(vm.addActivity(ActivityType.WALKING, "12") is MinutesValidationResult.Valid)
        fakeNowMillis += 60_000L
        assertTrue(vm.addActivity(ActivityType.BADMINTON, "18") is MinutesValidationResult.Valid)

        assertEquals(30, vm.uiState.value.todayActiveMinutes)
        assertEquals(1.0f, vm.uiState.value.ringProgressFraction, 0.0001f)
        assertEquals(100, vm.uiState.value.goalPercent)

        val walkEntry = vm.uiState.value.todayEntries.first { it.type == ActivityType.WALKING }
        val deleted = vm.deleteActivity(walkEntry.id)
        assertNotNull(deleted)

        assertEquals(18, vm.uiState.value.todayActiveMinutes)
        assertEquals(0.6f, vm.uiState.value.ringProgressFraction, 0.0001f)
        assertEquals(60, vm.uiState.value.goalPercent)

        // Undo restores the deleted entry cleanly
        vm.restoreActivity(deleted!!)
        assertEquals(30, vm.uiState.value.todayActiveMinutes)
        assertEquals(2, vm.uiState.value.todayEntries.size)
    }

    @Test
    fun `two water taps then undo leaves 250 mL`() {
        val vm = newViewModel()
        assertEquals(0, vm.uiState.value.todayWaterMl)
        assertFalse(vm.uiState.value.canUndoWaterToday)

        vm.addWaterDrink()
        fakeNowMillis += 5_000L
        vm.addWaterDrink()

        assertEquals(500, vm.uiState.value.todayWaterMl)
        assertEquals(2, vm.uiState.value.todayDrinkCount)
        assertTrue(vm.uiState.value.canUndoWaterToday)

        val undone = vm.undoLastWaterToday()
        assertNotNull(undone)
        assertEquals(250, vm.uiState.value.todayWaterMl)
        assertEquals(1, vm.uiState.value.todayDrinkCount)
        assertTrue(vm.uiState.value.canUndoWaterToday)

        val undoneAgain = vm.undoLastWaterToday()
        assertNotNull(undoneAgain)
        assertEquals(0, vm.uiState.value.todayWaterMl)
        assertFalse(vm.uiState.value.canUndoWaterToday)
        assertNull(vm.undoLastWaterToday())
    }

    @Test
    fun `ring fraction caps at 100 percent while total shows actual value above goal`() {
        val vm = newViewModel()
        vm.addActivity(ActivityType.GYM, "45")

        assertEquals(45, vm.uiState.value.todayActiveMinutes)
        assertEquals(1.0f, vm.uiState.value.ringProgressFraction, 0.0001f)
        assertEquals(150, vm.uiState.value.goalPercent)
    }

    @Test
    fun `input validation rejects invalid values and accepts 1 to 1440 whole minutes`() {
        assertEquals(
            MinutesValidationResult.Invalid(MinutesValidationError.EMPTY),
            InputValidators.validateMinutes("   "),
        )
        assertEquals(
            MinutesValidationResult.Invalid(MinutesValidationError.OUT_OF_RANGE),
            InputValidators.validateMinutes("0"),
        )
        assertEquals(
            MinutesValidationResult.Invalid(MinutesValidationError.NOT_WHOLE_NUMBER),
            InputValidators.validateMinutes("-5"),
        )
        assertEquals(
            MinutesValidationResult.Invalid(MinutesValidationError.NOT_WHOLE_NUMBER),
            InputValidators.validateMinutes("12.5"),
        )
        assertEquals(
            MinutesValidationResult.Invalid(MinutesValidationError.NOT_WHOLE_NUMBER),
            InputValidators.validateMinutes("abc"),
        )
        assertEquals(
            MinutesValidationResult.Invalid(MinutesValidationError.OUT_OF_RANGE),
            InputValidators.validateMinutes("1441"),
        )
        assertEquals(
            MinutesValidationResult.Valid(1),
            InputValidators.validateMinutes("1"),
        )
        assertEquals(
            MinutesValidationResult.Valid(1440),
            InputValidators.validateMinutes("1440"),
        )
        assertEquals(
            MinutesValidationResult.Valid(18),
            InputValidators.validateMinutes(" 18 "),
        )
    }

    @Test
    fun `data persists in SharedPreferences JSON across relaunch and clear all keeps goal`() {
        val vm1 = newViewModel()
        vm1.updateDailyGoal("45")
        vm1.addActivity(ActivityType.CYCLING, "20")
        vm1.addWaterDrink()

        // Simulate app relaunch with a brand new ViewModel instance
        val vm2 = newViewModel()
        assertEquals(45, vm2.uiState.value.goalMinutes)
        assertEquals(20, vm2.uiState.value.todayActiveMinutes)
        assertEquals(250, vm2.uiState.value.todayWaterMl)
        assertTrue(vm2.uiState.value.hasAnyEntries)

        vm2.clearAllEntries()
        assertEquals(45, vm2.uiState.value.goalMinutes)
        assertEquals(0, vm2.uiState.value.todayActiveMinutes)
        assertEquals(0, vm2.uiState.value.todayWaterMl)
        assertFalse(vm2.uiState.value.hasAnyEntries)
    }

    @Test
    fun `corrupt JSON in SharedPreferences falls back safely to empty state`() {
        val prefs = context.getSharedPreferences(SharedPreferencesCampusFitStore.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(SharedPreferencesCampusFitStore.KEY_PAYLOAD, "{not valid json!!!").commit()

        val vm = newViewModel()
        assertEquals(30, vm.uiState.value.goalMinutes)
        assertEquals(0, vm.uiState.value.todayActiveMinutes)
        assertEquals(0, vm.uiState.value.todayWaterMl)
        assertEquals(7, vm.uiState.value.weekDays.size)
        assertEquals(0, vm.uiState.value.weeklyActiveTotal)
    }

    @Test
    fun `midnight rollover refreshes today while keeping previous day in 7-day week`() {
        val vm = newViewModel() // 2026-12-31
        vm.addActivity(ActivityType.WALKING, "15")
        vm.addWaterDrink()
        assertEquals("2026-12-31", vm.uiState.value.todayDateKey)

        // Advance past midnight to 2027-01-01
        fakeNowMillis = millisAt(2027, 1, 1, 0, 5)
        assertTrue(vm.refreshDateIfChanged())

        val state = vm.uiState.value
        assertEquals("2027-01-01", state.todayDateKey)
        assertEquals(0, state.todayActiveMinutes)
        assertEquals(0, state.todayWaterMl)
        assertFalse(state.canUndoWaterToday)
        assertEquals(7, state.weekDays.size)
        assertEquals(15, state.weeklyActiveTotal)
        assertEquals(250, state.weeklyWaterTotal)

        // Yesterday is index 5 (right before today at index 6)
        val yesterday = state.weekDays[5]
        assertEquals("2026-12-31", yesterday.dateKey)
        assertEquals(15, yesterday.activeMinutes)
        assertEquals(250, yesterday.waterMl)

        // Missing days explicitly report zero
        assertEquals(0, state.weekDays[0].activeMinutes)
        assertEquals(0, state.weekDays[6].activeMinutes)
    }

    @Test
    fun `two rapid water taps in the same millisecond undo in LIFO order`() {
        val vm = newViewModel()
        vm.addWaterDrink()
        vm.addWaterDrink() // same fakeNowMillis
        assertEquals(500, vm.uiState.value.todayWaterMl)

        val undone = vm.undoLastWaterToday()
        assertNotNull(undone)
        assertEquals(250, vm.uiState.value.todayWaterMl)
        assertEquals(1, vm.uiState.value.todayDrinkCount)
    }
}
