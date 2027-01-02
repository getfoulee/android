package com.eno33.foulee.ui.recap

import com.eno33.foulee.domain.RecapPeriod
import com.eno33.foulee.ui.formatDate
import java.util.Locale

/**
 * The title of a week between the arrows, the whole week whatever [RecapPeriod.last], as iOS `RecapPeriod.heading`:
 * "14 – 20 décembre" within a month, "28 déc. – 3 janv." across two.
 */
internal fun weekHeading(period: RecapPeriod, locale: Locale): String {
    val last = period.first.plusDays(6)
    return if (period.first.month == last.month && period.first.year == last.year) {
        "${formatDate(period.first, "d", locale, capitalise = false)} – ${formatDate(last, "d", locale, capitalise = false)} ${formatDate(period.first, "MMMM", locale, capitalise = false)}"
    } else {
        "${formatDate(period.first, "dMMM", locale, capitalise = false)} – ${formatDate(last, "dMMM", locale, capitalise = false)}"
    }
}
