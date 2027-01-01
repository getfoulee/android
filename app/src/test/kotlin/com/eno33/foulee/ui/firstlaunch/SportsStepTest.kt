package com.eno33.foulee.ui.firstlaunch

import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.eno33.foulee.assertNoTextCut
import com.eno33.foulee.domain.FavoriteSports
import com.eno33.foulee.domain.Sport
import com.eno33.foulee.ui.PrivacyActivity
import com.eno33.foulee.ui.theme.FouleeTheme
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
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
@Config(sdk = [34], qualifiers = "fr-w412dp-h915dp-night-mdpi")
class SportsStepTest {
    @get:Rule
    val rule = createAndroidComposeRule<PrivacyActivity>()

    private var continues = 0
    private val toggled = mutableListOf<Sport>()

    private fun show(fontScale: Float = 1f, favorites: FavoriteSports = FavoriteSports.Default) = rule.runOnUiThread {
        rule.activity.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                FouleeTheme { SportsStep(favorites, onToggle = { toggled += it }, onContinue = { continues++ }) }
            }
        }
    }

    @Test
    fun `shows the indicator, the title as the only heading, the line and the pill`() {
        show()
        rule.onNodeWithContentDescription("Étape 1 sur 3").assertIsDisplayed()
        rule.onNode(isHeading()).assertTextEquals("Quels sont\ntes sports\u00A0?")
        rule.onAllNodes(isHeading()).assertCountEquals(1)
        rule.onNodeWithText("Coche tes favoris\u00A0: ils passent en tête. Tes jours d’affilée, eux, comptent toutes tes activités.").assertIsDisplayed()
        rule.onNodeWithText("Continuer").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun `continue fires once and a row reports its sport`() {
        show()
        rule.onNodeWithText("Continuer").performClick()
        rule.onNodeWithText("Course").performClick()
        assertEquals(1, continues)
        assertEquals(listOf(Sport.Running), toggled)
    }

    @Test
    fun `the pill sits at the bottom edge on the gutter, the indicator under the sports top`() {
        show()
        val root = rule.onRoot().getBoundsInRoot()
        val pill = rule.onNodeWithText("Continuer").getBoundsInRoot()
        assertEquals(root.bottom - 32.dp, pill.bottom)
        assertEquals(24.dp, pill.left)
        assertEquals(56.dp, rule.onNodeWithContentDescription("Étape 1 sur 3").getBoundsInRoot().top)
    }

    @Test
    fun `a block gap of background separates the scrolling viewport from the pill`() {
        show()
        val viewport = rule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)).getBoundsInRoot()
        val pill = rule.onNodeWithText("Continuer").getBoundsInRoot()
        assertTrue("gap ${pill.top - viewport.bottom}", pill.top - viewport.bottom >= 24.dp)
    }

    @Test
    @Config(qualifiers = "fr-w412dp-h500dp-night-mdpi")
    fun `at font scale 2 in a short window the scrolling viewport keeps a line of body text`() {
        show(fontScale = 2f)
        // One body line: 22 sp at font scale 2.
        rule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)).assertHeightIsAtLeast(44.dp)
        rule.onNodeWithText("Continuer").assertIsDisplayed()
    }

    @Test
    fun `at font scale 2 in dark nothing is cut and the pill stays reachable`() {
        show(fontScale = 2f)
        rule.assertNoTextCut()
        rule.onNodeWithText("Continuer").assertIsDisplayed()
    }
}
