package com.eno33.foulee.domain

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class DayFiguresTest {
    private val french = Locale.FRANCE
    private val bad = listOf(Double.NaN, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY, -1.0, -0.0)

    private fun tag(value: String) = Locale.forLanguageTag(value)

    private fun km(metres: Double, locale: String) = distanceText(Distance(metres), tag(locale))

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
    fun `a locale choice of the system wins over the region`() {
        // iOS: UnitSystemTests.chosenSystem
        assertEquals(UnitSystem.Us, UnitSystem.of(Locale.forLanguageTag("fr-FR-u-ms-ussystem")))
        assertEquals(UnitSystem.Uk, UnitSystem.of(Locale.forLanguageTag("fr-FR-u-ms-uksystem")))
        assertEquals(UnitSystem.Metric, UnitSystem.of(Locale.forLanguageTag("en-US-u-ms-metric")))
        // Android-only fallback: iOS would say US here, but it never sees a locale with no region.
        assertEquals(UnitSystem.Metric, UnitSystem.of(Locale.ENGLISH))
    }

    @Test
    fun `steps are grouped by language`() {
        // iOS: LocaleFormattingTests.grouped (U+202F in French)
        assertEquals("4 218", stepsText(Steps(4218), french))
        assertEquals("4,218", stepsText(Steps(4218), Locale.US))
        // not verified on iOS
        assertEquals("240", stepsText(Steps(240), french))
        assertEquals("0", stepsText(Steps(-5), french))
    }

    @Test
    fun `the steps track reads steps and goal`() {
        // not verified on iOS as a whole string; words from Localizable.xcstrings and GoalTracks.swift
        assertEquals("5 240 / 8 000 pas", stepsTrackText(Steps(5240), Steps(8000), french))
        assertEquals("5,240 / 8,000 steps", stepsTrackText(Steps(5240), Steps(8000), Locale.US))
        assertEquals("0 / 6 000 pas", stepsTrackText(Steps(0), Steps(6000), french))
    }


    @Test
    fun `the unknown steps track uses the same word as the known one`() {
        assertEquals("— / 8\u202f000 pas", stepsTrackUnknownText(Steps(8000), french))
        assertEquals("— / 8,000 steps", stepsTrackUnknownText(Steps(8000), Locale.US))
        for (locale in listOf(french, Locale.US, Locale.UK, Locale.CANADA_FRENCH)) {
            val known = stepsTrackText(Steps(1), Steps(8000), locale).substringAfterLast(' ')
            assertEquals(known, stepsTrackUnknownText(Steps(8000), locale).substringAfterLast(' '))
        }
    }
    @Test
    fun `distance follows the unit system of the region`() {
        // iOS: UnitSystemTests.systemOfALocale for UK, Canada and a French language on a US region
        assertEquals("4,1 km", km(4100.0, "fr-FR"))
        assertEquals("2.5 mi", km(4100.0, "en-US"))
        assertEquals("2.5 mi", km(4100.0, "en-GB"))
        assertEquals("4.1 km", km(4100.0, "en-FR"))
        assertEquals("2,5 mi", km(4100.0, "fr-US"))
        assertEquals("4.1 km", km(4100.0, "en-CA"))
        // Liberia and Myanmar as US: not verified on iOS
        assertEquals("2.5 mi", km(4100.0, "en-LR"))
        assertEquals("2.5 mi", km(4100.0, "en-MM"))
    }

    @Test
    fun `distance has one decimal and groups long values`() {
        // not verified on iOS
        assertEquals("0,0 km", km(0.0, "fr-FR"))
        assertEquals("0,0 km", km(-300.0, "fr-FR"))
        assertEquals("1.0 mi", km(1609.344, "en-US"))
        assertEquals("7,671.2 mi", km(12345678.0, "en-US"))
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
    fun `energy is truncated and grouped`() {
        // iOS truncates: HealthMetricsClient+Live.swift Int(calories); grouping not verified on iOS
        assertEquals("286 kcal", energyText(Energy(286.9), french))
        assertEquals("1 234 kcal", energyText(Energy(1234.0), french))
        assertEquals("1,234 kcal", energyText(Energy(1234.0), Locale.US))
        assertEquals("0 kcal", energyText(Energy(-12.0), french))
    }

    private fun spoken(metres: Double, locale: String) = spokenDistanceText(Distance(metres), tag(locale))

    @Test
    fun `a spoken distance has up to one decimal and the unit word of the locale`() {
        // iOS: UnitSystemTests, measurement(width: .wide, fractionLength(0...1))
        assertEquals("4,2 kilomètres", spoken(4_200.0, "fr-FR"))
        assertEquals("4.2 kilometers", spoken(4_200.0, "en-US-u-ms-metric"))
        assertEquals("2.6 miles", spoken(4_184.0, "en-US"))
        assertEquals("1 mile", spoken(1_609.344, "en-US"))
        assertEquals("4 kilometers", spoken(4_000.0, "en-US-u-ms-metric"))
        assertEquals("4.2 kilometres", spoken(4_200.0, "en-AU"))
    }

    @Test
    fun `French speaks the singular for zero and for one and a fraction`() {
        assertEquals("0 kilomètre", spoken(0.0, "fr-FR"))
        assertEquals("1,5 kilomètre", spoken(1_500.0, "fr-FR"))
        assertEquals("1 kilomètre", spoken(1_000.0, "fr-FR"))
        assertEquals("2 kilomètres", spoken(2_000.0, "fr-FR"))
    }

    @Test
    fun `English speaks the plural for zero and for a fraction`() {
        assertEquals("0 kilometers", spoken(0.0, "en-US-u-ms-metric"))
        assertEquals("1.5 miles", spoken(2_414.016, "en-US"))
    }
}
