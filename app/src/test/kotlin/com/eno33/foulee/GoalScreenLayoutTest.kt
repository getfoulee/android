package com.eno33.foulee

import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import com.eno33.foulee.ui.GoalMode
import com.eno33.foulee.ui.GoalRoute
import com.eno33.foulee.ui.PrivacyActivity
import com.eno33.foulee.domain.Goal
import com.eno33.foulee.domain.Steps
import com.eno33.foulee.domain.stepsText
import com.eno33.foulee.ui.theme.FouleeTheme
import com.eno33.foulee.usecase.GoalStore
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Layout of the goal screen on a short 412 dp wide screen, with real font metrics (NATIVE). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "en-w412dp-h500dp-notnight-mdpi")
class GoalScreenLayoutTest {
    @get:Rule
    val rule = createAndroidComposeRule<PrivacyActivity>()

    private fun show(fontScale: Float, store: GoalStore = FakeGoalStore(), mode: GoalMode = GoalMode.Settings) = rule.runOnUiThread {
        rule.activity.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                FouleeTheme { GoalRoute(store, onBack = {}, mode = mode) }
            }
        }
    }

    /** The texts the layout checks look for, in one language. */
    private class Words(
        val locale: Locale,
        val back: String,
        val daily: String,
        val steps: String,
        val stepsUnit: String,
        val minutes: String,
        val footer: String,
    )

    private val english = Words(Locale.ENGLISH, "Back", "Daily goal", "Step goal", "steps", "minutes", "Counted all day")
    private val french = Words(Locale.FRENCH, "Retour", "Objectif quotidien", "Objectif de pas", "pas", "minutes", "Comptés toute la journée")

    private val slider = sliderMatcher and hasContentDescription(english.daily)

    @Test
    fun `at font scale 2 every control is reachable by scrolling and no text is cut`() =
        assertEveryControlReachableAtScale2(FakeGoalStore(), english, Goal.Default.steps.count)

    @Test
    fun `at font scale 2 the widest steps figure is reachable and not cut`() =
        assertEveryControlReachableAtScale2(FakeGoalStore(Goal.Default.copy(steps = Steps(Goal.StepChoices.last))), english, Goal.StepChoices.last)

    @Test
    @Config(qualifiers = "+fr")
    fun `at font scale 2 the widest steps figure is reachable and not cut in French`() =
        assertEveryControlReachableAtScale2(FakeGoalStore(Goal.Default.copy(steps = Steps(Goal.StepChoices.last))), french, Goal.StepChoices.last)

    private fun assertEveryControlReachableAtScale2(store: GoalStore, words: Words, stepCount: Int) {
        show(fontScale = 2f, store)
        // The figure as the app writes it: the French grouping separator is not a plain space.
        val figure = stepsText(Steps(stepCount), words.locale)
        val stepSlider = sliderMatcher and hasContentDescription(words.steps)
        // The end label can show the same number, so the spoken value proves which goal is laid out.
        val spoken = rule.onNode(stepSlider).fetchSemanticsNode().config[SemanticsProperties.StateDescription]
        assertEquals("$figure ${words.stepsUnit}", spoken)
        rule.onAllNodesWithText(figure, useUnmergedTree = true).onFirst().performScrollTo().assertIsDisplayed()
        rule.onNodeWithContentDescription(words.back).performScrollTo().assertIsDisplayed()
        DayOfWeek.entries.forEach {
            rule.onNodeWithContentDescription(it.getDisplayName(TextStyle.FULL, words.locale)).performScrollTo().assertIsDisplayed()
        }
        rule.onNode(sliderMatcher and hasContentDescription(words.daily)).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(words.minutes, substring = true, ignoreCase = true).performScrollTo().assertIsDisplayed()
        rule.onNode(stepSlider).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(words.footer, substring = true).performScrollTo().assertIsDisplayed()
        rule.assertNoTextCut()
    }

    @Test
    fun `chips are 48 dp wide at 412 dp`() {
        show(fontScale = 1f)
        DayOfWeek.entries.forEach {
            val node = rule.onNodeWithContentDescription(it.getDisplayName(TextStyle.FULL, Locale.ENGLISH)).fetchSemanticsNode()
            assertEquals(48, node.size.width)
        }
    }

    @Test
    fun `blocks are 24 dp apart and eyebrows sit 12 dp above their content`() {
        show(fontScale = 1f)
        val monday = rule.onNodeWithContentDescription("Monday").fetchSemanticsNode().boundsInRoot
        val eyebrow = rule.onNodeWithText("DAYS", ignoreCase = true).fetchSemanticsNode().boundsInRoot
        assertEquals(12f, monday.top - eyebrow.bottom, 1f)
        val callout = rule.onNodeWithText("The days you want", substring = true).fetchSemanticsNode().boundsInRoot
        assertEquals(24f, eyebrow.top - callout.bottom, 1f)
    }

    private fun assertInsideRoot(node: SemanticsNodeInteraction) {
        // Unclipped bounds: boundsInRoot is clipped by the scroll parent and can never fail.
        val n = node.fetchSemanticsNode()
        val top = n.positionInRoot.y
        val bottom = top + n.size.height
        val rootHeight = rule.onRoot().fetchSemanticsNode().size.height
        assertTrue("message top $top above the root", top >= 0f)
        assertTrue("message bottom $bottom below the root ($rootHeight)", bottom <= rootHeight)
    }

    @Test
    fun `at font scale 2 a failed save is brought into view, again after a retry`() {
        show(fontScale = 2f, FakeGoalStore().apply { failSaves() })
        val failure = rule.onNodeWithText("could not be saved", substring = true)
        rule.setSliderProgress(Goal.MinuteChoices.last.toFloat(), slider)
        assertInsideRoot(failure)
        rule.onNodeWithContentDescription("Back").performScrollTo()
        rule.setSliderProgress(Goal.MinuteChoices.first.toFloat(), slider)
        assertInsideRoot(failure)
    }

    @Test
    fun `first launch at font scale 2 reaches every control, shows Continue and a failed save above the footer`() {
        var continued = 0
        show(fontScale = 2f, FakeGoalStore().apply { failSaves() }, GoalMode.FirstLaunch { continued++ })
        rule.onNodeWithContentDescription("Back").assertDoesNotExist()
        DayOfWeek.entries.forEach {
            rule.onNodeWithContentDescription(it.getDisplayName(TextStyle.FULL, Locale.ENGLISH)).performScrollTo().assertIsDisplayed()
        }
        rule.onNode(slider).performScrollTo().assertIsDisplayed()
        rule.onNode(sliderMatcher and hasContentDescription(english.steps)).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(english.footer, substring = true).performScrollTo().assertIsDisplayed()
        rule.setSliderProgress(Goal.MinuteChoices.last.toFloat(), slider)
        val footerTop = rule.onNodeWithText("Continue").fetchSemanticsNode().positionInRoot.y
        val failure = rule.onNodeWithText("could not be saved", substring = true).fetchSemanticsNode()
        assertTrue("failure overlaps the footer", failure.positionInRoot.y + failure.size.height <= footerTop)
        rule.onNodeWithText("Continue").assertIsDisplayed().assertHasClickAction().performClick()
        assertEquals(1, continued)
        rule.assertNoTextCut()
    }
}
