package com.eno33.foulee.usecase

import com.eno33.foulee.domain.Distance
import com.eno33.foulee.domain.Energy
import com.eno33.foulee.domain.Steps
import java.time.LocalDate
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TodayFiguresTest {
    private val today = LocalDate.of(2026, 12, 28)
    private val steps = Reading.Value(Steps(5_240))
    private val distance = Reading.Value(Distance(4_100.0))
    private val energy = Reading.Value(Energy(286.0))

    private class Fake(
        val steps: Reading<Steps>,
        val distance: Reading<Distance>,
        val energy: Reading<Energy>,
        val stepsStarted: CompletableDeferred<Unit> = CompletableDeferred(),
        val stepsNeverReturn: Boolean = false,
    ) : DayTotals {
        override suspend fun steps(day: LocalDate): Reading<Steps> {
            stepsStarted.complete(Unit)
            if (stepsNeverReturn) awaitCancellation()
            return steps
        }

        override suspend fun distance(day: LocalDate) = distance

        override suspend fun energy(day: LocalDate) = energy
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
    fun `cancelling while steps never return cancels without a partial result`() = runBlocking {
        val fake = Fake(steps, distance, energy, stepsNeverReturn = true)
        val job = async(start = CoroutineStart.UNDISPATCHED) { TodayFigures(fake).of(today) }
        fake.stepsStarted.await()
        job.cancelAndJoin()
        assertTrue(job.isCancelled)
    }
}
