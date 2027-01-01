package com.eno33.foulee.ui.settings

import android.app.Application
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import com.eno33.foulee.usecase.DayType
import com.eno33.foulee.usecase.DayTypesRead
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AccessSummaryTest {
    private fun summary(locale: Locale, read: DayTypesRead?): String? {
        val base = ApplicationProvider.getApplicationContext<Application>()
        val resources = base.createConfigurationContext(Configuration().apply { setLocale(locale) }).resources
        return accessSummary(read, locale, resources)
    }

    private fun missing(vararg types: DayType) = DayTypesRead.Read(types.toSet())

    @Test
    fun `nothing missing`() {
        assertEquals("Tout est autorisé", summary(Locale.FRENCH, missing()))
        assertEquals("All allowed", summary(Locale.ENGLISH, missing()))
    }

    @Test
    fun `two missing are named in day type order with the locale list format`() {
        assertEquals("À autoriser\u00A0: Pas et Distance", summary(Locale.FRENCH, missing(DayType.Distance, DayType.Steps)))
        assertEquals("To allow: Steps and Distance", summary(Locale.ENGLISH, missing(DayType.Distance, DayType.Steps)))
    }

    @Test
    fun `three missing`() {
        assertEquals("À autoriser\u00A0: Séances, Pas et Calories", summary(Locale.FRENCH, missing(DayType.Exercise, DayType.Steps, DayType.Calories)))
        assertEquals("To allow: Sessions, Steps, and Calories", summary(Locale.US, missing(DayType.Exercise, DayType.Steps, DayType.Calories)))
    }

    @Test
    fun `unknown, unavailable and failed have no summary`() {
        assertNull(summary(Locale.FRENCH, null))
        assertNull(summary(Locale.FRENCH, DayTypesRead.Unavailable))
        assertNull(summary(Locale.FRENCH, DayTypesRead.Failed))
    }
}
