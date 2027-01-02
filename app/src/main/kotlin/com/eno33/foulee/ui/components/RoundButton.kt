package com.eno33.foulee.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.eno33.foulee.ui.theme.FouleeTheme

private const val DISABLED_ALPHA = 0.4f

/** Quiet circle with an icon. 48 by default, [FouleeTheme] `space.roundButtonBesidePill` beside a pill. The touch target stays 48 at least. */
@Composable
fun RoundButton(
    @DrawableRes icon: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = FouleeTheme.space.roundButton,
    enabled: Boolean = true,
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(size)
            .clip(FouleeTheme.shapes.full)
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .background(FouleeTheme.colors.quietControl)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            // A disabled arrow is a dead end, not something to announce.
            .semantics { if (!enabled) hideFromAccessibility() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), contentDescription = contentDescription, tint = FouleeTheme.colors.ink)
    }
}
