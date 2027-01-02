package com.eno33.foulee.domain

import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.roundToInt

/** The share of [day]s lived in the year whose goal was met, 0..100. [isPlanned]: one of the chosen days. */
data class WeekdayRate(val day: DayOfWeek, val percent: Int, val isPlanned: Boolean)

/**
 * The figures under the streak: the last 12 months, as the iOS `StreakSummary`.
 *
 * Today counts as it stands: a planned today not yet met is a missed day in the rate, as on iOS.
 * There is no pause on Android, so every unmet planned day is missed.
 */
data class StreakYear(
    /** Planned days whose goal was met. */
    val goalsKept: Int,
    /** Every day, rest days included. */
    val minutes: Int,
    /** [goalsKept] over the planned days, 0..100. */
    val percent: Int,
    /** Monday to Sunday. */
    val weekdays: List<WeekdayRate>,
    /** The planned weekday with the best rate above zero, the first one in a tie (iOS `max`); else null. */
    val mostRegular: WeekdayRate?,
) {
    companion object {
        /**
         * The year is the 1st of the month 11 months back through [today], cut at [readableFrom]:
         * days before it are never counted as missed.
         */
        fun of(minutesByDay: Map<LocalDate, Int>, goal: Goal, today: LocalDate, readableFrom: LocalDate?): StreakYear {
            val yearStart = RecapPeriod.historyStart(today)
            val start = if (readableFrom != null) maxOf(yearStart, readableFrom) else yearStart
            val days = daysBetween(start, today).toList()
            val planned = days.filter(goal::isActive)
            fun met(day: LocalDate) = minutesByDay.meets(goal, day)
            val kept = planned.count(::met)
            val weekdays = DayOfWeek.entries.map { weekday ->
                val those = planned.filter { it.dayOfWeek == weekday }
                WeekdayRate(weekday, percent(those.count(::met), those.size), weekday in goal.activeDays)
            }
            return StreakYear(
                goalsKept = kept,
                minutes = days.sumOf { minutesByDay[it] ?: 0 },
                percent = percent(kept, planned.size),
                weekdays = weekdays,
                mostRegular = weekdays.filter { it.percent > 0 }.maxByOrNull { it.percent },
            )
        }

        /** Divide, then multiply, in doubles, as iOS: 23 of 40 is 57.49999999999999, so 57. */
        private fun percent(met: Int, of: Int): Int = if (of == 0) 0 else (met.toDouble() / of * 100).roundToInt()
    }
}
