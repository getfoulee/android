package com.eno33.foulee.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** How one day of the week reads on the home. */
enum class WeekDayState { Kept, Today, Missed, Rest, Upcoming }

data class WeekDay(val date: LocalDate, val state: WeekDayState, val isToday: Boolean)

/** Days of the week whose goal was met. */
@JvmInline
value class KeptDays(val value: Int)

/** Days of the week the goal asks for. */
@JvmInline
value class PlannedDays(val value: Int)

/**
 * The ISO week (Monday to Sunday) of `today`, day by day.
 *
 * Same rule as the iOS `WeekStrip`. Unlike iOS, pauses are left out: Android has none yet. On iOS a
 * pause also hits lived days (`Recap.swift`): a paused day under goal reads `Rest` and leaves
 * `plannedDays`, not only the days to come. Future pause work must filter both.
 */
data class WeekStrip(val days: List<WeekDay>, val keptDays: KeptDays, val plannedDays: PlannedDays) {
    companion object {
        /** [minutes] are the active minutes per local day; a missing day is 0. */
        fun of(minutes: Map<LocalDate, Int>, goal: Goal, today: LocalDate): WeekStrip {
            val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val week = daysBetween(monday, monday.plusDays(6)).map { date ->
                val active = goal.isActive(date)
                val state = dayState(date, minutes[date] ?: 0, goal, today)
                active to WeekDay(date, state, isToday = date == today)
            }.toList()
            val (active, days) = week.unzip()
            return WeekStrip(
                days,
                KeptDays(days.count { it.state == WeekDayState.Kept }),
                PlannedDays(active.count { it }),
            )
        }

        /** The state of one local day, shared with [PeriodDays]. */
        internal fun dayState(date: LocalDate, minutes: Int, goal: Goal, today: LocalDate): WeekDayState {
            val met = goal.isActive(date) && goal.minutes > 0 && minutes >= goal.minutes
            return when {
                date.isAfter(today) -> WeekDayState.Upcoming
                met -> WeekDayState.Kept
                date == today -> WeekDayState.Today
                goal.isActive(date) -> WeekDayState.Missed
                else -> WeekDayState.Rest
            }
        }
    }
}
