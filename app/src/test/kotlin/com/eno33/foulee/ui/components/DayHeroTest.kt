package com.eno33.foulee.ui.components

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.dp
import com.eno33.foulee.ui.PrivacyActivity
import com.eno33.foulee.ui.theme.FouleeTheme
import com.eno33.foulee.ui.theme.LightColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

class FilledLengthTest {
    @Test
    fun `NaN progress counts as zero`() = assertEquals(0f, filledLength(Float.NaN, 100f), 0.001f)

    @Test
    fun `progress scales the length`() = assertEquals(60f, filledLength(0.6f, 100f), 0.001f)

    @Test
    fun `progress above one is clamped`() = assertEquals(100f, filledLength(1.3f, 100f), 0.001f)

    @Test
    fun `negative progress is clamped to zero`() = assertEquals(0f, filledLength(-0.5f, 100f), 0.001f)
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "fr-w412dp-h915dp-notnight-mdpi")
class DayHeroTest {
    @get:Rule
    val rule = createAndroidComposeRule<PrivacyActivity>()

    private val tracks = listOf(HeroTrack("18 / 30 min", 0.6f, Color.Red, "Minutes", "18 minutes sur 30"))

    private fun show(fontScale: Float, title: String = "Encore 12 min") {
        rule.runOnUiThread {
            rule.activity.setContent {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                    FouleeTheme { DayHero(title, "pour atteindre ton objectif", tracks, "18 minutes sur 30", Modifier.width(372.dp)) }
                }
            }
        }
    }

    @Test
    fun `it is a heading only when the caller asks`() {
        show(1f)
        rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)).assertCountEquals(0)
        rule.runOnUiThread {
            rule.activity.setContent {
                FouleeTheme { DayHero("t", "l", tracks, "d", isHeading = true) }
            }
        }
        rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)).assertCountEquals(1)
    }

    @Test
    fun `the header reads its description once and each track is its own element`() {
        show(1f)
        val described = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription)).fetchSemanticsNodes()
        assertEquals(listOf("18 minutes sur 30", "Minutes"), described.map { it.config[SemanticsProperties.ContentDescription].single() })
        val track = described.single { it.config[SemanticsProperties.ContentDescription].single() == "Minutes" }
        assertEquals("18 minutes sur 30", track.config[SemanticsProperties.StateDescription])
        assertFalse(track.config.contains(SemanticsActions.OnClick))
        // The title and line are hidden under the header description: only the track text stays in the tree.
        val texts = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = false).fetchSemanticsNodes()
        assertEquals(listOf(track.id), texts.map { it.id })
    }

    private fun assertNothingCut() {
        val texts = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
            .fetchSemanticsNodes()
        assertEquals(3, texts.size)
        for (node in texts) {
            val layout = layoutOf(node)
            // size is coerced into the constraints, so only the right edge of each line can show a cut in width.
            for (line in 0 until layout.lineCount) {
                assertTrue("${layout.layoutInput.text} line $line cut in width", layout.getLineRight(line) <= layout.size.width)
            }
            assertFalse("${layout.layoutInput.text} cut in height", layout.didOverflowHeight)
        }
    }

    private fun titleLayout(): TextLayoutResult {
        val texts = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true).fetchSemanticsNodes()
        return layoutOf(texts.first { layoutOf(it).layoutInput.text.text.startsWith("Encore") })
    }

    private fun layoutOf(node: SemanticsNode): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        assertTrue(node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results) ?: false)
        return results.single()
    }

    @Test
    fun `nothing is cut at font scale 2`() {
        show(2f)
        assertNothingCut()
    }

    @Test
    fun `a long title wraps instead of being cut at font scale 2`() {
        show(2f, "Encore 12 minutes pour ton objectif")
        assertNothingCut()
        assertTrue(titleLayout().lineCount > 1)
    }

    private val twoTracks = tracks + HeroTrack("4 200 / 8 000 pas", 0.5f, Color.Green, "Pas", "4 200 pas sur 8 000")

    private fun showTracks(shown: List<HeroTrack>, fontScale: Float = 1f, modifier: Modifier = Modifier.width(372.dp)) {
        rule.runOnUiThread {
            rule.activity.setContent {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                    FouleeTheme { DayHero("Encore 12 min", "pour atteindre ton objectif", shown, "d", modifier) }
                }
            }
        }
    }

    @Test
    fun `more tracks than rows are refused`() {
        val three = twoTracks + twoTracks.first()
        val thrown = runCatching { showTracks(three); rule.waitForIdle() }.exceptionOrNull()
        assertTrue(generateSequence(thrown) { it.cause }.any { it is IllegalArgumentException })
    }

    @Test
    fun `at font scale 2 each track level clears its label and each label clears the track above`() {
        val labelHeight = 44.dp
        val places = placeRows(listOf(labelHeight, labelHeight))
        places.forEach { assertTrue(it.level - (it.labelTop + labelHeight) >= 12.dp) }
        assertTrue(places[1].labelTop >= places[0].level + 7.5.dp)
    }

    @Test
    fun `at font scale 1 the rows keep their design places`() {
        val places = placeRows(listOf(22.dp, 22.dp))
        assertEquals(listOf(54.dp, 114.dp), places.map { it.level })
        assertEquals(listOf(14.dp, 74.dp), places.map { it.labelTop })
    }

    @Test
    fun `a long label stays right of the curve and nothing is cut`() {
        showTracks(listOf(HeroTrack("18 minutes / 30 minutes aujourd'hui", 0.6f, Color.Red, "Minutes", "x")), fontScale = 2f)
        assertNothingCut()
        val label = rule.onNode(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("Minutes"))).fetchSemanticsNode()
        val density = rule.activity.resources.displayMetrics.density
        assertTrue(label.boundsInRoot.left >= 124.1f * density - 1f)
    }

    @Test
    fun `the track start stays hidden in a card taller than its area`() {
        showTracks(tracks, modifier = Modifier.width(372.dp).height(500.dp))
        val density = rule.activity.resources.displayMetrics.density
        val label = rule.onNode(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("Minutes"))).fetchSemanticsNode()
        val areaBottom = label.boundsInRoot.top - 14f * density + 170f * density
        val image = rule.onRoot().captureToImage().toPixelMap()
        // Just under the area, where the start of the track (y 185 dp, x 10 dp) would show.
        val pixel = image[(13f * density).toInt(), (areaBottom + 8f * density).toInt()]
        assertEquals(LightColors.heroCard, pixel)
    }
}
