package com.eno33.foulee.adapter.healthconnect

import android.os.RemoteException
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.metadata.Metadata
import com.eno33.foulee.domain.Bpm
import com.eno33.foulee.domain.Distance
import com.eno33.foulee.domain.Elevation
import com.eno33.foulee.domain.Energy
import com.eno33.foulee.domain.Session
import com.eno33.foulee.domain.SessionId
import com.eno33.foulee.domain.SessionOrigin
import com.eno33.foulee.domain.Speed
import com.eno33.foulee.domain.Steps
import com.eno33.foulee.usecase.DetailFigure
import com.eno33.foulee.usecase.HeartRateSample
import com.eno33.foulee.usecase.HeartRateSummary
import com.eno33.foulee.usecase.Reading
import com.eno33.foulee.usecase.SessionLookup
import java.io.IOException
import java.time.Duration
import java.time.Instant
import java.util.concurrent.CancellationException
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.HeartRateRecord
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HealthConnectSessionDetailsTest {
    private val start = Instant.parse("2026-12-29T07:00:00Z")
    private val end = Instant.parse("2026-12-29T08:00:00Z")
    private val watch = SessionOrigin("com.garmin.connect", "Garmin Forerunner 265")

    private class Call(val from: Instant, val until: Instant, val origin: String?)

    private class Fake(
        var record: () -> ExerciseSessionRecord? = { null },
        var steps: () -> Long? = { 5_240L },
        var distance: () -> Double? = { 4_100.0 },
        var energy: () -> Double? = { 286.0 },
        var heartRate: () -> HeartRateTotals? = { HeartRateTotals(148, 96, 167) },
        var speed: () -> Double? = { 4.5 },
        var elevation: () -> Double? = { 52.0 },
        var pages: Map<String?, SamplesPage> = emptyMap(),
    ) : SessionRecords {
        val calls = mutableListOf<Call>()
        var askedId: String? = null

        override suspend fun record(id: String): ExerciseSessionRecord? {
            askedId = id
            return record()
        }

        override suspend fun steps(from: Instant, until: Instant, origin: String?): Long? = steps().also { calls += Call(from, until, origin) }

        override suspend fun distanceMetres(from: Instant, until: Instant, origin: String?): Double? = distance().also { calls += Call(from, until, origin) }

        override suspend fun activeKilocalories(from: Instant, until: Instant, origin: String?): Double? = energy().also { calls += Call(from, until, origin) }

        override suspend fun heartRate(from: Instant, until: Instant, origin: String?): HeartRateTotals? = heartRate().also { calls += Call(from, until, origin) }

        override suspend fun topSpeedMetresPerSecond(from: Instant, until: Instant, origin: String?): Double? = speed().also { calls += Call(from, until, origin) }

        override suspend fun elevationMetres(from: Instant, until: Instant, origin: String?): Double? = elevation().also { calls += Call(from, until, origin) }

        override suspend fun heartRatePage(from: Instant, until: Instant, origin: String?, pageToken: String?): SamplesPage {
            calls += Call(from, until, origin)
            return pages.getValue(pageToken)
        }
    }

    private fun <T> run(block: suspend () -> T): T {
        var result: Result<T>? = null
        block.startCoroutine(Continuation(EmptyCoroutineContext) { result = it })
        return requireNotNull(result).getOrThrow()
    }

    private fun details(fake: Fake, available: Boolean = true, grants: Grants = Grants { GrantRead.Unavailable }) = HealthConnectSessionDetails(fake, grants) { available }

    private fun session(origin: SessionOrigin? = watch) = Session(start, Duration.ofHours(1), end, id = SessionId("abc"), origin = origin)

    @Test
    fun `finds a session by id and maps it`() {
        val record = ExerciseSessionRecord(start, null, end, null, Metadata.manualEntryWithId("abc"), ExerciseSessionRecord.EXERCISE_TYPE_RUNNING)
        val fake = Fake(record = { record })
        val found = run { details(fake).session(SessionId("abc")) }
        assertEquals("abc", fake.askedId)
        assertEquals(SessionLookup.Found(record.toSession()), found)
        assertEquals(SessionId("abc"), (found as SessionLookup.Found).session.id)
    }

    @Test
    fun `an unknown id is gone`() {
        assertEquals(SessionLookup.Gone, run { details(Fake()).session(SessionId("nope")) })
    }

    @Test
    fun `lookup failures are typed`() {
        fun lookup(e: Throwable) = run { details(Fake(record = { throw e })).session(SessionId("abc")) }
        assertEquals(SessionLookup.NotAllowed, lookup(SecurityException()))
        assertEquals(SessionLookup.Failed, lookup(IOException()))
        assertEquals(SessionLookup.Failed, lookup(RemoteException("dead")))
        assertEquals(SessionLookup.Failed, lookup(IllegalStateException()))
        assertEquals(SessionLookup.Failed, lookup(IllegalArgumentException()))
        assertEquals(SessionLookup.Unavailable, run { details(Fake(), available = false).session(SessionId("abc")) })
    }

    @Test
    fun `figures ask the session interval and the origin package`() {
        val fake = Fake()
        val d = details(fake)
        val s = session()
        assertEquals(Reading.Value(Distance(4_100.0)), run { d.distance(s) })
        assertEquals(Reading.Value(Steps(5_240)), run { d.steps(s) })
        assertEquals(Reading.Value(Energy(286.0)), run { d.energy(s) })
        assertEquals(3, fake.calls.size)
        fake.calls.forEach {
            assertEquals(start, it.from)
            assertEquals(end, it.until)
            assertEquals("com.garmin.connect", it.origin)
        }
    }

    @Test
    fun `a session without origin reads with no filter`() {
        val fake = Fake()
        run { details(fake).distance(session(origin = null)) }
        assertEquals(null, fake.calls.single().origin)
    }

    @Test
    fun `figures are typed on no data, refusal and failure`() {
        val d = { f: Fake -> details(f) }
        assertEquals(Reading.NoData, run { d(Fake(distance = { null })).distance(session()) })
        assertEquals(Reading.Refused, run { d(Fake(steps = { throw SecurityException() })).steps(session()) })
        assertEquals(Reading.Failed, run { d(Fake(energy = { throw IOException() })).energy(session()) })
        assertEquals(Reading.Unavailable, run { details(Fake(), available = false).distance(session()) })
    }

    @Test
    fun `figure reads fail on the remaining expected exceptions`() {
        fun failed(e: Throwable) = run { details(Fake(distance = { throw e })).distance(session()) }
        assertEquals(Reading.Failed, failed(RemoteException("dead")))
        assertEquals(Reading.Failed, failed(IllegalStateException()))
        assertEquals(Reading.Failed, failed(IllegalArgumentException()))
    }

    @Test
    fun `session lookup does not swallow cancellation`() {
        assertThrows(CancellationException::class.java) {
            run { details(Fake(record = { throw CancellationException() })).session(SessionId("abc")) }
        }
    }

    @Test
    fun `cancellation is not swallowed`() {
        assertThrows(CancellationException::class.java) {
            run { details(Fake(distance = { throw CancellationException() })).distance(session()) }
        }
    }

    private fun at(second: Long, bpm: Int) = HeartRateSample(start.plusSeconds(second), Bpm(bpm))

    @Test
    fun `heart rate reads average, min and max over the interval and origin`() {
        val fake = Fake()
        assertEquals(Reading.Value(HeartRateSummary(Bpm(148), Bpm(96), Bpm(167))), run { details(fake).heartRate(session()) })
        val call = fake.calls.single()
        assertEquals(start, call.from)
        assertEquals(end, call.until)
        assertEquals("com.garmin.connect", call.origin)
    }

    @Test
    fun `top speed and elevation are read`() {
        val d = details(Fake())
        assertEquals(Reading.Value(Speed(4.5)), run { d.topSpeed(session()) })
        assertEquals(Reading.Value(Elevation(52.0)), run { d.elevation(session()) })
    }

    @Test
    fun `samples of every page come back in time order`() {
        val fake = Fake(pages = mapOf(null to SamplesPage(listOf(at(60, 150), at(0, 100)), "next"), "next" to SamplesPage(listOf(at(30, 120)), null)))
        assertEquals(Reading.Value(listOf(at(0, 100), at(30, 120), at(60, 150))), run { details(fake).heartRateSamples(session()) })
    }

    @Test
    fun `no sample is no data`() {
        val fake = Fake(heartRate = { null }, pages = mapOf(null to SamplesPage(emptyList(), null)))
        assertEquals(Reading.NoData, run { details(fake).heartRateSamples(session()) })
        assertEquals(Reading.NoData, run { details(fake).heartRate(session()) })
    }

    @Test
    fun `a refused speed does not stop the heart rate`() {
        val d = details(Fake(speed = { throw SecurityException() }))
        assertEquals(Reading.Refused, run { d.topSpeed(session()) })
        assertEquals(Reading.Value(HeartRateSummary(Bpm(148), Bpm(96), Bpm(167))), run { d.heartRate(session()) })
    }

    @Test
    fun `missing detail permissions are those not granted`() {
        val grants = Grants { GrantRead.Granted(setOf(HealthPermission.getReadPermission(HeartRateRecord::class)), historyFeature = false) }
        assertEquals(setOf(DetailFigure.Speed, DetailFigure.Elevation), run { details(Fake(), grants = grants).missingDetailPermissions() })
    }

    @Test
    fun `nothing is asked when the grants cannot be read`() {
        assertEquals(emptySet<DetailFigure>(), run { details(Fake()).missingDetailPermissions() })
        assertEquals(emptySet<DetailFigure>(), run { details(Fake(), grants = { throw IOException() }).missingDetailPermissions() })
    }
}
