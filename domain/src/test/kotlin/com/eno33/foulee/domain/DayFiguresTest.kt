package com.eno33.foulee.domain

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

/** The example cases live in `contract/day-figures.json`; this file keeps the guards and the cases it cannot hold. */
class DayFiguresTest {
    private val french = Locale.FRANCE
    private val bad = listOf(Double.NaN, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY, -1.0, -0.0)

    private fun tag(value: String) = Locale.forLanguageTag(value)

    private fun km(metres: Double, locale: String) = distanceText(Distance(metres), tag(locale))

    private fun spoken(metres: Double, locale: String) = spokenDistanceText(Distance(metres), tag(locale))

    @Test
    fun `miles divide kilometres by the mile length like iOS so a tie rounds the same`() {
        // metres / 1609.344 gives 68.75 (rounds to 68.8), (metres / 1000) / 1.609344 gives 68.74999999999999
        assertEquals("68.7 mi", km(110642.4, "en-US"))
    }

    @Test
    fun `a bad distance reads as zero`() {
        for (value in bad) assertEquals("0,0 km", distanceText(Distance(value), french))
    }

    @Test
    fun `a bad energy reads as zero`() {
        for (value in bad) assertEquals("0 kcal", energyText(Energy(value), french))
    }

    @Test
    fun `a locale with no region is metric`() {
        // Android-only fallback: iOS would say US here, but it never sees a locale with no region.
        assertEquals(UnitSystem.Metric, UnitSystem.of(Locale.ENGLISH))
    }

    @Test
    fun `steps in Canadian French use the fr-CA grouping separator`() {
        // not verified on iOS; U+00A0 is the JVM CLDR value, Android ICU not verified
        assertEquals("5\u00A0240", stepsText(Steps(5240), Locale.CANADA_FRENCH))
    }

    @Test
    fun `English with a French region is metric`() {
        // not in the contract: the decimal separator of en-FR depends on the CLDR version
        assertEquals("4.1 km", km(4100.0, "en-FR"))
    }

    @Test
    fun `distance rounds the shortest decimal half to even like ICU`() {
        // The JDK rounds the exact binary value and would give 4,3 / 1,1 / 2,5 here.
        assertEquals("4,4 km", km(4350.0, "fr-FR"))
        assertEquals("1,0 km", km(1050.0, "fr-FR"))
        assertEquals("2.4 km", km(2450.0, "en-GB-u-ms-metric"))
        assertEquals("4,2 km", km(4250.0, "fr-FR"))
        assertEquals("2.2 mi", km(1609.344 * 2.25, "en-US"))
    }

    @Test
    fun `a spoken distance without a decimal and in another English region`() {
        // the other spoken cases are in the contract
        assertEquals("2.6 miles", spoken(4_184.0, "en-US"))
        assertEquals("1 kilomètre", spoken(1_000.0, "fr-FR"))
        assertEquals("4 kilometers", spoken(4_000.0, "en-US-u-ms-metric"))
        assertEquals("4.2 kilometres", spoken(4_200.0, "en-AU"))
    }
}
