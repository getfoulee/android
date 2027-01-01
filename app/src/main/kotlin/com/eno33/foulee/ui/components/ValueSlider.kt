package com.eno33.foulee.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eno33.foulee.ui.theme.FouleeTheme
import kotlin.math.roundToInt

private val TRACK_HEIGHT = 6.dp
private val THUMB_SIZE = 18.dp
private val COMPACT_THUMB_SIZE = 28.dp
private val COMPACT_THUMB_SHADOW = 3.dp

/** [Centered]: the goal screen, `Objectif.png`. [Compact]: the Settings goals page, `ReglageObjectifs.png`: the value at the start in [color], a white thumb with a shadow, no end labels. */
sealed interface ValueSliderStyle {
    data class Centered(val minLabel: String, val maxLabel: String) : ValueSliderStyle
    data object Compact : ValueSliderStyle
}

/**
 * The value under the thumb, big, with its [unitText], then a slider that snaps to [choices], then the labels of both ends,
 * as the activity card of `design/screens/Objectif.png`. [label] names the slider for TalkBack; the figure and the end labels are hidden from it, the slider says them. [onChange] gets a value of [choices] only, once when the thumb is released (or a step is taken), and only
 * when it differs from [value]. [figureText] writes a figure for the eyes and for TalkBack. Keyboard and TalkBack step by one choice and read `figure unitText`.
 * [style] picks the drawing and carries the end labels of [ValueSliderStyle.Centered]. TalkBack reads [spokenUnit] after the figure. [choices] must be ascending with two values or more and [value] one of them (checked).
 */
@Composable
fun ValueSlider(
    value: Int,
    choices: IntProgression,
    label: String,
    unitText: String,
    color: Color,
    onChange: (Int) -> Unit,
    style: ValueSliderStyle,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    figureText: (Int) -> String = { "$it" },
    spokenUnit: String = unitText,
) {
    val colors = FouleeTheme.colors
    val sliderColors = SliderDefaults.colors(
        thumbColor = color,
        activeTrackColor = color,
        inactiveTrackColor = colors.track,
        disabledThumbColor = color,
        disabledActiveTrackColor = color,
        disabledInactiveTrackColor = colors.track,
    )
    require(choices.step > 0 && choices.first < choices.last) { "choices must be ascending with at least two values" }
    require(value in choices) { "value $value must be one of the choices $choices" }
    val steps = (choices.last - choices.first) / choices.step
    // New state whenever the parent applies a value; a dropped change is undone on release below.
    val state = remember(choices, value) { SliderState(value.toFloat(), steps - 1, choices.first.toFloat()..choices.last.toFloat()) }
    fun snap(raw: Float) = choices.first + ((raw - choices.first) / choices.step).roundToInt() * choices.step
    val figure = snap(state.value)
    val shownFigure = figureText(figure)
    Column(modifier.fillMaxWidth()) {
        when (style) {
            ValueSliderStyle.Compact -> Text(
                "$shownFigure $unitText",
                style = FouleeTheme.type.title3,
                color = color,
                maxLines = 1,
                modifier = Modifier.semantics { hideFromAccessibility() }.padding(bottom = 8.dp),
            )
            is ValueSliderStyle.Centered -> Row(Modifier.align(Alignment.CenterHorizontally).semantics { hideFromAccessibility() }.padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(shownFigure, style = FouleeTheme.type.displayGoal, color = colors.ink, maxLines = 1, modifier = Modifier.alignByBaseline())
                Text(
                    unitText,
                    style = FouleeTheme.type.title3.copy(fontWeight = FontWeight.Normal),
                    color = colors.secondaryText,
                    maxLines = 1,
                    modifier = Modifier.alignByBaseline(),
                )
            }
        }
        Slider(
            state = state,
            onValueChange = { state.value = it },
            onValueChangeFinished = {
                val next = snap(state.value)
                state.value = value.toFloat()
                if (next != value) onChange(next)
            },
            modifier = Modifier.fillMaxWidth().then(when (style) { ValueSliderStyle.Compact -> Modifier.overhang(COMPACT_THUMB_SIZE); is ValueSliderStyle.Centered -> Modifier }).semantics {
                contentDescription = label
                stateDescription = "$shownFigure $spokenUnit"
            },
            enabled = enabled,
            colors = sliderColors,
            thumb = {
                when (style) {
                    ValueSliderStyle.Compact -> Box(Modifier.size(COMPACT_THUMB_SIZE).shadow(COMPACT_THUMB_SHADOW, CircleShape).background(colors.sliderThumb, CircleShape))
                    is ValueSliderStyle.Centered -> Box(Modifier.size(THUMB_SIZE).background(color, CircleShape))
                }
            },
            track = { state: SliderState ->
                SliderDefaults.Track(
                    sliderState = state,
                    modifier = Modifier.height(TRACK_HEIGHT),
                    enabled = enabled,
                    colors = sliderColors,
                    drawStopIndicator = null,
                    drawTick = { _, _ -> },
                    thumbTrackGapSize = 0.dp,
                    trackInsideCornerSize = TRACK_HEIGHT / 2,
                )
            },
        )
        when (style) {
            ValueSliderStyle.Compact -> Unit
            is ValueSliderStyle.Centered -> Row(Modifier.fillMaxWidth().semantics { hideFromAccessibility() }, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(style.minLabel, style = FouleeTheme.type.caption, color = colors.secondaryText)
                Text(style.maxLabel, style = FouleeTheme.type.caption, color = colors.secondaryText)
            }
        }
    }
}

/** Widens the slider by [extra] (half each side) without taking more room, so the track spans the content and the thumb overhangs it at both ends. */
private fun Modifier.overhang(extra: Dp): Modifier = layout { measurable, constraints ->
    // Unbounded width (scroll, intrinsics): nothing to widen against, measure as given.
    if (!constraints.hasBoundedWidth) {
        val placeable = measurable.measure(constraints)
        return@layout layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }
    val more = extra.roundToPx()
    val placeable = measurable.measure(constraints.copy(minWidth = constraints.maxWidth + more, maxWidth = constraints.maxWidth + more))
    layout(constraints.maxWidth, placeable.height) { placeable.place(-more / 2, 0) }
}
