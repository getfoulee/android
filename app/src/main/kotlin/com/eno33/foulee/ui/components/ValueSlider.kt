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
import androidx.compose.ui.graphics.Color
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

/**
 * Big [valueText] with its [unitText], then a slider that snaps to [choices], then the labels of both ends,
 * as the activity card of `design/screens/Objectif.png`. [label] names the slider for TalkBack; the figure and the end labels are hidden from it, the slider says them. [onChange] gets a value of [choices] only, once when the thumb is released (or a step is taken), and only
 * when it differs from [value]. Keyboard and TalkBack step by one choice and read `valueText unitText`.
 * [value] must be one of [choices], and [choices] ascending with two values or more.
 */
@Composable
fun ValueSlider(
    value: Int,
    choices: IntProgression,
    label: String,
    valueText: String,
    unitText: String,
    minLabel: String,
    maxLabel: String,
    color: Color,
    onChange: (Int) -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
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
    val steps = (choices.last - choices.first) / choices.step
    // New state whenever the parent applies a value; a dropped change is undone on release below.
    val state = remember(choices, value) { SliderState(value.toFloat(), steps - 1, choices.first.toFloat()..choices.last.toFloat()) }
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.align(Alignment.CenterHorizontally).semantics { hideFromAccessibility() }.padding(bottom = 8.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(valueText, style = FouleeTheme.type.display, color = colors.ink, maxLines = 1)
            Text(
                unitText,
                style = FouleeTheme.type.title3.copy(fontWeight = FontWeight.Normal),
                color = colors.secondaryText,
                maxLines = 1,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }
        Slider(
            state = state,
            onValueChange = { state.value = it },
            onValueChangeFinished = {
                val next = choices.first + ((state.value - choices.first) / choices.step).roundToInt() * choices.step
                state.value = value.toFloat()
                if (next != value) onChange(next)
            },
            modifier = Modifier.fillMaxWidth().semantics {
                contentDescription = label
                stateDescription = "$valueText $unitText"
            },
            enabled = enabled,
            colors = sliderColors,
            thumb = {
                Box(Modifier.size(THUMB_SIZE).background(color, CircleShape))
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
        Row(Modifier.fillMaxWidth().semantics { hideFromAccessibility() }, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(minLabel, style = FouleeTheme.type.footnote, color = colors.secondaryText)
            Text(maxLabel, style = FouleeTheme.type.footnote, color = colors.secondaryText)
        }
    }
}
