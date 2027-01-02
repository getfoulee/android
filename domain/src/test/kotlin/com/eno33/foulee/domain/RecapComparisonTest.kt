package com.eno33.foulee.domain

import java.time.LocalDate
import java.util.Locale
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue

class RecapComparisonTest {
    private val fr = Locale.FRENCH
    private val en = Locale.US

    @Test fun `a change is a fraction of what came before`() {
        assertEquals(0.12, RecapComparison.change(100.0, 112.0) ?: Double.NaN, 1e-12)
        assertEquals(-0.5, RecapComparison.change(100.0, 50.0))
    }

    @Test fun `no change without a before`() {
        assertNull(RecapComparison.change(0.0, 50.0))
    }

    @Test fun `what is left to match`() {
        assertEquals(32.0, RecapComparison.remaining(10.0, 42.0))
    }

    @Test fun `nothing left once matched or passed`() {
        assertNull(RecapComparison.remaining(42.0, 42.0))
        assertNull(RecapComparison.remaining(50.0, 42.0))
    }

    @Test fun `the change is shown unless a period in progress still has something to match`() {
        assertTrue(RecapComparison.showsChange(now = 50.0, before = 42.0, isInProgress = true))
        assertFalse(RecapComparison.showsChange(now = 10.0, before = 42.0, isInProgress = true))
        assertTrue(RecapComparison.showsChange(now = 10.0, before = 42.0, isInProgress = false))
        assertFalse(RecapComparison.showsChange(now = 10.0, before = 0.0, isInProgress = false))
    }

    @Test fun `a range names its days`() {
        val week = RecapPeriod(PeriodKind.Week, LocalDate.of(2026, 9, 28), LocalDate.of(2026, 9, 29))
        assertEquals("Du 28 sept. au 29 sept.", RecapComparison.span(week, fr))
        assertEquals("Sep 28 – Sep 29", RecapComparison.span(week, en))
    }

    @Test fun `a single day is named alone`() {
        val day = RecapPeriod(PeriodKind.Week, LocalDate.of(2026, 10, 5), LocalDate.of(2026, 10, 5))
        assertEquals("Le 5 oct.", RecapComparison.span(day, fr))
        assertEquals("Oct 5", RecapComparison.span(day, en))
    }

    @Test fun `the compared days of a week in progress`() {
        val tuesday = RecapPeriod.current(PeriodKind.Week, LocalDate.of(2026, 10, 6))
        assertEquals("Du 28 sept. au 29 sept.", RecapComparison.span(tuesday.comparedWith(), fr))
        val monday = RecapPeriod.current(PeriodKind.Week, LocalDate.of(2026, 10, 5))
        assertEquals("Le 28 sept.", RecapComparison.span(monday.comparedWith(), fr))
        assertEquals("Le 5 oct.", RecapComparison.span(monday, fr))
    }
}
