package com.eno33.foulee

import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.eno33.foulee.domain.Goal
import com.eno33.foulee.ui.theme.FouleeTheme
import com.eno33.foulee.ui.theme.DarkColors
import com.eno33.foulee.ui.theme.LightColors
import com.eno33.foulee.ui.GoalRoute
import com.eno33.foulee.ui.PrivacyActivity
import com.eno33.foulee.usecase.GoalRead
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
@Config(sdk = [34], qualifiers = "en-notnight")
class GoalScreenTest {
    @get:Rule
    val rule = createAndroidComposeRule<PrivacyActivity>()

    private class CountingStore(
        private val inner: FakeGoalStore,
        private val result: GoalSave = GoalSave.Saved,
        private val gate: CompletableDeferred<Unit>? = null,
    ) :
        GoalStore by inner {
        val saved = mutableListOf<Goal>()

        override suspend fun save(goal: Goal): GoalSave {
            saved += goal
            gate?.await()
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
        rule.onNodeWithText("20 minutes").assertExists()
        listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday").forEach { day(it).assertIsSelected() }
        listOf("Saturday", "Sunday").forEach { day(it).assertIsNotSelected() }
    }

    @Test
    fun `days are announced with their full name`() {
        show(FakeGoalStore())
        DayOfWeek.entries.forEach {
            rule.onNodeWithContentDescription(it.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH)).assertExists()
        }
    }

    @Test
    @Config(qualifiers = "de-rDE")
    fun `a German device gets English day names`() {
        show(FakeGoalStore())
        day("Monday").assertExists()
    }

    @Test
    fun `decrease is disabled at 10`() {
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
        rule.onNodeWithText("25 minutes").assertExists()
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
        rule.onNodeWithText("20 minutes").assertExists()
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

    @Test
    fun `nothing can be tapped before the store has answered`() {
        val store = CountingStore(FakeGoalStore())
        show(object : GoalStore by store {
            override val goal: Flow<GoalRead> = flow { awaitCancellation() }
        })
        rule.onNodeWithContentDescription("More minutes").assertDoesNotExist()
        day("Saturday").assertDoesNotExist()
        assertEquals(emptyList<Goal>(), store.saved)
    }

    @Test
    fun `a tap during a save is ignored and the next one builds on the saved goal`() {
        val release = CompletableDeferred<Unit>()
        val store = CountingStore(FakeGoalStore(), gate = release)
        show(store)
        rule.onNodeWithContentDescription("More minutes").performClick()
        rule.onNodeWithContentDescription("More minutes").performClick()
        release.complete(Unit)
        rule.waitForIdle()
        rule.onNodeWithContentDescription("More minutes").performClick()
        rule.waitForIdle()
        assertEquals(listOf(25, 30), store.saved.map { it.minutes })
    }

    @Test
    fun `controls are disabled during a save and follow the bounds after it`() {
        val release = CompletableDeferred<Unit>()
        show(CountingStore(FakeGoalStore(Goal(10, setOf(DayOfWeek.MONDAY))), gate = release))
        rule.onNodeWithContentDescription("More minutes").performClick()
        rule.onNodeWithContentDescription("More minutes").assertIsNotEnabled()
        rule.onNodeWithContentDescription("Fewer minutes").assertIsNotEnabled()
        day("Tuesday").assertIsNotEnabled()
        release.complete(Unit)
        rule.waitForIdle()
        rule.onNodeWithContentDescription("More minutes").assertIsEnabled()
        rule.onNodeWithContentDescription("Fewer minutes").assertIsEnabled()
        day("Tuesday").assertIsEnabled()
    }

    @Test
    fun `the lowest choice stays disabled after a save`() {
        val release = CompletableDeferred<Unit>()
        show(CountingStore(FakeGoalStore(Goal(10, setOf(DayOfWeek.MONDAY))), gate = release))
        day("Tuesday").performClick()
        release.complete(Unit)
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Fewer minutes").assertIsNotEnabled()
    }

    @Test
    fun `a save started before the screen closes still completes and a new screen shows it`() {
        val gate = CompletableDeferred<Unit>()
        val store = CountingStore(FakeGoalStore(), gate = gate)
        var open by mutableStateOf(true)
        rule.runOnUiThread { rule.activity.setContent { FouleeTheme { if (open) GoalRoute(store) } } }
        rule.onNodeWithContentDescription("More minutes").performClick()
        rule.runOnUiThread { open = false }
        rule.waitForIdle()
        gate.complete(Unit)
        rule.waitForIdle()
        rule.runOnUiThread { open = true }
        rule.onNodeWithText("25 minutes").assertExists()
    }

    @Test
    fun `the save failure is a polite live region`() {
        show(CountingStore(FakeGoalStore(), GoalSave.Failed))
        rule.onNodeWithContentDescription("More minutes").performClick()
        rule.onNodeWithText("could not be saved", substring = true)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    @Test
    fun `a goal is shown even when the store flow has ended after one value`() {
        show(object : GoalStore {
            override val goal: Flow<GoalRead> = flowOf(GoalRead.Read(Goal.Default))

            override suspend fun save(goal: Goal) = GoalSave.Saved
        })
        rule.onNodeWithContentDescription("More minutes").performClick()
        rule.onNodeWithText("25 minutes").assertExists()
    }

    @Test
    fun `a read error shows a message and no control`() {
        val store = FakeGoalStore().also { it.fail() }
        show(store)
        rule.onNodeWithText("Your goal could not be read", substring = true).assertExists()
        rule.onNodeWithContentDescription("More minutes").assertDoesNotExist()
        day("Saturday").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "en-night")
    fun `uses the dark scheme in night mode`() {
        var surface = Color.Unspecified
        rule.runOnUiThread {
            rule.activity.setContent {
                FouleeTheme {
                    surface = MaterialTheme.colorScheme.surface
                    GoalRoute(FakeGoalStore())
                }
            }
        }
        rule.onNodeWithText("20 minutes").assertExists()
        assertEquals(DarkColors.background, surface)
    }
}
