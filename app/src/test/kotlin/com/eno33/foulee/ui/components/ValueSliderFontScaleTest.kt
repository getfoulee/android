package com.eno33.foulee.ui.components

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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

/** Real font metrics (NATIVE): figure, unit and end labels stay whole at font scale 2 in a 372 dp card. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "fr-w412dp-h915dp-notnight-mdpi")
class ValueSliderFontScaleTest {
    @get:Rule
    val rule = createAndroidComposeRule<PrivacyActivity>()

    @Test
    fun `figure, unit and end labels are not cut at font scale 2`() {
        rule.runOnUiThread {
            rule.activity.setContent {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                    FouleeTheme {
                        Box(Modifier.width(372.dp)) {
                            ValueSlider(
                                value = 30, choices = 10..60 step 5, valueText = "30", unitText = "minutes",
                                label = "Objectif", minLabel = "10 min", maxLabel = "60 min", color = Color.Red, onChange = {}, enabled = true,
                            )
                        }
                    }
                }
            }
        }
        val labels = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
            .fetchSemanticsNodes()
        assertEquals(4, labels.size)
        for (node in labels) {
            val results = mutableListOf<TextLayoutResult>()
            assertTrue(node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results) ?: false)
            val layout = results.single()
            // didOverflowWidth compares with the constraint, not with the text: it is true for any text narrower than its box.
            assertTrue("${layout.layoutInput.text} cut in width", layout.getLineRight(0) <= layout.size.width)
            assertFalse("${layout.layoutInput.text} cut in height", layout.didOverflowHeight)
            assertEquals("${layout.layoutInput.text} wrapped", 1, layout.lineCount)
        }
    }
}
