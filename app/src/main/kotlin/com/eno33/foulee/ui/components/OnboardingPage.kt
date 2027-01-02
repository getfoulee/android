package com.eno33.foulee.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.eno33.foulee.ui.theme.FouleeTheme

/**
 * A first-launch page: [content] scrolls in the free space (at least as high as it, so weighted spacers work),
 * the [pills] stay pinned below it, in the onboarding gutters. [top] scrolls away with the content. [gapAbovePills] stays between the scrolling viewport and the pills.
 * Reading order is content, then pills.
 */
@Composable
fun OnboardingPage(
    top: Dp,
    gapAbovePills: Dp,
    modifier: Modifier = Modifier,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    pills: (@Composable ColumnScope.() -> Unit)?,
    content: @Composable ColumnScope.() -> Unit,
) {
    val space = FouleeTheme.space
    Column(
        modifier = modifier.fillMaxSize().safeDrawingPadding()
            .padding(start = space.onboardingGutter, end = space.onboardingGutter, bottom = space.onboardingBottom),
    ) {
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight).padding(top = top),
                horizontalAlignment = horizontalAlignment,
                content = content,
            )
        }
        if (pills != null) {
            Spacer(Modifier.height(gapAbovePills))
            Column(verticalArrangement = Arrangement.spacedBy(space.eyebrowGap), content = pills)
        }
    }
}
