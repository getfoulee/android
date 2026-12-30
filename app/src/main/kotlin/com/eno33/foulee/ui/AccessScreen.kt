package com.eno33.foulee.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.eno33.foulee.R
import com.eno33.foulee.ui.components.IconSquare
import com.eno33.foulee.ui.components.PrimaryPill
import com.eno33.foulee.ui.components.SecondaryPill
import com.eno33.foulee.ui.theme.FouleeTheme
import com.eno33.foulee.usecase.AccessState

/** Stateless. A null [state] means the first check has not answered yet. [canOpenSettings] hides the settings pill when nothing handles it. */
@Composable
fun AccessScreen(
    state: AccessState?,
    onAsk: () -> Unit,
    onOpenSettings: () -> Unit,
    onRetry: () -> Unit,
    canOpenSettings: Boolean,
) {
    Surface(modifier = Modifier.fillMaxSize(), color = FouleeTheme.colors.background) {
        when (state) {
            null, AccessState.Granted ->
                // Not reached from MainActivity: it shows the home screen on Granted.
                Box(modifier = Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
                }
            AccessState.Missing -> AccessPage(R.string.access_missing_title, R.string.access_missing_line, rows = {
                PermissionRow(R.drawable.ic_heart, FouleeTheme.colors.danger, R.string.access_row_sessions, R.string.access_missing_read)
                PermissionRow(R.drawable.ic_lock, FouleeTheme.colors.accent, R.string.access_row_privacy, R.string.privacy_local, iconColor = FouleeTheme.colors.accentText)
            }) {
                PrimaryPill(stringResource(R.string.access_allow), onClick = onAsk)
                if (canOpenSettings) SecondaryPill(stringResource(R.string.access_open), onClick = onOpenSettings)
            }
            // iOS has no screen for these two states: they reuse the layout of the picture with their own texts.
            AccessState.Unavailable -> AccessPage(R.string.access_unavailable_title, R.string.access_unavailable_body) {
                if (canOpenSettings) PrimaryPill(stringResource(R.string.access_open_settings), onClick = onOpenSettings)
            }
            AccessState.Failed -> AccessPage(R.string.access_failed_title, R.string.access_failed_body) {
                PrimaryPill(stringResource(R.string.access_retry), onClick = onRetry)
            }
        }
    }
}

/** App mark, title, line, optional [rows], then the pills at the bottom edge, or after the content when it does not fit. */
@Composable
private fun AccessPage(
    @StringRes title: Int,
    @StringRes line: Int,
    rows: (@Composable () -> Unit)? = null,
    pills: @Composable () -> Unit,
) {
    val space = FouleeTheme.space
    BoxWithConstraints(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(start = space.onboardingGutter, end = space.onboardingGutter, top = space.onboardingTop, bottom = space.onboardingBottom),
        ) {
            // One gap, then the free space: when the content does not fit, the pills stay one gap away.
            AppMark(Modifier.align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(space.onboardingGap))
            Column(verticalArrangement = Arrangement.spacedBy(space.tightGap)) {
                Text(stringResource(title), style = FouleeTheme.type.largeTitle, modifier = Modifier.semantics { heading() })
                Text(stringResource(line), style = FouleeTheme.type.body, color = FouleeTheme.colors.secondaryText)
            }
            if (rows != null) {
                Spacer(Modifier.height(space.onboardingGap))
                Column(verticalArrangement = Arrangement.spacedBy(space.eyebrowGap)) { rows() }
            }
            Spacer(Modifier.height(space.onboardingGap))
            Spacer(Modifier.weight(1f))
            Column(verticalArrangement = Arrangement.spacedBy(space.eyebrowGap)) { pills() }
        }
    }
}

@Composable
private fun AppMark(modifier: Modifier) {
    val tile = FouleeTheme.shapes.hero
    Box(
        modifier = modifier
            .size(FouleeTheme.space.appMarkTile)
            .shadow(FouleeTheme.space.appMarkShadow, tile, ambientColor = FouleeTheme.colors.heroCard, spotColor = FouleeTheme.colors.heroCard)
            .clip(tile)
            .background(FouleeTheme.colors.heroCard),
        contentAlignment = Alignment.Center,
    ) {
        Image(painterResource(R.drawable.ic_app_mark), contentDescription = null)
    }
}

/** One card, read as one element: title then detail. The icon is decoration. */
@Composable
private fun PermissionRow(
    @DrawableRes icon: Int,
    tint: Color,
    @StringRes title: Int,
    @StringRes detail: Int,
    iconColor: Color = tint,
) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .clip(FouleeTheme.shapes.inner)
            .background(FouleeTheme.colors.card)
            .semantics(mergeDescendants = true) {}
            .padding(FouleeTheme.space.cardPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(FouleeTheme.space.eyebrowGap),
    ) {
        IconSquare(icon, tint, iconColor = iconColor)
        Column(verticalArrangement = Arrangement.spacedBy(FouleeTheme.space.rowTextGap)) {
            Text(stringResource(title), style = FouleeTheme.type.headline, color = FouleeTheme.colors.ink)
            Text(stringResource(detail), style = FouleeTheme.type.subheadline, color = FouleeTheme.colors.secondaryText)
        }
    }
}

@Composable
internal fun Message(
    @StringRes title: Int,
    body: List<Int>,
    gutter: Dp = FouleeTheme.space.gutter,
    actions: @Composable () -> Unit,
) {
    ScreenColumn(title, gutter = gutter) {
        body.forEach { Text(stringResource(it), style = MaterialTheme.typography.bodyLarge) }
        actions()
    }
}
