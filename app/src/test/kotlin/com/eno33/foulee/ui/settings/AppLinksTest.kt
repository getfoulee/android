package com.eno33.foulee.ui.settings

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLinksTest {
    @Test
    fun `French gets the French pages`() {
        val links = appLinks(Locale.FRENCH)
        assertEquals("https://getfoulee.app/confidentialite", links.privacy)
        assertEquals("https://getfoulee.app/assistance", links.support)
    }

    @Test
    fun `other languages get the English pages`() {
        val links = appLinks(Locale.ENGLISH)
        assertEquals("https://getfoulee.app/en/privacy", links.privacy)
        assertEquals("https://getfoulee.app/en/support", links.support)
        assertEquals(links, appLinks(Locale.GERMAN))
    }

    @Test
    fun `source is the same whatever the language and every link is https`() {
        assertEquals("https://github.com/getfoulee/android", appLinks(Locale.FRENCH).source)
        assertEquals(appLinks(Locale.FRENCH).source, appLinks(Locale.ENGLISH).source)
        listOf(Locale.FRENCH, Locale.ENGLISH).forEach { l ->
            appLinks(l).let { assertTrue(listOf(it.privacy, it.support, it.source).all { u -> u.startsWith("https://") }) }
        }
    }
}
