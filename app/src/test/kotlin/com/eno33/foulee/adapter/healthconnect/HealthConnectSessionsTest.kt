package com.eno33.foulee.adapter.healthconnect

import androidx.health.connect.client.records.ExerciseSegment
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.metadata.Device
import androidx.health.connect.client.records.metadata.Metadata
import com.eno33.foulee.domain.Session
import com.eno33.foulee.domain.SessionId
import com.eno33.foulee.domain.SessionOrigin
import com.eno33.foulee.domain.Sport
import com.eno33.foulee.usecase.DayRange
import com.eno33.foulee.usecase.SessionRead
import android.os.RemoteException
import java.io.IOException
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.CancellationException
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HealthConnectSessionsTest {
    private val paris = ZoneId.of("Europe/Paris")
    private val december = DayRange(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 3))

    private class Call(val from: Instant, val until: Instant, val token: String?)

    private class FakePages(private val pages: List<SessionPage>) : SessionPages {
        val calls = mutableListOf<Call>()

        override suspend fun read(from: Instant, until: Instant, pageToken: String?): SessionPage {
            calls += Call(from, until, pageToken)
            return pages[calls.size - 1]
        }
    }

    private fun at(text: String): Instant = ZonedDateTime.parse("$text[Europe/Paris]").toInstant()

    private fun record(
        start: String,
        end: String,
        type: Int = ExerciseSessionRecord.EXERCISE_TYPE_RUNNING,
        segments: List<ExerciseSegment> = emptyList(),
    ) = ExerciseSessionRecord(at(start), null, at(end), null, Metadata.manualEntry(), type, segments = segments)

    private fun segment(start: String, end: String, type: Int) = ExerciseSegment(at(start), at(end), type)

    private fun read(fake: SessionPages, days: DayRange = december, available: Boolean = true): SessionRead {
        var result: Result<SessionRead>? = null
        suspend { HealthConnectSessions(fake) { available }.sessions(days, paris) }
            .startCoroutine(Continuation(EmptyCoroutineContext) { result = it })
        return requireNotNull(result).getOrThrow()
    }

    private fun sessionsOf(read: SessionRead): List<Session> = (read as SessionRead.Read).sessions

    @Test
    fun `follows the page token and returns both pages`() {
        val fake = FakePages(
            listOf(
                SessionPage(listOf(record("2026-12-01T08:00+01:00", "2026-12-01T09:00+01:00")), "p2"),
                SessionPage(listOf(record("2026-12-02T08:00+01:00", "2026-12-02T09:00+01:00")), null),
            ),
        )

        val sessions = sessionsOf(read(fake))

        assertEquals(2, sessions.size)
        assertEquals(listOf(null, "p2"), fake.calls.map { it.token })
    }

    @Test
    fun `stops on an empty token`() {
        val fake = FakePages(listOf(SessionPage(emptyList(), "")))

        read(fake)

        assertEquals(1, fake.calls.size)
    }

    @Test
    fun `reads one day before the first day to one day after the last`() {
        val fake = FakePages(listOf(SessionPage(emptyList(), null)))

        read(fake)

        assertEquals(at("2026-11-30T00:00+01:00"), fake.calls[0].from)
        assertEquals(at("2026-12-04T00:00+01:00"), fake.calls[0].until)
    }

    @Test
    fun `leaves pauses out of the active time and keeps rests`() {
        val fake = FakePages(
            listOf(
                SessionPage(
                    listOf(
                        record(
                            "2026-12-01T08:00+01:00",
                            "2026-12-01T09:00+01:00",
                            segments = listOf(
                                segment("2026-12-01T08:10+01:00", "2026-12-01T08:20+01:00", ExerciseSegment.EXERCISE_SEGMENT_TYPE_PAUSE),
                                segment("2026-12-01T08:30+01:00", "2026-12-01T08:35+01:00", ExerciseSegment.EXERCISE_SEGMENT_TYPE_REST),
                            ),
                        ),
                    ),
                    null,
                ),
            ),
        )

        assertEquals(
            listOf(Session(at("2026-12-01T08:00+01:00"), Duration.ofMinutes(50), at("2026-12-01T09:00+01:00"), Sport.Running)),
            sessionsOf(read(fake)),
        )
    }

    private val sportTable = mapOf(
        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING to Sport.Running,
        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL to Sport.IndoorRunning,
        ExerciseSessionRecord.EXERCISE_TYPE_WALKING to Sport.Walking,
        ExerciseSessionRecord.EXERCISE_TYPE_HIKING to Sport.Hiking,
        ExerciseSessionRecord.EXERCISE_TYPE_BIKING to Sport.Cycling,
        ExerciseSessionRecord.EXERCISE_TYPE_BIKING_STATIONARY to Sport.IndoorCycling,
        ExerciseSessionRecord.EXERCISE_TYPE_ELLIPTICAL to Sport.Elliptical,
        ExerciseSessionRecord.EXERCISE_TYPE_ROWING to Sport.Rowing,
        ExerciseSessionRecord.EXERCISE_TYPE_ROWING_MACHINE to Sport.Rowing,
        ExerciseSessionRecord.EXERCISE_TYPE_YOGA to Sport.Yoga,
        ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING to Sport.Strength,
        ExerciseSessionRecord.EXERCISE_TYPE_WEIGHTLIFTING to Sport.Strength,
        ExerciseSessionRecord.EXERCISE_TYPE_HIGH_INTENSITY_INTERVAL_TRAINING to Sport.Hiit,
        ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_POOL to Sport.PoolSwimming,
        ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_OPEN_WATER to Sport.OpenWaterSwimming,
        ExerciseSessionRecord.EXERCISE_TYPE_SNOWBOARDING to Sport.Snowboarding,
    )

    private fun sportOf(type: Int): Sport? {
        val page = SessionPage(listOf(record("2026-12-01T08:00+01:00", "2026-12-01T09:00+01:00", type)), null)
        return sessionsOf(read(FakePages(listOf(page)))).single().sport
    }

    @Test
    fun `maps every listed exercise type to its sport`() {
        sportTable.forEach { (type, sport) -> assertEquals("type $type", sport, sportOf(type)) }
    }

    @Test
    fun `gives no sport to other workout, skiing or an unknown type`() {
        listOf(ExerciseSessionRecord.EXERCISE_TYPE_OTHER_WORKOUT, ExerciseSessionRecord.EXERCISE_TYPE_SKIING, 999)
            .forEach { assertEquals("type $it", null, sportOf(it)) }
    }

    @Test
    fun `an unnamed sport keeps the minutes`() {
        val page = SessionPage(listOf(record("2026-12-01T08:00+01:00", "2026-12-01T09:00+01:00", 999)), null)

        assertEquals(Duration.ofMinutes(60), sessionsOf(read(FakePages(listOf(page)))).single().active)
    }

    @Test
    fun `keeps every exercise type`() {
        val types = listOf(
            ExerciseSessionRecord.EXERCISE_TYPE_RUNNING,
            ExerciseSessionRecord.EXERCISE_TYPE_WALKING,
            ExerciseSessionRecord.EXERCISE_TYPE_YOGA,
        )
        val fake = FakePages(
            listOf(SessionPage(types.map { record("2026-12-01T08:00+01:00", "2026-12-01T09:00+01:00", it) }, null)),
        )

        assertEquals(3, sessionsOf(read(fake)).size)
    }

    @Test
    fun `returns a session that began the day before whole`() {
        val fake = FakePages(listOf(SessionPage(listOf(record("2026-11-30T23:30+01:00", "2026-12-01T00:20+01:00")), null)))

        assertEquals(
            listOf(Session(at("2026-11-30T23:30+01:00"), Duration.ofMinutes(50), at("2026-12-01T00:20+01:00"), Sport.Running)),
            sessionsOf(read(fake)),
        )
    }

    @Test
    fun `drops a record that ends exactly at the range start`() {
        val fake = FakePages(listOf(SessionPage(listOf(record("2026-11-30T23:00+01:00", "2026-12-01T00:00+01:00")), null)))

        assertTrue(sessionsOf(read(fake)).isEmpty())
    }

    @Test
    fun `reads nothing when first is after last`() {
        val fake = FakePages(emptyList())

        val result = read(fake, DayRange(LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 1)))

        assertEquals(SessionRead.Read(emptyList()), result)
        assertTrue(fake.calls.isEmpty())
    }

    private fun failing(error: Throwable) = SessionPages { _, _, _ -> throw error }

    @Test
    fun `reports unavailable without calling the page reader`() {
        val fake = FakePages(emptyList())

        assertEquals(SessionRead.Unavailable, read(fake, available = false))
        assertTrue(fake.calls.isEmpty())
    }

    @Test
    fun `reports not allowed on a security exception`() {
        assertEquals(SessionRead.NotAllowed, read(failing(SecurityException())))
    }

    @Test
    fun `reports failed on an IO exception`() {
        assertEquals(SessionRead.Failed, read(failing(IOException())))
    }

    @Test
    fun `reports failed on a remote exception`() {
        assertEquals(SessionRead.Failed, read(failing(RemoteException("dead"))))
    }

    @Test
    fun `reports failed on an illegal state exception`() {
        assertEquals(SessionRead.Failed, read(failing(IllegalStateException())))
    }

    @Test
    fun `reports failed on an illegal argument exception`() {
        assertEquals(SessionRead.Failed, read(failing(IllegalArgumentException())))
    }

    @Test
    fun `reports failed when the same page token comes back`() {
        val fake = FakePages(
            listOf(
                SessionPage(emptyList(), "p2"),
                SessionPage(emptyList(), "p2"),
                SessionPage(emptyList(), "p2"),
            ),
        )

        assertEquals(SessionRead.Failed, read(fake))
        assertEquals(2, fake.calls.size)
    }

    @Test
    fun `reports failed when a page token comes back in a cycle`() {
        val fake = FakePages(
            listOf(
                SessionPage(emptyList(), "p2"),
                SessionPage(emptyList(), "p3"),
                SessionPage(emptyList(), "p2"),
                SessionPage(emptyList(), "p3"),
            ),
        )

        assertEquals(SessionRead.Failed, read(fake))
        assertEquals(3, fake.calls.size)
    }

    @Test
    fun `reports unavailable, not an empty read, for an inverted range`() {
        val inverted = DayRange(LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 1))

        assertEquals(SessionRead.Unavailable, read(FakePages(emptyList()), inverted, available = false))
    }

    @Test
    fun `reports failed, not a partial read, when the second page throws`() {
        var calls = 0
        val pages = SessionPages { _, _, _ ->
            if (calls++ == 0) {
                SessionPage(listOf(record("2026-12-01T08:00+01:00", "2026-12-01T09:00+01:00")), "p2")
            } else {
                throw IOException()
            }
        }

        assertEquals(SessionRead.Failed, read(pages))
    }

    @Test
    fun `lets cancellation propagate`() {
        assertThrows(CancellationException::class.java) { read(failing(CancellationException())) }
    }

    @Test
    fun `does not catch an unexpected exception`() {
        assertThrows(UnsupportedOperationException::class.java) { read(failing(UnsupportedOperationException())) }
    }

    // Metadata's constructor is internal: the public factories leave the data origin without a package, so the origin is not built here.
    private fun mapped(id: String, device: Device?): Session {
        val record = ExerciseSessionRecord(
            at("2026-12-01T08:00+01:00"), null, at("2026-12-01T09:00+01:00"), null, Metadata.manualEntryWithId(id, device),
            ExerciseSessionRecord.EXERCISE_TYPE_RUNNING,
        )
        return sessionsOf(read(FakePages(listOf(SessionPage(listOf(record), null))))).single()
    }

    private fun device(manufacturer: String?, model: String?) = Device(Device.TYPE_WATCH, manufacturer, model)

    @Test
    fun `maps the record id`() {
        assertEquals(SessionId("abc"), mapped("abc", null).id)
    }

    @Test
    fun `gives no id to a record without one`() {
        val page = SessionPage(listOf(record("2026-12-01T08:00+01:00", "2026-12-01T09:00+01:00")), null)
        assertNull(sessionsOf(read(FakePages(listOf(page)))).single().id)
    }

    @Test
    fun `names the device by manufacturer and model`() {
        assertEquals("Garmin Forerunner 265", deviceName(device("Garmin", "Forerunner 265")))
    }

    @Test
    fun `names the device by its model alone`() {
        assertEquals("Forerunner 265", deviceName(device(null, "Forerunner 265")))
    }

    @Test
    fun `gives no device name for neither, blanks or no device`() {
        assertNull(deviceName(device(null, null)))
        assertNull(deviceName(device("  ", "")))
        assertNull(deviceName(null))
    }

    @Test
    fun `ignores a blank part of the device name`() {
        assertEquals("Garmin", deviceName(device("Garmin", " ")))
        assertEquals("Forerunner", deviceName(device("", "Forerunner")))
    }

    @Test
    fun `keeps the package and names the device in the origin`() {
        assertEquals(
            SessionOrigin("com.garmin.android.apps.connectmobile", "Garmin Forerunner 265"),
            sessionOrigin("com.garmin.android.apps.connectmobile", device("Garmin", "Forerunner 265")),
        )
    }

    @Test
    fun `gives no origin without a package`() {
        assertNull(sessionOrigin("", device("Garmin", "Forerunner 265")))
    }
}
