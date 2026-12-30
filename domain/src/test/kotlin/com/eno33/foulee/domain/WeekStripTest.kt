package com.eno33.foulee.domain

import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue

class WeekStripTest {
    private val monday = LocalDate.of(2026, 12, 28)
    private val tuesday = monday.plusDays(1)
    private val weekdays = Goal(30, Goal.Default.activeDays)

    private fun states(strip: WeekStrip) = strip.days.map { it.state }

    @Test
    fun `main picture case`() {
        val strip = WeekStrip.of(mapOf(monday to 34, tuesday to 18), weekdays, tuesday)
        assertEquals(
            listOf(
                WeekDayState.Kept, WeekDayState.Today, WeekDayState.Upcoming, WeekDayState.Upcoming,
                WeekDayState.Upcoming, WeekDayState.Upcoming, WeekDayState.Upcoming,
            ),
            states(strip),
        )
        assertEquals(listOf(false, true), strip.days.take(2).map { it.isToday })
        assertEquals(KeptDays(1), strip.keptDays)
        assertEquals(PlannedDays(5), strip.plannedDays)
    }

    @Test
    fun `today reaching the goal is kept`() {
        val strip = WeekStrip.of(mapOf(tuesday to 34), weekdays, tuesday)
        assertEquals(WeekDayState.Kept, strip.days[1].state)
        assertTrue(strip.days[1].isToday)
    }

    @Test
    fun `past active days under goal are missed`() {
        val strip = WeekStrip.of(emptyMap(), weekdays, monday.plusDays(3))
        assertEquals(listOf(WeekDayState.Missed, WeekDayState.Missed), states(strip).take(2))
    }

    @Test
    fun `rest day above goal is neither kept nor planned`() {
        val goal = Goal(30, setOf(DayOfWeek.MONDAY))
        val sunday = monday.plusDays(6)
        val strip = WeekStrip.of(mapOf(monday.plusDays(5) to 90), goal, sunday)
        assertEquals(WeekDayState.Rest, strip.days[5].state)
        assertEquals(PlannedDays(1), strip.plannedDays)
        assertEquals(KeptDays(0), strip.keptDays)
    }

    @Test
    fun `rest day at 0 minutes is rest, not missed, and not planned`() {
        val goal = Goal(30, setOf(DayOfWeek.MONDAY))
        val strip = WeekStrip.of(emptyMap(), goal, monday.plusDays(6))
        assertEquals(WeekDayState.Rest, strip.days[5].state)
        assertEquals(PlannedDays(1), strip.plannedDays)
    }

    @Test
    fun `zero goal keeps nothing`() {
        val strip = WeekStrip.of(mapOf(monday to 50), Goal(0, Goal.Default.activeDays), tuesday)
        assertFalse(strip.days.any { it.state == WeekDayState.Kept })
    }

    private val allDays = DayOfWeek.entries.toSet()
    private val workWeek = setOf(
        DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY,
    )

    /** Minutes of the week from Monday 2026-12-14, one entry per day lived. */
    private fun week(vararg minutes: Int): Map<LocalDate, Int> {
        val first = LocalDate.of(2026, 12, 14)
        return minutes.withIndex().associate { (i, m) -> first.plusDays(i.toLong()) to m }
    }

    private fun day(dayOfMonth: Int) = LocalDate.of(2026, 12, dayOfMonth)

    // iOS: WeekStripTests.swift friday
    @Test
    fun `friday four days kept, today to do, the weekend to come`() {
        val strip = WeekStrip.of(week(40, 31, 30, 55, 12), Goal(30, allDays), day(18))
        val kept = WeekDayState.Kept
        val upcoming = WeekDayState.Upcoming
        assertEquals(listOf(kept, kept, kept, kept, WeekDayState.Today, upcoming, upcoming), states(strip))
        assertEquals(listOf(false, false, false, false, true, false, false), strip.days.map { it.isToday })
        assertEquals(day(14), strip.days.first().date)
        assertEquals(day(20), strip.days.last().date)
        assertEquals(KeptDays(4), strip.keptDays)
        assertEquals(PlannedDays(7), strip.plannedDays)
    }

    // iOS: WeekStripTests.swift missedAndRest
    @Test
    fun `a missed day and a rest day read apart, only active days count`() {
        val strip = WeekStrip.of(week(45, 5, 30, 35), Goal(30, workWeek), day(17))
        val upcoming = WeekDayState.Upcoming
        assertEquals(
            listOf(WeekDayState.Kept, WeekDayState.Missed, WeekDayState.Kept, WeekDayState.Kept, upcoming, upcoming, upcoming),
            states(strip),
        )
        assertTrue(strip.days[3].isToday)
        assertEquals(KeptDays(3), strip.keptDays)
        assertEquals(PlannedDays(5), strip.plannedDays)
    }

    // iOS: WeekStripTests.swift restDay
    @Test
    fun `today on a rest day under goal is today, not rest`() {
        val strip = WeekStrip.of(week(30, 30, 30, 30, 30, 50, 0), Goal(30, workWeek), day(20))
        val kept = WeekDayState.Kept
        assertEquals(listOf(kept, kept, kept, kept, kept, WeekDayState.Rest, WeekDayState.Today), states(strip))
        assertEquals(KeptDays(5), strip.keptDays)
        assertEquals(PlannedDays(5), strip.plannedDays)
    }

    // iOS: WeekStripTests.swift mondayKept
    @Test
    fun `monday goal reached is kept and still today`() {
        val strip = WeekStrip.of(week(32), Goal(30, allDays), day(14))
        assertEquals(7, strip.days.size)
        assertEquals(WeekDayState.Kept, strip.days.first().state)
        assertTrue(strip.days.first().isToday)
        assertEquals(KeptDays(1), strip.keptDays)
    }

    // iOS: WeekStripTests.swift noActiveDays
    @Test
    fun `no active day set means every day is planned`() {
        val strip = WeekStrip.of(week(0, 0, 0), Goal(30, emptySet()), day(16))
        val upcoming = WeekDayState.Upcoming
        assertEquals(
            listOf(WeekDayState.Missed, WeekDayState.Missed, WeekDayState.Today, upcoming, upcoming, upcoming, upcoming),
            states(strip),
        )
        assertEquals(PlannedDays(7), strip.plannedDays)
    }

    @Test
    fun `monday starts the week`() {
        val strip = WeekStrip.of(emptyMap(), weekdays, monday)
        assertEquals(7, strip.days.size)
        assertEquals(monday, strip.days.first().date)
        assertTrue(strip.days.first().isToday)
    }
}
