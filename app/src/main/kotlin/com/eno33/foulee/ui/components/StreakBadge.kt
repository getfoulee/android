package com.eno33.foulee.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.eno33.foulee.R
import com.eno33.foulee.ui.theme.FouleeTheme

private const val BADGE_FILL_ALPHA = 0.16f
private const val MIN_TEXT_SCALE = 0.4f

/** Streak pill: flame and [text] (`12 j`, `30+ j`) in the minutes colour. The wording is the screen's job. */
@Composable
fun StreakBadge(text: String, contentDescription: String, modifier: Modifier = Modifier) {
    val colors = FouleeTheme.colors
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = FouleeTheme.space.streakBadge)
            .clip(FouleeTheme.shapes.full)
            .background(colors.heroMinutes.copy(alpha = BADGE_FILL_ALPHA))
            .clearAndSetSemantics { this.contentDescription = contentDescription }
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_flame), contentDescription = null, tint = colors.minutesText)
        val style = FouleeTheme.type.title3
        Text(
            text,
            style = style,
            color = colors.minutesText,
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(minFontSize = style.fontSize * MIN_TEXT_SCALE, maxFontSize = style.fontSize),
        )
    }
}
