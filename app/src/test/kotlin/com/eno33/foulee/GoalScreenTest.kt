package com.eno33.foulee

import androidx.activity.compose.setContent
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.eno33.foulee.domain.Goal
import com.eno33.foulee.ui.FouleeTheme
import com.eno33.foulee.ui.GoalRoute
import com.eno33.foulee.ui.PrivacyActivity
import com.eno33.foulee.usecase.GoalSave
import com.eno33.foulee.usecase.GoalStore
import java.time.DayOfWeek
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en")
class GoalScreenTest {
    @get:Rule
    val rule = createAndroidComposeRule<PrivacyActivity>()

    private class CountingStore(private val inner: FakeGoalStore, private val result: GoalSave = GoalSave.Saved) :
        GoalStore by inner {
        val saved = mutableListOf<Goal>()

        override suspend fun save(goal: Goal): GoalSave {
            saved += goal
            return if (result == GoalSave.Saved) inner.save(goal) else result
        }
    }

    private fun show(store: GoalStore) = rule.runOnUiThread {
        rule.activity.setContent { FouleeTheme { GoalRoute(store) } }
    }

    private fun day(name: String) = rule.onNodeWithContentDescription(name)

    @Test
    fun `fresh install shows 20 minutes and Monday to Friday`() {
        show(FakeGoalStore())
        rule.onNodeWithContentDescription("20 minutes").assertExists()
        listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday").forEach { day(it).assertIsSelected() }
    }

    @Test
    fun `days are announced with their full name`() {
        show(FakeGoalStore())
        DayOfWeek.entries.forEach {
            rule.onNodeWithContentDescription(it.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH)).assertExists()
        }
    }

    @Test
    fun `decrease is disabled at 10 and increase at 60`() {
        show(FakeGoalStore(Goal(10, setOf(DayOfWeek.MONDAY))))
        rule.onNodeWithContentDescription("Fewer minutes").assertIsNotEnabled()
        rule.onNodeWithContentDescription("More minutes").assertIsEnabled()
    }

    @Test
    fun `increase is disabled at 60`() {
        show(FakeGoalStore(Goal(60, setOf(DayOfWeek.MONDAY))))
        rule.onNodeWithContentDescription("More minutes").assertIsNotEnabled()
        rule.onNodeWithContentDescription("Fewer minutes").assertIsEnabled()
    }

    @Test
    fun `increase steps by 5 and saves`() {
        val store = CountingStore(FakeGoalStore())
        show(store)
        rule.onNodeWithContentDescription("More minutes").performClick()
        assertEquals(listOf(25), store.saved.map { it.minutes })
        rule.onNodeWithContentDescription("25 minutes").assertExists()
    }

    @Test
    fun `tapping the only ticked day changes nothing and saves nothing`() {
        val store = CountingStore(FakeGoalStore(Goal(20, setOf(DayOfWeek.WEDNESDAY))))
        show(store)
        day("Wednesday").performClick()
        day("Wednesday").assertIsSelected()
        assertEquals(emptyList<Goal>(), store.saved)
    }

    @Test
    fun `ticking Saturday saves it`() {
        val store = CountingStore(FakeGoalStore())
        show(store)
        day("Saturday").performClick()
        assertEquals(setOf(DayOfWeek.SATURDAY), store.saved.single().activeDays - Goal.Default.activeDays)
        day("Saturday").assertIsSelected()
    }

    @Test
    fun `a failed save says so and keeps the previous goal`() {
        val store = CountingStore(FakeGoalStore(), GoalSave.Failed)
        show(store)
        rule.onNodeWithText("could not be saved", substring = true).assertDoesNotExist()
        rule.onNodeWithContentDescription("More minutes").performClick()
        rule.onNodeWithText("could not be saved", substring = true).assertExists()
        rule.onNodeWithContentDescription("20 minutes").assertExists()
    }

    @Test
    @Config(qualifiers = "fr")
    fun `failure and days are in French`() {
        val store = CountingStore(FakeGoalStore(), GoalSave.Failed)
        show(store)
        day("lundi").assertIsSelected()
        rule.onNodeWithContentDescription("Plus de minutes").performClick()
        rule.onNodeWithText("n’a pas été enregistré", substring = true).assertExists()
    }
}
