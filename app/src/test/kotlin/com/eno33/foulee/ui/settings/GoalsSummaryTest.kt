package com.eno33.foulee.ui.settings

import android.app.Application
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import com.eno33.foulee.domain.Goal
import com.eno33.foulee.domain.Steps
import java.time.DayOfWeek
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GoalsSummaryTest {
    private fun summary(locale: Locale, days: Set<DayOfWeek>, minutes: Int = 30, steps: Int = 8_000): String {
        val base = ApplicationProvider.getApplicationContext<Application>()
        val resources = base.createConfigurationContext(Configuration().apply { setLocale(locale) }).resources
        return goalsSummary(Goal(minutes, days, Steps(steps)), locale, resources)
    }

    private val weekdays = DayOfWeek.entries.take(5).toSet()
    private val weekend = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)

    @Test
    fun `french cases`() {
        val fr = Locale.FRENCH
        assertEquals("En semaine · 30 min · 8\u202f000 pas", summary(fr, weekdays))
        assertEquals("Tous les jours · 30 min · 8\u202f000 pas", summary(fr, DayOfWeek.entries.toSet()))
        assertEquals("Le week-end · 30 min · 8\u202f000 pas", summary(fr, weekend))
        assertEquals("Le mardi · 30 min · 8\u202f000 pas", summary(fr, setOf(DayOfWeek.TUESDAY)))
        assertEquals("3 jours · 1 h 30 · 8\u202f000 pas", summary(fr, setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY), minutes = 90))
    }

    @Test
    fun `english cases, the keys of iOS Localizable`() {
        val en = Locale.ENGLISH
        assertEquals("Weekdays · 30 min · 8,000 steps", summary(en, weekdays))
        assertEquals("Every day · 30 min · 8,000 steps", summary(en, DayOfWeek.entries.toSet()))
        assertEquals("Weekends · 30 min · 8,000 steps", summary(en, weekend))
        assertEquals("Tuesdays · 30 min · 8,000 steps", summary(en, setOf(DayOfWeek.TUESDAY)))
        assertEquals("2 days · 30 min · 8,000 steps", summary(en, setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY)))
    }

    @Test
    fun `no chosen day reads as every day`() {
        assertEquals("Every day · 30 min · 8,000 steps", summary(Locale.ENGLISH, emptySet()))
    }
}
