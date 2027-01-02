package com.eno33.foulee.domain

import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

enum class PeriodKind { Week, Month }

/**
 * A week (Monday first, as [WeekStrip]) or a month the summary looks back on, [first]..[last]
 * included, in local days. A period in progress ends today.
 * A month period assumes [first] is the 1st ([comparedWith] reads its length from `last.dayOfMonth`).
 *
 * Same rules as the iOS `RecapPeriod`, except [oldest] (iOS `earliest`): it also takes the first readable
 * day and cuts the page at today.
 */
data class RecapPeriod(val kind: PeriodKind, val first: LocalDate, val last: LocalDate) {
    fun isInProgress(today: LocalDate): Boolean = today in first..last

    /** The whole week or month before this one. */
    fun earlier(): RecapPeriod = containing(kind, first.minusDays(1))

    /** The page after this one, cut at [today] when it holds today; null when this one is in progress. */
    fun later(today: LocalDate): RecapPeriod? {
        if (isInProgress(today)) return null
        val next = containing(kind, last.plusDays(1))
        return when {
            next.first.isAfter(today) -> null
            next.isInProgress(today) -> current(kind, today)
            else -> next
        }
    }

    /**
     * What this period is compared with: the whole previous one, or the same number of days for a
     * period in progress (a month is cut at its last day when the previous one is shorter).
     */
    fun comparedWith(): RecapPeriod = when (kind) {
        PeriodKind.Week -> RecapPeriod(kind, first.minusDays(7), last.minusDays(7))
        PeriodKind.Month -> {
            val before = earlier()
            if (last == containing(kind, first).last) {
                before
            } else {
                RecapPeriod(kind, before.first, minOf(before.first.plusDays(last.dayOfMonth - 1L), before.last))
            }
        }
    }

    companion object {
        /** How far back the summary pages: this month and the eleven before it. */
        const val HISTORY_MONTHS = 12

        /** Monday (or the 1st) through [today]. */
        fun current(kind: PeriodKind, today: LocalDate): RecapPeriod =
            RecapPeriod(kind, containing(kind, today).first, today)

        /** The week holding [date], or the week in progress when it is not over at [today]: a page never reaches past today. */
        fun weekFrom(date: LocalDate, today: LocalDate): RecapPeriod {
            val page = containing(PeriodKind.Week, date)
            return if (page.last < today) page else current(PeriodKind.Week, today)
        }

        /** The 1st of the month 11 months back: where the twelve months of history begin. */
        fun historyStart(today: LocalDate): LocalDate = today.withDayOfMonth(1).minusMonths(HISTORY_MONTHS - 1L)

        /** The oldest page: the one holding the later of the 1st of the month 11 months back and [readableFrom]. */
        fun oldest(kind: PeriodKind, today: LocalDate, readableFrom: LocalDate?): RecapPeriod {
            val limit = historyStart(today)
            val from = minOf(maxOf(readableFrom ?: limit, limit), today)
            val page = containing(kind, from)
            return if (page.isInProgress(today)) current(kind, today) else page
        }

        private fun containing(kind: PeriodKind, date: LocalDate): RecapPeriod = when (kind) {
            PeriodKind.Week -> {
                val monday = date.mondayOfWeek()
                RecapPeriod(kind, monday, monday.plusDays(6))
            }
            PeriodKind.Month -> RecapPeriod(kind, date.withDayOfMonth(1), date.with(TemporalAdjusters.lastDayOfMonth()))
        }
    }
}
