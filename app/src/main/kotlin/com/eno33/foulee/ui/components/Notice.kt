package com.eno33.foulee.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import com.eno33.foulee.ui.theme.FouleeTheme

/**
 * Notice with an action, `design/screens/ReglageAutorisations.png`: a card with a coloured icon and a [text], then a secondary pill.
 * With a null [actionLabel] the pill is left out and the text stays.
 */
@Composable
fun Notice(
    @DrawableRes icon: Int,
    tint: Color,
    text: String,
    actionLabel: String?,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val space = FouleeTheme.space
    Column(
        modifier = modifier.fillMaxWidth().clip(FouleeTheme.shapes.card).background(FouleeTheme.colors.card).padding(space.settingsCardInset),
        verticalArrangement = Arrangement.spacedBy(space.noticeGap),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(space.aboutRowGap), verticalAlignment = Alignment.Top) {
            Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(space.noticeIcon), tint = tint)
            Text(text, style = FouleeTheme.type.subheadline, color = FouleeTheme.colors.ink, modifier = Modifier.weight(1f))
        }
        if (actionLabel != null) SecondaryPill(actionLabel, onClick = onAction, modifier = Modifier.fillMaxWidth())
    }
}
