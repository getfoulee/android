package com.eno33.foulee.domain

import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue

class FavoriteSportsTest {
    private fun of(vararg sports: Sport) = FavoriteSports.of(sports.toSet())

    @Test
    fun `default is walking`() {
        assertEquals(setOf(Sport.Walking), FavoriteSports.Default.sports)
    }

    @Test
    fun `toggling adds a missing sport`() {
        assertEquals(of(Sport.Walking, Sport.Running), of(Sport.Walking).toggling(Sport.Running))
    }

    @Test
    fun `toggling removes a present sport`() {
        assertEquals(of(Sport.Running), of(Sport.Walking, Sport.Running).toggling(Sport.Walking))
    }

    @Test
    fun `toggling the last favourite keeps it`() {
        assertEquals(of(Sport.Walking), of(Sport.Walking).toggling(Sport.Walking))
    }

    @Test
    fun `empty set gives default`() {
        assertEquals(FavoriteSports.Default, FavoriteSports.of(emptySet()))
    }

    @Test
    fun `ordered puts favourites first then the rest in catalogue order`() {
        val ordered = of(Sport.Hiking, Sport.Running).ordered()
        val rest = Sport.entries - setOf(Sport.Running, Sport.Hiking)
        assertEquals(listOf(Sport.Running, Sport.Hiking) + rest, ordered)
        assertEquals(18, ordered.size)
        assertEquals(18, ordered.toSet().size)
    }

    @Test
    fun `ordered is stable between calls`() {
        val favourites = of(Sport.Yoga, Sport.Walking)
        assertEquals(favourites.ordered(), favourites.toggling(Sport.Rowing).toggling(Sport.Rowing).ordered())
    }

    @Test
    fun `isOnly is true for the single favourite only`() {
        assertTrue(of(Sport.Walking).isOnly(Sport.Walking))
        assertFalse(of(Sport.Walking).isOnly(Sport.Running))
        assertFalse(of(Sport.Walking, Sport.Running).isOnly(Sport.Walking))
    }
}
