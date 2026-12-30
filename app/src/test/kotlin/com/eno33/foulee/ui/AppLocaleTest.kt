package com.eno33.foulee.ui

import com.eno33.foulee.domain.UnitSystem
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class AppLocaleTest {
    private fun locale(language: String, vararg devices: String) =
        appLocale(language, devices.map { Locale.forLanguageTag(it) })

    @Test
    fun `a device region is kept when no device speaks the app language`() {
        val l = locale("en", "es-US")
        assertEquals("en-US-u-ca-gregory", l.toLanguageTag())
        assertEquals(UnitSystem.Us, UnitSystem.of(l))
    }

    @Test
    fun `another language in the same region`() {
        assertEquals("en-DE-u-ca-gregory", locale("en", "de-DE").toLanguageTag())
    }

    @Test
    fun `the first device locale in the app language wins`() {
        assertEquals("en-GB-u-ca-gregory", locale("en", "de-DE", "en-GB").toLanguageTag())
    }

    @Test
    fun `the measurement keyword is kept`() {
        val l = locale("fr", "fr-FR-u-ms-ussystem")
        assertEquals("ussystem", l.getUnicodeLocaleType("ms"))
        assertEquals(UnitSystem.Us, UnitSystem.of(l))
    }

    @Test
    fun `the measurement keyword is kept on the fallback`() {
        assertEquals(UnitSystem.Us, UnitSystem.of(locale("en", "de-DE-u-ms-ussystem")))
    }

    @Test
    fun `the script is dropped`() {
        assertEquals("en-RS-u-ca-gregory", locale("en", "sr-Latn-RS").toLanguageTag())
    }

    @Test
    fun `no device locale gives the plain app language`() {
        assertEquals("en-u-ca-gregory", locale("en").toLanguageTag())
    }
}
