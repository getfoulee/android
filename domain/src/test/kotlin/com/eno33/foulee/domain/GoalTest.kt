package com.eno33.foulee.domain

import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalTest {
    @Test
    fun `a new install starts at 6000 steps, 20 minutes, Monday to Friday`() {
        assertEquals(Steps(6_000), Goal.Default.steps)
        assertEquals(20, Goal.Default.minutes)
        assertEquals(DayOfWeek.entries.take(5).toSet(), Goal.Default.activeDays)
    }

    @Test
    fun `the step choices run from 2000 to 15000 by 500`() {
        assertEquals((2_000..15_000 step 500).toList(), Goal.StepChoices.toList())
        assertEquals(27, Goal.StepChoices.count())
    }

    @Test
    fun `the default steps are one of the step choices`() {
        assertTrue(Goal.Default.steps.count in Goal.StepChoices)
    }

    @Test
    fun `the steps goal is met when reached`() {
        val goal = Goal(20, emptySet(), Steps(8_000))
        assertFalse(goal.reachesSteps(Steps(7_999)))
        assertTrue(goal.reachesSteps(Steps(8_000)))
        assertTrue(goal.reachesSteps(Steps(12_000)))
    }

    @Test
    fun `a goal of zero steps is never met`() {
        assertFalse(Goal(20, emptySet(), Steps(0)).reachesSteps(Steps(0)))
    }

    @Test
    fun `a rest day is moved on with any minute`() {
        assertTrue(movedOnRestDay(1, null, Goal.Default, saturday))
        assertTrue(movedOnRestDay(1, Steps(0), Goal.Default, saturday))
    }

    @Test
    fun `a rest day is moved on with steps at or above the goal`() {
        assertTrue(movedOnRestDay(0, Steps(6_000), Goal.Default, saturday))
        assertTrue(movedOnRestDay(0, Steps(9_000), Goal.Default, saturday))
    }

    @Test
    fun `a rest day is not moved on with no minute and steps unknown or under the goal`() {
        assertFalse(movedOnRestDay(0, null, Goal.Default, saturday))
        assertFalse(movedOnRestDay(0, Steps(5_999), Goal.Default, saturday))
    }

    @Test
    fun `a zero steps goal is never reached`() {
        assertFalse(movedOnRestDay(0, Steps(100), Goal(20, setOf(DayOfWeek.MONDAY), Steps(0)), saturday))
    }

    @Test
    fun `an active day is never a rest day moved on`() {
        assertFalse(movedOnRestDay(30, Steps(9_000), Goal.Default, monday))
    }

    private val saturday = LocalDate.of(2026, 12, 26)
    private val monday = LocalDate.of(2026, 12, 28)
}
