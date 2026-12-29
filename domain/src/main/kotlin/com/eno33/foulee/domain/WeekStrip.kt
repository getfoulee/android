package com.eno33.foulee.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** How one day of the week reads on the home. */
enum class WeekDayState { Kept, Today, Missed, Rest, Upcoming }

data class WeekDay(val date: LocalDate, val state: WeekDayState, val isToday: Boolean)

/**
 * The ISO week (Monday to Sunday) of `today`, day by day.
 *
 * Same rule as the iOS `WeekStrip`. Unlike iOS, pauses are left out: Android has none yet. On iOS a
 * pause also hits lived days (`Recap.swift`): a paused day under goal reads `Rest` and leaves
 * `plannedDays`, not only the days to come. Future pause work must filter both.
 */
data class WeekStrip(val days: List<WeekDay>, val keptDays: Int, val plannedDays: Int) {
    companion object {
        /** [minutes] are the active minutes per local day; a missing day is 0. */
        fun of(minutes: Map<LocalDate, Int>, goal: Goal, today: LocalDate): WeekStrip {
            val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val days = (0L..6L).map { offset ->
                val date = monday.plusDays(offset)
                val active = goal.isActive(date)
                val kept = active && goal.minutes > 0 && (minutes[date] ?: 0) >= goal.minutes
                val state = when {
                    date.isAfter(today) -> WeekDayState.Upcoming
                    kept -> WeekDayState.Kept
                    date == today -> WeekDayState.Today
                    active -> WeekDayState.Missed
                    else -> WeekDayState.Rest
                }
                WeekDay(date, state, isToday = date == today)
            }
            val planned = days.count { goal.isActive(it.date) }
            return WeekStrip(days, days.count { it.state == WeekDayState.Kept }, planned)
        }
    }
}
