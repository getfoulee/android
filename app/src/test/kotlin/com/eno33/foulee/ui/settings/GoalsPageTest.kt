package com.eno33.foulee.ui.settings

import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.unit.Density
import com.eno33.foulee.assertNoTextCut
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
import com.eno33.foulee.usecase.GoalSave
import com.eno33.foulee.usecase.PreferenceSave
import com.eno33.foulee.usecase.GoalStore
import com.eno33.foulee.usecase.PreferencesRead
import com.eno33.foulee.usecase.PreferencesStore
import java.time.DayOfWeek
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.After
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

    // Held by the gated tests; released after every test, also when an assertion failed.
    private val gate = CompletableDeferred<Unit>()

    @After
    fun releaseGate() {
        gate.complete(Unit)
    }

    private fun show(
        goalStore: GoalStore = goals,
        preferenceStore: PreferencesStore = preferences,
        fontScale: Float = 1f,
        onBack: () -> Unit = {},
    ) = rule.runOnUiThread {
        rule.activity.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                FouleeTheme { GoalsRoute(goalStore, preferenceStore, onBack) }
            }
        }
    }

    private fun saved(): Goal = runBlocking { (goals.goal.first() as GoalRead.Read).goal }

    private fun slider(label: String) = sliderMatcher and hasContentDescription(label)

    @Test
    fun `the page is titled once both stores answered`() {
        show()
        rule.onNodeWithText("Goals").assertExists()
        rule.onNodeWithText("Active days").assertExists()
    }

    @Test
    fun `nothing is drawn while the favourites store has not answered`() {
        show(preferenceStore = object : PreferencesStore by preferences {
            override val preferences: Flow<PreferencesRead> = flow { awaitCancellation() }
        })
        rule.onNodeWithText("Goals").assertDoesNotExist()
        assertFalse(rule.onAllSliders())
        rule.onNodeWithText("Walk").assertDoesNotExist()
    }

    @Test
    fun `nothing is drawn while the goal store has not answered`() {
        show(goalStore = object : GoalStore by goals {
            override val goal: Flow<GoalRead> = flow { awaitCancellation() }
        })
        rule.onNodeWithText("Goals").assertDoesNotExist()
        assertFalse(rule.onAllSliders())
        rule.onNodeWithText("Walk").assertDoesNotExist()
    }

    @Test
    fun `system back calls onBack`() {
        var backs = 0
        show(onBack = { backs++ })
        rule.waitForIdle()
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        assertEquals(1, backs)
    }

    @Test
    fun `system back calls onBack on the read failed page`() {
        var backs = 0
        show(goalStore = object : GoalStore by goals {
            override val goal: Flow<GoalRead> = flowOf(GoalRead.Failed)
        }, onBack = { backs++ })
        rule.waitForIdle()
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        assertEquals(1, backs)
    }

    @Test
    fun `the headings are the title and the four card titles`() {
        show()
        rule.onAllNodes(isHeading()).assertCountEquals(5)
        listOf("Goals", "Active days", "Activity goal", "Step goal", "Favorite sports").forEach {
            rule.onNode(isHeading() and hasText(it)).assertExists()
        }
    }

    @Test
    fun `at font scale 2 no text is cut, with the largest step figure`() {
        show(goalStore = FakeGoalStore(Goal(60, Goal.Default.activeDays, Steps(10_000))), fontScale = 2f)
        rule.assertNoTextCut()
    }

    @Test
    fun `two quick changes both stay even if the store does not emit them`() {
        val frozen = object : GoalStore by goals {
            override val goal: Flow<GoalRead> = flowOf(GoalRead.Read(Goal.Default))
        }
        show(frozen)
        rule.onNodeWithContentDescription("Saturday").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Sunday").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), saved().activeDays - Goal.Default.activeDays)
    }

    @Test
    fun `a tap that changes nothing does not write`() {
        val store = FakeGoalStore(Goal(20, setOf(DayOfWeek.MONDAY)))
        store.failSaves()
        show(store)
        rule.onNodeWithContentDescription("Monday").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Your choice could not be saved. The previous goal is kept.").assertDoesNotExist()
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

    private val favoritesNote = "Your choice could not be saved. Your previous favourite sports are kept."

    @Test
    fun `a failed favourites save shows the favourites message`() {
        preferences.failSaves()
        show()
        rule.onNodeWithText("Run").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText(favoritesNote).assertExists()
        rule.onNodeWithText("Your choice could not be saved. The previous goal is kept.").assertDoesNotExist()
        assertEquals(FavoriteSports.Default, preferences.current.favorites)
    }

    @Test
    @Config(qualifiers = "fr-w412dp-h915dp-notnight-mdpi")
    fun `a failed favourites save shows the favourites message in French`() {
        preferences.failSaves()
        show()
        rule.onNodeWithText("Course").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Ton choix n’a pas été enregistré. Tes sports favoris précédents sont conservés.").assertExists()
    }

    @Test
    fun `a goal failure note is not composed again when a favourites failure then succeeds on retry`() {
        var favoriteCalls = 0
        goals.failSaves()
        show(preferenceStore = object : PreferencesStore by preferences {
            override suspend fun saveFavorites(favorites: FavoriteSports): PreferenceSave =
                if (++favoriteCalls == 1) PreferenceSave.Failed else this@GoalsPageTest.preferences.saveFavorites(favorites)
        })
        rule.onNodeWithContentDescription("Saturday").performScrollTo().performClick()
        rule.waitForIdle()
        val goalNoteId = rule.onNodeWithText(note).fetchSemanticsNode().id
        rule.onNodeWithText("Run").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText(favoritesNote).assertExists()
        rule.onNodeWithText("Run").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText(favoritesNote).assertDoesNotExist()
        assertEquals(goalNoteId, rule.onNodeWithText(note).fetchSemanticsNode().id)
    }

    @Test
    fun `each store failing again is a new note`() {
        goals.failSaves()
        preferences.failSaves()
        show()
        rule.onNodeWithContentDescription("Saturday").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Run").performScrollTo().performClick()
        rule.waitForIdle()
        val goalId = rule.onNodeWithText(note).fetchSemanticsNode().id
        val favoritesId = rule.onNodeWithText(favoritesNote).fetchSemanticsNode().id
        rule.onNodeWithContentDescription("Sunday").performScrollTo().performClick()
        rule.waitForIdle()
        assertNotEquals(goalId, rule.onNodeWithText(note).fetchSemanticsNode().id)
        assertEquals(favoritesId, rule.onNodeWithText(favoritesNote).fetchSemanticsNode().id)
        rule.onNodeWithText("Run").performScrollTo().performClick()
        rule.waitForIdle()
        assertNotEquals(favoritesId, rule.onNodeWithText(favoritesNote).fetchSemanticsNode().id)
    }

    private val note = "Your choice could not be saved. The previous goal is kept."

    @Test
    fun `a goal failure note stays when a favourites save succeeds`() {
        goals.failSaves()
        show()
        rule.onNodeWithContentDescription("Saturday").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Run").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText(note).assertExists()
    }

    @Test
    fun `a favourites failure note stays when a goal save succeeds`() {
        preferences.failSaves()
        show()
        rule.onNodeWithText("Run").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Saturday").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText(favoritesNote).assertExists()
    }

    @Test
    fun `the note is hidden while a retry of the same store saves and comes back if it fails`() {
        val retry = CompletableDeferred<Unit>()
        var calls = 0
        show(goalStore = object : GoalStore by goals {
            override suspend fun save(goal: Goal): GoalSave {
                if (++calls > 1) retry.await()
                return GoalSave.Failed
            }
        })
        rule.onNodeWithContentDescription("Saturday").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText(note).assertExists()
        rule.onNodeWithContentDescription("Sunday").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText(note).assertDoesNotExist()
        retry.complete(Unit)
        rule.waitForIdle()
        rule.onNodeWithText(note).assertExists()
    }

    @Test
    fun `a favourites tap is saved while a goal save runs`() {
        show(goalStore = object : GoalStore by goals {
            override suspend fun save(goal: Goal): GoalSave {
                gate.await()
                return goals.save(goal)
            }
        })
        rule.onNodeWithContentDescription("Saturday").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Run").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(FavoriteSports.of(setOf(Sport.Walking, Sport.Running)), preferences.current.favorites)
    }

    @Test
    fun `a goal change is saved while a favourites save runs`() {
        show(preferenceStore = object : PreferencesStore by preferences {
            override suspend fun saveFavorites(favorites: FavoriteSports): PreferenceSave {
                gate.await()
                return this@GoalsPageTest.preferences.saveFavorites(favorites)
            }
        })
        rule.onNodeWithText("Run").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Saturday").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(setOf(DayOfWeek.SATURDAY), saved().activeDays - Goal.Default.activeDays)
    }

    @Test
    fun `a second change to the store already saving is ignored`() {
        var saves = 0
        show(preferenceStore = object : PreferencesStore by preferences {
            override suspend fun saveFavorites(favorites: FavoriteSports): PreferenceSave {
                saves++
                gate.await()
                return this@GoalsPageTest.preferences.saveFavorites(favorites)
            }
        })
        rule.onNodeWithText("Run").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Walk").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(1, saves)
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
        assertEquals("20 minutes", state)
    }

    private fun androidx.compose.ui.test.junit4.ComposeTestRule.onAllSliders() =
        onAllNodes(sliderMatcher).fetchSemanticsNodes().isNotEmpty()
}
