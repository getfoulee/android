package com.eno33.foulee.ui.recap

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.eno33.foulee.R
import com.eno33.foulee.domain.RecapPeriod
import com.eno33.foulee.domain.Streak
import com.eno33.foulee.ui.AccessScreen
import com.eno33.foulee.ui.AskWhole
import com.eno33.foulee.ui.HomeLoading
import com.eno33.foulee.ui.ReadFailed
import com.eno33.foulee.ui.ScreenColumn
import com.eno33.foulee.ui.appLocale
import com.eno33.foulee.ui.components.RoundButton
import com.eno33.foulee.ui.components.panoramaShade
import com.eno33.foulee.ui.home.weekCount
import com.eno33.foulee.ui.spokenStreak
import com.eno33.foulee.ui.theme.FouleeTheme
import com.eno33.foulee.usecase.AccessState
import com.eno33.foulee.usecase.RecapResult
import java.time.LocalDate
import java.time.ZoneId
import com.eno33.foulee.domain.durationText

private const val STACK_FROM_SCALE = 1.3f
private const val MIN_NUMBER_SCALE = 0.6f

/**
 * The summary of the week in progress, `design/screens/BilanSemaine.png` and `BilanVide.png`, without the period control
 * and the blocks of later stories, with the paging arrows. Stateless. A null [result] is the first read: the loading screen.
 * [access] is the state the home would show: anything but Granted replaces the page. A refusal or a failure shows what the home shows for it, never zeros.
 */
@Composable
fun RecapScreen(
    result: RecapResult?,
    access: AccessState,
    today: LocalDate,
    zone: ZoneId,
    onClose: () -> Unit,
    onRetry: () -> Unit,
    onAsk: () -> Unit,
    onOpenSettings: () -> Unit,
    canOpenSettings: Boolean,
    onEarlier: (RecapPeriod) -> Unit,
    onLater: (RecapPeriod) -> Unit,
    onAskWhole: () -> Unit,
) {
    val notice: @Composable (AccessState) -> Unit = { state -> AccessScreen(state, onAsk = onAsk, onOpenSettings = onOpenSettings, onRetry = onRetry, canOpenSettings = canOpenSettings) }
    if (access != AccessState.Granted) {
        WithClose(onClose) { notice(access) }
        return
    }
    when (result) {
        is RecapResult.Ready -> Ready(result, today, zone, onClose, onOpenSettings, canOpenSettings, onEarlier, onLater, onAskWhole)
        null -> WithClose(onClose) { HomeLoading() }
        RecapResult.NotAllowed -> WithClose(onClose) { notice(AccessState.Missing) }
        RecapResult.Unavailable -> WithClose(onClose) { notice(AccessState.Unavailable) }
        RecapResult.Failed -> WithClose(onClose) { ReadFailed(onRetry) }
    }
}

/** A screen opened over the home needs its exit on screen in every state, as iOS overlays "Fermer" on all of them. */
@Composable
private fun WithClose(onClose: () -> Unit, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        content()
        Box(Modifier.align(Alignment.TopEnd).safeDrawingPadding().padding(FouleeTheme.space.gutter).padding(top = FouleeTheme.space.settingsTop)) {
            RoundButton(R.drawable.ic_close, stringResource(R.string.recap_close), onClose)
        }
    }
}

@Composable
private fun Ready(
    result: RecapResult.Ready,
    today: LocalDate,
    zone: ZoneId,
    onClose: () -> Unit,
    onOpenSettings: () -> Unit,
    canOpenSettings: Boolean,
    onEarlier: (RecapPeriod) -> Unit,
    onLater: (RecapPeriod) -> Unit,
    onAskWhole: () -> Unit,
) {
    val space = FouleeTheme.space
    val days = result.days
    val locale = appLocale()
    Surface(modifier = Modifier.fillMaxSize(), color = FouleeTheme.colors.background) {
        ScreenColumn(title = null) {
            Row(Modifier.padding(top = space.settingsTop), horizontalArrangement = Arrangement.spacedBy(space.aboutRowGap), verticalAlignment = Alignment.Top) {
                Text(
                    stringResource(R.string.recap_title),
                    style = FouleeTheme.type.largeTitle,
                    color = FouleeTheme.colors.ink,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                RoundButton(R.drawable.ic_close, stringResource(R.string.recap_close), onClose)
            }
            StreakCard(result.streak, limited = result.readableFrom != null)
            if (result.canAskWhole && result.streak.isAtLeast) AskWhole(R.string.home_whole_why_streak, onAskWhole = onAskWhole, onOpenSettings = onOpenSettings, canOpenSettings = canOpenSettings)
            PeriodNavigator(
                title = if (result.period.isInProgress(today)) stringResource(R.string.recap_week_current) else remember(result.period, locale) { weekHeading(result.period, locale) },
                onEarlier = { onEarlier(result.period.earlier()) }.takeIf { result.canGoEarlier },
                onLater = result.period.later(today)?.let { next -> { onLater(next) } }.takeIf { result.canGoLater },
            )
            Totals(stringResource(R.string.recap_total, durationText(days.minutes, locale)), days.planned.value.takeIf { it > 0 }?.let { weekCount(days.kept, days.planned) })
            WeekChart(days.days, today)
            HorizontalDivider(color = FouleeTheme.colors.divider)
            if (result.rows.isEmpty() && days.minutes == 0) {
                EmptyWeek()
            } else {
                Text(
                    stringResource(R.string.recap_sessions),
                    style = FouleeTheme.type.title2,
                    color = FouleeTheme.colors.ink,
                    modifier = Modifier.semantics { heading() },
                )
                Column(verticalArrangement = Arrangement.spacedBy(space.tightGap)) {
                    for (row in result.rows) SessionRowItem(row, zone)
                }
            }
            if (canOpenSettings) HealthConnectLink(onOpenSettings)
        }
    }
}

/** The period name between two arrows, as iOS `RecapPeriodNavigator`: a null action greys its arrow out. */
@Composable
private fun PeriodNavigator(title: String, onEarlier: (() -> Unit)?, onLater: (() -> Unit)?) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        RoundButton(R.drawable.ic_chevron_back, stringResource(R.string.recap_period_earlier), onEarlier ?: {}, enabled = onEarlier != null)
        Text(
            title,
            style = FouleeTheme.type.title3,
            color = FouleeTheme.colors.ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f).padding(horizontal = FouleeTheme.space.tightGap),
        )
        RoundButton(R.drawable.ic_chevron, stringResource(R.string.recap_period_later), onLater ?: {}, enabled = onLater != null)
    }
}

/** "1 h d'activité" and the kept days; a big font puts the count under the total: side by side the total would be squeezed and cut. */
@Composable
private fun Totals(total: String, kept: String?) {
    val totalText: @Composable (Modifier) -> Unit = { Text(total, style = FouleeTheme.type.title2, color = FouleeTheme.colors.ink, modifier = it) }
    val keptText: @Composable (Modifier) -> Unit = { modifier ->
        if (kept != null) Text(kept, style = FouleeTheme.type.subheadline, color = FouleeTheme.colors.secondaryText, modifier = modifier)
    }
    if (LocalDensity.current.fontScale > STACK_FROM_SCALE) {
        Column(verticalArrangement = Arrangement.spacedBy(FouleeTheme.space.hairGap)) { totalText(Modifier); keptText(Modifier) }
    } else {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(FouleeTheme.space.aboutRowGap), verticalAlignment = Alignment.Top) {
            totalText(Modifier.weight(1f).alignByBaseline())
            keptText(Modifier.alignByBaseline())
        }
    }
}

/** The streak of the home, as one element. Dark with the running picture, or plain at 0: there is no streak to illustrate. With a record but no current streak, the record line stays, as on iOS. */
@Composable
private fun StreakCard(streak: Streak, limited: Boolean) {
    val colors = FouleeTheme.colors
    val space = FouleeTheme.space
    val label = stringResource(R.string.recap_streak_label)
    val start = stringResource(R.string.recap_streak_start)
    val spoken = if (streak.best > 0) spokenStreak(streak, limited) else "$label, $start"
    val lineStyle = FouleeTheme.type.subheadline.copy(fontWeight = FontWeight.Bold)
    Box(
        Modifier.fillMaxWidth().heightIn(min = FouleeTheme.space.recapStreakCard).clip(FouleeTheme.shapes.card)
            .background(colors.heroCard)
            .clearAndSetSemantics { contentDescription = spoken; heading() },
    ) {
        if (streak.current > 0) {
            Image(painterResource(R.drawable.sport_running), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
            Box(Modifier.matchParentSize().background(panoramaShade()))
        }
        Column(Modifier.align(Alignment.BottomStart).padding(space.recapStreakPad), verticalArrangement = Arrangement.spacedBy(space.rowTextGap)) {
            Row(horizontalArrangement = Arrangement.spacedBy(FouleeTheme.space.tightGap), verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_flame_outline), contentDescription = null, modifier = Modifier.size(space.recapFlame), tint = colors.highlight)
                Text(label, style = FouleeTheme.type.headline, color = colors.highlight)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(space.recapNumberGap), verticalAlignment = Alignment.Bottom) {
                if (streak.current > 0 && streak.isAtLeast) Text(stringResource(R.string.recap_streak_at_least), style = FouleeTheme.type.title3, color = colors.onIllustration)
                val number = FouleeTheme.type.recapStreak
                Text(
                    streak.current.toString(),
                    style = number,
                    color = colors.onIllustration,
                    maxLines = 1,
                    softWrap = false,
                    autoSize = TextAutoSize.StepBased(minFontSize = number.fontSize * MIN_NUMBER_SCALE, maxFontSize = number.fontSize),
                )
            }
            val line = when {
                streak.best == 0 -> start
                streak.isAtLeast || limited -> pluralStringResource(R.plurals.recap_record_at_least, streak.best, streak.best)
                else -> pluralStringResource(R.plurals.recap_record, streak.best, streak.best)
            }
            Text(line, style = lineStyle, color = colors.onIllustration)
        }
    }
}

@Composable
private fun EmptyWeek() {
    val colors = FouleeTheme.colors
    val space = FouleeTheme.space
    Column(
        Modifier.fillMaxWidth().clip(FouleeTheme.shapes.card).background(colors.card).padding(horizontal = space.recapEmptyH, vertical = space.recapEmptyV),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(FouleeTheme.space.tightGap),
    ) {
        Icon(painterResource(R.drawable.ic_sport_walking), contentDescription = null, modifier = Modifier.size(space.recapEmptyIcon), tint = colors.secondaryText)
        Text(stringResource(R.string.recap_empty_title), style = FouleeTheme.type.title3, color = colors.ink, textAlign = TextAlign.Center)
        Text(stringResource(R.string.recap_empty_line), style = FouleeTheme.type.callout, color = colors.secondaryText, textAlign = TextAlign.Center)
    }
}

/** Starts the Health Connect settings, as the Autorisations page does; the caller hides it when nothing handles them. */
@Composable
private fun HealthConnectLink(onOpen: () -> Unit) {
    val colors = FouleeTheme.colors
    val space = FouleeTheme.space
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        Row(
            Modifier.heightIn(min = FouleeTheme.space.touchTarget).clickable(role = Role.Button, onClick = onOpen).padding(horizontal = space.recapLinkPad),
            horizontalArrangement = Arrangement.spacedBy(FouleeTheme.space.tightGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(R.drawable.ic_heart_outline), contentDescription = null, modifier = Modifier.size(space.recapLinkIcon), tint = colors.accent)
            Text(
                stringResource(R.string.access_open),
                style = FouleeTheme.type.recapLink,
                color = colors.accent,
            )
        }
    }
}
