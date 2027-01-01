package com.eno33.foulee.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.eno33.foulee.ui.theme.FouleeTheme

private const val TINT_ALPHA = 0.15f

/** Tinted square with an icon, as iOS `IconSquare`: [tint] at 15 % behind, the icon in [iconColor]. Decoration: it is not read. */
@Composable
fun IconSquare(@DrawableRes icon: Int, tint: Color, modifier: Modifier = Modifier, iconColor: Color = tint, size: Dp = FouleeTheme.space.iconSquare) {
    Box(
        modifier = modifier
            .size(size)
            .clip(FouleeTheme.shapes.chip)
            .background(tint.copy(alpha = TINT_ALPHA)),
        contentAlignment = Alignment.Center,
    ) {
        Image(painterResource(icon), contentDescription = null, colorFilter = ColorFilter.tint(iconColor))
    }
}
