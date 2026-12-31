package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.SharedPreferencesCampusFitStore
import com.example.ui.CampusFitViewModel
import com.example.ui.theme.CampusFitTheme
import java.util.TimeZone
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class CampusFitUiRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var viewModel: CampusFitViewModel

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences(SharedPreferencesCampusFitStore.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        viewModel = CampusFitViewModel(
            store = SharedPreferencesCampusFitStore(prefs),
            timeZoneProvider = { TimeZone.getDefault() },
            autoScheduleMidnight = false,
        )
    }

    private fun scrollTodayTo(tag: String) {
        composeTestRule.onNodeWithTag("today_scroll_list").performScrollToNode(hasTestTag(tag))
        composeTestRule.waitForIdle()
    }

    @Test
    fun `full Today and Week UI flow matches required scenarios`() {
        composeTestRule.setContent {
            CampusFitTheme {
                CampusFitApp(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        // Starts empty with 30-min goal
        scrollTodayTo("today_active_minutes")
        composeTestRule.onNodeWithTag("today_active_minutes").assertTextEquals("0")
        composeTestRule.onNodeWithTag("today_goal_label").assertTextEquals("Goal 30 min")
        scrollTodayTo("today_water_ml")
        composeTestRule.onNodeWithTag("today_water_ml").assertTextEquals("0")

        // Log 12 min walking
        scrollTodayTo("log_activity_button")
        composeTestRule.onNodeWithTag("log_activity_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("activity_chip_walking").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("activity_minutes_input").performScrollTo().performTextInput("12")
        composeTestRule.onNodeWithTag("save_activity_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        scrollTodayTo("today_active_minutes")
        composeTestRule.onNodeWithTag("today_active_minutes").assertTextEquals("12")

        // Log 18 min badminton -> 30 total (goal reached)
        scrollTodayTo("log_activity_button")
        composeTestRule.onNodeWithTag("log_activity_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("activity_chip_badminton").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("activity_minutes_input").performScrollTo().performTextInput("18")
        composeTestRule.onNodeWithTag("save_activity_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        scrollTodayTo("today_active_minutes")
        composeTestRule.onNodeWithTag("today_active_minutes").assertTextEquals("30")
        scrollTodayTo("goal_status_label")
        composeTestRule.onNodeWithTag("goal_status_label").assertTextEquals("Goal reached")

        // Delete walking entry -> 18 left (advance past the save Snackbar first)
        composeTestRule.mainClock.advanceTimeBy(5_000L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("today_scroll_list")
            .performScrollToNode(hasContentDescription("Delete Walking, 12 minutes"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Delete Walking, 12 minutes").performClick()
        composeTestRule.waitForIdle()
        scrollTodayTo("today_active_minutes")
        composeTestRule.onNodeWithTag("today_active_minutes").assertTextEquals("18")

        // Two water taps then Undo -> 250 mL
        scrollTodayTo("add_water_button")
        composeTestRule.onNodeWithTag("add_water_button").performClick()
        composeTestRule.onNodeWithTag("add_water_button").performClick()
        composeTestRule.waitForIdle()
        scrollTodayTo("today_water_ml")
        composeTestRule.onNodeWithTag("today_water_ml").assertTextEquals("500")

        scrollTodayTo("undo_water_button")
        composeTestRule.onNodeWithTag("undo_water_button").performClick()
        composeTestRule.waitForIdle()
        scrollTodayTo("today_water_ml")
        composeTestRule.onNodeWithTag("today_water_ml").assertTextEquals("250")

        // Switch to Week tab and verify weekly totals and tappable missing day
        composeTestRule.onNodeWithTag("nav_week_tab").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("week_active_total").assertTextEquals("18")
        composeTestRule.onNodeWithTag("week_scroll_list")
            .performScrollToNode(hasTestTag("week_bar_chart_card"))
        composeTestRule.onNodeWithTag("week_bar_chart_card").assertIsDisplayed()

        val earliestDayKey = viewModel.uiState.value.weekDays.first().dateKey
        composeTestRule.onNodeWithTag("week_bar_$earliestDayKey").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("week_scroll_list")
            .performScrollToNode(hasTestTag("week_day_empty_state"))
        composeTestRule.onNodeWithTag("week_selected_day_active").assertTextEquals("Active: 0 min")
        composeTestRule.onNodeWithTag("week_selected_day_water").assertTextEquals("0 mL")
        composeTestRule.onNodeWithTag("week_day_empty_state").assertIsDisplayed()
    }

    @Test
    fun `invalid activity minutes rejected inline inside sheet`() {
        composeTestRule.setContent {
            CampusFitTheme {
                CampusFitApp(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        scrollTodayTo("log_activity_button")
        composeTestRule.onNodeWithTag("log_activity_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("activity_minutes_input").performScrollTo().performTextInput("0")
        composeTestRule.onNodeWithTag("save_activity_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Enter a value between 1 and 1440 minutes.").assertIsDisplayed()
    }
}
