package com.eno33.foulee.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

/** A distance in metres, as stored. Only the text converts it. */
@JvmInline
value class Distance(val metres: Double)

/** Active energy in kilocalories. */
@JvmInline
value class Energy(val kilocalories: Double)

/** The units a figure is written in. They follow the region, never the language. */
enum class UnitSystem {
    Metric,
    Us,

    /** Miles like the US, chosen by the owner of the iOS app. */
    Uk,
    ;

    companion object {

        /**
         * Same rule as iOS `UnitSystem(locale:)`: a `-u-ms-` choice wins, then the region: US, Liberia and
         * Myanmar count in US units, the UK in UK units, everything else (or no region) is metric.
         */
        fun of(locale: Locale): UnitSystem = when (locale.getUnicodeLocaleType("ms")) {
            "ussystem" -> Us
            "uksystem" -> Uk
            "metric" -> Metric
            else -> when (locale.country) {
                "US", "LR", "MM" -> Us
                "GB" -> Uk
                else -> Metric
            }
        }

    }
}

/** The steps as a grouped number: "5 240" in French, "5,240" in English. */
fun stepsText(steps: Steps, locale: Locale): String = grouped(maxOf(steps.count, 0).toLong(), locale)

/** The steps against their goal, as the goal card writes it: "5 240 / 8 000 pas", "5,240 / 8,000 steps". */
fun stepsTrackText(steps: Steps, goal: Steps, locale: Locale): String =
    "${stepsText(steps, locale)} / ${stepsText(goal, locale)} ${stepsWord(locale)}"

/** The same track when the steps are unknown (never 0, ADR 0011): "— / 8 000 pas". */
fun stepsTrackUnknownText(goal: Steps, locale: Locale): String = "— / ${stepsText(goal, locale)} ${stepsWord(locale)}"

private fun stepsWord(locale: Locale): String = if (locale.language == "fr") "pas" else "steps"

/**
 * A distance in the region's unit with one decimal: "4,1 km", "2.5 mi". A bad value reads as zero.
 * Rounds the shortest decimal of the value, half to even, as ICU does on a device and on iOS: the JDK would round the exact binary value.
 */
fun distanceText(distance: Distance, locale: Locale): String {
    // shortcut: assumes HealthKit's metres-to-km conversion equals metres / 1000 (not verified), recheck when the contract cases land (#258, #272).
    val km = positive(distance.metres) / 1_000.0
    val (value, symbol) = when (UnitSystem.of(locale)) {
        UnitSystem.Metric -> km to "km"
        UnitSystem.Us, UnitSystem.Uk -> km / KILOMETRES_PER_MILE to "mi"
    }
    val format = NumberFormat.getNumberInstance(locale).apply {
        minimumFractionDigits = 1
        maximumFractionDigits = 1
    }
    return "${format.format(BigDecimal(value.toString()))} $symbol"
}

/**
 * A distance as a screen reader says it, like iOS `spokenDistanceText`: 0 to 1 decimals, the unit as a word
 * and the plural of the language ("4,2 kilomètres", "1 mile"). French is singular below 2, English only for 1.
 */
fun spokenDistanceText(distance: Distance, locale: Locale): String {
    val system = UnitSystem.of(locale)
    val divisor = if (system == UnitSystem.Metric) 1.0 else KILOMETRES_PER_MILE
    val rounded = BigDecimal((positive(distance.metres) / 1_000.0 / divisor).toString()).setScale(1, RoundingMode.HALF_EVEN)
    val number = NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = 1 }.format(rounded)
    val french = locale.language == "fr"
    val singular = if (french) rounded < BigDecimal(2) else rounded.compareTo(BigDecimal.ONE) == 0
    val plural = if (singular) "" else "s"
    val word = when {
        system != UnitSystem.Metric -> "mile$plural"
        french -> "kilomètre$plural"
        locale.country == "US" -> "kilometer$plural"
        else -> "kilometre$plural"
    }
    return "$number $word"
}

/** The active energy, truncated to whole kilocalories like iOS `Int(activeCalories)`: "286 kcal". */
fun energyText(energy: Energy, locale: Locale): String =
    "${grouped(positive(energy.kilocalories).toLong(), locale)} kcal"

/** Kilometres per mile. Kilometres are divided by it, as iOS does with `units.distance.kilometres`: the order decides the rounding of a tie. */
private const val KILOMETRES_PER_MILE = 1.609344

/** NaN, infinities and negatives from a bad record read as zero. */
private fun positive(value: Double): Double = value.takeIf { it.isFinite() && it > 0.0 } ?: 0.0

private fun grouped(value: Long, locale: Locale): String = NumberFormat.getIntegerInstance(locale).format(value)
