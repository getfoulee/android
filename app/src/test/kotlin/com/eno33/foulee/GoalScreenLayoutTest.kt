package com.eno33.foulee

import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import com.eno33.foulee.ui.GoalRoute
import com.eno33.foulee.ui.PrivacyActivity
import com.eno33.foulee.domain.Goal
import com.eno33.foulee.domain.Steps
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

    private fun show(fontScale: Float, store: GoalStore = FakeGoalStore()) = rule.runOnUiThread {
        rule.activity.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                FouleeTheme { GoalRoute(store, onBack = {}) }
            }
        }
    }

    private val slider = sliderMatcher and hasContentDescription("Daily goal")

    @Test
    fun `at font scale 2 every control is reachable by scrolling and no text is cut`() = assertEveryControlReachableAtScale2(FakeGoalStore(), "6,000")

    @Test
    fun `at font scale 2 the widest steps figure is reachable and not cut`() =
        assertEveryControlReachableAtScale2(FakeGoalStore(Goal.Default.copy(steps = Steps(Goal.StepChoices.last))), "15,000")

    private fun assertEveryControlReachableAtScale2(store: GoalStore, figure: String) {
        show(fontScale = 2f, store)
        // The end label can show the same number, so the spoken value proves which goal is laid out.
        val spoken = rule.onNode(sliderMatcher and hasContentDescription("Step goal")).fetchSemanticsNode().config[SemanticsProperties.StateDescription]
        assertEquals("$figure steps", spoken)
        rule.onAllNodesWithText(figure, useUnmergedTree = true).onFirst().performScrollTo().assertIsDisplayed()
        rule.onNodeWithContentDescription("Back").performScrollTo().assertIsDisplayed()
        DayOfWeek.entries.forEach {
            rule.onNodeWithContentDescription(it.getDisplayName(TextStyle.FULL, Locale.ENGLISH)).performScrollTo().assertIsDisplayed()
        }
        rule.onNode(slider).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("minutes", substring = true, ignoreCase = true).performScrollTo().assertIsDisplayed()
        rule.onNode(sliderMatcher and hasContentDescription("Step goal")).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Counted all day", substring = true).performScrollTo().assertIsDisplayed()
        val texts = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
            .fetchSemanticsNodes()
        assertTrue(texts.isNotEmpty())
        for (node in texts) {
            val results = mutableListOf<TextLayoutResult>()
            assertTrue(node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results) ?: false)
            val layout = results.single()
            val text = layout.layoutInput.text
            // size always equals the node size: compare with the unconstrained width instead.
            // shortcut: single-line texts only, upgrade when a wrapped text must be checked.
            if (layout.lineCount == 1) {
                assertTrue("text $text cut in width", layout.multiParagraph.intrinsics.maxIntrinsicWidth <= layout.size.width + 0.5f)
            }
            assertTrue("text $text cut in height", layout.size.height <= node.size.height)
        }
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
}
