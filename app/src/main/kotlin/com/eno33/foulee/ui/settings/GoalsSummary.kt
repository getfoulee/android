package com.eno33.foulee.ui.settings

import android.content.res.Resources
import com.eno33.foulee.R
import com.eno33.foulee.domain.Goal
import com.eno33.foulee.domain.durationText
import com.eno33.foulee.domain.stepsText
import com.eno33.foulee.ui.WeekdayStyle
import com.eno33.foulee.ui.weekdayName
import java.time.DayOfWeek
import java.util.Locale

private val Weekdays = DayOfWeek.entries.take(5).toSet()
private val Weekend = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)

/** The Objectifs row summary, as iOS `SettingsSummary.goals`: "En semaine · 30 min · 8 000 pas". */
internal fun goalsSummary(goal: Goal, locale: Locale, resources: Resources): String =
    resources.getString(
        R.string.settings_goals_summary,
        daysText(goal.activeDays, locale, resources),
        durationText(goal.minutes, locale),
        stepsText(goal.steps, locale),
    )

private fun daysText(days: Set<DayOfWeek>, locale: Locale, resources: Resources): String = when {
    days.size == DayOfWeek.entries.size -> resources.getString(R.string.settings_days_all)
    days == Weekdays -> resources.getString(R.string.settings_days_weekdays)
    days == Weekend -> resources.getString(R.string.settings_days_weekend)
    days.size == 1 -> resources.getString(R.string.settings_days_one, weekdayName(days.single(), WeekdayStyle.Full, locale, capitalise = locale.language != "fr"))
    else -> resources.getQuantityString(R.plurals.settings_days_count, days.size, days.size)
}
