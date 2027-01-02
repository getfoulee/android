package com.eno33.foulee.domain

import java.time.Duration
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Ports `RecapSportTotalsTests.swift` (iOS 4e8c9d2) except the leg cases: Android has no legs. */
class SportTotalsTest {
    private val anchor = Instant.parse("2024-05-29T12:00:00Z")

    private fun row(sport: Sport?, startMinutes: Long, minutes: Long, km: Double?): Pair<Session, Distance?> =
        Session(anchor.plusSeconds(startMinutes * 60), Duration.ofMinutes(minutes), sport = sport) to km?.let { Distance(it * 1000) }

    @Test
    fun `one sport gives no breakdown`() {
        val rows = listOf(row(Sport.Walking, 0, 30, 2.5), row(Sport.Walking, 600, 40, 3.0))
        assertTrue(SportTotals.of(rows).isEmpty())
        assertTrue(SportTotals.of(emptyList()).isEmpty())
    }

    @Test
    fun `strength first then run with its distance`() {
        val totals = SportTotals.of(listOf(row(Sport.Running, 0, 18, 2.9), row(Sport.Strength, 100, 42, null)))
        assertEquals(
            listOf(
                SportTotal(Sport.Strength, 1, Duration.ofMinutes(42), null),
                SportTotal(Sport.Running, 1, Duration.ofMinutes(18), Distance(2900.0)),
            ),
            totals,
        )
    }

    @Test
    fun `each sport adds up sessions time and distance, most time first`() {
        val totals = SportTotals.of(
            listOf(
                row(Sport.Walking, 0, 30, 2.5),
                row(Sport.Walking, 600, 40, 3.0),
                row(Sport.Hiking, 1400, 260, 12.5),
                row(Sport.Running, 3000, 35, 6.0),
            ),
        )
        assertEquals(listOf(Sport.Hiking, Sport.Walking, Sport.Running), totals.map { it.sport })
        val walking = totals[1]
        assertEquals(2, walking.sessions)
        assertEquals(Duration.ofMinutes(70), walking.active)
        assertEquals(Distance(5500.0), walking.distance)
    }

    @Test
    fun `unknown sports group together as one`() {
        val totals = SportTotals.of(listOf(row(null, 0, 10, 1.0), row(null, 60, 20, null), row(Sport.Yoga, 120, 5, null)))
        assertEquals(listOf(null, Sport.Yoga), totals.map { it.sport })
        assertEquals(2, totals[0].sessions)
        assertEquals(Distance(1000.0), totals[0].distance)
    }

    @Test
    fun `unknown sport alone is one sport so no breakdown`() {
        assertTrue(SportTotals.of(listOf(row(null, 0, 10, 1.0), row(null, 60, 20, 1.0))).isEmpty())
    }

    @Test
    fun `a distance not read is skipped, not counted as zero`() {
        val totals = SportTotals.of(listOf(row(Sport.Walking, 0, 30, 2.0), row(Sport.Walking, 60, 20, null), row(Sport.Yoga, 90, 5, null)))
        assertEquals(Distance(2000.0), totals[0].distance)
        assertNull(totals[1].distance)
    }

    @Test
    fun `equal time puts the smaller raw value first, as iOS`() {
        val totals = SportTotals.of(listOf(row(Sport.Walking, 0, 30, null), row(Sport.Running, 60, 30, null), row(null, 120, 30, null)))
        assertEquals(listOf(null, Sport.Running, Sport.Walking), totals.map { it.sport })
    }
}
