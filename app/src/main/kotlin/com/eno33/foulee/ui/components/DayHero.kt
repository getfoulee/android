package com.eno33.foulee.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.eno33.foulee.ui.theme.DarkColors
import com.eno33.foulee.ui.theme.FouleeTheme

/** One goal track of the hero: [progress] is clamped to 0..1 when drawn, [label] sits right-aligned above the track. A screen reader hears [spokenName] then [spokenValue], with no action. */
data class HeroTrack(val label: String, val progress: Float, val color: Color, val spokenName: String, val spokenValue: String)

/** Length of the filled part of a track of [length]: [progress] clamped to 0..1, so a goal beaten never overflows. */
fun filledLength(progress: Float, length: Float): Float = progress.coerceIn(0f, 1f) * length

private val TRACK_AREA_HEIGHT = 170.dp
private val TRACK_WIDTH = 15.dp
private val DOT_RADIUS = 4.2.dp
private val TRACK_ROW_GAP = 60.dp

// The card is dark in both themes, so its text is the dark theme ink, not the current one.
private val HERO_INK = DarkColors.ink
private val HERO_SECONDARY = DarkColors.secondaryText

/**
 * The always dark card of the home screen, as in `design/screens/Main.png`: [title] and [line], then [tracks].
 * Geometry is read from `design/html/Main.html` (372 x 170 box, first track 54 high). A screen reader hears the title and line as one element, [contentDescription], which is a heading when [isHeading] is set, then each track as its own element.
 */
@Composable
fun DayHero(
    title: String,
    line: String,
    tracks: List<HeroTrack>,
    contentDescription: String,
    modifier: Modifier = Modifier,
    isHeading: Boolean = false,
) {
    val colors = FouleeTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(FouleeTheme.shapes.hero)
            .background(colors.heroCard),
    ) {
        Column(
            Modifier.padding(start = 22.dp, end = 22.dp, top = 22.dp).clearAndSetSemantics {
                this.contentDescription = contentDescription
                if (isHeading) heading()
            },
        ) {
            Text(title, style = FouleeTheme.type.display, color = HERO_INK)
            Spacer(Modifier.height(4.dp))
            Text(line, style = FouleeTheme.type.subheadline, color = HERO_SECONDARY)
        }
        Box(Modifier.fillMaxWidth().height(TRACK_AREA_HEIGHT)) {
            tracks.forEachIndexed { index, track ->
                Text(
                    track.label,
                    style = FouleeTheme.type.headline,
                    color = HERO_INK,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 23.dp, top = 14.dp + TRACK_ROW_GAP * index)
                        .semantics {
                            this.contentDescription = track.spokenName
                            stateDescription = track.spokenValue
                        },
                )
            }
            Canvas(Modifier.matchParentSize()) {
                tracks.forEachIndexed { index, track -> drawTrack(index, track, colors.heroTrack, colors.highlight, colors.heroCard) }
            }
        }
    }
}

private fun DrawScope.drawTrack(index: Int, track: HeroTrack, trackColor: Color, highlight: Color, card: Color) {
    val startX = if (index == 0) 10.dp.toPx() else 48.dp.toPx()
    val y = (if (index == 0) 54.dp else 114.dp).toPx()
    val endX = size.width - 30.5.dp.toPx()
    // Rises from below the bottom left corner, bends, then runs straight to the right.
    val rise = if (index == 0) Rise(34.5f, 116.9f, 57.2f, 124.1f) else Rise(61.3f, 148.1f, 73.6f, 109.7f)
    val path = Path().apply {
        moveTo(startX, 185.dp.toPx())
        lineTo(rise.kneeX.dp.toPx(), rise.kneeY.dp.toPx())
        quadraticTo(rise.controlX.dp.toPx(), y, rise.topX.dp.toPx(), y)
        lineTo(endX, y)
    }
    val stroke = Stroke(width = TRACK_WIDTH.toPx(), cap = StrokeCap.Round)
    drawPath(path, trackColor, style = stroke)
    val measure = PathMeasure().apply { setPath(path, false) }
    val filled = filledLength(track.progress, measure.length)
    if (filled > 0f) {
        val part = Path()
        measure.getSegment(0f, filled, part, true)
        drawPath(part, track.color, style = stroke)
    }
    val end: Offset = measure.getPosition(filled)
    // Full: a dark centre inside the colour reads as a ring; otherwise the highlight dot.
    drawCircle(if (track.progress >= 1f) card else highlight, DOT_RADIUS.toPx(), end)
}

private class Rise(val kneeX: Float, val kneeY: Float, val controlX: Float, val topX: Float)

