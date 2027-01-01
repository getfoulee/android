package com.eno33.foulee.ui.firstlaunch

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.sp
import com.eno33.foulee.R
import com.eno33.foulee.domain.FavoriteSports
import com.eno33.foulee.domain.Sport
import com.eno33.foulee.ui.components.FavoriteSportsList
import com.eno33.foulee.ui.components.PrimaryPill
import com.eno33.foulee.ui.components.StepIndicator
import com.eno33.foulee.ui.theme.FouleeTheme

/**
 * Step 2 of the first launch, as `design/screens/ChoixSports.png`: indicator, title, line and the 18 sports scroll,
 * the pill stays at the bottom edge. Stateless: the favourites and their storage belong to the caller.
 */
@Composable
fun SportsStep(favorites: FavoriteSports, onToggle: (Sport) -> Unit, onContinue: () -> Unit) {
    val space = FouleeTheme.space
    Surface(modifier = Modifier.fillMaxSize(), color = FouleeTheme.colors.background) {
        Column(
            modifier = Modifier.fillMaxSize().safeDrawingPadding()
                .padding(start = space.onboardingGutter, end = space.onboardingGutter, top = space.sportsTop, bottom = space.onboardingBottom),
            verticalArrangement = Arrangement.spacedBy(space.blockGap),
        ) {
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(space.blockGap),
            ) {
                StepIndicator(current = 1, count = 3)
                Column(verticalArrangement = Arrangement.spacedBy(space.tightGap)) {
                    Text(
                        stringResource(R.string.sports_title), style = FouleeTheme.type.largeTitle, color = FouleeTheme.colors.ink,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        stringResource(R.string.sports_line), style = FouleeTheme.type.body.copy(lineHeight = SPORTS_LINE_HEIGHT),
                        color = FouleeTheme.colors.secondaryText,
                    )
                }
                FavoriteSportsList(favorites, onToggle)
            }
            PrimaryPill(stringResource(R.string.sports_continue), onClick = onContinue, modifier = Modifier.fillMaxWidth())
        }
    }
}

private val SPORTS_LINE_HEIGHT = 24.sp
