package com.eno33.foulee.usecase

import com.eno33.foulee.domain.Goal
import com.eno33.foulee.domain.Session
import com.eno33.foulee.domain.Sport
import com.eno33.foulee.domain.Streak
import com.eno33.foulee.domain.WeekDayState
import com.eno33.foulee.domain.WeekStrip
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TodayAndStreakTest {
    private val paris = ZoneId.of("Europe/Paris")
    private val today = LocalDate.of(2026, 12, 28)
    private val readableFrom = today.minusDays(3)
    private val everyDay = Goal(minutes = 20, chosenDays = emptySet())
    private val window = DayRange(today.minusDays(378), today)
    private val windowStart = window.first
    private val noWeek = WeekStrip.of(emptyMap(), everyDay, today)
    private val newYork = ZoneId.of("America/New_York")

    private class FakeSource(var read: SessionRead) : SessionSource {
        val asked = mutableListOf<Pair<DayRange, ZoneId>>()

        override suspend fun sessions(days: DayRange, zone: ZoneId): SessionRead {
            asked += days to zone
            return read
        }
    }

    private class FakeLimit(val access: HistoryAccess) : HistoryLimit {
        override suspend fun access(): HistoryAccess = access
    }

    private fun midnight(day: LocalDate, zone: ZoneId = paris): Instant = day.atStartOfDay(zone).toInstant()

    private fun limited(cutoff: Instant, canAskWhole: Boolean = false) = HistoryAccess.Since(cutoff, canAskWhole)

    private val since = limited(midnight(readableFrom))

    private fun session(day: LocalDate, hour: Int, minutes: Long, zone: ZoneId = paris) =
        Session(day.atTime(hour, 0).atZone(zone).toInstant(), Duration.ofMinutes(minutes))

    private fun daysUpTo(last: LocalDate, count: Long) = (0 until count).map { session(last.minusDays(it), 7, 30) }

    private fun run(
        source: SessionSource,
        access: HistoryAccess = since,
        goal: Goal = everyDay,
        day: LocalDate = today,
        zone: ZoneId = paris,
    ): TodayResult {
        var result: TodayResult? = null
        suspend { TodayAndStreak(source, FakeLimit(access)).of(goal, day, zone) }
            .startCoroutine(Continuation(EmptyCoroutineContext) { result = it.getOrThrow() })
        return checkNotNull(result)
    }

    private fun ready(
        sessions: List<Session>,
        source: FakeSource = FakeSource(SessionRead.Read(sessions)),
        access: HistoryAccess = since,
        day: LocalDate = today,
    ) = run(source, access, day = day) as TodayResult.Ready

    @Test
    fun `reads the window once and returns today's minutes, goal and streak`() {
        val sessions = listOf(session(today, 7, 25), session(today.minusDays(1), 7, 30), session(today.minusDays(2), 7, 10))
        val source = FakeSource(SessionRead.Read(sessions))
        val result = ready(sessions, source)
        assertEquals(listOf(window to paris), source.asked)
        assertEquals(25, result.minutes)
        assertEquals(everyDay, result.goal)
        assertEquals(Streak(current = 2, best = 2, isAtLeast = false), result.streak)
    }

    @Test
    fun `a session before the first readable day does not enter the streak`() {
        val base = daysUpTo(today, 4)
        val withHidden = base + session(readableFrom.minusDays(1), 22, 60)
        assertEquals(ready(base), ready(withHidden))
        assertEquals(4, ready(withHidden).streak.best)
    }

    @Test
    fun `a cutoff at midnight makes that day readable`() {
        val streak = ready(daysUpTo(today, 6), access = since).streak
        assertEquals(Streak(current = 4, best = 4, isAtLeast = true), streak)
    }

    @Test
    fun `a cutoff one second after midnight hides that day`() {
        val cutoff = midnight(readableFrom).plusSeconds(1)
        val streak = ready(daysUpTo(today, 6), access = limited(cutoff)).streak
        assertEquals(Streak(current = 3, best = 3, isAtLeast = true), streak)
    }

    @Test
    fun `a broken streak is not at least`() {
        assertFalse(ready(listOf(session(today, 7, 30))).streak.isAtLeast)
    }

    @Test
    fun `a cutoff later today makes today the first readable day`() {
        val cutoff = today.atTime(15, 0).atZone(paris).toInstant()
        val sessions = listOf(session(today, 16, 30))
        assertEquals(Streak(current = 1, best = 1, isAtLeast = true), ready(sessions, access = limited(cutoff)).streak)
    }

    @Test
    fun `a cutoff in the future reads the window and gives an empty streak`() {
        val cutoff = midnight(today.plusDays(5))
        val source = FakeSource(SessionRead.Read(daysUpTo(today, 3).filter { it.start >= cutoff }))
        assertEquals(TodayResult.NothingRecorded(everyDay, today, canAskWhole = false, week = noWeek), run(source, limited(cutoff)))
        assertEquals(listOf(window to paris), source.asked)
    }

    @Test
    fun `the streak counts no day before the first readable day`() {
        val result = run(FakeSource(SessionRead.Read(listOf(session(today, 7, 1)))), goal = Goal(minutes = 0, chosenDays = emptySet())) as TodayResult.Ready
        assertEquals(Streak(current = 4, best = 4, isAtLeast = true), result.streak)
    }

    @Test
    fun `the first readable day uses the zone of the user`() {
        // New York midnight is 06:00 in Paris: read with the Paris zone, that day would look partly hidden.
        val cutoff = midnight(readableFrom, newYork)
        val sessions = (0L..6L).map { session(today.minusDays(it), 7, 30, newYork) }.filter { it.start >= cutoff }
        val result = run(FakeSource(SessionRead.Read(sessions)), limited(cutoff), zone = newYork) as TodayResult.Ready
        assertEquals(Streak(current = 4, best = 4, isAtLeast = true), result.streak)
    }

    @Test
    fun `the day rule holds across the spring DST change`() {
        val change = LocalDate.of(2026, 3, 29) // 23 h long in Paris
        val after = change.plusDays(3)
        val sessions = daysUpTo(after, 6)
        fun current(cutoff: Instant) = ready(sessions, access = limited(cutoff), day = after).streak.current
        assertEquals(4, current(midnight(change)))
        assertEquals(3, current(midnight(change).plusSeconds(1)))
        // The change day lasts 23 h: the next midnight is 23 h later, and 24 h later is already 01:00 of that day.
        assertEquals(3, current(midnight(change).plus(Duration.ofHours(23))))
        assertEquals(2, current(midnight(change).plus(Duration.ofHours(24))))
        // Midnight of the change day minus one second is still the day before.
        assertEquals(4, current(midnight(change).minusSeconds(1)))
    }

    @Test
    fun `whole history reads the 379 day window and is never at least`() {
        val source = FakeSource(SessionRead.Read(daysUpTo(today, 379)))
        val result = run(source, HistoryAccess.Whole) as TodayResult.Ready
        assertEquals(listOf(DayRange(today.minusDays(378), today) to paris), source.asked)
        assertEquals(Streak(current = 379, best = 379, isAtLeast = false), result.streak)
    }

    @Test
    fun `a cutoff older than the window is kept and the streak is capped by the window`() {
        val old = limited(midnight(windowStart.minusDays(40)))
        val result = ready(daysUpTo(today, 379), access = old)
        assertEquals(Streak(current = 379, best = 379, isAtLeast = false), result.streak)
    }

    @Test
    fun `not allowed, unavailable and failed history never read sessions`() {
        mapOf(
            HistoryAccess.NotAllowed to TodayResult.NotAllowed,
            HistoryAccess.Unavailable to TodayResult.Unavailable,
            HistoryAccess.Failed to TodayResult.Failed,
        ).forEach { (access, expected) ->
            val source = FakeSource(SessionRead.Read(emptyList()))
            assertEquals(expected, run(source, access))
            assertTrue(source.asked.isEmpty())
        }
    }

    @Test
    fun `a session read that is unavailable, not allowed or failed keeps its mapping`() {
        listOf(HistoryAccess.Whole, since).forEach { access ->
            assertEquals(TodayResult.Unavailable, run(FakeSource(SessionRead.Unavailable), access))
            assertEquals(TodayResult.NotAllowed, run(FakeSource(SessionRead.NotAllowed), access))
            assertEquals(TodayResult.Failed, run(FakeSource(SessionRead.Failed), access))
        }
    }

    @Test
    fun `keeps no state between calls`() {
        val utc = ZoneId.of("UTC")
        val source = FakeSource(SessionRead.Read(listOf(session(today, 23, 40, utc))))
        val useCase = TodayAndStreak(source, FakeLimit(HistoryAccess.Whole))
        val results = mutableListOf<TodayResult>()
        suspend {
            results += useCase.of(everyDay, today, utc)
            results += useCase.of(everyDay, today, paris)
            results += useCase.of(everyDay, today.plusDays(1), paris)
        }.startCoroutine(Continuation(EmptyCoroutineContext) { it.getOrThrow() })
        assertEquals(
            listOf(window to utc, window to paris, DayRange(windowStart.plusDays(1), today.plusDays(1)) to paris),
            source.asked,
        )
        // 23:40 UTC is 00:40 the next day in Paris: nothing on Paris today.
        assertEquals(
            listOf(40, null, 40),
            results.map { (it as? TodayResult.Ready)?.minutes },
        )
    }

    @Test
    fun `a session on an earlier day gives zero minutes and no streak`() {
        val result = ready(listOf(session(today.minusDays(2), 7, 5)))
        assertEquals(0, result.minutes)
        assertEquals(0, result.streak.current)
    }

    @Test
    fun `rest day goal is passed through`() {
        val goal = Goal(20, setOf(DayOfWeek.MONDAY))
        val result = run(FakeSource(SessionRead.Read(listOf(session(today, 7, 5)))), goal = goal) as TodayResult.Ready
        assertEquals(goal, result.goal)
    }

    private fun nothing(access: HistoryAccess = since, sessions: List<Session> = emptyList()) =
        run(FakeSource(SessionRead.Read(sessions)), access)

    @Test
    fun `whole history has no readable-from day`() {
        assertEquals(null, ready(daysUpTo(today, 3), access = HistoryAccess.Whole).readableFrom)
    }

    @Test
    fun `a cutoff at midnight gives that day as readable-from`() {
        assertEquals(readableFrom, ready(daysUpTo(today, 3)).readableFrom)
    }

    @Test
    fun `a future cutoff gives today and nothing recorded without session`() {
        val access = limited(midnight(today.plusDays(5)))
        assertEquals(today, ready(daysUpTo(today, 1), access = access).readableFrom)
        assertEquals(TodayResult.NothingRecorded(everyDay, today, canAskWhole = false, week = noWeek), nothing(access))
    }

    @Test
    fun `a cutoff 30 days before a grant made today gives about today minus 29`() {
        val access = limited(today.atTime(12, 0).atZone(paris).toInstant().minus(Duration.ofHours(30 * 24)))
        assertEquals(today.minusDays(29), ready(daysUpTo(today, 3), access = access).readableFrom)
    }

    @Test
    fun `nothing recorded starts at the window with whole history`() {
        assertEquals(TodayResult.NothingRecorded(everyDay, windowStart, canAskWhole = false, week = noWeek), nothing(HistoryAccess.Whole))
    }

    @Test
    fun `nothing recorded starts at the first readable day with a recent cutoff`() {
        assertEquals(TodayResult.NothingRecorded(everyDay, readableFrom, canAskWhole = false, week = noWeek), nothing())
    }

    @Test
    fun `nothing recorded never starts before the window with an old cutoff`() {
        val access = limited(midnight(today.minusDays(400)))
        assertEquals(TodayResult.NothingRecorded(everyDay, windowStart, canAskWhole = false, week = noWeek), nothing(access))
    }

    @Test
    fun `sessions only on hidden days give nothing recorded`() {
        val hidden = listOf(session(readableFrom.minusDays(1), 7, 30))
        assertEquals(TodayResult.NothingRecorded(everyDay, readableFrom, canAskWhole = false, week = noWeek), nothing(sessions = hidden))
    }

    @Test
    fun `a session of zero minutes gives nothing recorded`() {
        assertEquals(TodayResult.NothingRecorded(everyDay, readableFrom, canAskWhole = false, week = noWeek), nothing(sessions = listOf(session(today, 7, 0))))
    }

    @Test
    fun `a short session ten days ago is ready with zero minutes`() {
        val result = nothing(HistoryAccess.Whole, listOf(session(today.minusDays(10), 7, 5)))
        assertEquals(0, (result as TodayResult.Ready).minutes)
    }

    @Test
    fun `ready can ask the whole history only when the access says so`() {
        val sessions = daysUpTo(today, 3)
        assertEquals(true, ready(sessions, access = limited(midnight(readableFrom), canAskWhole = true)).canAskWhole)
        assertEquals(false, ready(sessions, access = since).canAskWhole)
        assertEquals(false, ready(sessions, access = HistoryAccess.Whole).canAskWhole)
    }

    @Test
    fun `ready cannot ask when the first readable day is the window start`() {
        val sessions = daysUpTo(today, 379)
        assertEquals(false, ready(sessions, access = limited(midnight(windowStart), canAskWhole = true)).canAskWhole)
        assertEquals(true, ready(sessions, access = limited(midnight(windowStart.plusDays(1)), canAskWhole = true)).canAskWhole)
    }

    @Test
    fun `nothing recorded can ask the whole history when the access says so`() {
        val result = nothing(limited(midnight(readableFrom), canAskWhole = true))
        assertEquals(TodayResult.NothingRecorded(everyDay, readableFrom, canAskWhole = true, week = noWeek), result)
    }

    @Test
    fun `nothing recorded cannot ask when the readable day is the window start or older`() {
        val onStart = nothing(limited(midnight(windowStart), canAskWhole = true))
        assertEquals(TodayResult.NothingRecorded(everyDay, windowStart, canAskWhole = false, week = noWeek), onStart)
        val older = nothing(limited(midnight(windowStart.minusDays(20)), canAskWhole = true))
        assertEquals(TodayResult.NothingRecorded(everyDay, windowStart, canAskWhole = false, week = noWeek), older)
    }

    @Test
    fun `nothing recorded can still ask when the readable day is the day after the window start`() {
        val result = nothing(limited(midnight(windowStart.plusDays(1)), canAskWhole = true))
        assertEquals(TodayResult.NothingRecorded(everyDay, windowStart.plusDays(1), canAskWhole = true, week = noWeek), result)
    }

    @Test
    fun `ready carries the week with kept day, today and counts`() {
        val tuesday = today.plusDays(1)
        val weekdays = setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)
        val source = FakeSource(SessionRead.Read(listOf(session(today, 7, 34), session(tuesday, 7, 18))))
        val result = run(source, HistoryAccess.Whole, Goal(30, weekdays), tuesday) as TodayResult.Ready
        assertEquals(WeekDayState.Kept, result.week.days[0].state)
        assertEquals(WeekDayState.Today, result.week.days[1].state)
        assertEquals(1, result.week.keptDays)
        assertEquals(5, result.week.plannedDays)
    }

    @Test
    fun `nothing recorded has a week without kept day and today is today`() {
        val result = run(FakeSource(SessionRead.Read(emptyList())), HistoryAccess.Whole) as TodayResult.NothingRecorded
        assertEquals(0, result.week.keptDays)
        assertEquals(WeekDayState.Today, result.week.days.single { it.isToday }.state)
    }

    private fun outing(sport: Sport?, day: LocalDate, hour: Int, minute: Int, seconds: Long) =
        Session(day.atTime(hour, minute).atZone(paris).toInstant(), Duration.ofSeconds(seconds), sport = sport)

    @Test
    fun `the last outing is the latest session by start`() {
        val run = outing(Sport.Running, today.minusDays(1), 7, 0, 25 * 60)
        val walk = outing(Sport.Walking, today, 8, 10, 18 * 60 + 29)
        assertEquals(LastOuting(Sport.Walking, walk.start, 18), ready(listOf(walk, run)).lastOuting)
    }

    @Test
    fun `the last outing rounds to the nearest minute`() {
        val walk = outing(Sport.Walking, today, 8, 10, 18 * 60 + 30)
        assertEquals(19, ready(listOf(walk)).lastOuting?.activeMinutes)
    }

    @Test
    fun `on a tie the longer session is the last outing`() {
        val short = outing(Sport.Running, today, 8, 0, 20 * 60)
        val long = outing(Sport.Walking, today, 8, 0, 30 * 60)
        assertEquals(Sport.Walking, ready(listOf(long, short)).lastOuting?.sport)
        assertEquals(Sport.Walking, ready(listOf(short, long)).lastOuting?.sport)
    }

    @Test
    fun `a session before the first readable day is not the last outing`() {
        val hidden = outing(Sport.Running, readableFrom.minusDays(1), 20, 0, 40 * 60)
        val visible = outing(Sport.Walking, readableFrom, 7, 0, 30 * 60)
        assertEquals(Sport.Walking, ready(listOf(visible, hidden)).lastOuting?.sport)
    }

    @Test
    fun `a session that starts before the first readable day and runs into it is not the last outing`() {
        val crossing = outing(Sport.Running, readableFrom.minusDays(1), 23, 50, 40 * 60)
        val result = ready(listOf(crossing))
        assertEquals(null, result.lastOuting)
    }

    @Test
    fun `a session without sport can be the last outing`() {
        val other = outing(null, today, 9, 0, 30 * 60)
        assertEquals(LastOuting(null, other.start, 30), ready(listOf(other, outing(Sport.Running, today, 7, 0, 30 * 60))).lastOuting)
    }

    @Test
    fun `a session that rounds to zero minutes is not an outing`() {
        val real = outing(Sport.Running, today, 7, 0, 30 * 60)
        val blip = outing(Sport.Walking, today, 9, 0, 29)
        assertEquals(Sport.Running, ready(listOf(real, blip)).lastOuting?.sport)
    }
}
