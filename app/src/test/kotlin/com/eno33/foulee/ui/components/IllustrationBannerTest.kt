package com.eno33.foulee.ui.components

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.eno33.foulee.R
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

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "fr-w412dp-h915dp-notnight-mdpi")
class IllustrationBannerTest {
    @get:Rule
    val rule = createAndroidComposeRule<PrivacyActivity>()

    private fun show(picture: Int?, fontScale: Float = 1f, title: String = "Course") {
        rule.runOnUiThread {
            rule.activity.setContent {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                    FouleeTheme {
                        IllustrationBanner(
                            picture, Color.Magenta, "Dernière sortie", title, "Ce matin · 2,9 km · 18 min",
                            "Course, ce matin", Modifier.width(372.dp),
                        )
                    }
                }
            }
        }
    }

    private fun bannerHeightDp(): Float {
        val node = rule.onNodeWithContentDescription("Course, ce matin").fetchSemanticsNode()
        return node.size.height / rule.activity.resources.displayMetrics.density
    }

    @Test
    fun `372 dp wide it is 152 dp high`() {
        show(R.drawable.sport_running)
        assertEquals(152f, bannerHeightDp(), 0.6f)
    }

    @Test
    fun `without a picture the texts still show`() {
        show(null)
        val texts = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
            .fetchSemanticsNodes()
        assertEquals(3, texts.size)
        assertEquals(152f, bannerHeightDp(), 0.6f)
    }

    @Test
    fun `one element reads the description and the picture has none`() {
        show(R.drawable.sport_running)
        val roots = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription), useUnmergedTree = true)
            .fetchSemanticsNodes()
        assertEquals(listOf("Course, ce matin"), roots.map { it.config[SemanticsProperties.ContentDescription].single() })
    }

    @Test
    fun `a long title wraps whole at font scale 2 and the card grows`() {
        show(R.drawable.sport_running, fontScale = 2f, title = "Course à pied en montagne")
        val title = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
            .fetchSemanticsNodes()
            .map { node ->
                val results = mutableListOf<TextLayoutResult>()
                assertTrue(node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results) ?: false)
                results.single()
            }
            .first { it.layoutInput.text.text.startsWith("Course à") }
        assertTrue(title.lineCount > 1)
        assertFalse(title.didOverflowHeight)
        assertTrue(bannerHeightDp() > 152f)
    }
}
