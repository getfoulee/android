package com.eno33.foulee.usecase

import com.eno33.foulee.domain.Goal
import com.eno33.foulee.domain.PeriodDayState
import com.eno33.foulee.domain.PeriodKind
import com.eno33.foulee.domain.RecapPeriod
import com.eno33.foulee.domain.Session
import com.eno33.foulee.domain.Streak
import java.io.File
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecapPageTest {
    private val paris = ZoneId.of("Europe/Paris")
    private val today = LocalDate.of(2026, 12, 30) // a Wednesday
    private val everyDay = Goal(minutes = 20, chosenDays = emptySet())
    private val week = RecapPeriod.current(PeriodKind.Week, today)

    private class FakeSource(val read: SessionRead) : SessionSource {
        val asked = mutableListOf<DayRange>()

        override suspend fun sessions(days: DayRange, zone: ZoneId): SessionRead {
            asked += days
            return read
        }
    }

    private class FakeLimit(val access: HistoryAccess) : HistoryLimit {
        override suspend fun access(): HistoryAccess = access
    }

    private fun session(day: LocalDate, hour: Int, minutes: Long, zone: ZoneId = paris) =
        Session(day.atTime(hour, 0).atZone(zone).toInstant(), Duration.ofMinutes(minutes))

    private fun <T> run(block: suspend () -> T): T {
        var result: Result<T>? = null
        block.startCoroutine(Continuation(EmptyCoroutineContext) { result = it })
        return checkNotNull(result).getOrThrow()
    }

    private fun page(
        read: SessionRead,
        access: HistoryAccess = HistoryAccess.Whole,
        period: RecapPeriod = week,
        day: LocalDate = today,
        goal: Goal = everyDay,
        zone: ZoneId = paris,
    ): RecapResult = run { RecapPage(FakeSource(read), FakeLimit(access)).of(period, goal, day, zone) }

    private fun ready(
        sessions: List<Session>,
        access: HistoryAccess = HistoryAccess.Whole,
        period: RecapPeriod = week,
    ) = page(SessionRead.Read(sessions), access, period) as RecapResult.Ready

    @Test
    fun `the streak equals the one of the home on every contract case with a today`() {
        val cases = Json.parseToJsonElement(File("../contract/streak.json").readText()).jsonObject.getValue("cases").jsonArray
        val failures = cases.map { it.jsonObject }.mapNotNull { case ->
            val day = LocalDate.parse(case.getValue("today").jsonPrimitive.content)
            val goal = Goal(
                minutes = case.getValue("goalMinutes").jsonPrimitive.int,
                chosenDays = case.getValue("activeDays").jsonArray.map { java.time.DayOfWeek.valueOf(it.jsonPrimitive.content.uppercase()) }.toSet(),
            )
            val from = case.getValue("readableFrom").takeIf { it !is JsonNull }?.let { LocalDate.parse(it.jsonPrimitive.content) }
            val sessions = case.getValue("history").jsonObject.map { (date, minutes) ->
                session(LocalDate.parse(date), 7, minutes.jsonPrimitive.int.toLong())
            }
            val access = from?.let { HistoryAccess.Since(it.atStartOfDay(paris).toInstant(), canAskWhole = false) } ?: HistoryAccess.Whole
            val read = SessionRead.Read(sessions)
            val home = run { TodayAndStreak(FakeSource(read), FakeLimit(access)).of(goal, day, paris) }
            val recap = page(read, access, RecapPeriod.current(PeriodKind.Week, day), day, goal)
            val homeStreak = (home as? TodayResult.Ready)?.streak
            val recapStreak = (recap as? RecapResult.Ready)?.streak
            // NothingRecorded has no streak on the home: the summary gives the empty one.
            val expected = homeStreak ?: Streak(0, 0, (recapStreak?.isAtLeast) ?: false)
            if (expected == recapStreak) null else "${case.getValue("name")}: $expected vs $recapStreak"
        }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }

    @Test
    fun `the week in progress cannot go later and the oldest page cannot go earlier`() {
        val result = ready(listOf(session(today, 7, 30)))
        assertFalse(result.canGoLater)
        assertTrue(result.canGoEarlier)
        val oldest = RecapPeriod.oldest(PeriodKind.Week, today, null)
        val last = ready(emptyList(), period = oldest)
        assertFalse(last.canGoEarlier)
        assertTrue(last.canGoLater)
    }

    @Test
    fun `a period before the oldest is clamped to it`() {
        val oldest = RecapPeriod.oldest(PeriodKind.Week, today, null)
        val result = ready(emptyList(), period = oldest.earlier().earlier())
        assertEquals(oldest, result.period)
    }

    @Test
    fun `days before the first readable day are unknown and readableFrom is set`() {
        val from = today.minusDays(1) // Tuesday, the week starts Monday 28th
        val cutoff = from.atStartOfDay(paris).toInstant()
        val result = ready(listOf(session(today, 7, 30)), HistoryAccess.Since(cutoff, canAskWhole = true))
        assertEquals(from, result.readableFrom)
        assertEquals(PeriodDayState.Unknown, result.days.days.first { it.date == from.minusDays(1) }.state)
        assertEquals(PeriodDayState.Kept, result.days.days.first { it.date == today }.state)
    }

    @Test
    fun `the whole history sets no readableFrom`() {
        assertNull(ready(emptyList()).readableFrom)
    }

    @Test
    fun `a session over midnight is a row of the week it starts in and counts its minutes on Monday`() {
        val monday = LocalDate.of(2026, 12, 28)
        val night = Session(
            monday.minusDays(1).atTime(23, 40).atZone(paris).toInstant(),
            Duration.ofMinutes(40),
        )
        val thisWeek = ready(listOf(night))
        assertTrue(thisWeek.rows.isEmpty())
        assertEquals(20, thisWeek.days.days.first { it.date == monday }.minutes)
        val lastWeek = ready(listOf(night), period = week.earlier())
        assertEquals(listOf(night), lastWeek.rows)
    }

    @Test
    fun `rows are the outings of the period, newest first`() {
        val early = session(today.minusDays(1), 7, 30)
        val late = session(today, 7, 30)
        val before = session(today.minusDays(9), 7, 30)
        assertEquals(listOf(late, early), ready(listOf(early, before, late)).rows)
    }

    @Test
    fun `a session on a day cut by the history limit is neither counted nor a row`() {
        val tuesday = today.minusDays(1)
        val cutoff = tuesday.atTime(14, 0).atZone(paris).toInstant()
        val result = ready(listOf(session(tuesday, 15, 30)), HistoryAccess.Since(cutoff, canAskWhole = false))
        assertEquals(PeriodDayState.Unknown, result.days.days.first { it.date == tuesday }.state)
        assertTrue(result.rows.isEmpty())
    }

    @Test
    fun `canAskWhole only when older days are hidden`() {
        val cutoff = today.minusDays(10).atStartOfDay(paris).toInstant()
        assertTrue(ready(emptyList(), HistoryAccess.Since(cutoff, canAskWhole = true)).canAskWhole)
        assertFalse(ready(emptyList(), HistoryAccess.Since(cutoff, canAskWhole = false)).canAskWhole)
    }

    @Test
    fun `a failed read gives the matching result`() {
        assertEquals(RecapResult.NotAllowed, page(SessionRead.NotAllowed))
        assertEquals(RecapResult.Unavailable, page(SessionRead.Unavailable))
        assertEquals(RecapResult.Failed, page(SessionRead.Failed))
        assertEquals(RecapResult.NotAllowed, page(SessionRead.Read(emptyList()), HistoryAccess.NotAllowed))
        assertEquals(RecapResult.Unavailable, page(SessionRead.Read(emptyList()), HistoryAccess.Unavailable))
        assertEquals(RecapResult.Failed, page(SessionRead.Read(emptyList()), HistoryAccess.Failed))
    }
}
