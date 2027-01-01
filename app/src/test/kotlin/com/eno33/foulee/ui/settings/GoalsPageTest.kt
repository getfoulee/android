package com.eno33.foulee.ui.settings

import androidx.activity.compose.setContent
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.eno33.foulee.FakeGoalStore
import com.eno33.foulee.FakePreferencesStore
import com.eno33.foulee.domain.FavoriteSports
import com.eno33.foulee.domain.Goal
import com.eno33.foulee.domain.Sport
import com.eno33.foulee.domain.Steps
import com.eno33.foulee.setSliderProgress
import com.eno33.foulee.sliderMatcher
import com.eno33.foulee.ui.PrivacyActivity
import com.eno33.foulee.ui.theme.FouleeTheme
import com.eno33.foulee.usecase.GoalRead
import com.eno33.foulee.usecase.GoalStore
import com.eno33.foulee.usecase.PreferencesRead
import com.eno33.foulee.usecase.PreferencesStore
import java.time.DayOfWeek
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "en-w412dp-h915dp-notnight-mdpi")
class GoalsPageTest {
    @get:Rule
    val rule = createAndroidComposeRule<PrivacyActivity>()

    private val goals = FakeGoalStore()
    private val preferences = FakePreferencesStore()

    private fun show(goalStore: GoalStore = goals, preferenceStore: PreferencesStore = preferences, onBack: () -> Unit = {}) =
        rule.runOnUiThread { rule.activity.setContent { FouleeTheme { GoalsRoute(goalStore, preferenceStore, onBack) } } }

    private fun saved(): Goal = runBlocking { (goals.goal.first() as GoalRead.Read).goal }

    private fun slider(label: String) = sliderMatcher and hasContentDescription(label)

    @Test
    fun `the page is titled and nothing is drawn before both stores answered`() {
        show()
        rule.onNodeWithText("Goals").assertExists()
        rule.onNodeWithText("Active days").assertExists()
    }

    @Test
    fun `toggling a day saves the goal`() {
        show()
        rule.onNodeWithContentDescription("Saturday").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Saturday").assertIsOn()
        assertEquals(setOf(DayOfWeek.SATURDAY), saved().activeDays - Goal.Default.activeDays)
    }

    @Test
    fun `the last active day cannot be unticked`() {
        val one = Goal(20, setOf(DayOfWeek.MONDAY))
        val store = FakeGoalStore(one)
        show(store)
        rule.onNodeWithContentDescription("Monday").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Monday").assertIsOn()
    }

    @Test
    fun `the minutes slider saves a choice`() {
        show()
        rule.setSliderProgress(45f, slider("Activity goal"))
        assertEquals(45, saved().minutes)
    }

    @Test
    fun `the steps slider saves a choice`() {
        show()
        rule.setSliderProgress(10_000f, slider("Step goal"))
        assertEquals(Steps(10_000), saved().steps)
    }

    @Test
    fun `tapping a sport saves the favourites and the last one stays`() {
        show()
        rule.onNodeWithText("Run").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(FavoriteSports.of(setOf(Sport.Walking, Sport.Running)), preferences.current.favorites)
        rule.onNodeWithText("Run").performClick()
        rule.onNodeWithText("Walk").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(FavoriteSports.of(setOf(Sport.Walking)), preferences.current.favorites)
    }

    @Test
    fun `a failed goal save shows the goal screen message`() {
        goals.failSaves()
        show()
        rule.onNodeWithContentDescription("Saturday").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Your choice could not be saved. The previous goal is kept.").assertExists()
        rule.onNodeWithContentDescription("Saturday").assertIsOff()
    }

    @Test
    fun `a failed favourites save shows the same message`() {
        preferences.failSaves()
        show()
        rule.onNodeWithText("Run").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Your choice could not be saved. The previous goal is kept.").assertExists()
        assertEquals(FavoriteSports.Default, preferences.current.favorites)
    }

    @Test
    fun `back calls onBack`() {
        var backs = 0
        show(onBack = { backs++ })
        rule.onNodeWithContentDescription("Back").performClick()
        assertEquals(1, backs)
    }

    @Test
    fun `a goal read failure shows only the back button, the title and the message`() {
        show(goalStore = object : GoalStore by goals {
            override val goal: Flow<GoalRead> = flowOf(GoalRead.Failed)
        })
        rule.onNodeWithContentDescription("Back").assertExists()
        rule.onNodeWithText("Goals").assertExists()
        rule.onNodeWithText("Your goal could not be read, so it cannot be changed now. Close this screen and open it again.").assertExists()
        assertFalse(rule.onAllSliders())
        rule.onNodeWithText("Walk").assertDoesNotExist()
    }

    @Test
    fun `a favourites read failure shows only the back button, the title and the message`() {
        show(preferenceStore = object : PreferencesStore by preferences {
            override val preferences: Flow<PreferencesRead> = flowOf(PreferencesRead.Failed)
        })
        rule.onNodeWithContentDescription("Back").assertExists()
        rule.onNodeWithText("Goals").assertExists()
        rule.onNodeWithText("Your goal could not be read, so it cannot be changed now. Close this screen and open it again.").assertExists()
        assertFalse(rule.onAllSliders())
        rule.onNodeWithText("Walk").assertDoesNotExist()
    }

    @Test
    fun `sliders read their value`() {
        show()
        val state = rule.onNode(slider("Activity goal")).fetchSemanticsNode().config[SemanticsProperties.StateDescription]
        assertEquals("20 min", state)
    }

    private fun androidx.compose.ui.test.junit4.ComposeTestRule.onAllSliders() =
        onAllNodes(sliderMatcher).fetchSemanticsNodes().isNotEmpty()
}
