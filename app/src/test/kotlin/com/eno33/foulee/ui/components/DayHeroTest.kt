package com.eno33.foulee.ui.components

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.dp
import com.eno33.foulee.assertNoTextCut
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

    private fun show(fontScale: Float, title: String = "Encore 12 min") = showTracks(tracks, fontScale, title = title)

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
        rule.assertNoTextCut(expected = 3)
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

    private fun showTracks(shown: List<HeroTrack>, fontScale: Float = 1f, modifier: Modifier = Modifier.width(372.dp), title: String = "Encore 12 min", direction: LayoutDirection = LayoutDirection.Ltr) {
        rule.runOnUiThread {
            rule.activity.setContent {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale), LocalLayoutDirection provides direction) {
                    FouleeTheme { DayHero(title, "pour atteindre ton objectif", shown, "18 minutes sur 30", modifier) }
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
    fun `at font scale 2 each level clears its measured label, the knee stays below the level and the area holds both tracks`() {
        showTracks(twoTracks, fontScale = 2f)
        val density = rule.activity.resources.displayMetrics.density
        val area = rule.onNodeWithTag(TRACKS_TAG).fetchSemanticsNode().boundsInRoot
        val labels = twoTracks.map { track ->
            rule.onNode(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf(track.spokenName))).fetchSemanticsNode().boundsInRoot
        }
        val heights = labels.map { (it.height / density).dp }
        val places = placeRows(heights)
        assertEquals(trackAreaHeight(places).value, area.height / density, 0.6f)
        places.forEachIndexed { index, place ->
            val labelBottom = (labels[index].bottom - area.top) / density
            assertTrue("level $index clears its label", place.level.value - labelBottom >= 11.5f)
            assertTrue("stroke $index inside the area", place.level.value + 7.5f <= area.height / density)
            assertTrue("knee $index not above its level", kneeY(index, place.level, trackStartY(trackAreaHeight(places))) >= place.level)
        }
        assertTrue("label 1 clears track 0", (labels[1].top - area.top) / density >= places[0].level.value + 11.5f - 0.6f)
    }

    @Test
    fun `at font scale 1 the rows keep their design places`() {
        val places = placeRows(listOf(22.dp, 22.dp))
        assertEquals(listOf(54.dp, 114.dp), places.map { it.level })
        assertEquals(listOf(14.dp, 74.dp), places.map { it.labelTop })
        assertEquals(170.dp, trackAreaHeight(places))
        assertEquals(listOf(116.9.dp, 148.1.dp), places.mapIndexed { i, p -> kneeY(i, p.level, trackStartY(trackAreaHeight(places))) })
    }

    @Test
    fun `a long label stays right of the curve, ends at the right edge and nothing is cut`() {
        showTracks(listOf(HeroTrack("18 minutes / 30 minutes aujourd'hui", 0.6f, Color.Red, "Minutes", "x")), fontScale = 2f)
        assertNothingCut()
        val label = rule.onNode(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("Minutes"))).fetchSemanticsNode()
        val density = rule.activity.resources.displayMetrics.density
        assertTrue(label.boundsInRoot.left >= 124.1f * density - 1f)
        val layout = layoutOf(label)
        assertTrue(layout.lineCount > 1)
        // End aligned: every line stops at the right edge of the label, whatever its length.
        for (line in 0 until layout.lineCount) assertEquals(layout.size.width.toFloat(), layout.getLineRight(line), 1f)
    }

    @Test
    fun `the track start stays hidden in a card taller than its area`() {
        showTracks(tracks, modifier = Modifier.width(372.dp).height(500.dp))
        val density = rule.activity.resources.displayMetrics.density
        val area = rule.onNodeWithTag(TRACKS_TAG).fetchSemanticsNode().boundsInRoot
        val image = rule.onRoot().captureToImage().toPixelMap()
        // Just under the area, where the start of the track (y 185 dp, x 10 dp) would show.
        val pixel = image[(13f * density).toInt(), (area.bottom + 8f * density).toInt()]
        assertEquals(LightColors.heroCard, pixel)
    }

    private fun trackPixels(shown: List<HeroTrack>, direction: LayoutDirection): PixelMap {
        showTracks(shown, direction = direction)
        return rule.onNodeWithTag(TRACKS_TAG).captureToImage().toPixelMap()
    }

    private fun assertMirrored(shown: List<HeroTrack>) {
        val ltr = trackPixels(shown, LayoutDirection.Ltr)
        val rtl = trackPixels(shown, LayoutDirection.Rtl)
        assertEquals(ltr.width, rtl.width)
        var differing = 0
        var asymmetric = 0
        for (y in 0 until ltr.height) for (x in 0 until ltr.width) {
            val a = ltr[x, y]
            if (a.differsFrom(rtl[ltr.width - 1 - x, y])) differing++
            if (a.differsFrom(ltr[ltr.width - 1 - x, y])) asymmetric++
        }
        assertTrue("the drawing is not symmetric by itself ($asymmetric)", asymmetric > 500)
        assertTrue("$differing pixels differ from the flipped LTR capture", differing <= 20)
    }

    private fun Color.differsFrom(other: Color) = maxOf(kotlin.math.abs(red - other.red), kotlin.math.abs(green - other.green), kotlin.math.abs(blue - other.blue)) > 0.12f

    @Test
    fun `in a right to left layout one track is the left to right drawing flipped`() =
        assertMirrored(listOf(HeroTrack("", 0.6f, Color.Red, "Minutes", "x")))

    @Test
    fun `in a right to left layout both tracks are mirrored`() =
        assertMirrored(listOf(HeroTrack("", 0.6f, Color.Red, "Minutes", "x"), HeroTrack("", 0.5f, Color.Green, "Pas", "y")))

    @Test
    fun `in a right to left layout a long label stays left of the curve, starts at the left edge and nothing is cut`() {
        showTracks(listOf(HeroTrack("18 minutes / 30 minutes aujourd'hui", 0.6f, Color.Red, "Minutes", "x")), fontScale = 2f, direction = LayoutDirection.Rtl)
        assertNothingCut()
        val label = rule.onNode(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("Minutes"))).fetchSemanticsNode()
        val density = rule.activity.resources.displayMetrics.density
        assertTrue(label.boundsInRoot.right <= (372f - 124.1f) * density + 1f)
        assertEquals(23f * density, label.boundsInRoot.left, 1f)
    }
}
