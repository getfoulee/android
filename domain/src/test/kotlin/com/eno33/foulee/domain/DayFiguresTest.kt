package com.eno33.foulee.domain

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class DayFiguresTest {
    private val french = Locale.FRANCE
    private val bad = listOf(Double.NaN, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY, -1.0, -0.0)

    @Test
    fun `a bad distance reads as zero`() {
        for (value in bad) assertEquals("0,0 km", distanceText(Distance(value), french))
    }

    @Test
    fun `a bad energy reads as zero`() {
        for (value in bad) assertEquals("0 kcal", energyText(Energy(value), french))
    }

    @Test
    fun `a locale choice of the system wins over the region`() {
        assertEquals(UnitSystem.Us, UnitSystem.of(Locale.forLanguageTag("fr-FR-u-ms-ussystem")))
        assertEquals(UnitSystem.Uk, UnitSystem.of(Locale.forLanguageTag("fr-FR-u-ms-uksystem")))
        assertEquals(UnitSystem.Metric, UnitSystem.of(Locale.forLanguageTag("en-US-u-ms-metric")))
        assertEquals(UnitSystem.Metric, UnitSystem.of(Locale.ENGLISH))
    }
}
