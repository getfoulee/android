package com.eno33.foulee.domain

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

// iOS source: FouleeDomain/Sources/Shared/DurationFormatting.swift, `durationText(minutes:locale:)`.
class DurationTextTest {
    private fun fr(minutes: Int) = durationText(minutes, Locale.FRENCH)
    private fun en(minutes: Int) = durationText(minutes, Locale.ENGLISH)

    @Test
    fun `under an hour is minutes`() {
        assertEquals("45 min", fr(45))
        assertEquals("45 min", en(45))
        assertEquals("0 min", fr(0))
    }

    @Test
    fun `whole hours drop the minutes`() {
        assertEquals("1 h", fr(60))
        assertEquals("6 h", fr(360))
        assertEquals("1 hr", en(60))
    }

    @Test
    fun `hours and minutes pad the minutes in French only`() {
        assertEquals("1 h 05", fr(65))
        assertEquals("1 h 08", fr(68))
        assertEquals("1 h 15", fr(75))
        assertEquals("1 hr, 5 min", en(65))
        assertEquals("1 hr, 8 min", en(68))
    }

    @Test
    fun `a negative count reads as zero`() {
        assertEquals("0 min", fr(-5))
    }
}

class SpokenDurationTest {
    @Test
    fun `under an hour is minutes only`() {
        assertEquals(SpokenDuration.Minutes(0), spokenDuration(0))
        assertEquals(SpokenDuration.Minutes(59), spokenDuration(59))
    }

    @Test
    fun `whole hours drop the minutes`() {
        assertEquals(SpokenDuration.Hours(1), spokenDuration(60))
        assertEquals(SpokenDuration.Hours(2), spokenDuration(120))
    }

    @Test
    fun `hours and minutes keep both`() {
        assertEquals(SpokenDuration.HoursMinutes(1, 8), spokenDuration(68))
    }

    @Test
    fun `a negative duration is zero`() {
        assertEquals(SpokenDuration.Minutes(0), spokenDuration(-5))
    }
}
