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
import androidx.compose.ui.graphics.Shape
import com.eno33.foulee.ui.theme.FouleeTheme

/** A card clipped at [shape] (the card radius by default) with an optional eyebrow [title] above and a footnote [footer] below, as in `design/screens/Objectif.png`. */
@Composable
fun CardSection(
    title: String?,
    footer: String?,
    modifier: Modifier = Modifier,
    shape: Shape = FouleeTheme.shapes.card,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(FouleeTheme.space.eyebrowGap)) {
        if (title != null) SectionEyebrow(title)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(FouleeTheme.colors.card)
                .padding(horizontal = FouleeTheme.space.cardInset, vertical = FouleeTheme.space.cardPadding),
            content = content,
        )
        if (footer != null) Text(footer, style = FouleeTheme.type.footnote, color = FouleeTheme.colors.secondaryText)
    }
}
