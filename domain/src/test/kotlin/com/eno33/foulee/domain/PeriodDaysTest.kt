package com.eno33.foulee.domain

import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PeriodDaysTest {
    private val monday = LocalDate.of(2026, 12, 14)
    private val tuesday = monday.plusDays(1)
    private val goal = Goal(30, setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY))

    private fun week(minutes: Map<LocalDate, Int>, today: LocalDate, from: LocalDate? = null, goal: Goal = this.goal) =
        PeriodDays.of(RecapPeriod.current(PeriodKind.Week, today), minutes, goal, today, from)

    @Test
    fun weekInProgress() {
        val result = week(mapOf(monday to 42, tuesday to 18), today = tuesday)
        assertEquals(60, result.minutes)
        assertEquals(KeptDays(1), result.kept)
        assertEquals(PlannedDays(2), result.planned)
        assertEquals(monday, result.bestDay?.date)
        assertEquals(listOf(PeriodDayState.Kept, PeriodDayState.Today), result.days.map { it.state })
    }

    @Test
    fun restDaysAreNeitherMissedNorPlanned() {
        val result = week(emptyMap(), today = monday.plusDays(6))
        assertEquals(PeriodDayState.Missed, result.days[0].state)
        assertEquals(List(4) { PeriodDayState.Rest }, result.days.subList(2, 6).map { it.state })
        assertEquals(PlannedDays(2), result.planned)
    }

    @Test
    fun daysBeforeReadableAreUnknown() {
        val result = week(mapOf(monday to 99, tuesday to 99), today = monday.plusDays(2), from = monday.plusDays(2))
        assertEquals(List(2) { PeriodDay(monday.plusDays(it.toLong()), null, PeriodDayState.Unknown) }, result.days.take(2))
        assertEquals(0, result.minutes)
        assertEquals(KeptDays(0), result.kept)
        assertEquals(PlannedDays(0), result.planned)
        assertNull(result.bestDay)
    }

    @Test
    fun emptyWeek() {
        val result = week(emptyMap(), today = monday.plusDays(6))
        assertEquals(0, result.minutes)
        assertEquals(KeptDays(0), result.kept)
        assertNull(result.bestDay)
    }

    @Test
    fun bestDayTieTakesEarliest() {
        assertEquals(monday, week(mapOf(monday to 20, tuesday to 20), today = tuesday).bestDay?.date)
    }

    @Test
    fun upcomingDaysHaveNoMinutes() {
        val upcoming = PeriodDays.of(RecapPeriod(PeriodKind.Week, monday, monday.plusDays(6)), emptyMap(), goal, monday, null)
            .days.last()
        assertEquals(PeriodDay(monday.plusDays(6), null, PeriodDayState.Upcoming), upcoming)
    }

    @Test
    fun monthAcrossDstChangeSumsItsDays() {
        val today = LocalDate.of(2026, 11, 2)
        val october = RecapPeriod(PeriodKind.Month, LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31))
        val minutes = (1..31).associate { LocalDate.of(2026, 10, it) to it }
        val result = PeriodDays.of(october, minutes, Goal.Default, today, null)
        assertEquals(31, result.days.size)
        assertEquals(minutes.values.sum(), result.minutes)
        assertEquals(LocalDate.of(2026, 10, 31), result.bestDay?.date)
    }
}
