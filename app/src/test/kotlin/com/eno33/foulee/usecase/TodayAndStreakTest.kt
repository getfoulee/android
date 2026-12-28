package com.eno33.foulee.usecase

import com.eno33.foulee.domain.Goal
import com.eno33.foulee.domain.Session
import com.eno33.foulee.domain.Streak
import java.time.DayOfWeek
import java.time.Duration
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

    private class FakeSource(var read: SessionRead) : SessionSource {
        val asked = mutableListOf<Pair<DayRange, ZoneId>>()

        override suspend fun sessions(days: DayRange, zone: ZoneId): SessionRead {
            asked += days to zone
            return read
        }
    }

    private fun session(day: LocalDate, hour: Int, minutes: Long, zone: ZoneId = paris) =
        Session(day.atTime(hour, 0).atZone(zone).toInstant(), Duration.ofMinutes(minutes))

    private fun run(
        source: SessionSource,
        goal: Goal = everyDay,
        day: LocalDate = today,
        zone: ZoneId = paris,
    ): TodayResult {
        var result: TodayResult? = null
        suspend { TodayAndStreak(source).of(goal, day, zone, readableFrom) }
            .startCoroutine(Continuation(EmptyCoroutineContext) { result = it.getOrThrow() })
        return checkNotNull(result)
    }

    private fun ready(sessions: List<Session>, source: FakeSource = FakeSource(SessionRead.Read(sessions))) =
        run(source) as TodayResult.Ready

    @Test
    fun `reads the range once and returns today's minutes, goal and streak`() {
        val sessions = listOf(session(today, 7, 25), session(today.minusDays(1), 7, 30), session(today.minusDays(2), 7, 10))
        val source = FakeSource(SessionRead.Read(sessions))
        val result = ready(sessions, source)
        assertEquals(listOf(DayRange(readableFrom, today) to paris), source.asked)
        assertEquals(25, result.minutes)
        assertEquals(everyDay, result.goal)
        assertEquals(Streak.of(mapOf(
            readableFrom to 0, today.minusDays(2) to 10, today.minusDays(1) to 30, today to 25,
        ), everyDay, today, readableFrom), result.streak)
        assertEquals(2, result.streak.current)
    }

    @Test
    fun `a partial day before readableFrom does not enter the streak`() {
        val base = (0L..3L).map { session(today.minusDays(it), 7, 30) }
        val withPartial = base + session(readableFrom.minusDays(1), 22, 60)
        assertEquals(ready(base), ready(withPartial))
        assertEquals(4, ready(withPartial).streak.current)
        assertEquals(4, ready(withPartial).streak.best)
    }

    @Test
    fun `a streak running back to readableFrom is at least`() {
        val sessions = (0L..3L).map { session(today.minusDays(it), 7, 30) }
        assertTrue(ready(sessions).streak.isAtLeast)
    }

    @Test
    fun `a broken streak is not at least`() {
        assertFalse(ready(listOf(session(today, 7, 30))).streak.isAtLeast)
    }

    @Test
    fun `unavailable gives unavailable`() = assertEquals(TodayResult.Unavailable, run(FakeSource(SessionRead.Unavailable)))

    @Test
    fun `not allowed gives not allowed`() = assertEquals(TodayResult.NotAllowed, run(FakeSource(SessionRead.NotAllowed)))

    @Test
    fun `failed gives failed`() = assertEquals(TodayResult.Failed, run(FakeSource(SessionRead.Failed)))

    @Test
    fun `keeps no state between calls`() {
        val sessions = listOf(session(today, 23, 40, ZoneId.of("UTC")))
        val source = FakeSource(SessionRead.Read(sessions))
        val useCase = TodayAndStreak(source)
        val results = mutableListOf<TodayResult>()
        suspend {
            results += useCase.of(everyDay, today, ZoneId.of("UTC"), readableFrom)
            results += useCase.of(everyDay, today, paris, readableFrom)
            results += useCase.of(everyDay, today.plusDays(1), paris, readableFrom)
        }.startCoroutine(Continuation(EmptyCoroutineContext) { it.getOrThrow() })
        assertEquals(
            listOf(
                DayRange(readableFrom, today) to ZoneId.of("UTC"),
                DayRange(readableFrom, today) to paris,
                DayRange(readableFrom, today.plusDays(1)) to paris,
            ),
            source.asked,
        )
        assertEquals(listOf(40, 0, 40), results.map { (it as TodayResult.Ready).minutes })
    }

    @Test
    fun `no session gives zero minutes and no streak`() {
        val result = ready(emptyList())
        assertEquals(0, result.minutes)
        assertEquals(0, result.streak.current)
    }

    @Test
    fun `readableFrom after today gives zero minutes instead of throwing`() {
        val source = FakeSource(SessionRead.Read(emptyList()))
        var result: TodayResult? = null
        suspend { TodayAndStreak(source).of(everyDay, today, paris, today.plusDays(1)) }
            .startCoroutine(Continuation(EmptyCoroutineContext) { result = it.getOrThrow() })
        assertEquals(0, (result as TodayResult.Ready).minutes)
    }

    @Test
    fun `rest day goal is passed through`() {
        val goal = Goal(20, setOf(DayOfWeek.MONDAY))
        val result = run(FakeSource(SessionRead.Read(emptyList())), goal) as TodayResult.Ready
        assertEquals(goal, result.goal)
    }
}
