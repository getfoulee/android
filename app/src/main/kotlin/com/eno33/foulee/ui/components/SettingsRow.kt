package com.eno33.foulee.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.eno33.foulee.R
import com.eno33.foulee.ui.theme.FouleeTheme

/**
 * A row of a settings card, `design/html/Reglages.html`: icon square, [title], [summary] under it and a chevron.
 * One element with a button role, read as the title then the summary; at least 52 dp high, growing with the text.
 */
@Composable
fun SettingsRow(
    @DrawableRes icon: Int,
    tint: Color,
    title: String,
    summary: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val space = FouleeTheme.space
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = 52.dp).clickable(role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(space.welcomeRowIconGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconSquare(icon, tint)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(space.rowTextGap)) {
            Text(title, style = FouleeTheme.type.headline, color = FouleeTheme.colors.ink)
            if (summary != null) Text(summary, style = FouleeTheme.type.footnote, color = FouleeTheme.colors.secondaryText)
        }
        Icon(painterResource(R.drawable.ic_chevron), contentDescription = null, modifier = Modifier.size(18.dp), tint = FouleeTheme.colors.outline)
    }
}
