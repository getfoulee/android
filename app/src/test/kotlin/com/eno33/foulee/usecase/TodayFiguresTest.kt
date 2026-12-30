package com.eno33.foulee.usecase

import com.eno33.foulee.domain.Distance
import com.eno33.foulee.domain.Energy
import com.eno33.foulee.domain.Steps
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TodayFiguresTest {
    private val today = LocalDay(LocalDate.of(2026, 12, 28), ZoneId.of("Europe/Paris"))
    private val steps = Reading.Value(Steps(5_240))
    private val distance = Reading.Value(Distance(4_100.0))
    private val energy = Reading.Value(Energy(286.0))

    private class Fake(
        val steps: Reading<Steps>,
        val distance: Reading<Distance>,
        val energy: Reading<Energy>,
    ) : DayTotals {
        override suspend fun steps(day: LocalDay) = steps

        override suspend fun distance(day: LocalDay) = distance

        override suspend fun energy(day: LocalDay) = energy
    }

    private fun of(
        steps: Reading<Steps> = this.steps,
        distance: Reading<Distance> = this.distance,
        energy: Reading<Energy> = this.energy,
    ) = runBlocking { TodayFigures(Fake(steps, distance, energy)).of(today) }

    @Test
    fun `holds the three values`() {
        assertEquals(DayFigures(steps, distance, energy), of())
    }

    @Test
    fun `a refused steps leaves the others read`() {
        assertEquals(DayFigures(Reading.Refused, distance, energy), of(steps = Reading.Refused))
    }

    @Test
    fun `a refused distance leaves the others read`() {
        assertEquals(DayFigures(steps, Reading.Refused, energy), of(distance = Reading.Refused))
    }

    @Test
    fun `a refused energy leaves the others read`() {
        assertEquals(DayFigures(steps, distance, Reading.Refused), of(energy = Reading.Refused))
    }

    @Test
    fun `steps with no data leaves the others read`() {
        assertEquals(DayFigures(Reading.NoData, distance, energy), of(steps = Reading.NoData))
    }

    @Test
    fun `a failed distance leaves the others read`() {
        assertEquals(DayFigures(steps, Reading.Failed, energy), of(distance = Reading.Failed))
    }

    @Test
    fun `an unavailable energy leaves the others read`() {
        assertEquals(DayFigures(steps, distance, Reading.Unavailable), of(energy = Reading.Unavailable))
    }

    @Test
    fun `figures in different states are kept apart`() {
        assertEquals(
            DayFigures(Reading.Failed, Reading.Refused, Reading.NoData),
            of(steps = Reading.Failed, distance = Reading.Refused, energy = Reading.NoData),
        )
    }

    @Test
    fun `the three reads run at the same time`() = runBlocking {
        val allStarted = CompletableDeferred<Unit>()
        var started = 0

        // Each read waits for the other two: a sequential use case times out.
        suspend fun <T> meet(value: T): T {
            if (++started == 3) allStarted.complete(Unit)
            withTimeout(5_000) { allStarted.await() }
            return value
        }
        val totals = object : DayTotals {
            override suspend fun steps(day: LocalDay) = meet(steps)

            override suspend fun distance(day: LocalDay) = meet(distance)

            override suspend fun energy(day: LocalDay) = meet(energy)
        }
        assertEquals(DayFigures(steps, distance, energy), TodayFigures(totals).of(today))
    }

    @Test
    fun `cancelling while steps never return cancels and returns nothing`() = runBlocking {
        val stepsStarted = CompletableDeferred<Unit>()
        val totals = object : DayTotals {
            override suspend fun steps(day: LocalDay): Reading<Steps> {
                stepsStarted.complete(Unit)
                awaitCancellation()
            }

            override suspend fun distance(day: LocalDay) = distance

            override suspend fun energy(day: LocalDay) = energy
        }
        var returned = false
        val job = async(start = CoroutineStart.UNDISPATCHED) {
            TodayFigures(totals).of(today)
            returned = true
        }
        withTimeout(5_000) { stepsStarted.await() }
        job.cancelAndJoin()
        assertTrue(job.isCancelled)
        assertFalse(returned)
    }
}
