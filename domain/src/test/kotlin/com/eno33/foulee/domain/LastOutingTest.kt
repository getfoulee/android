package com.eno33.foulee.domain

import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LastOutingTest {
    private val paris = ZoneId.of("Europe/Paris")
    private val today = LocalDate.of(2026, 11, 10)
    private val longAgo = LocalDate.of(2020, 1, 1)

    private fun outing(sport: Sport?, day: LocalDate, hour: Int, minute: Int, seconds: Long) =
        Session(day.atTime(hour, minute).atZone(paris).toInstant(), Duration.ofSeconds(seconds), sport = sport)

    private fun last(sessions: List<Session>, day: LocalDate = today, from: LocalDate = longAgo) =
        LastOuting.of(sessions, from, day, paris)

    @Test
    fun `duplicates merge before the choice`() {
        val walk = outing(Sport.Walking, today, 8, 10, 30 * 60)
        val run = outing(Sport.Running, today, 8, 11, 5 * 60)
        assertEquals(LastOuting(Sport.Walking, walk.start, 30), last(listOf(run, walk)))
    }

    @Test
    fun `a copy starting before the window still merges with its twin`() {
        val from = LocalDate.of(2026, 11, 5)
        val twinA = outing(Sport.Walking, from.minusDays(1), 23, 50, 30 * 60)
        val twinB = outing(Sport.Running, from, 0, 5, 10 * 60)
        assertNull(last(listOf(twinA, twinB), from = from))
    }

    @Test
    fun `first of the month still sees the month before`() {
        val day = LocalDate.of(2026, 11, 1)
        val late = outing(Sport.Running, LocalDate.of(2026, 10, 30), 7, 0, 1800)
        val early = outing(Sport.Running, LocalDate.of(2026, 10, 12), 7, 0, 1800)
        assertEquals(late.start, last(listOf(early, late), day)?.start)
    }

    @Test
    fun `the month so far wins over the month before`() {
        val old = outing(Sport.Running, LocalDate.of(2026, 10, 30), 7, 0, 1800)
        val recent = outing(Sport.Running, LocalDate.of(2026, 11, 3), 7, 0, 1800)
        assertEquals(recent.start, last(listOf(old, recent))?.start)
    }

    @Test
    fun `two months back is out`() {
        assertNull(last(listOf(outing(Sport.Running, LocalDate.of(2026, 9, 30), 23, 0, 1800))))
    }

    @Test
    fun `the first day of the month before is kept from local midnight`() {
        val midnight = outing(Sport.Running, LocalDate.of(2026, 10, 1), 0, 0, 1800)
        val before = outing(Sport.Running, LocalDate.of(2026, 9, 30), 23, 59, 60)
        assertEquals(midnight.start, last(listOf(midnight))?.start)
        assertNull(last(listOf(before)))
    }

    @Test
    fun `no session is no outing`() {
        assertNull(last(emptyList()))
    }

    @Test
    fun `a session before readableFrom is left out`() {
        val from = LocalDate.of(2026, 11, 5)
        val hidden = outing(Sport.Running, LocalDate.of(2026, 11, 4), 20, 0, 2400)
        val visible = outing(Sport.Walking, from, 7, 0, 1800)
        assertEquals(Sport.Walking, last(listOf(visible, hidden), from = from)?.sport)
        assertNull(last(listOf(hidden), from = from))
    }

    @Test
    fun `a session that rounds to zero minutes is not an outing`() {
        assertNull(last(listOf(outing(Sport.Walking, today, 9, 0, 20))))
        assertNull(last(listOf(outing(Sport.Walking, today, 9, 0, 29))))
        assertEquals(1, last(listOf(outing(Sport.Walking, today, 9, 0, 30)))?.activeMinutes)
    }

    @Test
    fun `a zero-minute row does not hide an earlier outing`() {
        val real = outing(Sport.Running, today, 7, 0, 1800)
        val blip = outing(Sport.Walking, today, 9, 0, 20)
        assertEquals(Sport.Running, last(listOf(real, blip))?.sport)
    }

    @Test
    fun `minutes round half up`() {
        assertEquals(18, last(listOf(outing(Sport.Walking, today, 8, 0, 18 * 60 + 29)))?.activeMinutes)
        assertEquals(19, last(listOf(outing(Sport.Walking, today, 8, 0, 18 * 60 + 30)))?.activeMinutes)
    }

    @Test
    fun `a strength session last is returned`() {
        val run = outing(Sport.Running, today, 7, 0, 1800)
        val strength = outing(Sport.Strength, today, 9, 0, 1800)
        assertEquals(Sport.Strength, last(listOf(run, strength))?.sport)
    }

    @Test
    fun `a session with no sport last has a null sport`() {
        val other = outing(null, today, 9, 0, 1800)
        assertEquals(LastOuting(null, other.start, 30), last(listOf(other, outing(Sport.Running, today, 7, 0, 1800))))
    }
}
