package com.eno33.foulee.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Release selection cases live in `contract/whats-new.json`. */
class WhatsNewTest {
    private fun release(version: String) = Release(AppVersion(version), emptyList<String>())

    @Test
    fun `current equal to last seen shows nothing`() {
        val releases = listOf("1.59", "1.61.0", "1.64").map(::release)
        assertNull(releases.toShow(AppVersion("1.64"), AppVersion("1.64")))
    }

    @Test
    fun `versions compare number by number`() {
        assertEquals(0, AppVersion("1.59").compareTo(AppVersion("1.59.0")))
        assertTrue(AppVersion("1.59") < AppVersion("1.60"))
    }
}
