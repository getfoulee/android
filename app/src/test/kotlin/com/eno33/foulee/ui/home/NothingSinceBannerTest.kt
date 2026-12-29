package com.eno33.foulee.ui.home

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import com.eno33.foulee.ui.PrivacyActivity
import com.eno33.foulee.ui.theme.FouleeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The first-day title is the 28/34 style wrapping in its 220 dp column, as `AccueilPremierJour.html`. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w320dp-h640dp-mdpi")
class NothingSinceBannerTest {
    @get:Rule
    val rule = createAndroidComposeRule<PrivacyActivity>()

    @Test
    fun `the title wraps whole in its column on a narrow screen`() {
        val title = "Nothing since Nov 30, 2026"
        rule.runOnUiThread {
            rule.activity.setContent { FouleeTheme { Box(Modifier.width(288.dp)) { NothingSinceBanner(title) } } }
        }
        val layouts = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
            .fetchSemanticsNodes()
            .map { node ->
                val results = mutableListOf<TextLayoutResult>()
                assertTrue(node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results) ?: false)
                results.single()
            }
        val layout = layouts.first { it.layoutInput.text.text == title }
        assertEquals(34f, layout.layoutInput.style.lineHeight.value, 0.01f)
        assertTrue("title not wrapped", layout.lineCount >= 2)
        assertTrue("title cut", !layout.didOverflowWidth && !layout.didOverflowHeight)
        assertTrue("title wider than its column", layout.size.width <= 220)
    }
}
