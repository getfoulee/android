package com.eno33.foulee.adapter.healthconnect

import android.content.Context
import android.util.Log
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.metadata.Metadata
import androidx.test.platform.app.InstrumentationRegistry
import com.eno33.foulee.domain.Goal
import com.eno33.foulee.usecase.DayRange
import com.eno33.foulee.usecase.HistoryAccess
import com.eno33.foulee.usecase.SessionRead
import com.eno33.foulee.usecase.TodayAndStreak
import com.eno33.foulee.usecase.TodayResult
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.CompletableFuture
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test

/**
 * Checks of ADR 0004 and ADR 0005 against a real Health Connect (issue #51). Debug builds only.
 * Needs READ_EXERCISE and WRITE_EXERCISE granted: see docs/knowledge/EMULATOR_CHECKS.md.
 */
class EmulatorChecks {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val zone: ZoneId = ZoneId.systemDefault()
    private val client by lazy { HealthConnectClient.getOrCreate(context) }
    private val seeded = mutableListOf<String>()
    private val tag = "EmulatorChecks"

    @Before
    fun anchorNow() {
        // Writes the anchor now, so it is as close as possible to the platform's own grant time.
        assertTrue(run { healthConnectHistoryLimit(context).access() } is HistoryAccess.Since)
    }

    @After
    fun clean() {
        if (seeded.isNotEmpty()) run { client.deleteRecords(ExerciseSessionRecord::class, seeded, emptyList()) }
        seeded.clear()
    }

    @Test
    fun sessionAcrossMidnightIsReturnedWhole() {
        val day = LocalDate.now(zone).minusDays(5)
        val start = day.minusDays(1).atTime(23, 30).atZone(zone).toInstant()
        val end = day.atTime(0, 30).atZone(zone).toInstant()
        seed(start, end)

        val read = run { healthConnectSessions(context).sessions(DayRange(day, day), zone) }

        val sessions = (read as SessionRead.Read).sessions
        Log.i(tag, "midnight: $sessions")
        assertEquals(listOf(start), sessions.map { it.start })
        assertEquals(listOf(end), sessions.map { it.end })
    }

    @Test
    fun sessionStartingBeforeTheCutoffIsNotReturned() {
        val cutoff = (run { healthConnectHistoryLimit(context).access() } as HistoryAccess.Since).cutoff
        val start = cutoff.minus(Duration.ofMinutes(10))
        seed(start, cutoff.plus(Duration.ofMinutes(20)))
        val first = cutoff.atZone(zone).toLocalDate().minusDays(1)

        val read = run { healthConnectSessions(context).sessions(DayRange(first, first.plusDays(2)), zone) }

        val starts = (read as SessionRead.Read).sessions.map { it.start }
        Log.i(tag, "cutoff $cutoff, seeded start $start, returned starts $starts")
        assertFalse(start in starts)
    }

    @Test
    fun todayAndStreakCountOnlyWhatIsReadable() {
        val today = LocalDate.now(zone)
        val now = Instant.now()
        // Both sessions stay on today's date: keep clear of midnight.
        assumeTrue(now.atZone(zone).toLocalTime().isAfter(LocalTime.of(1, 0)))
        val cutoff = (run { healthConnectHistoryLimit(context).access() } as HistoryAccess.Since).cutoff
        val firstDay = cutoff.atZone(zone).toLocalDate().let { if (it.atStartOfDay(zone).toInstant() >= cutoff) it else it.plusDays(1) }
        // Hidden: noon, 2 days before the first readable day. Readable: 30 minutes at noon on every day from
        // the first readable day to yesterday, and 30 minutes ending 5 minutes ago today.
        val noon = { d: LocalDate -> d.atTime(12, 0).atZone(zone).toInstant() }
        seed(noon(firstDay.minusDays(2)), noon(firstDay.minusDays(2)).plus(Duration.ofMinutes(30)))
        firstDay.datesUntil(today).forEach { seed(noon(it), noon(it).plus(Duration.ofMinutes(30))) }
        seed(now.minus(Duration.ofMinutes(35)), now.minus(Duration.ofMinutes(5)))
        val goal = Goal(minutes = 20, chosenDays = emptySet())
        val days = firstDay.datesUntil(today.plusDays(1)).count().toInt()

        val result = run { TodayAndStreak(healthConnectSessions(context), healthConnectHistoryLimit(context)).of(goal, today, zone) }

        Log.i(tag, "today and streak: $result")
        val ready = result as TodayResult.Ready
        assertEquals(30, ready.minutes)
        assertEquals(days, ready.streak.current)
        assertEquals(days, ready.streak.best)
        assertTrue(ready.streak.isAtLeast)
    }

    /** Step 1 of the regrant check: run while every Foulee permission is revoked. */
    @Test
    fun regrantStep1WhileRevoked() {
        assertEquals(HistoryAccess.NotAllowed, run { healthConnectHistoryLimit(context).access() })
        assertFalse(context.getSharedPreferences("history_anchor", Context.MODE_PRIVATE).contains("anchor_epoch_ms"))
    }

    /** Step 2: run after granting again, with `-e since <epoch ms taken just before the grant>`. */
    @Test
    fun regrantStep2AnchorIsNew() {
        val since = Instant.ofEpochMilli(
            InstrumentationRegistry.getArguments().getString("since")?.toLong() ?: error("pass -e since <epoch ms>"),
        )
        val access = run { healthConnectHistoryLimit(context).access() } as HistoryAccess.Since
        val anchor = access.cutoff.plus(Duration.ofHours(30 * 24))
        Log.i(tag, "anchor $anchor, grant not before $since")
        assertTrue(anchor >= since)
    }

    private fun seed(start: Instant, end: Instant) {
        val record = ExerciseSessionRecord(
            startTime = start,
            startZoneOffset = zone.rules.getOffset(start),
            endTime = end,
            endZoneOffset = zone.rules.getOffset(end),
            metadata = Metadata.manualEntry(),
            exerciseType = ExerciseSessionRecord.EXERCISE_TYPE_RUNNING,
        )
        seeded += run { client.insertRecords(listOf(record)) }.recordIdsList
    }

    // The tests need no coroutine library: run one suspend call to completion on this thread's helper.
    private fun <T> run(block: suspend () -> T): T {
        val done = CompletableFuture<Result<T>>()
        block.startCoroutine(Continuation(EmptyCoroutineContext) { done.complete(it) })
        return done.get().getOrThrow()
    }
}
