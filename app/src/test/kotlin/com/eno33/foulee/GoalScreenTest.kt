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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.eno33.foulee.domain.Goal
import com.eno33.foulee.domain.Steps
import com.eno33.foulee.domain.stepsText
import com.eno33.foulee.ui.theme.FouleeTheme
import com.eno33.foulee.ui.theme.DarkColors
import com.eno33.foulee.ui.theme.LightColors
import com.eno33.foulee.ui.GoalMode
import com.eno33.foulee.ui.GoalRoute
import com.eno33.foulee.ui.PrivacyActivity
import com.eno33.foulee.usecase.GoalRead
import com.eno33.foulee.usecase.GoalSave
import com.eno33.foulee.usecase.GoalStore
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import java.time.DayOfWeek
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
        private val gate: CompletableDeferred<Unit>? = null,
    ) :
        GoalStore by inner {
        val saved = mutableListOf<Goal>()

        override suspend fun save(goal: Goal): GoalSave {
            saved += goal
            gate?.await()
            return inner.save(goal)
        }
    }

    private fun show(store: GoalStore, onBack: () -> Unit = {}, mode: GoalMode = GoalMode.Settings) = rule.runOnUiThread {
        rule.activity.setContent { FouleeTheme { GoalRoute(store, onBack, mode) } }
    }

    private fun day(name: String) = rule.onNodeWithContentDescription(name)

    private val slider = sliderMatcher and hasContentDescription("Daily goal")
    private val stepsSlider = sliderMatcher and hasContentDescription("Step goal")

    private fun moveTo(minutes: Float) = rule.setSliderProgress(minutes, slider)
    private val frSlider = sliderMatcher and hasContentDescription("Objectif quotidien")
    private val frSteps = sliderMatcher and hasContentDescription("Objectif de pas")

    private fun stepsState() = rule.onNode(stepsSlider).fetchSemanticsNode().config[SemanticsProperties.StateDescription]

    private fun assertMinutes(minutes: Int) =
        assertEquals("$minutes minutes", rule.onNode(slider).fetchSemanticsNode().config[SemanticsProperties.StateDescription])

    @Test
    fun `the English subtitle reads how much`() {
        show(FakeGoalStore())
        rule.onNodeWithText("The days you want to move, and how much.").assertExists()
    }

    @Test
    fun `a failed read shows the back button and tapping it leaves`() {
        var backs = 0
        show(object : GoalStore by FakeGoalStore() {
            override val goal: Flow<GoalRead> = flowOf(GoalRead.Failed)
        }, onBack = { backs++ })
        rule.onNodeWithContentDescription("Back").performClick()
        assertEquals(1, backs)
    }

    @Test
    fun `the subtitle uses the body style`() {
        show(FakeGoalStore())
        val results = ArrayList<TextLayoutResult>()
        rule.onNodeWithText(rule.activity.getString(R.string.goal_subtitle)).fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult].action?.invoke(results).let { assertEquals(true, it) }
        val style = results.single().layoutInput.style
        assertEquals(17.sp, style.fontSize)
        assertEquals(22.sp, style.lineHeight)
        assertEquals(FontWeight.Normal, style.fontWeight)
    }

    @Test
    fun `the back arrow mirrors in a right-to-left layout`() {
        val xml = java.io.File("src/main/res/drawable/ic_back.xml").readText()
        assertTrue(xml.contains("android:autoMirrored=\"true\""))
    }

    @Test
    fun `fresh install shows 20 minutes and Monday to Friday`() {
        show(FakeGoalStore())
        assertMinutes(20)
        listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday").forEach { day(it).assertIsOn() }
        listOf("Saturday", "Sunday").forEach { day(it).assertIsOff() }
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
    fun `moving the slider by 5 saves`() {
        val store = CountingStore(FakeGoalStore())
        show(store)
        moveTo(25f)
        assertEquals(listOf(25), store.saved.map { it.minutes })
        assertMinutes(25)
    }

    private val tenThousand = Goal(
        30,
        setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY),
        Steps(10_000),
    )

    @Test
    fun `changing the minutes keeps the steps goal`() {
        val store = CountingStore(FakeGoalStore(tenThousand))
        show(store)
        moveTo(40f)
        assertEquals(tenThousand.copy(minutes = 40), store.saved.single())
    }

    @Test
    fun `moving the steps slider saves the steps and keeps minutes and days`() {
        val store = CountingStore(FakeGoalStore(Goal(30, Goal.Default.activeDays, Steps(8_000))))
        show(store)
        rule.setSliderProgress(10_000f, stepsSlider)
        assertEquals(Goal(30, Goal.Default.activeDays, Steps(10_000)), store.saved.single())
        assertEquals("10,000 steps", stepsState())
    }

    @Test
    fun `a failed steps save brings the stored value back and shows the failure`() {
        show(CountingStore(FakeGoalStore(Goal(30, Goal.Default.activeDays, Steps(8_000))).apply { failSaves() }))
        rule.setSliderProgress(10_000f, stepsSlider)
        assertEquals("8,000 steps", stepsState())
        rule.onNodeWithText("could not be saved", substring = true).assertExists()
    }

    @Test
    fun `a goal without steps shows the default 6,000`() {
        show(FakeGoalStore())
        assertEquals("6,000 steps", stepsState())
        rule.onNodeWithText("6,000").assertExists()
        rule.onNodeWithText("STEP GOAL").assertExists()
    }

    @Test
    @Config(qualifiers = "fr")
    fun `the steps card is in French with a grouped figure`() {
        show(FakeGoalStore(Goal(30, Goal.Default.activeDays, Steps(8_000))))
        val figure = stepsText(Steps(8_000), java.util.Locale.FRENCH)
        rule.onNodeWithText("OBJECTIF DE PAS").assertExists()
        rule.onNodeWithText(figure).assertExists()
        assertEquals("$figure pas", rule.onNode(frSteps).fetchSemanticsNode().config[SemanticsProperties.StateDescription])
    }

    @Test
    fun `toggling a day keeps the steps goal`() {
        val store = CountingStore(FakeGoalStore(tenThousand))
        show(store)
        day("Wednesday").performClick()
        assertEquals(tenThousand.copy(chosenDays = tenThousand.activeDays - DayOfWeek.WEDNESDAY), store.saved.single())
    }

    @Test
    fun `tapping the only ticked day changes nothing and saves nothing`() {
        val store = CountingStore(FakeGoalStore(Goal(20, setOf(DayOfWeek.WEDNESDAY))))
        show(store)
        day("Wednesday").performClick()
        day("Wednesday").assertIsOn()
        assertEquals(emptyList<Goal>(), store.saved)
    }

    @Test
    fun `ticking Saturday saves it`() {
        val store = CountingStore(FakeGoalStore())
        show(store)
        day("Saturday").performClick()
        assertEquals(setOf(DayOfWeek.SATURDAY), store.saved.single().activeDays - Goal.Default.activeDays)
        day("Saturday").assertIsOn()
    }

    @Test
    fun `a failed save says so and keeps the previous goal`() {
        val store = CountingStore(FakeGoalStore().apply { failSaves() })
        show(store)
        rule.onNodeWithText("could not be saved", substring = true).assertDoesNotExist()
        moveTo(25f)
        rule.onNodeWithText("could not be saved", substring = true).assertExists()
        assertMinutes(20)
    }

    @Test
    @Config(qualifiers = "fr")
    fun `failure and days are in French`() {
        val store = CountingStore(FakeGoalStore().apply { failSaves() })
        show(store)
        day("lundi").assertIsOn()
        rule.setSliderProgress(25f, frSlider)
        rule.onNodeWithText("n’a pas été enregistré", substring = true).assertExists()
    }

    @Test
    fun `nothing can be tapped before the store has answered`() {
        val store = CountingStore(FakeGoalStore())
        show(object : GoalStore by store {
            override val goal: Flow<GoalRead> = flow { awaitCancellation() }
        })
        rule.onNode(sliderMatcher).assertDoesNotExist()
        day("Saturday").assertDoesNotExist()
        assertEquals(emptyList<Goal>(), store.saved)
    }

    @Test
    fun `a tap during a save is ignored and the next one builds on the saved goal`() {
        val release = CompletableDeferred<Unit>()
        val store = CountingStore(FakeGoalStore(), gate = release)
        show(store)
        moveTo(25f)
        moveTo(30f)
        release.complete(Unit)
        rule.waitForIdle()
        moveTo(30f)
        rule.waitForIdle()
        assertEquals(listOf(25, 30), store.saved.map { it.minutes })
    }

    @Test
    fun `the thumb and the chips show the goal being saved, and a failure brings the stored goal back`() {
        val release = CompletableDeferred<Unit>()
        show(CountingStore(FakeGoalStore().apply { failSaves() }, gate = release))
        moveTo(25f)
        assertMinutes(25)
        release.complete(Unit)
        rule.waitForIdle()
        assertMinutes(20)
        rule.onNodeWithText("could not be saved", substring = true).assertExists()
    }

    @Test
    fun `a ticked day shows its new state during the save`() {
        val release = CompletableDeferred<Unit>()
        show(CountingStore(FakeGoalStore(), gate = release))
        day("Saturday").performClick()
        day("Saturday").assertIsOn()
        release.complete(Unit)
    }

    @Test
    fun `the controls stay enabled during a save`() {
        val release = CompletableDeferred<Unit>()
        show(CountingStore(FakeGoalStore(), gate = release))
        moveTo(25f)
        rule.onNode(slider).assertIsEnabled()
        day("Tuesday").assertIsEnabled()
        release.complete(Unit)
    }

    @Test
    fun `two failures in a row are two announcements and the old message is gone during the retry`() {
        val release = CompletableDeferred<Unit>()
        var gate: CompletableDeferred<Unit>? = null
        show(object : GoalStore by FakeGoalStore() {
            override suspend fun save(goal: Goal): GoalSave {
                gate?.await()
                return GoalSave.Failed
            }
        })
        val failure = hasText("could not be saved", substring = true)
        moveTo(25f)
        val first = rule.onNode(failure).fetchSemanticsNode().id
        gate = release
        moveTo(25f)
        rule.onNode(failure).assertDoesNotExist()
        release.complete(Unit)
        rule.waitForIdle()
        assertTrue(first != rule.onNode(failure).fetchSemanticsNode().id)
    }

    @Test
    fun `a change reaching the route during a save is ignored`() {
        val release = CompletableDeferred<Unit>()
        val store = CountingStore(FakeGoalStore(), gate = release)
        show(store)
        moveTo(25f)
        moveTo(30f)
        assertEquals(listOf(25), store.saved.map { it.minutes })
        release.complete(Unit)
    }

    @Test
    fun `the back button calls onBack and is a labelled button`() {
        var backs = 0
        show(FakeGoalStore(), onBack = { backs++ })
        rule.onNodeWithContentDescription("Back")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .performClick()
        assertEquals(1, backs)
    }

    @Test
    fun `the slider is named and the heading, callout and note are shown`() {
        show(FakeGoalStore())
        assertEquals(listOf("Daily goal"), rule.onNode(slider).fetchSemanticsNode().config[SemanticsProperties.ContentDescription])
        rule.onNodeWithText("Your goal").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        rule.onNodeWithText("At least one day.", substring = true).assertExists()
        rule.onNodeWithText("DAYS").assertExists()
        rule.onNodeWithText("ACTIVITY GOAL").assertExists()
    }

    @Test
    fun `a save started before the screen closes still completes and a new screen shows it`() {
        val gate = CompletableDeferred<Unit>()
        val store = CountingStore(FakeGoalStore(), gate = gate)
        var open by mutableStateOf(true)
        rule.runOnUiThread { rule.activity.setContent { FouleeTheme { if (open) GoalRoute(store, onBack = {}) } } }
        moveTo(25f)
        rule.runOnUiThread { open = false }
        rule.waitForIdle()
        gate.complete(Unit)
        rule.waitForIdle()
        rule.runOnUiThread { open = true }
        assertMinutes(25)
    }

    @Test
    fun `the save failure is a polite live region`() {
        show(CountingStore(FakeGoalStore().apply { failSaves() }))
        moveTo(25f)
        rule.onNodeWithText("could not be saved", substring = true)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    @Test
    fun `a goal is shown even when the store flow has ended after one value`() {
        show(object : GoalStore {
            override val goal: Flow<GoalRead> = flowOf(GoalRead.Read(Goal.Default))

            override suspend fun save(goal: Goal) = GoalSave.Saved

            override suspend fun clear() = GoalSave.Saved
        })
        moveTo(25f)
        assertMinutes(25)
    }

    @Test
    fun `a read error shows a message and no goal control`() {
        val store = FakeGoalStore().also { it.fail() }
        show(store)
        rule.onNodeWithText("Your goal could not be read", substring = true).assertExists()
        rule.onNode(sliderMatcher).assertDoesNotExist()
        day("Saturday").assertDoesNotExist()
    }

    @Test
    fun `first launch shows step 2 of 3 and Continue but no back button`() {
        show(FakeGoalStore(), mode = GoalMode.FirstLaunch(onContinue = {}))
        rule.onNodeWithContentDescription("Step 2 of 3").assertExists()
        rule.onNodeWithContentDescription("Back").assertDoesNotExist()
        rule.onNodeWithText("Continue").assertExists()
        rule.onNodeWithText("Your goal").assertExists()
    }

    @Test
    fun `settings mode has no indicator and no Continue`() {
        show(FakeGoalStore())
        rule.onNodeWithContentDescription("Step 2 of 3").assertDoesNotExist()
        rule.onNodeWithText("Continue").assertDoesNotExist()
    }

    @Test
    fun `first launch Continue calls onContinue once after a change was saved`() {
        val store = CountingStore(FakeGoalStore())
        var continues = 0
        show(store, mode = GoalMode.FirstLaunch(onContinue = { continues++ }))
        moveTo(25f)
        rule.onNodeWithText("Continue").performClick()
        assertEquals(1, continues)
        assertEquals(listOf(25), store.saved.map { it.minutes })
    }

    @Test
    fun `first launch after a read failure shows the message and Continue still goes on`() {
        var continues = 0
        show(
            object : GoalStore by FakeGoalStore() {
                override val goal: Flow<GoalRead> = flowOf(GoalRead.Failed)
            },
            mode = GoalMode.FirstLaunch(onContinue = { continues++ }),
        )
        rule.onNodeWithText("Your goal could not be read", substring = true).assertExists()
        rule.onNodeWithContentDescription("Back").assertDoesNotExist()
        rule.onNodeWithText("Continue").performClick()
        assertEquals(1, continues)
    }

    @Test
    @Config(qualifiers = "en-night")
    fun `uses the dark scheme in night mode`() {
        var surface = Color.Unspecified
        rule.runOnUiThread {
            rule.activity.setContent {
                FouleeTheme {
                    surface = MaterialTheme.colorScheme.surface
                    GoalRoute(FakeGoalStore(), onBack = {})
                }
            }
        }
        assertMinutes(20)
        assertEquals(DarkColors.background, surface)
    }
}
