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
        val yesterday = today.minusDays(1)
        val year = StreakYear.of(mapOf(yesterday to 40), weekdays, today, yesterday)
        assertEquals(1, year.goalsKept)
        assertEquals(50, year.percent)
    }

    @Test
    fun `minutes before readableFrom drop out`() {
        val history = mapOf(today.minusDays(10) to 99, today to 5)
        assertEquals(5, StreakYear.of(history, mondays, today, today.minusDays(3)).minutes)
    }

    @Test
    fun `percent follows double rounding, 23 of 40 is 57`() {
        // 40 Mondays from 2026-04-13 through 2027-01-11, 23 kept.
        val first = LocalDate.of(2026, 4, 13)
        val history = (0L until 23L).associate { first.plusWeeks(it) to 40 }
        val year = StreakYear.of(history, mondays, LocalDate.of(2027, 1, 11), first)
        assertEquals(23, year.goalsKept)
        assertEquals(57, year.percent)
    }

    @Test
    fun `percent rounds half up`() {
        // 8 lived Mondays, 1 kept: 12.5 -> 13.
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

    private val may29 = LocalDate.of(2024, 5, 29)
    private val workWeek = Goal(20, Goal.Default.activeDays)

    @Test
    fun `ios yearBounds`() {
        val history = mapOf(LocalDate.of(2023, 5, 31) to 40, LocalDate.of(2023, 6, 1) to 25, may29 to 30)
        val year = StreakYear.of(history, workWeek, may29, null)
        assertEquals(2, year.goalsKept)
        assertEquals(55, year.minutes)
    }

    @Test
    fun `ios activeDaysOnly`() {
        val history = mapOf(LocalDate.of(2024, 5, 27) to 25, LocalDate.of(2024, 5, 28) to 10, LocalDate.of(2024, 5, 25) to 60)
        val year = StreakYear.of(history, Goal(20, setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY)), may29, null)
        assertEquals(1, year.goalsKept)
        assertEquals(95, year.minutes)
        assertEquals(1, year.percent)
    }

    @Test
    fun `ios weekdayBreakdown`() {
        val history = generateSequence(LocalDate.of(2023, 6, 5)) { it.plusWeeks(1) }
            .takeWhile { !it.isAfter(may29) }.associateWith { 25 }
        val year = StreakYear.of(history, workWeek, may29, null)
        assertEquals(DayOfWeek.entries, year.weekdays.map { it.day })
        assertEquals(100, year.weekdays[0].percent)
        assertEquals(0, year.weekdays[1].percent)
        assertTrue(year.weekdays[1].isPlanned)
        assertFalse(year.weekdays[5].isPlanned)
    }
}
