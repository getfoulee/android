package com.eno33.foulee.ui.components

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.assertTouchWidthIsEqualTo
import androidx.compose.ui.test.assertLeftPositionInRootIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.eno33.foulee.ui.PrivacyActivity
import com.eno33.foulee.ui.theme.FouleeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "fr-w412dp-h915dp-notnight-mdpi")
class DayChipTest {
    @get:Rule
    val rule = createAndroidComposeRule<PrivacyActivity>()

    private fun show(content: @Composable () -> Unit) {
        rule.runOnUiThread {
            rule.activity.setContent {
                FouleeTheme { Box(Modifier.width(412.dp)) { content() } }
            }
        }
    }

    @Test
    fun `every week style is 44 dp and reads the description, not the label`() {
        val weekStyles = listOf(DayChipStyle.Kept, DayChipStyle.Today, DayChipStyle.Missed, DayChipStyle.Rest, DayChipStyle.Upcoming)
        show { Row { weekStyles.forEach { DayChip("29", it, "jour $it", onClick = null) } } }
        for (style in weekStyles) {
            rule.onNodeWithContentDescription("jour $style").assertWidthIsEqualTo(44.dp).assertHeightIsEqualTo(44.dp)
        }
    }

    @Test
    fun `clickable chip has a 48 dp touch target and calls onClick`() {
        var clicks = 0
        show { DayChip("29", DayChipStyle.Today, "mardi 29, aujourd'hui", onClick = { clicks++ }) }
        val node = rule.onNodeWithContentDescription("mardi 29, aujourd'hui")
        node.assertTouchHeightIsEqualTo(48.dp).assertTouchWidthIsEqualTo(48.dp)
        node.performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun `chip without onClick has no click action`() {
        show { DayChip("29", DayChipStyle.Kept, "mardi 29, objectif tenu", onClick = null) }
        rule.onNodeWithContentDescription("mardi 29, objectif tenu")
            .assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
    }

    @Test
    fun `selected and unselected announce their state`() {
        show {
            Row {
                DayChip("L", DayChipStyle.Selected, "Lundi", onClick = {})
                DayChip("S", DayChipStyle.Unselected, "Samedi", onClick = {})
            }
        }
        rule.onNodeWithContentDescription("Lundi").assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.On))
            .assertWidthIsEqualTo(48.dp)
        rule.onNodeWithContentDescription("Samedi").assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.Off))
    }

    @Test
    fun `toggle chip calls onClick`() {
        var clicks = 0
        show { DayChip("L", DayChipStyle.Unselected, "Lundi", onClick = { clicks++ }) }
        rule.onNodeWithContentDescription("Lundi").performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun `toggle chip without onClick has no action but still announces its state`() {
        show { DayChip("L", DayChipStyle.Selected, "Lundi", onClick = null) }
        rule.onNodeWithContentDescription("Lundi")
            .assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.On))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox))
    }

    @Test
    fun `clickable chip takes 44 dp of layout like a plain one`() {
        show {
            Row {
                DayChip("29", DayChipStyle.Today, "a", onClick = {})
                DayChip("30", DayChipStyle.Upcoming, "b", onClick = null)
            }
        }
        rule.onNodeWithContentDescription("a").assertWidthIsEqualTo(44.dp)
        rule.onNodeWithContentDescription("b").assertLeftPositionInRootIsEqualTo(44.dp)
    }

    @Test
    fun `seven clickable chips with 6 dp gaps fit 320 dp and keep a 48 dp touch target`() {
        rule.runOnUiThread {
            rule.activity.setContent {
                FouleeTheme {
                    Row(Modifier.width(320.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (day in 1..7) DayChip("$day", DayChipStyle.Upcoming, "d$day", onClick = {}, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
        val first = rule.onNodeWithContentDescription("d1").fetchSemanticsNode().boundsInRoot
        val last = rule.onNodeWithContentDescription("d7").fetchSemanticsNode().boundsInRoot
        assertEquals(first.width, first.height, 0.01f)
        val density = rule.activity.resources.displayMetrics.density
        assertTrue("chip must be narrower than 44 dp", first.width / density < 44f)
        assertTrue("last chip overflows 320 dp", last.right / density <= 320.01f)
        rule.onNodeWithContentDescription("d4").assertTouchWidthIsEqualTo(48.dp).assertTouchHeightIsEqualTo(48.dp)
    }

    @Test
    fun `weighted chips in a wide row stay at 44 dp`() {
        rule.runOnUiThread {
            rule.activity.setContent {
                FouleeTheme {
                    Row(Modifier.width(372.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (day in 1..7) DayChip("$day", DayChipStyle.Upcoming, "d$day", onClick = {}, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
        rule.onNodeWithContentDescription("d1").assertWidthIsEqualTo(44.dp).assertHeightIsEqualTo(44.dp)
    }

    /** The pixel 3 dp left of the circle: in the ring (1.5 to 4 dp outside), mdpi so 1 dp is 1 px. */
    private fun pixelInRing(style: DayChipStyle): Color {
        var action = Color.Unspecified
        rule.runOnUiThread {
            rule.activity.setContent {
                FouleeTheme {
                    action = FouleeTheme.colors.pillStart
                    Box(Modifier.padding(8.dp)) { DayChip("29", style, "d", onClick = null) }
                }
            }
        }
        rule.waitForIdle()
        val pixel = rule.onRoot().captureToImage().toPixelMap()[5, 30]
        return if (pixel == action) action else Color.Transparent
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `a kept today is ringed in the action colour`() {
        assertNotEquals(Color.Transparent, pixelInRing(DayChipStyle.KeptToday))
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `a plain kept day has no ring`() {
        assertEquals(Color.Transparent, pixelInRing(DayChipStyle.Kept))
    }

    @Test
    fun `badge reads its description`() {
        show { StreakBadge("12 j", "12 jours d'affilée") }
        rule.onNodeWithContentDescription("12 jours d'affilée").assertTouchHeightIsEqualTo(44.dp)
    }
}
