package com.eno33.foulee.ui.components

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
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
import org.robolectric.annotation.GraphicsMode

/** Real font metrics (NATIVE): the label of a fixed chip must shrink instead of being cut at font scale 2. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "fr-w412dp-h915dp-notnight-mdpi")
class DayChipFontScaleTest {
    @get:Rule
    val rule = createAndroidComposeRule<PrivacyActivity>()

    private fun show(content: @Composable () -> Unit) {
        rule.runOnUiThread {
            rule.activity.setContent {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, FONT_SCALE)) {
                    // 412 dp screen minus 2 x 20 dp gutter.
                    FouleeTheme { Row(Modifier.width(372.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) { content() } }
                }
            }
        }
    }

    private fun assertNoLabelIsCut(expected: Int) {
        val labels = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
            .fetchSemanticsNodes()
        assertEquals(expected, labels.size)
        for (node in labels) {
            val results = mutableListOf<TextLayoutResult>()
            assertTrue(node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results) ?: false)
            val layout = results.single()
            assertFalse("label ${layout.layoutInput.text} cut in width", layout.didOverflowWidth)
            assertFalse("label ${layout.layoutInput.text} cut in height", layout.didOverflowHeight)
        }
    }

    @Test
    fun `week labels are not cut at font scale 2`() {
        show { for (day in 23..29) DayChip("$day", DayChipStyle.Upcoming, "jour $day", onClick = null) }
        assertNoLabelIsCut(7)
    }

    @Test
    fun `goal letters are not cut at font scale 2`() {
        show { for (letter in "LMMJVSD") DayChip("$letter", DayChipStyle.Selected, "jour $letter", onClick = {}) }
        assertNoLabelIsCut(7)
    }

    @Test
    fun `streak badge stays on one line at font scale 2 in a narrow box`() {
        rule.runOnUiThread {
            rule.activity.setContent {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, FONT_SCALE)) {
                    FouleeTheme { Box(Modifier.width(100.dp)) { StreakBadge("30+ j", "30 jours") } }
                }
            }
        }
        val results = mutableListOf<TextLayoutResult>()
        val node = rule.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
            .fetchSemanticsNode()
        assertTrue(node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results) ?: false)
        val layout = results.single()
        assertEquals(1, layout.lineCount)
        assertFalse("badge text cut in width", layout.didOverflowWidth)
        assertFalse("badge text cut in height", layout.didOverflowHeight)
    }

    private companion object {
        const val FONT_SCALE = 2f
    }
}
