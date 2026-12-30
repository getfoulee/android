package com.eno33.foulee.ui.home

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.eno33.foulee.R
import com.eno33.foulee.domain.DayPart
import com.eno33.foulee.domain.LastOuting
import com.eno33.foulee.domain.OutingMoment
import com.eno33.foulee.domain.durationText
import com.eno33.foulee.domain.Sport
import com.eno33.foulee.ui.components.IllustrationBanner
import com.eno33.foulee.ui.appLocale
import com.eno33.foulee.ui.WeekdayStyle
import com.eno33.foulee.ui.appDate
import com.eno33.foulee.ui.weekdayName
import com.eno33.foulee.ui.theme.FouleeTheme
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

/** The "Dernière sortie" banner of `design/screens/Main.png`, without the distance (M3). Not a button before M5. */
@Composable
internal fun LastOutingBanner(outing: LastOuting, today: LocalDate, zone: ZoneId) {
    val locale = appLocale()
    val sport = outing.sport
    val eyebrow = stringResource(if (sport?.isOuting == true) R.string.home_last_outing_eyebrow_outing else R.string.home_last_outing_eyebrow_session)
    val label = stringResource(sport?.label ?: R.string.sport_unknown)
    val outingMoment = OutingMoment.of(outing.start, today, zone)
    val moment = momentText(outingMoment, locale)
    val spokenMoment = momentText(outingMoment, locale, spoken = true)
    val minutes = outing.activeMinutes
    IllustrationBanner(
        picture = sport?.picture,
        fallbackTint = FouleeTheme.colors.neutralTint,
        eyebrow = eyebrow,
        title = label,
        line = stringResource(R.string.home_last_outing_line, moment, durationText(minutes, locale)),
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
private fun momentText(moment: OutingMoment, locale: Locale, spoken: Boolean = false): String = when (moment) {
    is OutingMoment.Today -> stringResource(todayText(moment.part, spoken))
    is OutingMoment.Yesterday -> stringResource(yesterdayText(moment.part, spoken))
    is OutingMoment.ThisWeek -> remember(moment.day, locale) { weekdayName(moment.day, WeekdayStyle.Full, locale) }
    is OutingMoment.Earlier -> appDate(moment.date, "dMMMM")
}

/** "18 minutes", "1 hour and 8 minutes": the written forms are read digit by digit. */
@Composable
internal fun spokenDuration(minutes: Int): String {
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

@StringRes
private fun todayText(part: DayPart, spoken: Boolean): Int = when (part) {
    DayPart.Morning -> if (spoken) R.string.outing_spoken_today_morning else R.string.outing_today_morning
    DayPart.Afternoon -> if (spoken) R.string.outing_spoken_today_afternoon else R.string.outing_today_afternoon
    DayPart.Evening -> if (spoken) R.string.outing_spoken_today_evening else R.string.outing_today_evening
}

@StringRes
private fun yesterdayText(part: DayPart, spoken: Boolean): Int = when (part) {
    DayPart.Morning -> if (spoken) R.string.outing_spoken_yesterday_morning else R.string.outing_yesterday_morning
    DayPart.Afternoon -> if (spoken) R.string.outing_spoken_yesterday_afternoon else R.string.outing_yesterday_afternoon
    DayPart.Evening -> if (spoken) R.string.outing_spoken_yesterday_evening else R.string.outing_yesterday_evening
}
