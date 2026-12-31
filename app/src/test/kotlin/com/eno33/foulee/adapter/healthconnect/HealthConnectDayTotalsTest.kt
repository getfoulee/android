package com.eno33.foulee.adapter.healthconnect

import android.os.RemoteException
import com.eno33.foulee.domain.Distance
import com.eno33.foulee.domain.Energy
import com.eno33.foulee.domain.Steps
import com.eno33.foulee.usecase.LocalDay
import com.eno33.foulee.usecase.Reading
import java.io.IOException
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.CancellationException
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class HealthConnectDayTotalsTest {
    private val paris = ZoneId.of("Europe/Paris")
    private val day = LocalDay(LocalDate.of(2026, 12, 29), paris)

    private class Fake(
        var steps: () -> Long? = { 5_240L },
        var distance: () -> Double? = { 4_100.0 },
        var energy: () -> Double? = { 286.0 },
    ) : DayAggregates {
        val ranges = mutableListOf<Pair<Instant, Instant>>()

        override suspend fun steps(from: Instant, until: Instant): Long? = steps().also { ranges += from to until }

        override suspend fun distanceMetres(from: Instant, until: Instant): Double? = distance().also { ranges += from to until }

        override suspend fun activeKilocalories(from: Instant, until: Instant): Double? = energy().also { ranges += from to until }
    }

    private fun <T> run(block: suspend () -> T): T {
        var result: Result<T>? = null
        block.startCoroutine(Continuation(EmptyCoroutineContext) { result = it })
        return requireNotNull(result).getOrThrow()
    }

    private fun totals(fake: Fake, available: Boolean = true) = HealthConnectDayTotals(fake) { available }

    private fun all(fake: Fake, d: LocalDay = day, available: Boolean = true): Triple<Reading<Steps>, Reading<Distance>, Reading<Energy>> {
        val t = totals(fake, available)
        return run { Triple(t.steps(d), t.distance(d), t.energy(d)) }
    }

    @Test
    fun `maps the three totals and asks the local day`() {
        val fake = Fake()
        val (s, d, e) = all(fake)
        assertEquals(Reading.Value(Steps(5_240)), s)
        assertEquals(Reading.Value(Distance(4_100.0)), d)
        assertEquals(Reading.Value(Energy(286.0)), e)
        val expected = Instant.parse("2026-12-28T23:00:00Z") to Instant.parse("2026-12-29T23:00:00Z")
        assertEquals(listOf(expected, expected, expected), fake.ranges)
    }

    @Test
    fun `a DST day is 23 hours long`() {
        val fake = Fake()
        all(fake, LocalDay(LocalDate.of(2026, 3, 29), paris))
        val (from, until) = fake.ranges.first()
        assertEquals(Duration.ofHours(23), Duration.between(from, until))
    }

    @Test
    fun `a null aggregate is NoData`() {
        val (s, d, e) = all(Fake(steps = { null }))
        assertEquals(Reading.NoData, s)
        assertEquals(Reading.Value(Distance(4_100.0)), d)
        assertEquals(Reading.Value(Energy(286.0)), e)
    }

    @Test
    fun `a refused type does not fail the others`() {
        val (s, d, e) = all(Fake(distance = { throw SecurityException() }))
        assertEquals(Reading.Value(Steps(5_240)), s)
        assertEquals(Reading.Refused, d)
        assertEquals(Reading.Value(Energy(286.0)), e)
    }

    @Test
    fun `I O style errors fail only their type`() {
        val errors = listOf<() -> Nothing>(
            { throw IOException() },
            { throw RemoteException() },
            { throw IllegalStateException() },
            { throw IllegalArgumentException() },
        )
        for (error in errors) {
            val (s, d, e) = all(Fake(energy = error))
            assertEquals(Reading.Value(Steps(5_240)), s)
            assertEquals(Reading.Value(Distance(4_100.0)), d)
            assertEquals(Reading.Failed, e)
        }
    }

    @Test
    fun `cancellation propagates`() {
        assertThrows(CancellationException::class.java) { all(Fake(steps = { throw CancellationException() })) }
    }

    @Test
    fun `steps saturate at Int MAX_VALUE`() {
        val (s, _, _) = all(Fake(steps = { Int.MAX_VALUE + 1L }))
        assertEquals(Reading.Value(Steps(Int.MAX_VALUE)), s)
    }

    @Test
    fun `a negative step count is clamped to zero`() {
        val (s, _, _) = all(Fake(steps = { -5L }))
        assertEquals(Reading.Value(Steps(0)), s)
    }

    @Test
    fun `unavailable never calls the seam`() {
        val fake = Fake()
        val (s, d, e) = all(fake, available = false)
        assertEquals(Reading.Unavailable, s)
        assertEquals(Reading.Unavailable, d)
        assertEquals(Reading.Unavailable, e)
        assertEquals(emptyList<Any>(), fake.ranges)
    }
}
