package com.eno33.foulee.domain

import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class StreakAnchorTest {
    private val today = LocalDate.of(2026, 12, 28) // a Monday
    private val weekdays = Goal(20, setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY))

    private fun history(first: LocalDate, minutes: Int = 30) =
        daysBetween(first, today).associateWith { minutes }

    @Test
    fun `an anchor ten years old gives the same streak as one a month before the history`() {
        val first = today.minusDays(378)
        val days = history(first)
        listOf(Goal(20, emptySet()), weekdays).forEach { goal ->
            assertEquals(
                Streak.of(days, goal, today, first.minusDays(30)),
                Streak.of(days, goal, today, today.minusYears(10)),
            )
        }
    }

    @Test
    fun `an anchor after a run of rest days still sees the active day before it`() {
        // History starts on a Sunday: Thu to Sat are rest days, Wednesday 4 days back is active.
        val first = LocalDate.of(2026, 12, 6)
        val days = history(first)
        assertEquals(
            Streak.of(days, weekdays, today, first.minusDays(30)),
            Streak.of(days, weekdays, today, today.minusYears(10)),
        )
        assertEquals(false, Streak.of(days, weekdays, today, today.minusYears(10)).isAtLeast)
    }

    @Test(timeout = 1000)
    fun `a far anchor builds no map larger than the history`() {
        val days = history(today.minusDays(10))
        assertEquals(Streak(11, 11, false), Streak.of(days, Goal(20, emptySet()), today, today.minusYears(100_000)))
    }

    @Test
    fun `an empty history does not break a far anchor`() {
        assertEquals(Streak(0, 0, false), Streak.of(emptyMap(), weekdays, today, today.minusYears(10)))
    }
}
