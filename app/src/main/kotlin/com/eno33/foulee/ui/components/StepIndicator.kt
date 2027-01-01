package com.eno33.foulee.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.eno33.foulee.R
import com.eno33.foulee.ui.theme.FouleeTheme

/** One dot per step of the first launch, the [current] one (1-based) stretched into a pill: iOS `OnboardingStepIndicator`. Read as one element. */
@Composable
fun StepIndicator(current: Int, count: Int) {
    val space = FouleeTheme.space
    val colors = FouleeTheme.colors
    val description = stringResource(R.string.step_indicator, current, count)
    Row(
        modifier = Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(space.stepDotGap, Alignment.CenterHorizontally),
    ) {
        for (step in 1..count) {
            val color = when {
                step == current -> colors.pillStart
                step < current -> colors.ink
                else -> colors.stepAhead
            }
            Box(
                Modifier.width(if (step == current) space.stepDotActive else space.stepDot).height(space.stepDot)
                    .clip(FouleeTheme.shapes.full).background(color),
            )
        }
    }
}
