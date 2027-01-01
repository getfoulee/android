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
import com.eno33.foulee.domain.SpokenDuration
import com.eno33.foulee.domain.durationText
import com.eno33.foulee.domain.spokenDuration
import com.eno33.foulee.domain.Sport
import com.eno33.foulee.ui.components.BannerArt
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
        art = sport?.let { BannerArt.Picture(it.picture) } ?: BannerArt.Tint(FouleeTheme.colors.neutralTint),
        eyebrow = eyebrow,
        title = label,
        line = stringResource(R.string.home_last_outing_line, moment, durationText(minutes, locale)),
        contentDescription = stringResource(R.string.home_last_outing_spoken, eyebrow, label, spokenMoment, spokenDurationText(minutes)),
    )
}

/** Nothing read: the app cannot say there was never a session (ADR 0008), so it says since when it saw none. */
@Composable
internal fun NothingSinceBanner(title: String) {
    val eyebrow = stringResource(R.string.home_last_outing_eyebrow_session)
    IllustrationBanner(
        art = BannerArt.Picture(R.drawable.sport_walking),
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
    is OutingMoment.Today -> stringResource(todayText(moment.part).spokenIf(spoken))
    is OutingMoment.Yesterday -> stringResource(yesterdayText(moment.part).spokenIf(spoken))
    // The weekday and the date keep their written case for TalkBack: it reads them the same either way.
    is OutingMoment.ThisWeek -> remember(moment.day, locale) { weekdayName(moment.day, WeekdayStyle.Full, locale) }
    is OutingMoment.Earlier -> appDate(moment.date, "dMMMM")
}

/** "18 minutes", "1 hour and 8 minutes": the written forms are read digit by digit. */
@Composable
internal fun spokenDurationText(minutes: Int): String = when (val spoken = spokenDuration(minutes)) {
    is SpokenDuration.Minutes -> pluralStringResource(R.plurals.goal_minutes_value, spoken.minutes, spoken.minutes)
    is SpokenDuration.Hours -> pluralStringResource(R.plurals.home_spoken_hours, spoken.hours, spoken.hours)
    is SpokenDuration.HoursMinutes -> stringResource(
        R.string.home_spoken_hours_minutes,
        pluralStringResource(R.plurals.home_spoken_hours, spoken.hours, spoken.hours),
        pluralStringResource(R.plurals.goal_minutes_value, spoken.minutes, spoken.minutes),
    )
}

/** The name of a sport, shared with the favourite sports list. */
internal val Sport.label: Int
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

/** A moment's written string and its spoken variant. */
private data class MomentText(@StringRes val written: Int, @StringRes val spoken: Int) {
    @StringRes
    fun spokenIf(spoken: Boolean): Int = if (spoken) this.spoken else written
}

private fun todayText(part: DayPart): MomentText = when (part) {
    DayPart.Morning -> MomentText(R.string.outing_today_morning, R.string.outing_spoken_today_morning)
    DayPart.Afternoon -> MomentText(R.string.outing_today_afternoon, R.string.outing_spoken_today_afternoon)
    DayPart.Evening -> MomentText(R.string.outing_today_evening, R.string.outing_spoken_today_evening)
}

private fun yesterdayText(part: DayPart): MomentText = when (part) {
    DayPart.Morning -> MomentText(R.string.outing_yesterday_morning, R.string.outing_spoken_yesterday_morning)
    DayPart.Afternoon -> MomentText(R.string.outing_yesterday_afternoon, R.string.outing_spoken_yesterday_afternoon)
    DayPart.Evening -> MomentText(R.string.outing_yesterday_evening, R.string.outing_spoken_yesterday_evening)
}

/** The line icon of a sport, for lists: the 8 of `design/html/ChoixSports.html`, then Material Symbols for the others. */
internal val Sport.icon: Int
    @DrawableRes get() = when (this) {
        Sport.Walking -> R.drawable.ic_sport_walking
        Sport.Running -> R.drawable.ic_sport_running
        Sport.Hiking -> R.drawable.ic_sport_hiking
        Sport.TrailRunning -> R.drawable.ic_sport_trail_running
        Sport.Strength -> R.drawable.ic_sport_strength
        Sport.Hiit -> R.drawable.ic_sport_hiit
        Sport.Yoga -> R.drawable.ic_sport_yoga
        Sport.Rowing -> R.drawable.ic_sport_rowing
        Sport.Elliptical -> R.drawable.ic_sport_elliptical
        Sport.IndoorRunning -> R.drawable.ic_sport_indoor_running
        Sport.Cycling -> R.drawable.ic_sport_cycling
        Sport.IndoorCycling -> R.drawable.ic_sport_indoor_cycling
        Sport.PoolSwimming -> R.drawable.ic_sport_pool_swimming
        Sport.OpenWaterSwimming -> R.drawable.ic_sport_open_water_swimming
        Sport.Triathlon -> R.drawable.ic_sport_triathlon
        Sport.DownhillSkiing -> R.drawable.ic_sport_downhill_skiing
        Sport.CrossCountrySkiing -> R.drawable.ic_sport_cross_country_skiing
        Sport.Snowboarding -> R.drawable.ic_sport_snowboarding
    }
