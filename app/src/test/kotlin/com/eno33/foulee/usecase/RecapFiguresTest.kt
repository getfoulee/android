package com.eno33.foulee.usecase

import com.eno33.foulee.FakeSessionDetails
import com.eno33.foulee.domain.Distance
import com.eno33.foulee.domain.Elevation
import com.eno33.foulee.domain.Energy
import com.eno33.foulee.domain.Goal
import com.eno33.foulee.domain.PeriodKind
import com.eno33.foulee.domain.RecapPeriod
import com.eno33.foulee.domain.Session
import com.eno33.foulee.domain.SessionId
import com.eno33.foulee.domain.Sport
import com.eno33.foulee.domain.Steps
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecapFiguresTest {
    private val paris = ZoneId.of("Europe/Paris")
    private val today = LocalDate.of(2026, 12, 30) // a Wednesday
    private val goal = Goal(minutes = 20, chosenDays = emptySet())
    private val week = RecapPeriod(PeriodKind.Week, LocalDate.of(2026, 12, 21), LocalDate.of(2026, 12, 27))
    private val before = week.comparedWith()

    private class Source(val sessions: List<Session>) : SessionSource {
        override suspend fun sessions(days: DayRange, zone: ZoneId) = SessionRead.Read(sessions)
    }

    private fun session(day: LocalDate, minutes: Long, id: String, sport: Sport? = Sport.Running) =
        Session(day.atTime(8, 0).atZone(paris).toInstant(), Duration.ofMinutes(minutes), sport = sport, id = SessionId(id))

    private fun page(sessions: List<Session>, period: RecapPeriod = week, readableFrom: LocalDate? = null): RecapResult.Ready {
        return runBlocking {
            RecapPage(Source(sessions), object : HistoryLimit {
                override suspend fun access() =
                    readableFrom?.let { HistoryAccess.Since(it.atStartOfDay(paris).toInstant(), canAskWhole = false) }
                        ?: HistoryAccess.Whole
            }).of(period, goal, today, paris) as RecapResult.Ready
        }
    }

    private fun figures(
        sessions: List<Session>,
        period: RecapPeriod = week,
        readableFrom: LocalDate? = null,
        steps: Reading<Map<LocalDate, Steps>> = Reading.Value(
            mapOf(week.first to Steps(7_000), week.first.plusDays(1) to Steps(5_480), before.first to Steps(15_210)),
        ),
        details: FakeSessionDetails = FakeSessionDetails(distance = Reading.Value(Distance(4_450.0))),
        shownRows: Int? = null,
    ): RecapFiguresResult = runBlocking {
        val fake = FakePeriodFigures(
            steps = steps,
            distance = Reading.Value(mapOf(week.first to Distance(8_900.0), before.first to Distance(10_400.0))),
            energy = Reading.Value(mapOf(week.first to Energy(500.0))),
            elevation = Reading.Value(mapOf(week.first to Elevation(120.0))),
        )
        val ready = page(sessions, period, readableFrom)
        val use = RecapFigures(Source(sessions), fake, details)
        if (shownRows == null) use.of(ready, paris) else use.of(ready, paris, shownRows)
    }

    private val pictureSessions = listOf(
        session(week.first, 30, "a"),
        session(week.first.plusDays(2), 30, "b"),
        session(before.first, 26, "c"),
        session(before.first.plusDays(3), 26, "d"),
    )

    @Test
    fun `the picture's week against the one before`() {
        val result = figures(pictureSessions)
        assertEquals(ComparedFigure(Reading.Value(60), Reading.Value(52)), result.minutes)
        assertEquals(ComparedFigure(Reading.Value(Steps(12_480)), Reading.Value(Steps(15_210))), result.steps)
        assertEquals(ComparedFigure(Reading.Value(Distance(8_900.0)), Reading.Value(Distance(10_400.0))), result.distance)
        assertEquals(ComparedFigure(Reading.Value(2), Reading.Value(2)), result.sessions)
        assertEquals(Reading.Value(Energy(500.0)), result.energy)
        assertEquals(before, result.comparedDays)
    }

    @Test
    fun `refused steps leave the other figures unchanged`() {
        val result = figures(pictureSessions, steps = Reading.Refused)
        assertEquals(ComparedFigure(Reading.Refused, Reading.Refused), result.steps)
        assertEquals(ComparedFigure(Reading.Value(60), Reading.Value(52)), result.minutes)
        assertEquals(ComparedFigure(Reading.Value(2), Reading.Value(2)), result.sessions)
        assertEquals(Reading.Value(Distance(8_900.0)), result.distance.now)
    }

    @Test
    fun `a compared period before the first readable day has no data`() {
        val result = figures(pictureSessions, readableFrom = week.first)
        assertEquals(Reading.NoData, result.minutes.before)
        assertEquals(Reading.NoData, result.steps.before)
        assertEquals(Reading.NoData, result.distance.before)
        assertEquals(Reading.NoData, result.sessions.before)
        assertEquals(Reading.NoData, result.elevation.before)
    }

    @Test
    fun `a compared period partly cut by the history limit is hidden, never undercounted`() {
        val result = figures(pictureSessions, readableFrom = before.first.plusDays(2))
        assertEquals(Reading.NoData, result.minutes.before)
        assertEquals(Reading.NoData, result.steps.before)
        assertEquals(Reading.NoData, result.distance.before)
        assertEquals(Reading.NoData, result.sessions.before)
        assertEquals(Reading.NoData, result.elevation.before)
    }

    @Test
    fun `a failing row distance fails only that row`() {
        val details = object : FakeSessionDetails() {
            override suspend fun distance(session: Session) =
                if (session.id == SessionId("a")) Reading.Failed else Reading.Value(Distance(1_000.0))
        }
        val result = figures(pictureSessions, details = details)
        assertEquals(Reading.Failed, result.rowDistances[SessionId("a")])
        assertEquals(Reading.Value(Distance(1_000.0)), result.rowDistances[SessionId("b")])
    }

    @Test
    fun `a month reads only the shown rows at first`() {
        val month = RecapPeriod(PeriodKind.Month, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30))
        val rows = (0 until 24).map { session(month.first.plusDays(it.toLong()), 30, "r$it") }
        val result = figures(rows, period = month)
        assertEquals(5, result.rowDistances.size)
    }

    @Test
    fun `sports use the row distances that were read`() {
        val rows = listOf(session(week.first, 40, "a"), session(week.first.plusDays(1), 20, "b", Sport.Walking))
        val result = figures(rows)
        assertEquals(listOf(Sport.Running, Sport.Walking), result.sports.map { it.sport })
        assertEquals(Distance(4_450.0), result.sports.first().distance)
    }
}
