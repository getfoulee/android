package com.eno33.foulee.ui

import android.content.res.Configuration
import android.os.LocaleList
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en")
class AppDatesTest {
    @get:Rule
    val rule = createAndroidComposeRule<PrivacyActivity>()

    private val day = LocalDate.of(2026, 12, 6)

    private fun dateFor(vararg device: Locale): String {
        var text = ""
        rule.runOnUiThread {
            rule.activity.setContent {
                val configuration = Configuration(LocalConfiguration.current).apply { setLocales(LocaleList(*device)) }
                CompositionLocalProvider(LocalConfiguration provides configuration) { text = appDate(day, "dMMMM") }
            }
        }
        rule.waitForIdle()
        return text
    }

    @Test
    fun `the first device locale in the app language gives the date order`() {
        assertEquals("6 December", dateFor(Locale.forLanguageTag("de-DE"), Locale.forLanguageTag("en-GB")))
    }

    @Test
    fun `a device locale of another language keeps its region under the app language`() {
        assertEquals("6 December", dateFor(Locale.forLanguageTag("de-DE")))
    }

    @Test
    fun `en-US keeps the month first`() {
        assertEquals("December 6", dateFor(Locale.forLanguageTag("en-US")))
    }

    @Test
    fun `weekday names in English`() {
        val l = Locale.ENGLISH
        assertEquals("M", weekdayName(DayOfWeek.MONDAY, WeekdayStyle.Narrow, l, capitalise = false))
        assertEquals("Mon", weekdayName(DayOfWeek.MONDAY, WeekdayStyle.Short, l))
        assertEquals("Sunday", weekdayName(DayOfWeek.SUNDAY, WeekdayStyle.Full, l))
        assertEquals("Sunday", weekdayName(DayOfWeek.SUNDAY, WeekdayStyle.Full, l, capitalise = false))
    }

    @Test
    fun `weekday names in French`() {
        val l = Locale.FRENCH
        assertEquals("L", weekdayName(DayOfWeek.MONDAY, WeekdayStyle.Narrow, l, capitalise = false))
        assertEquals("Lun", weekdayName(DayOfWeek.MONDAY, WeekdayStyle.Short, l))
        assertEquals("lundi", weekdayName(DayOfWeek.MONDAY, WeekdayStyle.Full, l, capitalise = false))
        assertEquals("Dimanche", weekdayName(DayOfWeek.SUNDAY, WeekdayStyle.Full, l))
    }
}
