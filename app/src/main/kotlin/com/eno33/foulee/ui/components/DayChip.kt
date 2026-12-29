package com.eno33.foulee.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.eno33.foulee.R
import com.eno33.foulee.ui.theme.FouleeColors
import com.eno33.foulee.ui.theme.FouleeTheme

/** One look per drawing: the week strip of the home screen, then the day choice of the goal screen. */
enum class DayChipStyle { Kept, Today, Missed, Rest, Upcoming, Selected, Unselected }

private val WEEK_SIZE = 44.dp
private val GOAL_SIZE = 48.dp
private val OUTLINE_WIDTH = 1.5.dp
private val DASH = 3.dp

private class ChipLook(val fill: Brush?, val text: Color, val outline: Color?, val dashed: Boolean = false)

private fun FouleeColors.look(style: DayChipStyle) = when (style) {
    DayChipStyle.Kept -> ChipLook(SolidColor(ink), background, null)
    DayChipStyle.Today -> ChipLook(SolidColor(pillStart), pillText, null)
    DayChipStyle.Missed -> ChipLook(SolidColor(quietControl), secondaryText, null)
    DayChipStyle.Rest -> ChipLook(null, secondaryText, outline, dashed = true)
    DayChipStyle.Upcoming -> ChipLook(null, ink, outline)
    DayChipStyle.Selected -> ChipLook(Brush.linearGradient(listOf(pillStart, pillEnd)), pillText, null)
    DayChipStyle.Unselected -> ChipLook(null, ink, outline)
}

/**
 * Round day marker, 44 dp (48 dp on the goal screen). It grows with the text at large font scales.
 * [contentDescription] is what TalkBack reads instead of [label]. Without [onClick] it has no action;
 * the touch target is 48 dp at least otherwise.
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
    val size = if (toggle) GOAL_SIZE else WEEK_SIZE
    val shape = FouleeTheme.shapes.full
    val outlineWidth = OUTLINE_WIDTH
    var chip = modifier
    if (onClick != null) chip = chip.minimumInteractiveComponentSize()
    chip = chip.defaultMinSize(size, size).clip(shape)
    look.fill?.let { chip = chip.background(it) }
    chip = when {
        look.outline == null -> chip
        look.dashed -> chip.drawDashedOutline(look.outline)
        else -> chip.border(BorderStroke(outlineWidth, look.outline), shape)
    }
    chip = when {
        toggle -> chip.toggleable(
            value = style == DayChipStyle.Selected,
            enabled = onClick != null,
            role = Role.Checkbox,
            onValueChange = { onClick?.invoke() },
        )
        onClick != null -> chip.clickable(role = Role.Button, onClick = onClick)
        else -> chip
    }
    Box(
        modifier = chip.clearAndSetSemantics { this.contentDescription = contentDescription }.padding(4.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (style == DayChipStyle.Kept) {
            Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = look.text)
        } else {
            Text(label, style = FouleeTheme.type.headline, color = look.text, textAlign = TextAlign.Center)
        }
    }
}

private fun Modifier.drawDashedOutline(color: Color): Modifier = drawWithContent {
    drawContent()
    val width = OUTLINE_WIDTH.toPx()
    val dash = DASH.toPx()
    drawCircle(
        color,
        radius = (minOf(size.width, size.height) - width) / 2,
        style = Stroke(width, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash))),
    )
}
