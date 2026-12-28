package com.eno33.foulee.usecase

import com.eno33.foulee.domain.ActiveMinutes
import com.eno33.foulee.domain.Goal
import com.eno33.foulee.domain.Streak
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

sealed interface TodayResult {
    data class Ready(val minutes: Int, val goal: Goal, val streak: Streak) : TodayResult

    data object Unavailable : TodayResult

    data object NotAllowed : TodayResult

    data object Failed : TodayResult
}

/** Today's active minutes and the streak, from the sessions the phone lets the app read. */
class TodayAndStreak(private val sessions: SessionSource, private val history: HistoryLimit) {
    suspend fun of(goal: Goal, today: LocalDate, zone: ZoneId): TodayResult =
        when (val access = history.access()) {
            HistoryAccess.Whole -> read(goal, today, zone, readableFrom = null)
            is HistoryAccess.Since -> read(goal, today, zone, firstReadableDay(access.cutoff, today, zone))
            HistoryAccess.NotAllowed -> TodayResult.NotAllowed
            HistoryAccess.Unavailable -> TodayResult.Unavailable
            HistoryAccess.Failed -> TodayResult.Failed
        }

    /** Always the same window, limited or not, so the record matches iOS. [readableFrom] only hides days. */
    private suspend fun read(goal: Goal, today: LocalDate, zone: ZoneId, readableFrom: LocalDate?): TodayResult {
        val window = DayRange(today.minusDays(WINDOW_DAYS - 1), today)
        return when (val read = sessions.sessions(window, zone)) {
            is SessionRead.Read -> {
                val days = ActiveMinutes.daily(read.sessions, window.first, today, zone)
                    .mapValues { (day, minutes) -> if (readableFrom != null && day < readableFrom) 0 else minutes }
                TodayResult.Ready(
                    minutes = days[today] ?: 0,
                    goal = goal,
                    streak = Streak.of(days, goal, today, readableFrom),
                )
            }
            SessionRead.Unavailable -> TodayResult.Unavailable
            SessionRead.NotAllowed -> TodayResult.NotAllowed
            SessionRead.Failed -> TodayResult.Failed
        }
    }

    /** First local day that starts at or after [cutoff]; a partly hidden day is unreadable. Never after [today]. */
    private fun firstReadableDay(cutoff: Instant, today: LocalDate, zone: ZoneId): LocalDate {
        val day = cutoff.atZone(zone).toLocalDate()
        val first = if (day.atStartOfDay(zone).toInstant() >= cutoff) day else day.plusDays(1)
        return minOf(first, today)
    }

    private companion object {
        /** As iOS `StreakCalculator.historyWindowDays`: 12 x 31 + 7. */
        const val WINDOW_DAYS = 379L
    }
}
