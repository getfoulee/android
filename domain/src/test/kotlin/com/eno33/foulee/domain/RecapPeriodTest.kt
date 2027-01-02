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
        assertEquals(week(d(2026, 12, 21)), week(d(2026, 12, 28)).earlier())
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

    @Test fun `oldest ignores a readable limit after today`() {
        assertEquals(month(d(2026, 12, 1), today), RecapPeriod.oldest(PeriodKind.Month, today, d(2027, 1, 5)))
        assertEquals(week(d(2026, 12, 21), today), RecapPeriod.oldest(PeriodKind.Week, today, d(2027, 1, 5)))
    }

    @Test fun `iOS daysToCome on a Sunday the week is whole and compared with the whole previous week`() {
        val sunday = RecapPeriod.current(PeriodKind.Week, d(2026, 10, 11))
        assertEquals(week(d(2026, 10, 5), d(2026, 10, 11)), sunday)
        assertEquals(week(d(2026, 9, 28), d(2026, 10, 4)), sunday.comparedWith())
    }

    // Cases of the iOS RecapTests (4e8c9d2) on the dates of the iOS file.
    // Out of scope (APIs not in this story): daysToCome, monthDaysToCome, hasEarlier, containing, lastCompleted, title.
    private val saturday = d(2026, 10, 10)

    @Test fun `iOS weekSoFar and currentPeriods`() {
        val week = RecapPeriod.current(PeriodKind.Week, saturday)
        assertEquals(week(d(2026, 10, 5), saturday), week)
        assertEquals(week(d(2026, 9, 28), d(2026, 10, 3)), week.comparedWith())
        val month = RecapPeriod.current(PeriodKind.Month, saturday)
        assertEquals(month(d(2026, 10, 1), saturday), month)
        assertTrue(month.isInProgress(saturday))
    }

    @Test fun `iOS previousWeek lastWeek and onMonday`() {
        val lastWeek = RecapPeriod.current(PeriodKind.Week, saturday).earlier()
        assertEquals(week(d(2026, 9, 28)), lastWeek)
        assertEquals(week(d(2026, 9, 21)), lastWeek.comparedWith())
        assertEquals(week(d(2026, 9, 28)), RecapPeriod.current(PeriodKind.Week, d(2026, 10, 5)).earlier())
    }

    @Test fun `iOS lastMonth`() {
        val sept = RecapPeriod.current(PeriodKind.Month, d(2026, 10, 1)).earlier()
        assertEquals(month(d(2026, 9, 1), d(2026, 9, 30)), sept)
        assertEquals(month(d(2026, 8, 1), d(2026, 8, 31)), sept.comparedWith())
    }

    @Test fun `iOS monthSoFarComparesTheSameDays`() {
        assertEquals(month(d(2026, 9, 1), d(2026, 9, 10)), RecapPeriod.current(PeriodKind.Month, saturday).comparedWith())
    }

    @Test fun `iOS monthSoFarComparisonIsCut`() {
        assertEquals(month(d(2027, 2, 1), d(2027, 2, 28)), RecapPeriod.current(PeriodKind.Month, d(2027, 3, 30)).comparedWith())
    }

    @Test fun `iOS wholeMonthComparesTheWholeMonthBefore`() {
        assertEquals(month(d(2026, 8, 1), d(2026, 8, 31)), month(d(2026, 9, 1), d(2026, 9, 30)).comparedWith())
    }

    @Test fun `iOS earlierWeek and earlierMonth`() {
        val w = RecapPeriod.current(PeriodKind.Week, saturday).earlier()
        assertEquals(week(d(2026, 9, 28)), w)
        assertFalse(w.isInProgress(saturday))
        assertEquals(month(d(2026, 9, 1), d(2026, 9, 30)), RecapPeriod.current(PeriodKind.Month, saturday).earlier())
    }

    @Test fun `iOS laterStopsAtToday`() {
        val sept = month(d(2026, 9, 1), d(2026, 9, 30))
        val forward = sept.later(saturday)
        assertEquals(RecapPeriod.current(PeriodKind.Month, saturday), forward)
        assertNull(forward?.later(saturday))
        assertEquals(sept, sept.earlier().later(saturday))
    }

    @Test fun `iOS history`() {
        assertEquals(month(d(2025, 11, 1), d(2025, 11, 30)), RecapPeriod.oldest(PeriodKind.Month, saturday, null))
        assertEquals(week(d(2025, 10, 27)), RecapPeriod.oldest(PeriodKind.Week, saturday, null))
    }

    @Test fun `the week holding a past date is the whole week`() {
        assertEquals(week(d(2026, 12, 14)), RecapPeriod.weekFrom(d(2026, 12, 14), today))
        assertEquals(week(d(2026, 12, 14)), RecapPeriod.weekFrom(d(2026, 12, 17), today))
    }

    @Test fun `a week not over yet is the week in progress`() {
        assertEquals(week(d(2026, 12, 21), today), RecapPeriod.weekFrom(d(2026, 12, 21), today))
        assertEquals(week(d(2026, 12, 21), today), RecapPeriod.weekFrom(d(2026, 12, 28), today))
    }
}
