package com.eno33.foulee.domain

import java.time.LocalDate

/** How one day of a summary period reads. [Unknown] is a day before the first readable one, never missed. */
enum class PeriodDayState { Kept, Today, Missed, Rest, Upcoming, Unknown }

/** [minutes] is null when the day is [PeriodDayState.Unknown] or [PeriodDayState.Upcoming]. */
data class PeriodDay(val date: LocalDate, val minutes: Int?, val state: PeriodDayState)

/**
 * The days of a [RecapPeriod]. Same rules as the iOS `Recap` (`goalDaysMet`, `goalDaysPlanned`, `bestDay`),
 * with the day states of [WeekStrip].
 */
data class PeriodDays(
    val days: List<PeriodDay>,
    /** Readable days only. */
    val minutes: Int,
    val kept: KeptDays,
    /** Readable days the goal plans, up to today: today counts, kept or not, as iOS `goalDaysPlanned`. */
    val planned: PlannedDays,
    /** The day with the most minutes, the earliest on a tie; null without any minute. */
    val bestDay: PeriodDay?,
) {
    companion object {
        fun of(
            period: RecapPeriod,
            minutesByDay: Map<LocalDate, Int>,
            goal: Goal,
            today: LocalDate,
            readableFrom: LocalDate?,
        ): PeriodDays {
            val days = daysBetween(period.first, period.last).map { date ->
                when {
                    readableFrom != null && date < readableFrom -> PeriodDay(date, null, PeriodDayState.Unknown)
                    date > today -> PeriodDay(date, null, PeriodDayState.Upcoming)
                    else -> {
                        val minutes = minutesByDay[date] ?: 0
                        val state = when (WeekStrip.dayState(date, minutes, goal, today)) {
                            WeekDayState.Kept -> PeriodDayState.Kept
                            WeekDayState.Today -> PeriodDayState.Today
                            WeekDayState.Missed -> PeriodDayState.Missed
                            WeekDayState.Rest -> PeriodDayState.Rest
                            WeekDayState.Upcoming -> PeriodDayState.Upcoming
                        }
                        PeriodDay(date, minutes, state)
                    }
                }
            }.toList()
            val lived = days.filter { it.minutes != null }
            return PeriodDays(
                days = days,
                minutes = days.mapNotNull { it.minutes }.sum(),
                kept = KeptDays(days.count { it.state == PeriodDayState.Kept }),
                planned = PlannedDays(lived.count { goal.isActive(it.date) }),
                bestDay = lived.filter { (it.minutes ?: 0) > 0 }.maxByOrNull { it.minutes ?: 0 },
            )
        }
    }
}
