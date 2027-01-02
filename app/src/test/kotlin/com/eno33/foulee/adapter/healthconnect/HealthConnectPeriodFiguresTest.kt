package com.eno33.foulee.adapter.healthconnect

import android.os.RemoteException
import com.eno33.foulee.domain.Distance
import com.eno33.foulee.domain.Elevation
import com.eno33.foulee.domain.Energy
import com.eno33.foulee.domain.Steps
import com.eno33.foulee.usecase.DayRange
import com.eno33.foulee.usecase.LocalDay
import com.eno33.foulee.usecase.Reading
import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.concurrent.CancellationException
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class HealthConnectPeriodFiguresTest {
    private val paris = ZoneId.of("Europe/Paris")
    private val d1 = LocalDate.of(2026, 12, 28)
    private val d2 = LocalDate.of(2026, 12, 29)
    private val d3 = LocalDate.of(2026, 12, 31)
    private val week = DayRange(LocalDate.of(2026, 12, 28), LocalDate.of(2027, 1, 3))

    private class Fake(
        var steps: () -> Map<LocalDate, Long> = { emptyMap() },
        var distance: () -> Map<LocalDate, Double> = { emptyMap() },
        var energy: () -> Map<LocalDate, Double> = { emptyMap() },
        var elevation: () -> Map<LocalDate, Double> = { emptyMap() },
        var hourly: () -> List<Pair<Instant, Long>> = { emptyList() },
    ) : PeriodAggregates {
        val ranges = mutableListOf<Pair<LocalDateTime, LocalDateTime>>()
        val instants = mutableListOf<Pair<Instant, Instant>>()

        override suspend fun steps(from: LocalDateTime, until: LocalDateTime) = steps().also { ranges += from to until }

        override suspend fun distanceMetres(from: LocalDateTime, until: LocalDateTime) = distance()

        override suspend fun activeKilocalories(from: LocalDateTime, until: LocalDateTime) = energy()

        override suspend fun elevationMetres(from: LocalDateTime, until: LocalDateTime) = elevation()

        override suspend fun hourlySteps(from: Instant, until: Instant) = hourly().also { instants += from to until }
    }

    private fun <T> run(block: suspend () -> T): T {
        var result: Result<T>? = null
        block.startCoroutine(Continuation(EmptyCoroutineContext) { result = it })
        return requireNotNull(result).getOrThrow()
    }

    private fun figures(fake: Fake, available: Boolean = true) = HealthConnectPeriodFigures(fake) { available }

    @Test
    fun `steps hold the days with a value and no other`() {
        val fake = Fake(steps = { mapOf(d1 to 5_000L, d2 to 6_000L, d3 to 7_000L) })
        val read = run { figures(fake).steps(week, paris) }
        assertEquals(Reading.Value(mapOf(d1 to Steps(5_000), d2 to Steps(6_000), d3 to Steps(7_000))), read)
    }

    @Test
    fun `no day with a value is no data, never zero`() {
        assertEquals(Reading.NoData, run { figures(Fake()).steps(week, paris) })
    }

    @Test
    fun `a refused distance leaves steps alone`() {
        val fake = Fake(steps = { mapOf(d1 to 5_000L) }, distance = { throw SecurityException() })
        val f = figures(fake)
        assertEquals(Reading.Refused, run { f.distance(week, paris) })
        assertEquals(Reading.Value(mapOf(d1 to Steps(5_000))), run { f.steps(week, paris) })
    }

    @Test
    fun `distance wraps metres`() {
        val fake = Fake(distance = { mapOf(d1 to 4_100.0) })
        assertEquals(Reading.Value(mapOf(d1 to Distance(4_100.0))), run { figures(fake).distance(week, paris) })
    }

    @Test
    fun `energy wraps kilocalories`() {
        val fake = Fake(distance = { mapOf(d1 to 1.0) }, energy = { mapOf(d1 to 286.0) }, elevation = { mapOf(d1 to 3.0) })
        assertEquals(Reading.Value(mapOf(d1 to Energy(286.0))), run { figures(fake).energy(week, paris) })
    }

    @Test
    fun `elevation wraps metres`() {
        val fake = Fake(distance = { mapOf(d1 to 1.0) }, energy = { mapOf(d1 to 286.0) }, elevation = { mapOf(d1 to 42.0) })
        assertEquals(Reading.Value(mapOf(d1 to Elevation(42.0))), run { figures(fake).elevation(week, paris) })
    }

    @Test
    fun `a refused elevation is refused`() {
        val fake = Fake(elevation = { throw SecurityException() })
        assertEquals(Reading.Refused, run { figures(fake).elevation(week, paris) })
    }

    @Test
    fun `failures map to failed and cancellation propagates`() {
        for (error in listOf(IOException(), RemoteException("x"), IllegalStateException(), IllegalArgumentException())) {
            assertEquals(Reading.Failed, run { figures(Fake(steps = { throw error })).steps(week, paris) })
        }
        assertThrows(CancellationException::class.java) { run { figures(Fake(steps = { throw CancellationException() })).steps(week, paris) } }
    }

    @Test
    fun `missing client is unavailable`() {
        assertEquals(Reading.Unavailable, run { figures(Fake(), available = false).steps(week, paris) })
    }

    @Test
    fun `a range across the end of DST asks local midnight to local midnight`() {
        val fake = Fake()
        // Europe/Paris goes back on 2026-10-25.
        run { figures(fake).steps(DayRange(LocalDate.of(2026, 10, 24), LocalDate.of(2026, 10, 26)), paris) }
        assertEquals(listOf(LocalDateTime.of(2026, 10, 24, 0, 0) to LocalDateTime.of(2026, 10, 27, 0, 0)), fake.ranges)
    }

    @Test
    fun `hourly steps map the local hours of the day's zone`() {
        val fake = Fake(hourly = { listOf(Instant.parse("2026-12-28T23:00:00Z") to 10L, Instant.parse("2026-12-29T08:00:00Z") to 300L) })
        val read = run { figures(fake).stepsByHour(LocalDay(d2, paris)) }
        assertEquals(Reading.Value(mapOf(0 to Steps(10), 9 to Steps(300))), read)
        assertEquals(listOf(Instant.parse("2026-12-28T23:00:00Z") to Instant.parse("2026-12-29T23:00:00Z")), fake.instants)
    }

    @Test
    fun `the repeated hour of the fall back is summed`() {
        val fake = Fake(hourly = { listOf(Instant.parse("2026-10-25T00:00:00Z") to 5L, Instant.parse("2026-10-25T01:00:00Z") to 7L) })
        val read = run { figures(fake).stepsByHour(LocalDay(LocalDate.of(2026, 10, 25), paris)) }
        assertEquals(Reading.Value(mapOf(2 to Steps(12))), read)
    }
}
