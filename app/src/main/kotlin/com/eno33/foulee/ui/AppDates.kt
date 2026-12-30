package com.eno33.foulee.ui

import android.icu.text.DateFormat
import android.icu.util.TimeZone
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.eno33.foulee.R
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Date
import java.util.Locale

/**
 * The locale of the words on screen: [R.string.app_language] says which resources were picked (`en` or `fr`).
 * The device region is kept from the first device locale in that language (en-GB keeps its day-month order); the
 * calendar is always Gregorian.
 */
@Composable
internal fun appLocale(): Locale {
    val language = stringResource(R.string.app_language)
    val devices = LocalConfiguration.current.locales
    return remember(language, devices) {
        // The first device language the app speaks, as Android picks the resources; none: the plain app language.
        val device = (0 until devices.size()).map { devices[it] }.firstOrNull { it.language == language }
        val base = device ?: Locale.forLanguageTag(language)
        Locale.Builder().setLocale(base).clearExtensions().setUnicodeLocaleKeyword("ca", "gregory").build()
    }
}

/** [day] written with an ICU [skeleton] ("EEEEdMMMM") in [locale], first letter capitalised unless [capitalise] is false (inside a sentence). */
@Composable
internal fun appDate(day: LocalDate, skeleton: String, capitalise: Boolean = true): String {
    val locale = appLocale()
    return remember(locale, day, skeleton, capitalise) { formatDate(day, skeleton, locale, capitalise) }
}

internal fun formatDate(day: LocalDate, skeleton: String, locale: Locale, capitalise: Boolean = true): String {
    // android.icu takes the skeleton itself, so no pattern letter goes through java.time.
    val format = DateFormat.getInstanceForSkeleton(skeleton, locale).apply { timeZone = TimeZone.GMT_ZONE }
    return format.format(Date.from(day.atStartOfDay(ZoneOffset.UTC).toInstant())).let { if (capitalise) it.replaceFirstChar { c -> c.titlecase(locale) } else it }
}

internal enum class WeekdayStyle(val skeleton: String) { Narrow("EEEEE"), Short("EEE"), Full("EEEE") }

/** The name of [day] in [locale]: the short form has no trailing dot ("Lun"). */
internal fun weekdayName(day: DayOfWeek, style: WeekdayStyle, locale: Locale, capitalise: Boolean = true): String {
    val monday = LocalDate.of(2024, 1, 1) // any Monday
    val name = formatDate(monday.plusDays(day.ordinal.toLong()), style.skeleton, locale, capitalise)
    return if (style == WeekdayStyle.Short) name.trimEnd('.') else name
}
