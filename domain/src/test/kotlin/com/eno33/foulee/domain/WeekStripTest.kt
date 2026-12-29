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
        assertEquals(1, strip.keptDays)
        assertEquals(5, strip.plannedDays)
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
    fun `rest day is neither kept nor planned`() {
        val goal = Goal(30, setOf(DayOfWeek.MONDAY))
        val sunday = monday.plusDays(6)
        val strip = WeekStrip.of(mapOf(monday.plusDays(5) to 90), goal, sunday)
        assertEquals(WeekDayState.Rest, strip.days[5].state)
        assertEquals(1, strip.plannedDays)
        assertEquals(0, strip.keptDays)
    }

    @Test
    fun `zero goal keeps nothing`() {
        val strip = WeekStrip.of(mapOf(monday to 50), Goal(0, Goal.Default.activeDays), tuesday)
        assertFalse(strip.days.any { it.state == WeekDayState.Kept })
    }

    @Test
    fun `no chosen day means every day is planned`() {
        assertEquals(7, WeekStrip.of(emptyMap(), Goal(30, emptySet()), tuesday).plannedDays)
    }

    @Test
    fun `monday starts the week`() {
        val strip = WeekStrip.of(emptyMap(), weekdays, monday)
        assertEquals(7, strip.days.size)
        assertEquals(monday, strip.days.first().date)
        assertTrue(strip.days.first().isToday)
    }
}
