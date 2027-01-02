package com.eno33.foulee.domain

import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StreakYearTest {
    private val today = LocalDate.of(2027, 1, 6) // Wednesday
    private val mondays = Goal(30, setOf(DayOfWeek.MONDAY))
    private val weekdays = Goal(30, Goal.Default.activeDays)

    @Test
    fun `window starts on the 1st of the month 11 months back`() {
        val history = mapOf(LocalDate.of(2026, 2, 1) to 100, LocalDate.of(2026, 1, 31) to 100)
        assertEquals(100, StreakYear.of(history, mondays, today, null).minutes)
    }

    @Test
    fun `counts goals, minutes of rest days, and rate`() {
        val history = mapOf(
            LocalDate.of(2027, 1, 4) to 40, // Monday kept
            LocalDate.of(2026, 12, 28) to 10, // Monday missed
            LocalDate.of(2027, 1, 3) to 25, // Sunday, rest
        )
        val year = StreakYear.of(history, mondays, LocalDate.of(2027, 1, 5), LocalDate.of(2026, 12, 28))
        assertEquals(1, year.goalsKept)
        assertEquals(75, year.minutes)
        assertEquals(50, year.percent)
    }

    @Test
    fun `days before readableFrom are not missed`() {
        val year = StreakYear.of(mapOf(LocalDate.of(2027, 1, 4) to 40), mondays, today, today.minusDays(30))
        // Mondays from 2026-12-07 to 2027-01-04: five, one kept.
        assertEquals(20, year.percent)
        assertEquals(1, year.goalsKept)
        assertNull(StreakYear.of(emptyMap(), mondays, today, today.minusDays(30)).mostRegular)
    }

    @Test
    fun `unfinished active today counts as missed`() {
        val year = StreakYear.of(emptyMap(), weekdays, today, today)
        assertEquals(0, year.goalsKept)
        assertEquals(0, year.percent)
        assertEquals(DayOfWeek.entries, year.weekdays.map { it.day })
    }

    @Test
    fun `percent rounds half up`() {
        // 3 Mondays lived from 2027-01-04 ... use 8 lived Mondays, 1 kept: 12.5 -> 13.
        val first = LocalDate.of(2026, 11, 16)
        val history = mapOf(first to 40)
        val year = StreakYear.of(history, mondays, LocalDate.of(2027, 1, 4), first)
        assertEquals(1, year.goalsKept)
        assertEquals(13, year.percent)
    }

    @Test
    fun `tie goes to the first weekday`() {
        val goal = Goal(30, setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY))
        val history = mapOf(LocalDate.of(2027, 1, 5) to 30, LocalDate.of(2027, 1, 7) to 30)
        val year = StreakYear.of(history, goal, LocalDate.of(2027, 1, 7), LocalDate.of(2027, 1, 5))
        assertEquals(DayOfWeek.TUESDAY, year.mostRegular?.day)
        assertEquals(100, year.mostRegular?.percent)
    }

    @Test
    fun `weekdays flag planned days and rest days rate zero`() {
        val year = StreakYear.of(mapOf(LocalDate.of(2027, 1, 4) to 40), mondays, today, null)
        assertEquals(7, year.weekdays.size)
        assertTrue(year.weekdays.first().isPlanned)
        assertFalse(year.weekdays[1].isPlanned)
        assertEquals(0, year.weekdays[1].percent)
    }

    @Test
    fun `no planned day lived gives zero and no most regular`() {
        val year = StreakYear.of(emptyMap(), mondays, LocalDate.of(2027, 1, 6), LocalDate.of(2027, 1, 5))
        assertEquals(0, year.percent)
        assertNull(year.mostRegular)
    }

    @Test
    fun `a planned weekday never met is not most regular`() {
        assertNull(StreakYear.of(emptyMap(), mondays, today, null).mostRegular)
    }
}
