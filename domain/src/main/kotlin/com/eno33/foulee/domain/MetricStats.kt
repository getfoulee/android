package com.eno33.foulee.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

enum class StatsRange { Day, Week, Month, Year }

/** One bar of the chart: the day starting at [start], or the month starting there for [StatsRange.Year]. */
data class StatsBar(val start: LocalDate, val value: Int)

data class StatsSummary(val total: Int, val averagePerDay: Int, val best: StatsBar?)

/**
 * Figures of the per-metric statistics screen, from a series of daily values.
 *
 * Same rules as the iOS `MetricStatsStore`. [StatsRange.Day] is read by the hour, which a daily series
 * cannot hold: it has no period and no bars, its total is today's value, its average is 0 and it has no best.
 */
object MetricStats {
    /** Monday, the 1st or 1 January through [today], as the home and the summary; null for [StatsRange.Day]. */
    fun period(range: StatsRange, today: LocalDate): ClosedRange<LocalDate>? = when (range) {
        StatsRange.Day -> null
        StatsRange.Week -> today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))..today
        StatsRange.Month -> today.withDayOfMonth(1)..today
        StatsRange.Year -> today.withDayOfYear(1)..today
    }

    /** One bar per day of the period, the empty ones included; one per month from January for the year. */
    fun bars(range: StatsRange, daily: Map<LocalDate, Int>, today: LocalDate): List<StatsBar> {
        val period = period(range, today) ?: return emptyList()
        if (range == StatsRange.Year) {
            return (1..today.monthValue).map { month ->
                val start = today.withDayOfYear(1).withMonth(month)
                StatsBar(start, daily.filterKeys { it.month == start.month && it in period }.values.sum())
            }
        }
        return days(period).map { StatsBar(it, daily[it] ?: 0) }
    }

    /** The average divides by the days elapsed since the period began, today and the empty days included. */
    fun summary(range: StatsRange, daily: Map<LocalDate, Int>, today: LocalDate): StatsSummary {
        val period = period(range, today) ?: return StatsSummary(daily[today] ?: 0, 0, null)
        val total = days(period).sumOf { daily[it] ?: 0 }
        val elapsed = ChronoUnit.DAYS.between(period.start, today) + 1
        val best = bars(range, daily, today).maxByOrNull { it.value }?.takeIf { it.value > 0 }
        return StatsSummary(total, (total.toDouble() / elapsed).roundToInt(), best)
    }

    private fun days(period: ClosedRange<LocalDate>): List<LocalDate> =
        generateSequence(period.start) { it.plusDays(1) }.takeWhile { it <= period.endInclusive }.toList()
}
