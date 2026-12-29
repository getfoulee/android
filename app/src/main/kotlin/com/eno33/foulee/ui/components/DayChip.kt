package com.eno33.foulee.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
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
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eno33.foulee.R
import com.eno33.foulee.ui.theme.FouleeColors
import com.eno33.foulee.ui.theme.FouleeTheme

/** One look per drawing: the week strip of the home screen, then the day choice of the goal screen. */
enum class DayChipStyle { Kept, Today, Missed, Rest, Upcoming, Selected, Unselected }

private val WEEK_SIZE = 44.dp
private val GOAL_SIZE = 48.dp
private val OUTLINE_WIDTH = 1.5.dp
private val GOAL_OUTLINE_WIDTH = 1.dp
private val DASH = 3.dp
private const val MIN_LABEL_SCALE = 0.6f

private class ChipLook(
    val fill: Brush?,
    val text: Color,
    val outline: Color?,
    val dashed: Boolean = false,
    val outlineWidth: Dp = OUTLINE_WIDTH,
)

private fun FouleeColors.look(style: DayChipStyle) = when (style) {
    DayChipStyle.Kept -> ChipLook(SolidColor(ink), background, null)
    DayChipStyle.Today -> ChipLook(SolidColor(pillStart), pillText, null)
    DayChipStyle.Missed -> ChipLook(SolidColor(quietControl), secondaryText, null)
    DayChipStyle.Rest -> ChipLook(null, secondaryText, outline, dashed = true)
    DayChipStyle.Upcoming -> ChipLook(null, ink, outline)
    DayChipStyle.Selected -> ChipLook(Brush.linearGradient(listOf(pillStart, pillEnd)), pillText, null)
    DayChipStyle.Unselected -> ChipLook(null, ink, goalOutline, outlineWidth = GOAL_OUTLINE_WIDTH)
}

/**
 * Round day marker, 44 dp (48 dp on the goal screen). Like on iOS the circle stays fixed and the label
 * shrinks down to 60 %, so that seven chips fit one row at large font scales. [DayChipStyle.Kept] draws a
 * check and ignores [label]. [contentDescription] is what TalkBack reads instead of [label]. Without
 * [onClick] it has no action; otherwise the touch target is 48 dp at least.
 */
@Composable
fun DayChip(
    label: String,
    style: DayChipStyle,
    contentDescription: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val look = FouleeTheme.colors.look(style)
    val toggle = style == DayChipStyle.Selected || style == DayChipStyle.Unselected
    val selected = style == DayChipStyle.Selected
    val shape = FouleeTheme.shapes.full
    val textStyle = if (toggle) FouleeTheme.type.callout.copy(fontWeight = FontWeight.Bold) else FouleeTheme.type.headline
    val action = when {
        onClick == null -> Modifier
        toggle -> Modifier.toggleable(value = selected, role = Role.Checkbox, onValueChange = { onClick() })
        else -> Modifier.clickable(role = Role.Button, onClick = onClick)
    }
    Box(
        modifier = modifier
            .then(if (onClick != null) Modifier.minimumInteractiveComponentSize() else Modifier)
            .size(if (toggle) GOAL_SIZE else WEEK_SIZE)
            .clip(shape)
            .then(look.fill?.let { Modifier.background(it) } ?: Modifier)
            .then(
                when {
                    look.outline == null -> Modifier
                    look.dashed -> Modifier.drawDashedOutline(look.outline, shape)
                    else -> Modifier.border(BorderStroke(look.outlineWidth, look.outline), shape)
                },
            )
            .then(action)
            .clearAndSetSemantics {
                this.contentDescription = contentDescription
                // Without onClick there is no toggleable to announce the state.
                if (toggle && onClick == null) toggleableState = ToggleableState(selected)
            }
            .padding(4.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (style == DayChipStyle.Kept) {
            Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = look.text)
        } else {
            Text(
                label,
                style = textStyle,
                color = look.text,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = textStyle.fontSize * MIN_LABEL_SCALE,
                    maxFontSize = textStyle.fontSize,
                ),
            )
        }
    }
}

private fun Modifier.drawDashedOutline(color: Color, shape: Shape): Modifier = drawWithContent {
    drawContent()
    val width = OUTLINE_WIDTH.toPx()
    val dash = DASH.toPx()
    val outline = shape.createOutline(Size(size.width - width, size.height - width), layoutDirection, this)
    translate(width / 2, width / 2) {
        drawOutline(outline, color, style = Stroke(width, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash))))
    }
}
