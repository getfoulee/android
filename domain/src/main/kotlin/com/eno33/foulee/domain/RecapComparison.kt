package com.eno33.foulee.domain

import java.time.LocalDate
import java.util.Locale

/** A period against the one before, same rules as the iOS `Recap.change`, `Recap.remaining` and `RecapPeriod.span`. */
object RecapComparison {
    /** (now - before) / before, 0.12 for +12 %; null when before is 0. iOS `Recap.change`. */
    fun change(before: Double, now: Double): Double? = if (before > 0) (now - before) / before else null

    /** What is left to match [toMatch]; null once matched or passed. iOS `Recap.remaining`. */
    fun remaining(now: Double, toMatch: Double): Double? = if (toMatch > now) toMatch - now else null

    /**
     * Whether a row shows its percentage chip: there is a change to show, and a period in progress has
     * nothing left to match (otherwise the row says what is left). iOS `RecapSections.remaining(in:)`.
     */
    fun showsChange(now: Double, before: Double, isInProgress: Boolean): Boolean =
        change(before, now) != null && !(isInProgress && remaining(now, before) != null)

    /**
     * The days of [period]: "Du 28 sept. au 29 sept." or "Le 5 oct." for a single day, as iOS
     * `RecapPeriod.span`. English follows the iOS `Localizable.xcstrings`: "Sep 28 – Sep 29", "Oct 5".
     * [day] writes one day the way [locale] orders day and month (the `dMMM` skeleton on iOS), so the
     * order is not decided here.
     */
    fun span(period: RecapPeriod, locale: Locale, day: (LocalDate) -> String): String {
        val french = locale.language == "fr"
        val first = day(period.first)
        if (period.first == period.last) return if (french) "Le $first" else first
        val last = day(period.last)
        return if (french) "Du $first au $last" else "$first – $last"
    }
}
