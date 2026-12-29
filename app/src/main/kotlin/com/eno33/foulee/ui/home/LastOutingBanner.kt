package com.eno33.foulee.ui.home

import android.text.format.DateFormat
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.eno33.foulee.R
import com.eno33.foulee.domain.DayPart
import com.eno33.foulee.domain.LastOuting
import com.eno33.foulee.domain.OutingMoment
import com.eno33.foulee.domain.Sport
import com.eno33.foulee.ui.components.IllustrationBanner
import com.eno33.foulee.ui.theme.FouleeTheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** The "Dernière sortie" banner of `design/screens/Main.png`, without the distance (M3). Not a button before M5. */
@Composable
internal fun LastOutingBanner(outing: LastOuting, now: Instant, zone: ZoneId) {
    val locale = LocalConfiguration.current.locales[0]
    val sport = outing.sport
    val eyebrow = stringResource(if (sport?.isOuting == true) R.string.home_last_outing_eyebrow_outing else R.string.home_last_outing_eyebrow_session)
    val label = stringResource(sport?.label ?: R.string.sport_unknown)
    val outingMoment = OutingMoment.of(outing.start, now, zone)
    val moment = momentText(outingMoment, locale)
    // Weekday and date names keep their case for TalkBack ("Monday", "December 3").
    val spokenMoment = if (outingMoment is OutingMoment.Today || outingMoment is OutingMoment.Yesterday) moment.lowercase(locale) else moment
    val minutes = outing.activeMinutes
    IllustrationBanner(
        picture = sport?.picture,
        fallbackTint = FouleeTheme.colors.heroCard,
        eyebrow = eyebrow,
        title = label,
        line = stringResource(R.string.home_last_outing_line, moment, durationText(minutes)),
        contentDescription = stringResource(R.string.home_last_outing_spoken, eyebrow, label, spokenMoment, spokenDuration(minutes)),
    )
}

/** Nothing read: the app cannot say there was never a session (ADR 0008), so it says since when it saw none. */
@Composable
internal fun NothingSinceBanner(title: String) {
    val eyebrow = stringResource(R.string.home_last_outing_eyebrow_session)
    IllustrationBanner(
        picture = R.drawable.sport_walking,
        fallbackTint = FouleeTheme.colors.heroCard,
        eyebrow = eyebrow,
        title = title,
        line = null,
        titleStyle = FouleeTheme.type.title1,
        titleWidth = FouleeTheme.space.firstDayTitleWidth,
        contentDescription = stringResource(R.string.home_last_outing_spoken_nothing, eyebrow, title),
    )
}

@Composable
private fun momentText(moment: OutingMoment, locale: Locale): String = when (moment) {
    is OutingMoment.Today -> stringResource(
        when (moment.part) {
            DayPart.Morning -> R.string.outing_today_morning
            DayPart.Afternoon -> R.string.outing_today_afternoon
            DayPart.Evening -> R.string.outing_today_evening
        },
    )
    is OutingMoment.Yesterday -> stringResource(
        when (moment.part) {
            DayPart.Morning -> R.string.outing_yesterday_morning
            DayPart.Afternoon -> R.string.outing_yesterday_afternoon
            DayPart.Evening -> R.string.outing_yesterday_evening
        },
    )
    is OutingMoment.ThisWeek -> moment.day.getDisplayName(TextStyle.FULL, locale).replaceFirstChar { it.titlecase(locale) }
    is OutingMoment.Earlier ->
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "dMMMM"), locale).format(moment.date)
}

/** "18 min", "1 h 08" (French) or "1 hr, 8 min" (other languages: iOS `durationText`). */
@Composable
private fun durationText(minutes: Int): String = when {
    minutes < 60 -> stringResource(R.string.home_duration_minutes, minutes)
    minutes % 60 == 0 -> stringResource(R.string.home_duration_hours, minutes / 60)
    else -> stringResource(R.string.home_duration_hours_minutes, minutes / 60, minutes % 60)
}

/** "18 minutes", "1 hour and 8 minutes": the written forms are read digit by digit. */
@Composable
private fun spokenDuration(minutes: Int): String {
    val hours = minutes / 60
    val rest = minutes % 60
    val restText = pluralStringResource(R.plurals.goal_minutes_value, rest, rest)
    if (hours == 0) return restText
    val hoursText = pluralStringResource(R.plurals.home_spoken_hours, hours, hours)
    return if (rest == 0) hoursText else stringResource(R.string.home_spoken_hours_minutes, hoursText, restText)
}

private val Sport.label: Int
    @StringRes get() = when (this) {
        Sport.Walking -> R.string.sport_walking
        Sport.Running -> R.string.sport_running
        Sport.Hiking -> R.string.sport_hiking
        Sport.TrailRunning -> R.string.sport_trail_running
        Sport.Strength -> R.string.sport_strength
        Sport.Hiit -> R.string.sport_hiit
        Sport.Yoga -> R.string.sport_yoga
        Sport.Rowing -> R.string.sport_rowing
        Sport.Elliptical -> R.string.sport_elliptical
        Sport.IndoorRunning -> R.string.sport_indoor_running
        Sport.Cycling -> R.string.sport_cycling
        Sport.IndoorCycling -> R.string.sport_indoor_cycling
        Sport.PoolSwimming -> R.string.sport_pool_swimming
        Sport.OpenWaterSwimming -> R.string.sport_open_water_swimming
        Sport.Triathlon -> R.string.sport_triathlon
        Sport.DownhillSkiing -> R.string.sport_downhill_skiing
        Sport.CrossCountrySkiing -> R.string.sport_cross_country_skiing
        Sport.Snowboarding -> R.string.sport_snowboarding
    }

private val Sport.picture: Int
    @DrawableRes get() = when (this) {
        Sport.Walking -> R.drawable.sport_walking
        Sport.Running -> R.drawable.sport_running
        Sport.Hiking -> R.drawable.sport_hiking
        Sport.TrailRunning -> R.drawable.sport_trail_running
        Sport.Strength -> R.drawable.sport_strength
        Sport.Hiit -> R.drawable.sport_hiit
        Sport.Yoga -> R.drawable.sport_yoga
        Sport.Rowing -> R.drawable.sport_rowing
        Sport.Elliptical -> R.drawable.sport_elliptical
        Sport.IndoorRunning -> R.drawable.sport_indoor_running
        Sport.Cycling -> R.drawable.sport_cycling
        Sport.IndoorCycling -> R.drawable.sport_indoor_cycling
        Sport.PoolSwimming -> R.drawable.sport_pool_swimming
        Sport.OpenWaterSwimming -> R.drawable.sport_open_water_swimming
        Sport.Triathlon -> R.drawable.sport_triathlon
        Sport.DownhillSkiing -> R.drawable.sport_downhill_skiing
        Sport.CrossCountrySkiing -> R.drawable.sport_cross_country_skiing
        Sport.Snowboarding -> R.drawable.sport_snowboarding
    }
