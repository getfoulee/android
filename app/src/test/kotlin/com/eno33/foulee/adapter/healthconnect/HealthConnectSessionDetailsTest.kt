package com.eno33.foulee.adapter.healthconnect

import android.os.RemoteException
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.metadata.Metadata
import com.eno33.foulee.domain.Distance
import com.eno33.foulee.domain.Energy
import com.eno33.foulee.domain.Session
import com.eno33.foulee.domain.SessionId
import com.eno33.foulee.domain.SessionOrigin
import com.eno33.foulee.domain.Steps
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
    }

    private fun <T> run(block: suspend () -> T): T {
        var result: Result<T>? = null
        block.startCoroutine(Continuation(EmptyCoroutineContext) { result = it })
        return requireNotNull(result).getOrThrow()
    }

    private fun details(fake: Fake, available: Boolean = true) = HealthConnectSessionDetails(fake) { available }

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
    fun `cancellation is not swallowed`() {
        assertThrows(CancellationException::class.java) {
            run { details(Fake(distance = { throw CancellationException() })).distance(session()) }
        }
    }
}
