package com.eno33.foulee.ui.firstlaunch

import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals

import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.eno33.foulee.assertNoTextCut
import com.eno33.foulee.ui.PrivacyActivity
import com.eno33.foulee.scrollViewport
import com.eno33.foulee.scrollViewportToMiddle
import com.eno33.foulee.ui.theme.FouleeTheme
import androidx.compose.ui.test.assertHeightIsAtLeast
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "fr-w412dp-h915dp-notnight-mdpi")
class WelcomeStepTest {
    @get:Rule
    val rule = createAndroidComposeRule<PrivacyActivity>()

    private var starts = 0

    private fun show(fontScale: Float = 1f) = rule.runOnUiThread {
        rule.activity.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                FouleeTheme { WelcomeStep(onStart = { starts++ }) }
            }
        }
    }

    private val french = listOf(
        "Foulée", "Bouge un peu,\nchaque jour.", "Chaque sport compte pour tes jours d’affilée",
        "Ton téléphone ou ta montre enregistre tes séances", "Un objectif simple, pas un score", "Commencer",
    )

    @Test
    fun `French texts are those of the picture, in reading order`() {
        show()
        val tops = french.map { rule.onNodeWithText(it).getBoundsInRoot().top }
        assertEquals(tops.sorted(), tops)
        assertEquals(french.size, tops.distinct().size)
    }

    @Test
    @Config(qualifiers = "en-w412dp-h915dp-notnight-mdpi")
    fun `English texts are those of iOS`() {
        show()
        val tops = listOf(
            "Foulée", "Move a little,\nevery day.", "Every sport counts toward your streak",
            "Your phone or your watch records your sessions", "A simple goal, not a score", "Get started",
        ).map { rule.onNodeWithText(it).assertIsDisplayed().getBoundsInRoot().top }
        assertEquals(tops.sorted(), tops)
        assertEquals(tops.size, tops.distinct().size)
    }

    @Test
    fun `the pill sits at the bottom edge with the theme height`() {
        show()
        val root = rule.onRoot().getBoundsInRoot()
        val pill = rule.onNodeWithText("Commencer").getBoundsInRoot()
        assertEquals(root.bottom - 32.dp, pill.bottom)
        assertEquals(56.dp, pill.bottom - pill.top)
    }

    @Test
    @Config(qualifiers = "fr-w412dp-h500dp-notnight-mdpi")
    fun `at font scale 2 in a short window the scrolling viewport keeps a line of body text`() {
        show(fontScale = 2f)
        // One body line: 22 sp at font scale 2.
        rule.scrollViewport().assertHeightIsAtLeast(44.dp)
    }

    @Test
    fun `start fires once`() {
        show()
        rule.onNodeWithText("Commencer").performClick()
        assertEquals(1, starts)
    }

    @Test
    fun `the title is the only heading and icons are hidden`() {
        show()
        rule.onAllNodes(isHeading()).assertCountEquals(1)
        rule.onNode(isHeading()).assertTextEquals("Foulée")
        rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription), useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun `the button is 48 dp high at least, on the first launch gutter`() {
        show()
        val bounds = rule.onNodeWithText("Commencer").getBoundsInRoot()
        assertTrue(bounds.bottom - bounds.top >= 48.dp)
        assertEquals(24.dp, bounds.left)
    }

    @Test
    fun `at font scale 2 nothing is cut and the button is reachable`() {
        show(fontScale = 2f)
        rule.assertNoTextCut(expected = french.size)
        rule.onNodeWithText("Commencer").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "fr-w412dp-h600dp-notnight-mdpi")
    fun `at font scale 2 in a short window the button is in view without scrolling`() {
        show(fontScale = 2f)
        // The text above the pill scrolls: the last row is reached by scrolling, the pill stays in view.
        rule.onNodeWithText("Un objectif simple, pas un score").performScrollTo().assertIsDisplayed()
        val root = rule.onRoot().getBoundsInRoot()
        val pill = rule.onNodeWithText("Commencer").getBoundsInRoot()
        assertTrue("pill $pill root $root", pill.bottom <= root.bottom && pill.bottom - pill.top >= 48.dp)
    }

    @Test
    @Config(qualifiers = "fr-w412dp-h500dp-notnight-mdpi")
    fun `at font scale 2 the welcome gap stays above the pill when scrolled to the middle`() {
        show(fontScale = 2f)
        rule.scrollViewportToMiddle()
        val gap = rule.onNodeWithText("Commencer").getBoundsInRoot().top - rule.scrollViewport().getBoundsInRoot().bottom
        assertEquals(32.dp, gap)
    }
}
