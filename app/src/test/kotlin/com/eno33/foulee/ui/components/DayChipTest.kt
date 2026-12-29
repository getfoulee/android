package com.eno33.foulee.ui.components

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.assertTouchWidthIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.eno33.foulee.ui.PrivacyActivity
import com.eno33.foulee.ui.theme.FouleeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "fr-w412dp-h915dp-notnight-mdpi")
class DayChipTest {
    @get:Rule
    val rule = createAndroidComposeRule<PrivacyActivity>()

    private fun show(fontScale: Float = 1f, content: @Composable () -> Unit) {
        rule.runOnUiThread {
            rule.activity.setContent {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                    FouleeTheme { Box(Modifier.width(412.dp)) { content() } }
                }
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
    }

    @Test
    fun `chip stays 44 dp and the label stays on one line when the label is far too wide`() {
        // Robolectric text is 1 px wide per character and ignores the font scale: a 60 character label stands for a huge one.
        show {
            Row { for (day in 23..29) DayChip("W".repeat(60), DayChipStyle.Upcoming, "jour $day", onClick = null) }
        }
        for (day in 23..29) {
            rule.onNodeWithContentDescription("jour $day").assertWidthIsEqualTo(44.dp).assertHeightIsEqualTo(44.dp)
            val results = mutableListOf<TextLayoutResult>()
            val label = rule.onNodeWithContentDescription("jour $day", useUnmergedTree = true).fetchSemanticsNode().children.first()
            assertTrue(label.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results) ?: false)
            assertEquals(1, results.single().lineCount)
        }
    }

    @Test
    fun `badge reads its description`() {
        show { StreakBadge("12 j", "12 jours d'affilée") }
        rule.onNodeWithContentDescription("12 jours d'affilée").assertTouchHeightIsEqualTo(44.dp)
    }
}
