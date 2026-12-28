package com.eno33.foulee.domain

import java.time.DayOfWeek
import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SUNDAY
import java.time.DayOfWeek.TUESDAY
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DayToggleTest {
    @Test
    fun `toggling adds a missing day and removes a present one`() {
        assertEquals(setOf(MONDAY, TUESDAY, FRIDAY), setOf(MONDAY, FRIDAY).toggling(TUESDAY))
        assertEquals(setOf(MONDAY), setOf(MONDAY, FRIDAY).toggling(FRIDAY))
    }

    @Test
    fun `without the guard the last day can be removed`() {
        assertEquals(emptySet<DayOfWeek>(), setOf(SUNDAY).toggling(SUNDAY))
    }

    @Test
    fun `with the guard the last day stays`() {
        assertEquals(setOf(SUNDAY), setOf(SUNDAY).toggling(SUNDAY, keepingOne = true))
        assertEquals(setOf(MONDAY, SUNDAY), setOf(SUNDAY).toggling(MONDAY, keepingOne = true))
        assertEquals(setOf(MONDAY), setOf(MONDAY, SUNDAY).toggling(SUNDAY, keepingOne = true))
    }

    @Test
    fun `minute choices go from 10 to 60 by 5`() {
        assertEquals((10..60 step 5).toList(), Goal.MinuteChoices.toList())
        assertEquals(11, Goal.MinuteChoices.count())
        assertTrue(Goal.Default.minutes in Goal.MinuteChoices)
        assertFalse(0 in Goal.MinuteChoices)
    }
}
