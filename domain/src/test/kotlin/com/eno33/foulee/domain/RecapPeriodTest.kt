package com.eno33.foulee.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecapPeriodTest {
    private val today = LocalDate.of(2026, 12, 23)

    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day)
    private fun week(first: LocalDate, last: LocalDate = first.plusDays(6)) = RecapPeriod(PeriodKind.Week, first, last)
    private fun month(first: LocalDate, last: LocalDate) = RecapPeriod(PeriodKind.Month, first, last)

    @Test fun `current week runs Monday to today`() {
        assertEquals(week(d(2026, 12, 21), today), RecapPeriod.current(PeriodKind.Week, today))
    }

    @Test fun `current week on a Monday is one day`() {
        assertEquals(week(d(2026, 12, 21), d(2026, 12, 21)), RecapPeriod.current(PeriodKind.Week, d(2026, 12, 21)))
    }

    @Test fun `current month runs from the 1st to today`() {
        assertEquals(month(d(2026, 12, 1), today), RecapPeriod.current(PeriodKind.Month, today))
    }

    @Test fun `period in progress is detected`() {
        assertTrue(RecapPeriod.current(PeriodKind.Week, today).isInProgress(today))
        assertTrue(RecapPeriod.current(PeriodKind.Month, today).isInProgress(today))
        assertFalse(week(d(2026, 12, 14)).isInProgress(today))
    }

    @Test fun `earlier of the week in progress is the whole previous week`() {
        assertEquals(week(d(2026, 12, 14)), RecapPeriod.current(PeriodKind.Week, today).earlier())
    }

    @Test fun `earlier of a month is the whole previous month`() {
        assertEquals(month(d(2026, 11, 1), d(2026, 11, 30)), RecapPeriod.current(PeriodKind.Month, today).earlier())
    }

    @Test fun `later of the period in progress is null`() {
        assertNull(RecapPeriod.current(PeriodKind.Week, today).later(today))
        assertNull(RecapPeriod.current(PeriodKind.Month, today).later(today))
    }

    @Test fun `later reaching the week holding today cuts it at today`() {
        assertEquals(week(d(2026, 12, 21), today), week(d(2026, 12, 14)).later(today))
    }

    @Test fun `later of a past week is the whole next week`() {
        assertEquals(week(d(2026, 12, 14)), week(d(2026, 12, 7)).later(today))
    }

    @Test fun `later of a past month reaching this month cuts it at today`() {
        assertEquals(month(d(2026, 12, 1), today), month(d(2026, 11, 1), d(2026, 11, 30)).later(today))
    }

    @Test fun `later across the year change`() {
        assertEquals(week(d(2026, 12, 28)), week(d(2026, 12, 21)).later(d(2027, 1, 5)))
        assertEquals(week(d(2026, 12, 28)).earlier(), week(d(2026, 12, 21)))
    }

    @Test fun `week of the year change spans two years`() {
        val w = RecapPeriod.current(PeriodKind.Week, d(2027, 1, 3))
        assertEquals(week(d(2026, 12, 28), d(2027, 1, 3)), w)
        assertEquals(week(d(2026, 12, 21)), w.earlier())
    }

    @Test fun `week in progress is compared with the same days a week before`() {
        val saturday = d(2026, 12, 26)
        assertEquals(week(d(2026, 12, 14), d(2026, 12, 19)), RecapPeriod.current(PeriodKind.Week, saturday).comparedWith())
    }

    @Test fun `whole week is compared with the whole previous week`() {
        assertEquals(week(d(2026, 12, 7)), week(d(2026, 12, 14)).comparedWith())
    }

    @Test fun `month in progress is compared with the same number of days`() {
        val p = RecapPeriod.current(PeriodKind.Month, d(2026, 12, 29))
        assertEquals(month(d(2026, 11, 1), d(2026, 11, 29)), p.comparedWith())
    }

    @Test fun `previous month shorter than the period is cut at its last day`() {
        val p = RecapPeriod.current(PeriodKind.Month, d(2026, 3, 31))
        assertEquals(month(d(2026, 2, 1), d(2026, 2, 28)), p.comparedWith())
    }

    @Test fun `whole month is compared with the whole previous month`() {
        assertEquals(month(d(2026, 11, 1), d(2026, 11, 30)), month(d(2026, 12, 1), d(2026, 12, 31)).comparedWith())
    }

    @Test fun `leap February`() {
        val feb = RecapPeriod.current(PeriodKind.Month, d(2028, 2, 29))
        assertEquals(month(d(2028, 2, 1), d(2028, 2, 29)), feb)
        assertEquals(month(d(2028, 1, 1), d(2028, 1, 31)), feb.comparedWith())
        assertEquals(month(d(2028, 1, 1), d(2028, 1, 15)), RecapPeriod.current(PeriodKind.Month, d(2028, 2, 15)).comparedWith())
        assertEquals(month(d(2028, 2, 1), d(2028, 2, 29)), month(d(2028, 3, 1), d(2028, 3, 31)).earlier())
        assertEquals(month(d(2028, 2, 1), d(2028, 2, 29)), month(d(2028, 1, 1), d(2028, 1, 31)).later(d(2028, 6, 1)))
    }

    @Test fun `oldest month without a readable limit is twelve months back`() {
        assertEquals(month(d(2026, 1, 1), d(2026, 1, 31)), RecapPeriod.oldest(PeriodKind.Month, today, null))
    }

    @Test fun `oldest week is the week holding the first day of that month`() {
        assertEquals(week(d(2025, 12, 29)), RecapPeriod.oldest(PeriodKind.Week, today, null))
    }

    @Test fun `oldest follows a later readable limit`() {
        assertEquals(week(d(2026, 11, 23)), RecapPeriod.oldest(PeriodKind.Week, today, d(2026, 11, 25)))
        assertEquals(month(d(2026, 11, 1), d(2026, 11, 30)), RecapPeriod.oldest(PeriodKind.Month, today, d(2026, 11, 25)))
    }

    @Test fun `oldest ignores a readable limit older than the history`() {
        assertEquals(month(d(2026, 1, 1), d(2026, 1, 31)), RecapPeriod.oldest(PeriodKind.Month, today, d(2020, 5, 5)))
    }

    @Test fun `oldest when the limit is in the month in progress is cut at today`() {
        assertEquals(month(d(2026, 12, 1), today), RecapPeriod.oldest(PeriodKind.Month, today, d(2026, 12, 10)))
    }
}
