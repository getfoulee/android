package com.eno33.foulee.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import com.eno33.foulee.R
import com.eno33.foulee.domain.FavoriteSports
import com.eno33.foulee.domain.Sport
import com.eno33.foulee.ui.home.icon
import com.eno33.foulee.ui.home.label
import com.eno33.foulee.ui.theme.FouleeTheme

private const val UNTICKED_TINT_ALPHA = 0.15f

/**
 * Every sport in `Sport.entries` order, ticked when a favourite: shared by the first launch and Settings.
 * Ticking never reorders the list (iOS `FavoriteSportsList`). The note shows while one favourite is left.
 */
@Composable
fun FavoriteSportsList(favorites: FavoriteSports, onToggle: (Sport) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(FouleeTheme.space.sportRowGap)) {
        for (sport in Sport.entries) {
            SportRow(sport, ticked = sport in favorites.sports, only = favorites.isOnly(sport), onClick = { onToggle(sport) })
        }
        if (favorites.sports.size == 1) {
            Text(stringResource(R.string.sports_last_note), style = FouleeTheme.type.footnote, color = FouleeTheme.colors.secondaryText)
        }
    }
}

/** Reads its name, then "Favori" or "Pas favori"; the click label is the iOS hint. The icon and the check are decoration. */
@Composable
private fun SportRow(sport: Sport, ticked: Boolean, only: Boolean, onClick: () -> Unit) {
    val space = FouleeTheme.space
    val colors = FouleeTheme.colors
    val state = stringResource(if (ticked) R.string.sports_favorite else R.string.sports_not_favorite)
    val hint = stringResource(
        when {
            only -> R.string.sports_last_note
            ticked -> R.string.sports_hint_remove
            else -> R.string.sports_hint_add
        },
    )
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = space.sportRowMin)
            .clip(FouleeTheme.shapes.inner).background(colors.card)
            .border(space.sportRowBorder, if (ticked) colors.accent else Color.Transparent, FouleeTheme.shapes.inner)
            .clickable(role = Role.Checkbox, onClickLabel = hint, onClick = onClick)
            .semantics { stateDescription = state; toggleableState = ToggleableState(ticked) }
            .padding(space.sportRowInset),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(space.welcomeRowIconGap),
    ) {
        SportIcon(sport, ticked)
        Text(stringResource(sport.label), style = FouleeTheme.type.headline, color = colors.ink, modifier = Modifier.weight(1f))
        if (ticked) {
            Image(
                painterResource(R.drawable.ic_check), contentDescription = null,
                modifier = Modifier.size(space.sportCheck), colorFilter = ColorFilter.tint(colors.accent),
            )
        }
    }
}

/** Ticked: accent gradient behind a card-coloured icon. Not ticked: accent at 15 % behind an accent icon. */
@Composable
private fun SportIcon(sport: Sport, ticked: Boolean) {
    val colors = FouleeTheme.colors
    val fill: Brush = if (ticked) Brush.linearGradient(listOf(colors.accent, colors.accentEnd)) else SolidColor(colors.accent.copy(alpha = UNTICKED_TINT_ALPHA))
    Box(
        modifier = Modifier.size(FouleeTheme.space.iconSquare).clip(FouleeTheme.shapes.chip).background(fill),
        contentAlignment = Alignment.Center,
    ) {
        Image(painterResource(sport.icon), contentDescription = null, colorFilter = ColorFilter.tint(if (ticked) colors.card else colors.accent))
    }
}
