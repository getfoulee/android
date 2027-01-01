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

    // SportChoiceTests.favoriteOrderDoesNotMatter
    @Test
    fun `ticking the same favourites in another order lists them the same way`() {
        val first = of(Sport.Yoga, Sport.Running, Sport.Cycling).ordered()
        val second = of(Sport.Cycling, Sport.Running, Sport.Yoga).ordered()
        assertEquals(first, second)
        assertEquals(listOf(Sport.Running, Sport.Yoga, Sport.Cycling), first.take(3))
    }

    // SportChoiceTests.sections: all sports favourite leaves no other sport.
    @Test
    fun `all sports favourite gives the catalogue order`() {
        assertEquals(Sport.entries.toList(), FavoriteSports.of(Sport.entries.toSet()).ordered())
    }

    // SportChoiceTests.sectionsCoverEverySportOnce. The iOS empty set does not apply: of(emptySet()) gives Default.
    @Test
    fun `each sport is listed once and favourites come first`() {
        val sets = listOf(
            setOf(Sport.Yoga, Sport.Running, Sport.Cycling),
            setOf(Sport.Cycling, Sport.Running, Sport.Yoga),
            Sport.entries.toSet(),
        )
        for (favourites in sets) {
            val ordered = FavoriteSports.of(favourites).ordered()
            assertEquals(18, ordered.size)
            assertEquals(Sport.entries.toSet(), ordered.toSet())
            assertEquals(favourites, ordered.take(favourites.size).toSet())
        }
    }

    // SportChoiceTests.toggling: hiking in {hiking} stays, a last favourite that is not the Default.
    @Test
    fun `toggling the last favourite keeps it when it is not walking`() {
        assertEquals(of(Sport.Hiking), of(Sport.Hiking).toggling(Sport.Hiking))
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
