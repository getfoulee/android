package com.eno33.foulee.ui.firstlaunch

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.eno33.foulee.R
import com.eno33.foulee.ui.AppMark
import com.eno33.foulee.ui.components.IconSquare
import com.eno33.foulee.ui.components.PrimaryPill
import com.eno33.foulee.ui.theme.FouleeTheme

/**
 * Step 1 of the first launch, as `design/screens/Bienvenue.png`: mark, title, line, three rows, then the pill at the bottom edge
 * (or after the content when it does not fit, the page scrolls). Stateless, no step indicator.
 */
@Composable
fun WelcomeStep(onStart: () -> Unit) {
    val space = FouleeTheme.space
    Surface(modifier = Modifier.fillMaxSize(), color = FouleeTheme.colors.background) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .padding(start = space.onboardingGutter, end = space.onboardingGutter, top = space.welcomeTop, bottom = space.onboardingBottom),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.height(space.welcomeColumnGap))
                AppMark(Modifier)
                Spacer(Modifier.height(space.welcomeGap))
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(space.tightGap)) {
                    Text(
                        stringResource(R.string.app_name), style = FouleeTheme.type.welcomeTitle, textAlign = TextAlign.Center,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        stringResource(R.string.welcome_line), style = FouleeTheme.type.lead,
                        color = FouleeTheme.colors.secondaryText, textAlign = TextAlign.Center,
                    )
                }
                Spacer(Modifier.height(space.welcomeGap))
                Column(
                    modifier = Modifier.fillMaxWidth().clip(FouleeTheme.shapes.card).background(FouleeTheme.colors.card)
                        .padding(space.cardInset),
                    verticalArrangement = Arrangement.spacedBy(space.welcomeRowGap),
                ) {
                    WelcomeRow(R.drawable.ic_welcome_sport, R.string.welcome_row_sports)
                    WelcomeRow(R.drawable.ic_welcome_record, R.string.welcome_row_record)
                    WelcomeRow(R.drawable.ic_welcome_goal, R.string.welcome_row_goal)
                }
                Spacer(Modifier.height(space.welcomeGap))
                Spacer(Modifier.weight(1f))
                PrimaryPill(stringResource(R.string.welcome_start), onClick = onStart, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

/** The icon is decoration: the row reads as its text. */
@Composable
private fun WelcomeRow(@DrawableRes icon: Int, @StringRes text: Int) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(FouleeTheme.space.welcomeRowIconGap)) {
        IconSquare(icon, FouleeTheme.colors.accent, size = FouleeTheme.space.welcomeIconSquare)
        Text(stringResource(text), style = FouleeTheme.type.body, color = FouleeTheme.colors.ink)
    }
}
