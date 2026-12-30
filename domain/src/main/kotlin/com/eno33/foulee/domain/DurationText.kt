package com.eno33.foulee.domain

import java.util.Locale

/**
 * A duration in minutes as the app writes it, same rule as iOS `durationText(minutes:locale:)`:
 * "45 min" under an hour, then hours ("1 h", "1 h 05").
 *
 * French is written by hand. Every other language gets the English abbreviated units ("1 hr, 5 min"),
 * the only other language of the app. iOS asks the system for them, the JVM has no equivalent in `domain`.
 */
fun durationText(minutes: Int, locale: Locale): String {
    val total = maxOf(minutes, 0)
    val hours = total / 60
    val rest = total % 60
    val french = locale.language == "fr"
    return when {
        hours == 0 -> "$total min"
        french -> if (rest == 0) "$hours h" else "$hours h ${rest.toString().padStart(2, '0')}"
        else -> if (rest == 0) "$hours hr" else "$hours hr, $rest min"
    }
}
