package com.eno33.foulee.usecase

import com.eno33.foulee.domain.ActiveMinutes
import com.eno33.foulee.domain.Goal
import com.eno33.foulee.domain.OutingRows
import com.eno33.foulee.domain.PeriodDays
import com.eno33.foulee.domain.RecapPeriod
import com.eno33.foulee.domain.Session
import com.eno33.foulee.domain.Streak
import java.time.LocalDate
import java.time.ZoneId

sealed interface RecapResult {
    /** [readableFrom]: first readable day, null with the whole history. */
    data class Ready(
        val period: RecapPeriod,
        val streak: Streak,
        val days: PeriodDays,
        /** Outing rows that start in the period, newest first. */
        val rows: List<Session>,
        val canGoEarlier: Boolean,
        val canGoLater: Boolean,
        val readableFrom: LocalDate?,
        val canAskWhole: Boolean,
    ) : RecapResult

    data object Unavailable : RecapResult

    data object NotAllowed : RecapResult

    data object Failed : RecapResult
}

/** One page of the summary: the streak of the home, the days and the outing rows of a period, and where paging may go. */
class RecapPage(private val sessions: SessionSource, private val history: HistoryLimit) {
    suspend fun of(period: RecapPeriod, goal: Goal, today: LocalDate, zone: ZoneId): RecapResult =
        when (val access = history.access()) {
            HistoryAccess.Whole -> read(period, goal, today, zone, readableFrom = null, canAskWhole = false)
            is HistoryAccess.Since -> read(
                period, goal, today, zone, HistoryWindow.firstReadableDay(access.cutoff, today, zone), access.canAskWhole,
            )
            HistoryAccess.NotAllowed -> RecapResult.NotAllowed
            HistoryAccess.Unavailable -> RecapResult.Unavailable
            HistoryAccess.Failed -> RecapResult.Failed
        }

    private suspend fun read(
        asked: RecapPeriod,
        goal: Goal,
        today: LocalDate,
        zone: ZoneId,
        readableFrom: LocalDate?,
        canAskWhole: Boolean,
    ): RecapResult {
        val window = HistoryWindow.of(today)
        return when (val read = sessions.sessions(window, zone)) {
            is SessionRead.Read -> {
                val oldest = RecapPeriod.oldest(asked.kind, today, readableFrom)
                val period = if (asked.first < oldest.first) oldest else asked
                val first = maxOf(window.first, readableFrom ?: window.first)
                val daily = ActiveMinutes.daily(read.sessions, first, today, zone)
                val from = maxOf(period.first, readableFrom ?: period.first).atStartOfDay(zone).toInstant()
                val until = period.last.plusDays(1).atStartOfDay(zone).toInstant()
                RecapResult.Ready(
                    period = period,
                    streak = Streak.of(daily, goal, today, readableFrom),
                    days = PeriodDays.of(period, daily, goal, today, readableFrom),
                    rows = OutingRows.of(read.sessions).filter { it.start >= from && it.start < until },
                    canGoEarlier = period.first > oldest.first,
                    canGoLater = period.later(today) != null,
                    readableFrom = readableFrom,
                    canAskWhole = canAskWhole && first > window.first,
                )
            }
            SessionRead.Unavailable -> RecapResult.Unavailable
            SessionRead.NotAllowed -> RecapResult.NotAllowed
            SessionRead.Failed -> RecapResult.Failed
        }
    }
}
