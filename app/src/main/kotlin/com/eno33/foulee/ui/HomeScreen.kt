package com.eno33.foulee.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.eno33.foulee.R
import com.eno33.foulee.domain.Streak
import com.eno33.foulee.ui.components.PrimaryPill
import com.eno33.foulee.ui.components.SecondaryPill
import com.eno33.foulee.ui.home.DayFiguresRow
import com.eno33.foulee.ui.home.HomeStreak
import com.eno33.foulee.ui.home.HomeTop
import com.eno33.foulee.ui.home.LastOutingBanner
import com.eno33.foulee.ui.home.NothingSinceBanner
import com.eno33.foulee.ui.home.WeekSection
import com.eno33.foulee.ui.theme.FouleeTheme
import com.eno33.foulee.usecase.AccessState
import com.eno33.foulee.usecase.DayFigures
import com.eno33.foulee.usecase.Reading
import com.eno33.foulee.usecase.TodayResult
import java.time.LocalDate
import java.time.ZoneId

/** The first read has not answered yet: an indicator, no figure. */
@Composable
fun HomeLoading() {
    Surface(modifier = Modifier.fillMaxSize(), color = FouleeTheme.colors.background) {
        val label = stringResource(R.string.home_loading)
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(modifier = Modifier.semantics { contentDescription = label })
        }
    }
}

/** Stateless. */
@Composable
fun HomeScreen(
    result: TodayResult,
    today: LocalDate,
    zone: ZoneId,
    onRetry: () -> Unit,
    onAsk: () -> Unit,
    onAskWhole: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAppSettings: () -> Unit,
    canOpenSettings: Boolean,
    onOpenRecap: () -> Unit = {},
    // Null while the figures are read: the steps track and the day figures row show as unknown, with no spinner.
    figures: DayFigures? = null,
) {
    when (result) {
        is TodayResult.Ready -> Page {
            val atLeast = result.streak.isAtLeast
            val streak = result.streak.takeIf { it.current > 0 }?.let { HomeStreak(it, spokenStreak(it, result.readableFrom != null)) }
            HomeTop(result.minutes, result.goal, streak, today, figures?.steps, onOpenAppSettings)
            WeekSection(result.week, result.goal, onOpenRecap)
            result.lastOuting?.let { LastOutingBanner(it, today, zone) }
            DayFiguresRow(figures?.distance, figures?.energy)
            if (figures?.anyRefused() == true) RefusedFigures(onOpenSettings, canOpenSettings)
            if (result.canAskWhole && atLeast) AskWhole(R.string.home_whole_why_streak, onAskWhole = onAskWhole, onOpenSettings = onOpenSettings, canOpenSettings = canOpenSettings)
        }
        is TodayResult.NothingRecorded -> Page {
            HomeTop(0, result.goal, null, today, figures?.steps, onOpenAppSettings)
            WeekSection(result.week, result.goal, onOpenRecap)
            val since = appDate(result.since, "yMMMd")
            NothingSinceBanner(stringResource(R.string.home_nothing_since, since))
            DayFiguresRow(figures?.distance, figures?.energy)
            if (figures?.anyRefused() == true) RefusedFigures(onOpenSettings, canOpenSettings)
            if (result.canAskWhole) AskWhole(R.string.home_whole_why_nothing, onAskWhole = onAskWhole, onOpenSettings = onOpenSettings, canOpenSettings = canOpenSettings)
        }
        TodayResult.NotAllowed -> AccessScreen(AccessState.Missing, onAsk = onAsk, onOpenSettings = onOpenSettings, onRetry = onRetry, canOpenSettings = canOpenSettings)
        TodayResult.Unavailable -> AccessScreen(AccessState.Unavailable, onAsk = onAsk, onOpenSettings = onOpenSettings, onRetry = onRetry, canOpenSettings = canOpenSettings)
        TodayResult.Failed -> ReadFailed(onRetry)
    }
}

@Composable
internal fun spokenStreak(streak: Streak, limited: Boolean): String {
    val atLeast = streak.isAtLeast
    val streakPart = pluralStringResource(
        if (atLeast) R.plurals.home_spoken_streak_at_least else R.plurals.home_spoken_streak,
        streak.current, streak.current,
    )
    val recordPart = pluralStringResource(
        if (atLeast || limited) R.plurals.home_spoken_record_at_least else R.plurals.home_spoken_record,
        streak.best, streak.best,
    )
    return stringResource(R.string.home_spoken_streak_record, streakPart, recordPart)
}

@Composable
private fun Page(content: @Composable () -> Unit) {
    Surface(modifier = Modifier.fillMaxSize(), color = FouleeTheme.colors.background) {
        ScreenColumn(title = null, spacing = FouleeTheme.space.sectionGap) { content() }
    }
}

@Composable
private fun AskWhole(@StringRes why: Int, onAskWhole: () -> Unit, onOpenSettings: () -> Unit, canOpenSettings: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(FouleeTheme.space.textToPill)) {
        Text(stringResource(why), style = FouleeTheme.type.callout, color = FouleeTheme.colors.secondaryText)
        SecondaryPill(stringResource(R.string.home_whole_action), onClick = onAskWhole, modifier = Modifier.fillMaxWidth())
        // Health Connect may stop showing its dialog after a refusal, and the app cannot tell.
        if (canOpenSettings) SecondaryPill(stringResource(R.string.access_open_settings), onClick = onOpenSettings, modifier = Modifier.fillMaxWidth())
    }
}

private fun DayFigures.anyRefused() = steps is Reading.Refused || distance is Reading.Refused || energy is Reading.Refused

/** Settings only, never a request: per AOSP main, Health Connect shows nothing once a type is refused twice (not observed on a device). */
@Composable
private fun RefusedFigures(onOpenSettings: () -> Unit, canOpenSettings: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(FouleeTheme.space.textToPill)) {
        Text(stringResource(R.string.home_refused_why), style = FouleeTheme.type.callout, color = FouleeTheme.colors.secondaryText)
        if (canOpenSettings) SecondaryPill(stringResource(R.string.access_open_settings), onClick = onOpenSettings, modifier = Modifier.fillMaxWidth())
    }
}

/** The read failed: say so and offer a retry, never zeros. The home and the summary share it. */
@Composable
internal fun ReadFailed(onRetry: () -> Unit) {
    Surface(modifier = Modifier.fillMaxSize(), color = FouleeTheme.colors.background) {
        Message(title = R.string.home_failed_title, body = listOf(R.string.home_failed_body)) {
            PrimaryPill(stringResource(R.string.access_retry), onClick = onRetry, modifier = Modifier.fillMaxWidth())
        }
    }
}
