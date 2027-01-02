package com.eno33.foulee.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class MondayOfWeekTest {
    @Test fun `a Monday is its own week start`() {
        assertEquals(LocalDate.of(2026, 10, 5), LocalDate.of(2026, 10, 5).mondayOfWeek())
    }

    @Test fun `a Sunday belongs to the week that began six days before`() {
        assertEquals(LocalDate.of(2026, 10, 5), LocalDate.of(2026, 10, 11).mondayOfWeek())
    }

    @Test fun `a day across the year change starts in the previous year`() {
        assertEquals(LocalDate.of(2026, 12, 28), LocalDate.of(2027, 1, 3).mondayOfWeek())
    }
}
