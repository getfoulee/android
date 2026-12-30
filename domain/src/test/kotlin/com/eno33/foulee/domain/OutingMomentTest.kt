package com.eno33.foulee.domain

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class OutingMomentTest {
    private val paris = ZoneId.of("Europe/Paris")

    private fun at(day: Int, hour: Int, minute: Int = 0): Instant =
        ZonedDateTime.of(2026, 12, day, hour, minute, 0, 0, paris).toInstant()

    private fun moment(start: Instant, now: Instant = at(15, 20)) = OutingMoment.of(start, now.atZone(paris).toLocalDate(), paris)

    // iOS source: FouleeDomainTests/OutingMomentTests.swift, "recent".
    @Test
    fun todayByPartOfDay() {
        assertEquals(OutingMoment.Today(DayPart.Morning), moment(at(15, 8)))
        assertEquals(OutingMoment.Today(DayPart.Evening), moment(at(15, 19)))
    }

    // Afternoon is from iOS "recent"; Evening comes from the criteria of issue #137.
    @Test
    fun yesterdayByPartOfDay() {
        assertEquals(OutingMoment.Yesterday(DayPart.Afternoon), moment(at(14, 14)))
        assertEquals(OutingMoment.Yesterday(DayPart.Evening), moment(at(14, 19)))
    }

    // Issue #137 criteria: hour boundaries of OutingMoment.swift (hour < 12, hour < 18).
    @Test
    fun partBoundaries() {
        val now = at(15, 22)
        assertEquals(OutingMoment.Today(DayPart.Morning), moment(at(15, 8, 10), now))
        assertEquals(OutingMoment.Today(DayPart.Morning), moment(at(15, 11, 59), now))
        assertEquals(OutingMoment.Today(DayPart.Afternoon), moment(at(15, 12), now))
        assertEquals(OutingMoment.Today(DayPart.Afternoon), moment(at(15, 17, 59), now))
        assertEquals(OutingMoment.Today(DayPart.Evening), moment(at(15, 18), now))
    }

    // iOS source: OutingMomentTests.swift, "older" (Saturday 12 from Tuesday 15).
    @Test
    fun thisWeekByDay() {
        assertEquals(OutingMoment.ThisWeek(DayOfWeek.SATURDAY), moment(at(12, 9)))
        assertEquals(OutingMoment.ThisWeek(DayOfWeek.WEDNESDAY), moment(at(9, 9)))
    }

    // iOS source: OutingMomentTests.swift, "older" (1 December, 14 days back); 7 days is the cut (days < 7).
    @Test
    fun earlierAsDate() {
        assertEquals(OutingMoment.Earlier(LocalDate.of(2026, 12, 1)), moment(at(1, 9)))
        assertEquals(OutingMoment.Earlier(LocalDate.of(2026, 12, 8)), moment(at(8, 9)))
    }

    // iOS OutingMoment.swift: `days < 7` has no lower bound, so a start after `now` is ThisWeek.
    @Test
    fun startAfterNowIsThisWeek() {
        assertEquals(OutingMoment.ThisWeek(DayOfWeek.WEDNESDAY), moment(at(16, 9)))
    }

    // iOS source: OutingMoment.swift uses the calendar zone for the day and the hour.
    @Test
    fun usesTheZoneForDayAndPart() {
        val start = Instant.parse("2026-12-14T23:30:00Z") // 00:30 on the 15th in Paris
        assertEquals(OutingMoment.Today(DayPart.Morning), moment(start))
    }
}
