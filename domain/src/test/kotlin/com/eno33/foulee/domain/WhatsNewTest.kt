package com.eno33.foulee.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WhatsNewTest {
    private fun release(version: String) = Release(AppVersion(version), emptyList<String>())

    private val releases = listOf("1.59", "1.61.0", "1.64").map(::release)

    private fun show(current: String, lastSeen: String?, from: List<Release<String>> = releases) =
        from.toShow(AppVersion(current), lastSeen?.let(::AppVersion))

    @Test
    fun `the current version's release shows after an update`() {
        assertEquals(release("1.61.0"), show("1.61.0", "1.60"))
    }

    @Test
    fun `a version with no release shows nothing`() {
        assertNull(show("1.60", "1.59"))
    }

    @Test
    fun `a release already seen never shows again`() {
        assertNull(show("1.61", "1.61.0"))
        assertNull(show("1.62", "1.61"))
    }

    @Test
    fun `skipping versions shows the newest release missed, never a later one`() {
        assertEquals(release("1.61.0"), show("1.63", "1.58"))
        assertNull(show("1.58", "1.57"))
    }

    @Test
    fun `no last seen version gives the newest release up to current`() {
        assertEquals(release("1.59"), show("1.59.0", null))
        assertNull(show("1.58", null))
    }

    @Test
    fun `releases 1_2 and 1_3 show the newest, not both`() {
        val two = listOf(release("1.2"), release("1.3"))
        assertEquals(release("1.3"), show("1.3", "1.2", two))
        assertEquals(release("1.3"), show("1.3", "1.1", two))
    }

    @Test
    fun `a release above current is never shown`() {
        assertNull(show("1.3", "1.2", listOf(release("1.4"))))
    }

    @Test
    fun `current equal to last seen shows nothing`() {
        assertNull(show("1.64", "1.64"))
    }

    @Test
    fun `an empty list shows nothing`() {
        assertNull(show("1.3", null, emptyList()))
    }

    @Test
    fun `versions compare number by number`() {
        assertEquals(0, AppVersion("1.59").compareTo(AppVersion("1.59.0")))
        assertTrue(AppVersion("1.59") < AppVersion("1.60"))
        assertTrue(AppVersion("1.9") < AppVersion("1.10"))
        assertTrue(AppVersion("2.0") > AppVersion("1.99.9"))
    }

    @Test
    fun `a non-numeric part counts as zero`() {
        assertEquals(0, AppVersion("1.x").compareTo(AppVersion("1.0")))
    }
}
