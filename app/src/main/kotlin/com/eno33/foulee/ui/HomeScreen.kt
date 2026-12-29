package com.eno33.foulee.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.eno33.foulee.R
import com.eno33.foulee.domain.Goal
import com.eno33.foulee.usecase.AccessState
import com.eno33.foulee.usecase.TodayResult
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** Stateless. A null [result] means the read has not answered yet. */
@Composable
fun HomeScreen(
    result: TodayResult?,
    today: LocalDate,
    onRetry: () -> Unit,
    onAsk: () -> Unit,
    onAskWhole: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenGoal: () -> Unit,
    canOpenSettings: Boolean,
) {
    when (result) {
        null -> Surface(modifier = Modifier.fillMaxSize()) {
            val label = stringResource(R.string.home_loading)
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(modifier = Modifier.semantics { contentDescription = label })
            }
        }
        is TodayResult.Ready -> Page(onOpenGoal) {
            val startsToday = result.readableFrom == today && result.streak.current == 0
            val spokenToday = stringResource(R.string.home_spoken_today, result.minutes, minutes(result.goal))
            Column(Modifier.clearAndSetSemantics { contentDescription = spokenToday }, Arrangement.spacedBy(8.dp)) {
                Text(result.minutes.toString(), style = MaterialTheme.typography.displayLarge)
                Text(stringResource(R.string.home_today_label), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.home_goal_of, minutes(result.goal)), style = MaterialTheme.typography.bodyLarge)
            }
            val atLeast = result.streak.isAtLeast
            val recordAtLeast = atLeast || result.readableFrom != null
            val record = result.streak.best
            val spokenStreak = if (startsToday) {
                stringResource(R.string.home_streak_starts_today)
            } else {
                val streakPart = pluralStringResource(
                    if (atLeast) R.plurals.home_spoken_streak_at_least else R.plurals.home_spoken_streak,
                    result.streak.current, result.streak.current,
                )
                val recordPart = pluralStringResource(
                    if (recordAtLeast) R.plurals.home_spoken_record_at_least else R.plurals.home_spoken_record,
                    record, record,
                )
                stringResource(R.string.home_spoken_streak_record, streakPart, recordPart)
            }
            Column(Modifier.clearAndSetSemantics { contentDescription = spokenStreak }, Arrangement.spacedBy(8.dp)) {
                if (startsToday) {
                    Text(stringResource(R.string.home_streak_starts_today), style = MaterialTheme.typography.headlineMedium)
                } else {
                    Text("${result.streak.current}${if (atLeast) "+" else ""}", style = MaterialTheme.typography.displayMedium)
                    Text(stringResource(R.string.home_streak_label), style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (recordAtLeast) stringResource(R.string.home_record_at_least, record) else stringResource(R.string.home_record, record),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
            if (result.canAskWhole && atLeast) AskWhole(R.string.home_whole_why_streak, onAskWhole = onAskWhole, onOpenSettings = onOpenSettings, canOpenSettings = canOpenSettings)
        }
        is TodayResult.NothingRecorded -> Page(onOpenGoal) {
            val since = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
                .withLocale(LocalConfiguration.current.locales[0])
                .format(result.since)
            Text(stringResource(R.string.home_nothing_since, since), style = MaterialTheme.typography.headlineMedium)
            Text(stringResource(R.string.home_goal, minutes(result.goal)), style = MaterialTheme.typography.bodyLarge)
            if (result.canAskWhole) AskWhole(R.string.home_whole_why_nothing, onAskWhole = onAskWhole, onOpenSettings = onOpenSettings, canOpenSettings = canOpenSettings)
        }
        TodayResult.NotAllowed -> AccessScreen(AccessState.Missing, onAsk, onOpenSettings, onRetry, canOpenSettings)
        TodayResult.Unavailable -> AccessScreen(AccessState.Unavailable, onAsk, onOpenSettings, onRetry, canOpenSettings)
        TodayResult.Failed -> Surface(modifier = Modifier.fillMaxSize()) {
            Message(title = R.string.home_failed_title, body = listOf(R.string.home_failed_body)) {
                Button(onClick = onRetry) { Text(stringResource(R.string.access_retry)) }
            }
        }
    }
}

@Composable
private fun minutes(goal: Goal): String = pluralStringResource(R.plurals.goal_minutes_value, goal.minutes, goal.minutes)

@Composable
private fun Page(onOpenGoal: () -> Unit, content: @Composable () -> Unit) {
    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            content()
            Button(onClick = onOpenGoal) { Text(stringResource(R.string.home_change_goal)) }
        }
    }
}

@Composable
private fun AskWhole(@StringRes why: Int, onAskWhole: () -> Unit, onOpenSettings: () -> Unit, canOpenSettings: Boolean) {
    Text(stringResource(why), style = MaterialTheme.typography.bodyLarge)
    Button(onClick = onAskWhole) { Text(stringResource(R.string.home_whole_action)) }
    // Health Connect may stop showing its dialog after a refusal, and the app cannot tell.
    if (canOpenSettings) OutlinedButton(onClick = onOpenSettings) { Text(stringResource(R.string.access_open_settings)) }
}
