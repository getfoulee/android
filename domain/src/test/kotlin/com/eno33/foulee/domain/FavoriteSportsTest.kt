package com.eno33.foulee.domain

import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue

/** Toggling and ordering cases live in `contract/favorite-sports.json`. */
class FavoriteSportsTest {
    private fun of(vararg sports: Sport) = FavoriteSports.of(sports.toSet())

    @Test
    fun `default is walking`() {
        assertEquals(setOf(Sport.Walking), FavoriteSports.Default.sports)
    }

    @Test
    fun `empty set gives default`() {
        assertEquals(FavoriteSports.Default, FavoriteSports.of(emptySet()))
    }

    @Test
    fun `of copies the set so the caller cannot empty it later`() {
        val source = mutableSetOf(Sport.Running)
        val favourites = FavoriteSports.of(source)
        source.clear()
        assertEquals(setOf(Sport.Running), favourites.sports)
    }

    @Test
    fun `isOnly is true for the single favourite only`() {
        assertTrue(of(Sport.Walking).isOnly(Sport.Walking))
        assertFalse(of(Sport.Walking).isOnly(Sport.Running))
        assertFalse(of(Sport.Walking, Sport.Running).isOnly(Sport.Walking))
    }
}
