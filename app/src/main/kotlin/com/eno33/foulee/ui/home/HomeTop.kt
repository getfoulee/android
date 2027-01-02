package com.eno33.foulee.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import java.util.Locale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import com.eno33.foulee.R
import com.eno33.foulee.domain.Goal
import com.eno33.foulee.domain.Steps
import com.eno33.foulee.domain.Streak
import com.eno33.foulee.domain.movedOnRestDay
import com.eno33.foulee.domain.stepsText
import com.eno33.foulee.usecase.Reading
import com.eno33.foulee.ui.components.DayHero
import com.eno33.foulee.ui.components.HeroTrack
import com.eno33.foulee.ui.components.RoundButton
import com.eno33.foulee.ui.components.StreakBadge
import com.eno33.foulee.ui.appDate
import com.eno33.foulee.ui.appLocale
import com.eno33.foulee.ui.theme.FouleeTheme
import java.time.LocalDate

/**
 * Header, title row with the streak badge, and day hero of the home.
 * A null [streak] shows no badge. A null [steps] is a read not yet answered: it shows as unknown, like a refused one. The heading speaks the title and the date, as on iOS.
 */
@Composable
internal fun HomeTop(
    minutes: Int,
    goal: Goal,
    streak: HomeStreak?,
    today: LocalDate,
    steps: Reading<Steps>?,
    onOpenAppSettings: () -> Unit,
) {
    val colors = FouleeTheme.colors
    val title = stringResource(R.string.home_title)
    val date = dateText(today)
    val spokenHeading = stringResource(R.string.home_spoken_pair, title, appDate(today, "EEEEdMMMM", capitalise = false))
    Column(Modifier.semantics { isTraversalGroup = true }, verticalArrangement = Arrangement.spacedBy(FouleeTheme.space.sectionGap)) {
        Column(verticalArrangement = Arrangement.spacedBy(FouleeTheme.space.homeTopGap)) {
            Row(horizontalArrangement = Arrangement.spacedBy(FouleeTheme.space.eyebrowGap), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(FouleeTheme.space.tightGap), verticalAlignment = Alignment.CenterVertically) {
                        Image(painterResource(R.drawable.ic_brand_mark), contentDescription = null, modifier = Modifier.height(FouleeTheme.space.brandMarkHeight))
                        Text(stringResource(R.string.app_name), style = FouleeTheme.type.title1, color = colors.ink)
                    }
                    // Spoken with the title below.
                    Text(date, style = FouleeTheme.type.headline, color = colors.secondaryText, modifier = Modifier.semantics { hideFromAccessibility() })
                }
                RoundButton(R.drawable.ic_settings, stringResource(R.string.settings_title), onOpenAppSettings)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(FouleeTheme.space.eyebrowGap), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title,
                    style = FouleeTheme.type.largeTitle,
                    color = colors.ink,
                    modifier = Modifier.weight(1f).semantics {
                        heading()
                        traversalIndex = -1f // first: the brand and the settings button come after, as on iOS
                        contentDescription = spokenHeading
                    },
                )
                if (streak != null && streak.streak.current > 0) {
                    val atLeast = streak.streak.isAtLeast
                    StreakBadge(
                        pluralStringResource(
                            if (atLeast) R.plurals.home_badge_days_at_least else R.plurals.home_badge_days,
                            streak.streak.current, streak.streak.current,
                        ),
                        streak.spoken,
                    )
                }
            }
        }
        Hero(minutes, goal, today, steps)
    }
}

@Composable
private fun Hero(minutes: Int, goal: Goal, today: LocalDate, steps: Reading<Steps>?) {
    val reached = minutes >= goal.minutes
    val title: String
    val line: String
    val spoken: String
    when {
        reached -> {
            title = stringResource(R.string.home_hero_reached)
            line = stringResource(R.string.home_hero_reached_line, minutes)
            spoken = stringResource(R.string.home_spoken_pair, title, stringResource(R.string.home_spoken_reached_line, spokenDurationText(minutes)))
        }
        !goal.isActive(today) -> {
            title = stringResource(R.string.home_hero_rest)
            val moved = movedOnRestDay(minutes, (steps as? Reading.Value)?.value, goal, today)
            line = stringResource(if (moved) R.string.home_hero_rest_moved_line else R.string.home_hero_rest_line)
            spoken = stringResource(R.string.home_spoken_pair, title, line)
        }
        else -> {
            title = stringResource(R.string.home_hero_left, goal.minutes - minutes)
            line = stringResource(R.string.home_hero_left_line)
            spoken = stringResource(R.string.home_spoken_left, spokenDurationText(goal.minutes - minutes))
        }
    }
    val track = HeroTrack(
        stringResource(R.string.home_track_minutes, minutes, goal.minutes),
        minutes.toFloat() / goal.minutes,
        FouleeTheme.colors.heroMinutes,
        stringResource(R.string.home_track_name),
        pluralStringResource(R.plurals.home_track_spoken, minutes, minutes, goal.minutes),
    )
    DayHero(title, line, listOf(track, stepsTrack(steps, goal)), spoken, isHeading = true)
}

/** The streak of the badge and the sentence it speaks: one cannot exist without the other. */
internal class HomeStreak(val streak: Streak, val spoken: String)

/** "Mardi 29 décembre": the weekday and day in the language of the app, no year. */
@Composable
private fun dateText(day: LocalDate): String = appDate(day, "EEEEdMMMM")

/** The steps against their goal. A refused, unavailable, failed or unanswered read is unknown: never 0 (ADR 0011). */
@Composable
private fun stepsTrack(steps: Reading<Steps>?, goal: Goal): HeroTrack {
    val locale = appLocale()
    val name = stringResource(R.string.home_steps_track_name)
    val unit = stringResource(R.string.goal_steps_unit)
    val color = FouleeTheme.colors.heroSteps
    return when (steps) {
        is Reading.Value -> knownStepsTrack(steps.value, goal, locale, name, unit, color)
        Reading.NoData -> knownStepsTrack(Steps(0), goal, locale, name, unit, color)
        Reading.Refused, Reading.Unavailable, Reading.Failed, null -> HeroTrack(
            stringResource(R.string.home_steps_track, stringResource(R.string.home_figure_unknown), stepsText(goal.steps, locale), unit),
            0f, color, name, stringResource(R.string.home_steps_unavailable),
        )
    }
}

@Composable
private fun knownStepsTrack(known: Steps, goal: Goal, locale: Locale, name: String, unit: String, color: Color): HeroTrack {
    val progress = if (goal.steps.count > 0) known.count.toFloat() / goal.steps.count else 0f
    val knownText = stepsText(known, locale)
    val goalText = stepsText(goal.steps, locale)
    return HeroTrack(
        stringResource(R.string.home_steps_track, knownText, goalText, unit), progress, color, name,
        stringResource(R.string.home_steps_spoken, knownText, goalText),
    )
}
