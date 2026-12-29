package com.eno33.foulee.ui.home

import android.text.format.DateFormat
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.eno33.foulee.R
import com.eno33.foulee.domain.Goal
import com.eno33.foulee.domain.Streak
import com.eno33.foulee.ui.components.DayHero
import com.eno33.foulee.ui.components.HeroTrack
import com.eno33.foulee.ui.components.RoundButton
import com.eno33.foulee.ui.components.StreakBadge
import com.eno33.foulee.ui.theme.FouleeTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Header, title row with the streak badge, and day hero of the home.
 * A null [streak] (nothing recorded) shows no badge. [spokenStreak] is what TalkBack says for the streak.
 */
@Composable
internal fun HomeTop(
    minutes: Int,
    goal: Goal,
    streak: Streak?,
    spokenToday: String,
    spokenStreak: String,
    today: LocalDate,
    onOpenGoal: () -> Unit,
) {
    val colors = FouleeTheme.colors
    val badgeShown = streak != null && streak.current > 0
    Column(verticalArrangement = Arrangement.spacedBy(FouleeTheme.space.sectionGap)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Image(painterResource(R.drawable.ic_brand_mark), contentDescription = null, modifier = Modifier.height(25.dp))
                        Text(stringResource(R.string.app_name), style = FouleeTheme.type.title1, color = colors.ink)
                    }
                    Text(dateText(today), style = FouleeTheme.type.headline, color = colors.secondaryText)
                }
                RoundButton(R.drawable.ic_settings, stringResource(R.string.home_change_goal), onOpenGoal)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.home_title),
                    style = FouleeTheme.type.largeTitle,
                    color = colors.ink,
                    modifier = Modifier.weight(1f).semantics {
                        heading()
                        // The badge carries the sentence when shown; otherwise the title does, so the record is still spoken.
                        if (!badgeShown && spokenStreak.isNotEmpty()) contentDescription = spokenStreak
                    },
                )
                if (streak != null && badgeShown) {
                    val atLeast = streak.isAtLeast
                    StreakBadge(
                        pluralStringResource(
                            if (atLeast) R.plurals.home_badge_days_at_least else R.plurals.home_badge_days,
                            streak.current, streak.current,
                        ),
                        spokenStreak,
                    )
                }
            }
        }
        Hero(minutes, goal, today, spokenToday)
    }
}

@Composable
private fun Hero(minutes: Int, goal: Goal, today: LocalDate, spokenToday: String) {
    val reached = minutes >= goal.minutes
    val title: String
    val line: String
    when {
        reached -> {
            title = stringResource(R.string.home_hero_reached)
            line = stringResource(R.string.home_hero_reached_line, minutes)
        }
        !goal.isActive(today) -> {
            title = stringResource(R.string.home_hero_rest)
            line = stringResource(if (minutes > 0) R.string.home_hero_rest_moved_line else R.string.home_hero_rest_line)
        }
        else -> {
            title = stringResource(R.string.home_hero_left, goal.minutes - minutes)
            line = stringResource(R.string.home_hero_left_line)
        }
    }
    val track = HeroTrack(
        stringResource(R.string.home_track_minutes, minutes, goal.minutes),
        if (reached) 1f else minutes.toFloat() / goal.minutes,
        FouleeTheme.colors.heroMinutes,
    )
    DayHero(title, line, listOf(track), spokenToday)
}

/** "Mardi 29 décembre": the locale's weekday and day, no year, first letter capitalised. */
@Composable
private fun dateText(day: LocalDate): String {
    val locale: Locale = LocalConfiguration.current.locales[0]
    return remember(locale, day) { DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEEEdMMMM"), locale).format(day).replaceFirstChar { it.titlecase(locale) } }
}
