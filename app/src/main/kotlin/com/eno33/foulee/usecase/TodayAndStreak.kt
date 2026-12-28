package com.eno33.foulee.usecase

import com.eno33.foulee.domain.ActiveMinutes
import com.eno33.foulee.domain.Goal
import com.eno33.foulee.domain.Streak
import java.time.LocalDate
import java.time.ZoneId

sealed interface TodayResult {
    data class Ready(val minutes: Int, val goal: Goal, val streak: Streak) : TodayResult

    data object Unavailable : TodayResult

    data object NotAllowed : TodayResult

    data object Failed : TodayResult
}

/** Today's active minutes and the streak, from the sessions the phone lets the app read. */
class TodayAndStreak(private val sessions: SessionSource) {
    /** [readableFrom] is the first fully readable day: earlier days are partial and stay out of the streak. */
    suspend fun of(goal: Goal, today: LocalDate, zone: ZoneId, readableFrom: LocalDate): TodayResult =
        when (val read = sessions.sessions(DayRange(readableFrom, today), zone)) {
            is SessionRead.Read -> {
                val history = ActiveMinutes.daily(read.sessions, readableFrom, today, zone)
                TodayResult.Ready(
                    minutes = history.getValue(today),
                    goal = goal,
                    streak = Streak.of(history, goal, today, readableFrom),
                )
            }
            SessionRead.Unavailable -> TodayResult.Unavailable
            SessionRead.NotAllowed -> TodayResult.NotAllowed
            SessionRead.Failed -> TodayResult.Failed
        }
}
