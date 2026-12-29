package com.eno33.foulee.usecase

import com.eno33.foulee.domain.ActiveMinutes
import com.eno33.foulee.domain.Goal
import com.eno33.foulee.domain.Session
import com.eno33.foulee.domain.Sport
import com.eno33.foulee.domain.Streak
import com.eno33.foulee.domain.WeekStrip
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

/**
 * The latest session read, by start. Null when none starts in the readable days, so a `Ready` day can still have none
 * (a session crossing midnight into the first readable day, or several short sessions that only add up to a minute).
 * A session that rounds to 0 minutes is not an outing (ADR 0002: it gave no minute).
 * [activeMinutes] rounds the active duration to the nearest minute, as iOS `LastOutingCard.minutes`.
 */
data class LastOuting(val sport: Sport?, val start: Instant, val activeMinutes: Int)

sealed interface TodayResult {
    /** [readableFrom]: first readable day, null with the whole history. */
    data class Ready(
        val minutes: Int,
        val goal: Goal,
        val streak: Streak,
        val readableFrom: LocalDate?,
        val canAskWhole: Boolean,
        val week: WeekStrip,
        val lastOuting: LastOuting?,
    ) : TodayResult

    /** No minutes on any day actually read; [since] = maxOf(window.first, readableFrom). Older days may hold sessions the app cannot see. */
    data class NothingRecorded(val goal: Goal, val since: LocalDate, val canAskWhole: Boolean, val week: WeekStrip) : TodayResult

    data object Unavailable : TodayResult

    data object NotAllowed : TodayResult

    data object Failed : TodayResult
}

/**
 * Today's active minutes, the streak and the week strip, from the sessions the phone lets the app read.
 *
 * The strip is built from the same daily minutes as the streak. A day of the week before `readableFrom` has
 * no entry there, so it is drawn as no minutes (`Missed` or `Rest`), as the streak counts it. In practice this
 * never happens inside the current week: `HealthConnectHistoryLimit.WINDOW` is 30 days (`30 * 24` hours), so
 * `readableFrom` is about 29 days back, and a week starts at most 6 days back.
 */
class TodayAndStreak(private val sessions: SessionSource, private val history: HistoryLimit) {
    suspend fun of(goal: Goal, today: LocalDate, zone: ZoneId): TodayResult =
        when (val access = history.access()) {
            HistoryAccess.Whole -> read(goal, today, zone, readableFrom = null, canAskWhole = false)
            is HistoryAccess.Since -> read(goal, today, zone, firstReadableDay(access.cutoff, today, zone), access.canAskWhole)
            HistoryAccess.NotAllowed -> TodayResult.NotAllowed
            HistoryAccess.Unavailable -> TodayResult.Unavailable
            HistoryAccess.Failed -> TodayResult.Failed
        }

    /** Always the same window, limited or not, so the record matches iOS. Days before [readableFrom] are not counted. */
    private suspend fun read(goal: Goal, today: LocalDate, zone: ZoneId, readableFrom: LocalDate?, canAskWhole: Boolean): TodayResult {
        val window = DayRange(today.minusDays(WINDOW_DAYS - 1), today)
        return when (val read = sessions.sessions(window, zone)) {
            is SessionRead.Read -> {
                val first = maxOf(window.first, readableFrom ?: window.first)
                val days = ActiveMinutes.daily(read.sessions, first, today, zone)
                val week = WeekStrip.of(days, goal, today)
                if (days.values.all { it == 0 }) {
                    TodayResult.NothingRecorded(goal, since = first, canAskWhole = canAskWhole && first > window.first, week = week)
                } else {
                    TodayResult.Ready(
                        minutes = days[today] ?: 0,
                        goal = goal,
                        streak = Streak.of(days, goal, today, readableFrom),
                        readableFrom = readableFrom,
                        canAskWhole = canAskWhole && first > window.first,
                        week = week,
                        lastOuting = lastOuting(read.sessions, first, zone),
                    )
                }
            }
            SessionRead.Unavailable -> TodayResult.Unavailable
            SessionRead.NotAllowed -> TodayResult.NotAllowed
            SessionRead.Failed -> TodayResult.Failed
        }
    }

    private fun lastOuting(sessions: List<Session>, first: LocalDate, zone: ZoneId): LastOuting? {
        val from = first.atStartOfDay(zone).toInstant()
        return sessions
            .filter { it.start >= from && roundedMinutes(it) > 0 }
            .maxWithOrNull(compareBy<Session> { it.start }.thenBy { it.active })
            ?.let { LastOuting(it.sport, it.start, roundedMinutes(it)) }
    }

    private fun roundedMinutes(session: Session): Int = (session.active.toSeconds() / 60.0).roundToInt()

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
