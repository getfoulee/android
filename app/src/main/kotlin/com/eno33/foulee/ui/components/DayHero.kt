package com.eno33.foulee.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.eno33.foulee.ui.theme.DarkColors
import com.eno33.foulee.ui.theme.FouleeTheme

/** One goal track of the hero: [progress] is clamped to 0..1 when drawn (NaN counts as 0), [label] sits right-aligned above the track. A screen reader hears [spokenName] then [spokenValue], with no action. */
data class HeroTrack(val label: String, val progress: Float, val color: Color, val spokenName: String, val spokenValue: String)

/** Length of the filled part of a track of [length]: [progress] clamped to 0..1, so a goal beaten never overflows. NaN counts as 0. */
fun filledLength(progress: Float, length: Float): Float = if (progress.isNaN()) 0f else progress.coerceIn(0f, 1f) * length

private val TRACK_AREA_HEIGHT = 170.dp
private val TRACK_WIDTH = 15.dp
private val DOT_RADIUS = 4.2.dp
private val LABEL_END_PADDING = 23.dp

/** Least space between the bottom of a label and the centre line of its track (half the stroke plus a margin). */
private val LABEL_CLEARANCE = 12.dp

/** Least space between the stroke of a track and the label of the next row. */
private val ROW_GAP = 4.dp

internal const val TRACKS_TAG = "heroTracks"

/** Least space between the stroke of the last track and the bottom of the area. */
private val AREA_MARGIN = 4.dp

/** Where every track starts in an area of the design height. */
private val TRACK_START_Y = 185.dp
private val TRACK_END_INSET = 30.5.dp

/** The shape of one row at font scale 1: the curve rises from ([startX], [TRACK_START_Y]) through the knee, bends with control point ([controlX], [level]) and runs flat from [topX] to the right. */
private class RowShape(
    val startX: Dp,
    val level: Dp,
    val labelTop: Dp,
    val kneeX: Dp,
    val kneeY: Dp,
    val controlX: Dp,
    val topX: Dp,
)

// Read from design/html/Main.html.
private val ROWS = listOf(
    RowShape(startX = 10.dp, level = 54.dp, labelTop = 14.dp, kneeX = 34.5.dp, kneeY = 116.9.dp, controlX = 57.2.dp, topX = 124.1.dp),
    RowShape(startX = 48.dp, level = 114.dp, labelTop = 74.dp, kneeX = 61.3.dp, kneeY = 148.1.dp, controlX = 73.6.dp, topX = 109.7.dp),
)

/** Where a row is really drawn once its label is measured. */
internal class RowPlace(val labelTop: Dp, val level: Dp)

/** Places the rows from the measured [labelHeights]. A row never rises above its design place: it only moves down so that its level clears its label and its label clears the track above. */
internal fun placeRows(labelHeights: List<Dp>): List<RowPlace> {
    val places = mutableListOf<RowPlace>()
    labelHeights.forEachIndexed { index, height ->
        val shape = ROWS[index]
        val below = places.lastOrNull()?.let { it.level + TRACK_WIDTH / 2 + ROW_GAP } ?: 0.dp
        val top = maxOf(shape.labelTop, below)
        places += RowPlace(top, maxOf(shape.level, top + height + LABEL_CLEARANCE))
    }
    return places
}

/** Height of the track area: the design height, grown when a moved row would put its stroke below it. */
internal fun trackAreaHeight(places: List<RowPlace>): Dp =
    maxOf(TRACK_AREA_HEIGHT, (places.lastOrNull()?.level ?: 0.dp) + TRACK_WIDTH / 2 + AREA_MARGIN)

/** Where every track starts: below the bottom of an area of [areaHeight], hidden by its clipping. */
internal fun trackStartY(areaHeight: Dp): Dp = maxOf(TRACK_START_Y, areaHeight + 15.dp)

/** Where the straight rise of row [index] ends once the row sits at [level]: it moves down with the row, so the path never rises above [level] and comes back down, and it stays above [startY]. */
internal fun kneeY(index: Int, level: Dp, startY: Dp): Dp {
    val shape = ROWS[index]
    return minOf(shape.kneeY + maxOf(0.dp, level - shape.level), startY - TRACK_WIDTH / 2)
}

// The card is dark in both themes, so its text is the dark theme ink, not the current one.
private val HERO_INK = DarkColors.ink
private val HERO_SECONDARY = DarkColors.secondaryText

/**
 * The always dark card of the home screen, as in `design/screens/Main.png`: [title] and [line], then [tracks], at most two.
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
    require(tracks.size <= ROWS.size) { "The hero draws at most ${ROWS.size} tracks, got ${tracks.size}" }
    val colors = FouleeTheme.colors
    val density = LocalDensity.current
    var labelHeights by remember(tracks.size) { mutableStateOf(List(tracks.size) { 0.dp }) }
    val places = remember(labelHeights) { placeRows(labelHeights) }
    val areaHeight = trackAreaHeight(places)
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
        Box(Modifier.fillMaxWidth().height(areaHeight).clipToBounds().testTag(TRACKS_TAG)) {
            tracks.forEachIndexed { index, track ->
                Text(
                    track.label,
                    style = FouleeTheme.type.headline,
                    color = HERO_INK,
                    // The label stops where the curve of its row ends, and a long one grows towards it.
                    textAlign = TextAlign.End,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .fillMaxWidth()
                        .padding(start = ROWS[index].topX, end = LABEL_END_PADDING)
                        .offset { IntOffset(0, places[index].labelTop.roundToPx()) }
                        .onSizeChanged { size ->
                            val height = with(density) { size.height.toDp() }
                            if (labelHeights[index] != height) labelHeights = labelHeights.toMutableList().also { it[index] = height }
                        }
                        .semantics {
                            this.contentDescription = track.spokenName
                            stateDescription = track.spokenValue
                        },
                )
            }
            Box(
                Modifier.matchParentSize().drawWithCache {
                    val stroke = Stroke(width = TRACK_WIDTH.toPx(), cap = StrokeCap.Round)
                    val startY = trackStartY(areaHeight)
                    val endX = size.width - TRACK_END_INSET.toPx()
                    val built = tracks.mapIndexed { index, track ->
                        val level = places[index].level
                        buildTrack(ROWS[index], level, startY, kneeY(index, level, startY), endX, track, this)
                    }
                    val mirrored = layoutDirection == LayoutDirection.Rtl
                    onDrawBehind {
                        // In RTL the whole drawing flips around the centre, so it follows its labels.
                        scale(if (mirrored) -1f else 1f, 1f, pivot = center) {
                            for (track in built) {
                                drawPath(track.full, colors.heroTrack, style = stroke)
                                drawPath(track.filled, track.color, style = stroke)
                                // Full: a dark centre inside the colour reads as a ring; otherwise the highlight dot.
                                drawCircle(if (track.isFull) colors.heroCard else colors.highlight, DOT_RADIUS.toPx(), track.dot)
                            }
                        }
                    }
                },
            )
        }
    }
}

private class BuiltTrack(val full: Path, val filled: Path, val color: Color, val dot: Offset, val isFull: Boolean)

private fun buildTrack(shape: RowShape, level: Dp, startY: Dp, kneeY: Dp, endX: Float, track: HeroTrack, density: Density): BuiltTrack = with(density) {
    val full = Path().apply {
        moveTo(shape.startX.toPx(), startY.toPx())
        lineTo(shape.kneeX.toPx(), kneeY.toPx())
        quadraticTo(shape.controlX.toPx(), level.toPx(), shape.topX.toPx(), level.toPx())
        lineTo(endX, level.toPx())
    }
    val measure = PathMeasure().apply { setPath(full, false) }
    val length = filledLength(track.progress, measure.length)
    val filled = Path()
    if (length > 0f) measure.getSegment(0f, length, filled, true)
    BuiltTrack(full, filled, track.color, measure.getPosition(length), track.progress >= 1f)
}
