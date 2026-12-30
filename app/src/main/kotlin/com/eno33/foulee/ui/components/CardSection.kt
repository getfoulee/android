package com.eno33.foulee.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.eno33.foulee.ui.theme.FouleeTheme

/** A card with an optional eyebrow [title] above and a footnote [footer] below, as in `design/screens/Objectif.png`. */
@Composable
fun CardSection(
    title: String?,
    footer: String?,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(FouleeTheme.space.eyebrowGap)) {
        if (title != null) SectionEyebrow(title)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(FouleeTheme.shapes.inner)
                .background(FouleeTheme.colors.card)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            content = content,
        )
        if (footer != null) Text(footer, style = FouleeTheme.type.footnote, color = FouleeTheme.colors.secondaryText)
    }
}
