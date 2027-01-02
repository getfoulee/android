package com.eno33.foulee.domain

import java.time.Duration
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

class OutingRowsTest {
    private fun at(hour: Int, minute: Int = 0): Instant = Instant.parse("2026-12-15T00:00:00Z").plusSeconds(hour * 3600L + minute * 60L)

    private fun session(hour: Int, minute: Int, minutes: Long, sport: Sport? = Sport.Walking) =
        Session(start = at(hour, minute), active = Duration.ofMinutes(minutes), sport = sport)

    private fun bothOrders(vararg sessions: Session, check: (List<Session>) -> Unit) {
        check(OutingRows.of(sessions.toList()))
        check(OutingRows.of(sessions.toList().reversed()))
    }

    @Test
    fun partialCopyFoldsIntoTheLongWalk() = bothOrders(session(8, 10, 30), session(8, 11, 5, Sport.Running)) {
        assertEquals(listOf(session(8, 10, 30)), it)
    }

    @Test
    fun longestKeepsSportAndUnionGivesTime() =
        bothOrders(session(8, 0, 45, Sport.Running), session(8, 44, 36, Sport.Walking)) {
            assertEquals(listOf(session(8, 0, 80, Sport.Running)), it)
        }

    @Test
    fun touchingSessionsStayTwoRows() = bothOrders(session(10, 0, 30), session(10, 30, 30)) {
        assertEquals(listOf(session(10, 30, 30), session(10, 0, 30)), it)
    }

    @Test
    fun chainsMerge() = bothOrders(session(8, 0, 30), session(8, 20, 40), session(8, 50, 20)) {
        assertEquals(listOf(session(8, 0, 70)), it)
    }

    @Test
    fun namedSportBeatsNullOnATie() = bothOrders(session(8, 0, 30, null), session(8, 0, 30, Sport.Walking)) {
        assertEquals(listOf(session(8, 0, 30, Sport.Walking)), it)
    }

    @Test
    fun zeroActiveKeepsItsOwnRow() = bothOrders(session(8, 0, 0), session(8, 0, 30)) {
        assertEquals(listOf(session(8, 0, 0), session(8, 0, 30)), it)
    }

    @Test
    fun zeroActiveTiesOrderBySportWhateverTheInputOrder() =
        bothOrders(session(8, 0, 0, Sport.Running), session(8, 0, 0, Sport.Walking)) {
            assertEquals(listOf(session(8, 0, 0, Sport.Walking), session(8, 0, 0, Sport.Running)), it)
        }

    @Test
    fun zeroActiveTiesOrderByEndWhateverTheInputOrder() {
        val short = Session(start = at(8), active = Duration.ZERO, end = at(8, 10), sport = Sport.Walking)
        val long = Session(start = at(8), active = Duration.ZERO, end = at(8, 30), sport = Sport.Walking)
        bothOrders(long, short) { assertEquals(listOf(short, long), it) }
    }

    @Test
    fun equalActiveTheEarliestStartGivesTheSport() =
        bothOrders(session(8, 0, 30, Sport.Running), session(8, 5, 30, Sport.Walking)) {
            assertEquals(listOf(session(8, 0, 35, Sport.Running)), it)
        }

    @Test
    fun equalStartAndActiveTheLowerOrdinalGivesTheSport() =
        bothOrders(session(8, 0, 30, Sport.Running), session(8, 0, 30, Sport.Walking)) {
            assertEquals(listOf(session(8, 0, 30, Sport.Walking)), it)
        }

    @Test
    fun mergedRowSpansTheActiveClockNotTheEndOfAPausedSession() {
        val paused = Session(start = at(8), active = Duration.ofMinutes(20), end = at(8, 40), sport = Sport.Running)
        bothOrders(paused, session(8, 10, 30, Sport.Walking)) {
            assertEquals(listOf(session(8, 0, 40, Sport.Walking)), it)
        }
    }

    @Test
    fun pausedSessionAloneIsUnchanged() {
        val paused = Session(start = at(8), active = Duration.ofMinutes(20), end = at(8, 40), sport = Sport.Running)
        assertEquals(listOf(paused), OutingRows.of(listOf(paused)))
    }

    @Test
    fun mergedRowKeepsIdAndOriginOfThePreferredSession() {
        fun withId(id: String, hour: Int, minute: Int, minutes: Long) = session(hour, minute, minutes).copy(
            id = SessionId(id),
            origin = SessionOrigin("app.$id", "Watch $id"),
        )
        val long = withId("long", 8, 0, 45)
        val short = withId("short", 8, 44, 36)
        bothOrders(long, short) {
            assertEquals(SessionId("long"), it.single().id)
            assertEquals(SessionOrigin("app.long", "Watch long"), it.single().origin)
        }
    }

    @Test
    fun aLoneSessionKeepsItsIdAndOrigin() {
        val lone = session(8, 0, 30).copy(id = SessionId("a"), origin = SessionOrigin("app.a", null))
        assertEquals(listOf(lone), OutingRows.of(listOf(lone)))
    }

    @Test
    fun emptyStaysEmpty() = assertEquals(emptyList<Session>(), OutingRows.of(emptyList()))

    @Test
    fun identicalCopiesKeepTheSmallestIdWhateverTheInputOrder() {
        val a = session(8, 0, 30).copy(id = SessionId("a"))
        val b = session(8, 0, 30).copy(id = SessionId("b"))
        bothOrders(b, a) { assertEquals(listOf(a), it) }
    }

    @Test
    fun zeroActiveCopiesOrderByIdWhateverTheInputOrder() {
        val a = session(8, 0, 0).copy(id = SessionId("a"))
        val b = session(8, 0, 0).copy(id = SessionId("b"))
        bothOrders(b, a) { assertEquals(listOf(a, b), it) }
    }
}
