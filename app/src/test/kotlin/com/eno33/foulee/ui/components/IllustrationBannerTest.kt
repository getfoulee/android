package com.eno33.foulee.ui.components

import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.eno33.foulee.ui.theme.LightColors
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eno33.foulee.R
import com.eno33.foulee.ui.PrivacyActivity
import com.eno33.foulee.ui.assertColorNear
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

    private fun show(
        picture: Int?,
        fontScale: Float = 1f,
        title: String = "Course",
        direction: LayoutDirection = LayoutDirection.Ltr,
        firstDay: Boolean = false,
        surface: Color? = null,
    ) {
        rule.runOnUiThread {
            rule.activity.setContent {
                val density = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(density.density, fontScale),
                    LocalLayoutDirection provides direction,
                ) {
                    FouleeTheme {
                        Box(Modifier.background(surface ?: FouleeTheme.colors.background)) {
                            IllustrationBanner(
                                if (picture == null) BannerArt.Tint(Color.Magenta) else BannerArt.Picture(picture), "Dernière sortie", title, "Ce matin · 2,9 km · 18 min",
                                "Course, ce matin", Modifier.width(372.dp),
                                titleStyle = if (firstDay) FouleeTheme.type.title1 else FouleeTheme.type.largeTitle,
                                titleWidth = if (firstDay) 220.dp else Dp.Unspecified,
                            )
                        }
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


    private fun titleLayout(prefix: String = "Course à"): TextLayoutResult =
        rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
            .fetchSemanticsNodes()
            .map { node ->
                val results = mutableListOf<TextLayoutResult>()
                assertTrue(node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results) ?: false)
                results.single()
            }
            .first { it.layoutInput.text.text.startsWith(prefix) }

    @Test
    fun `a long title wraps whole at font scale 2 and the card grows`() {
        show(R.drawable.sport_running, fontScale = 2f, title = LONG_TITLE)
        val title = titleLayout()
        assertTrue(title.lineCount > 1)
        assertFalse(title.didOverflowHeight)
        assertTrue(bannerHeightDp() > 152f)
    }

    @Test
    fun `at font scale 1,3 a long title shrinks to one line`() {
        show(R.drawable.sport_running, fontScale = 1.3f, title = LONG_TITLE)
        val title = titleLayout()
        assertEquals(1, title.lineCount)
        // Without autoSize the one line overflows the width: the shrink makes it fit.
        assertTrue(title.multiParagraph.maxIntrinsicWidth <= title.size.width)
    }

    @Test
    fun `just above font scale 1,3 the same title wraps at full size`() {
        show(R.drawable.sport_running, fontScale = 1.31f, title = LONG_TITLE)
        assertTrue(titleLayout().lineCount > 1)
    }

    @Test
    fun `the first-day title wraps to two lines of 28 sp in a 220 dp box`() {
        show(R.drawable.sport_walking, title = "Ta première t’attend", firstDay = true)
        val title = titleLayout("Ta première")
        assertEquals(2, title.lineCount)
        assertEquals(220f, title.size.width.toFloat(), 1f)
    }

    @Test
    fun `without a picture the tint gradient shows where the shade ends`() {
        show(null)
        val pixels = rule.onNodeWithContentDescription("Course, ce matin").captureToImage().toPixelMap()
        assertTint(pixels[pixels.width * 9 / 10, pixels.height / 2], 0.755f)
    }

    @Test
    fun `the tint gradient has no opaque layer under it`() {
        show(null, surface = Color.Red)
        val pixels = rule.onNodeWithContentDescription("Course, ce matin").captureToImage().toPixelMap()
        assertColorNear(Color.Magenta.copy(alpha = 0.755f).compositeOver(Color.Red), pixels[pixels.width * 9 / 10, pixels.height / 2])
    }

    @Test
    fun `in a right to left layout the gradient and the shade mirror`() {
        show(null, direction = LayoutDirection.Rtl)
        val pixels = rule.onNodeWithContentDescription("Course, ce matin").captureToImage().toPixelMap()
        assertTint(pixels[pixels.width / 10, pixels.height / 2], 0.755f)
    }

    private fun assertTint(actual: Color, alpha: Float) =
        assertColorNear(Color.Magenta.copy(alpha = alpha).compositeOver(LightColors.background), actual)

    private companion object {
        const val LONG_TITLE = "Course à pied en montagne"
    }
}
