package com.eno33.foulee.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eno33.foulee.R
import com.eno33.foulee.ui.theme.FouleeColors
import com.eno33.foulee.ui.theme.FouleeSpace
import com.eno33.foulee.ui.theme.FouleeTheme
import com.eno33.foulee.ui.theme.FouleeType

/** One look per drawing: the week strip of the home screen, then the day choice of the goal screen. */
enum class DayChipStyle { Kept, KeptToday, Today, Missed, Rest, Upcoming, Selected, Unselected }

private val GOAL_SIZE = 48.dp
private val OUTLINE_WIDTH = 1.5.dp
private val GOAL_OUTLINE_WIDTH = 1.dp
private val DASH = 3.dp
private const val MIN_LABEL_SCALE = 0.6f

private class ChipLook(
    val fill: Brush?,
    val text: Color,
    val outline: Color?,
    val size: Dp,
    val textStyle: TextStyle,
    val toggle: Boolean,
    val check: Boolean,
    val dashed: Boolean = false,
    val outlineWidth: Dp = OUTLINE_WIDTH,
    val ring: Color? = null,
)

private fun FouleeColors.look(style: DayChipStyle, space: FouleeSpace, type: FouleeType): ChipLook {
    val week = space.dayChip
    val weekText = type.headline
    val goalText = type.callout.copy(fontWeight = FontWeight.Bold)
    return when (style) {
        DayChipStyle.Kept -> ChipLook(SolidColor(ink), background, null, week, weekText, toggle = false, check = true)
        DayChipStyle.KeptToday -> ChipLook(SolidColor(ink), background, null, week, weekText, toggle = false, check = true, ring = pillStart)
        DayChipStyle.Today -> ChipLook(SolidColor(pillStart), pillText, null, week, weekText, toggle = false, check = false)
        DayChipStyle.Missed -> ChipLook(SolidColor(quietControl), secondaryText, null, week, weekText, toggle = false, check = false)
        DayChipStyle.Rest -> ChipLook(null, secondaryText, outline, week, weekText, toggle = false, check = false, dashed = true)
        DayChipStyle.Upcoming -> ChipLook(null, ink, outline, week, weekText, toggle = false, check = false)
        DayChipStyle.Selected -> ChipLook(pillGradient, pillText, null, GOAL_SIZE, goalText, toggle = true, check = false)
        DayChipStyle.Unselected ->
            ChipLook(null, ink, goalOutline, GOAL_SIZE, goalText, toggle = true, check = false, outlineWidth = GOAL_OUTLINE_WIDTH)
    }
}

/**
 * Round day marker, 44 dp (48 dp on the goal screen). The circle shrinks below that when the row is short, and the label
 * shrinks down to 60 %, so that seven chips fit one row at large font scales. [DayChipStyle.Kept] and [DayChipStyle.KeptToday] draw a
 * check and ignores [label]. [contentDescription] is what TalkBack reads instead of [label]. Without
 * [onClick] it has no action; otherwise the touch target is 48 dp at least. A disabled chip with an [onClick] ignores taps and says so to TalkBack; without one, [enabled] has no effect. In a row, give each chip `Modifier.weight(1f)`:
 * the slots are then equal and the chip shrinks to its slot; without it the last chip gets what is left. Do not clip the row, or
 * the 48 dp hit area is cut.
 */
@Composable
fun DayChip(
    label: String,
    style: DayChipStyle,
    contentDescription: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val look = FouleeTheme.colors.look(style, FouleeTheme.space, FouleeTheme.type)
    val selected = style == DayChipStyle.Selected
    val shape = FouleeTheme.shapes.full
    val action = when {
        onClick == null -> Modifier
        look.toggle -> Modifier.toggleable(value = selected, enabled = enabled, role = Role.Checkbox, onValueChange = { onClick() })
        else -> Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick)
    }
    Box(
        modifier = modifier
            // Ignores the min of a weighted slot so the size stays capped; shrinks when the row is short. Compose widens the hit area to 48 dp anyway.
            .wrapContentSize()
            .sizeIn(maxWidth = look.size, maxHeight = look.size)
            .aspectRatio(1f)
            .then(look.ring?.let { Modifier.drawTodayRing(it, FouleeTheme.space) } ?: Modifier)
            .clip(shape)
            .then(look.fill?.let { Modifier.background(it) } ?: Modifier)
            .then(
                when {
                    look.outline == null -> Modifier
                    look.dashed -> Modifier.drawDashedOutline(look.outline, look.outlineWidth, shape)
                    else -> Modifier.border(BorderStroke(look.outlineWidth, look.outline), shape)
                },
            )
            .then(action)
            .clearAndSetSemantics {
                this.contentDescription = contentDescription
                // Without onClick there is no toggleable to announce the role and the state.
                if (look.toggle && onClick == null) {
                    role = Role.Checkbox
                    toggleableState = ToggleableState(selected)
                }
            }
            .padding(4.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (look.check) {
            Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = look.text)
        } else {
            Text(
                label,
                style = look.textStyle,
                color = look.text,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = look.textStyle.fontSize * MIN_LABEL_SCALE,
                    maxFontSize = look.textStyle.fontSize,
                ),
            )
        }
    }
}

private fun Modifier.drawDashedOutline(color: Color, strokeWidth: Dp, shape: Shape): Modifier = drawWithCache {
    val width = strokeWidth.toPx()
    val dash = DASH.toPx()
    val outline = shape.createOutline(Size(size.width - width, size.height - width), layoutDirection, this)
    val stroke = Stroke(width, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash)))
    onDrawWithContent {
        drawContent()
        translate(width / 2, width / 2) { drawOutline(outline, color, style = stroke) }
    }
}

/** The ring sits outside the circle, so it is drawn behind the clip, in the gap beside the chip. */
private fun Modifier.drawTodayRing(color: Color, space: FouleeSpace): Modifier = drawBehind {
    val width = space.todayRingWidth.toPx()
    val outer = size.minDimension / 2 + space.todayRingOffset.toPx()
    drawCircle(color, radius = outer - width / 2, style = Stroke(width))
}
