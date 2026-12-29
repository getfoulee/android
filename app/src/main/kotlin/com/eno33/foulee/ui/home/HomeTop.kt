package com.eno33.foulee.ui.home

import android.icu.text.DateFormat
import android.icu.util.TimeZone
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
import java.time.ZoneOffset
import java.util.Date
import java.util.Locale

/**
 * Header, title row with the streak badge, and day hero of the home.
 * A null [streak] shows no badge. A null [spokenStreak] (nothing recorded) says nothing about the streak.
 */
@Composable
internal fun HomeTop(
    minutes: Int,
    goal: Goal,
    streak: Streak?,
    spokenToday: String,
    spokenStreak: String?,
    today: LocalDate,
    onOpenGoal: () -> Unit,
) {
    val colors = FouleeTheme.colors
    val badge = streak?.takeIf { it.current > 0 }
    val title = stringResource(R.string.home_title)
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
                    title,
                    style = FouleeTheme.type.largeTitle,
                    color = colors.ink,
                    modifier = Modifier.weight(1f).semantics {
                        heading()
                        // The badge carries the sentence when shown; otherwise it follows the title, which stays heard first.
                        if (badge == null && spokenStreak != null) contentDescription = "$title, $spokenStreak"
                    },
                )
                if (badge != null && spokenStreak != null) {
                    val atLeast = badge.isAtLeast
                    StreakBadge(
                        pluralStringResource(
                            if (atLeast) R.plurals.home_badge_days_at_least else R.plurals.home_badge_days,
                            badge.current, badge.current,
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
        minutes.toFloat() / goal.minutes,
        FouleeTheme.colors.heroMinutes,
    )
    DayHero(title, line, listOf(track), "$title. ${line.trimEnd('.')}. $spokenToday")
}

/** "Mardi 29 décembre": the locale's weekday and day, no year, first letter capitalised. */
// android.icu takes the skeleton itself, so no pattern letter goes through java.time.
@Composable
private fun dateText(day: LocalDate): String {
    val locale: Locale = LocalConfiguration.current.locales[0]
    return remember(locale, day) {
        val format = DateFormat.getInstanceForSkeleton("EEEEdMMMM", locale).apply { timeZone = TimeZone.GMT_ZONE }
        format.format(Date.from(day.atStartOfDay(ZoneOffset.UTC).toInstant())).replaceFirstChar { it.titlecase(locale) }
    }
}
