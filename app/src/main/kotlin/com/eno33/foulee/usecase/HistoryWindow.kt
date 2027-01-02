package com.eno33.foulee.usecase

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** The days the home and the summary read, and the first of them the phone lets the app see. */
internal object HistoryWindow {
    /** As iOS `StreakCalculator.historyWindowDays`: 12 x 31 + 7. */
    private const val DAYS = 379L

    /** Always the same window, limited or not, so the record matches iOS. */
    fun of(today: LocalDate): DayRange = DayRange(today.minusDays(DAYS - 1), today)

    /** First local day that starts at or after [cutoff]; a partly hidden day is unreadable. Never after [today]. */
    fun firstReadableDay(cutoff: Instant, today: LocalDate, zone: ZoneId): LocalDate {
        val day = cutoff.atZone(zone).toLocalDate()
        val first = if (day.atStartOfDay(zone).toInstant() >= cutoff) day else day.plusDays(1)
        return minOf(first, today)
    }
}
