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
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test

/**
 * Checks of ADR 0004 and ADR 0005 against a real Health Connect (issue #51). Debug builds only.
 * Needs READ_EXERCISE and WRITE_EXERCISE granted: see docs/knowledge/EMULATOR_CHECKS.md.
 * The regrant check is in [RegrantChecks].
 */
class EmulatorChecks {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val zone: ZoneId = ZoneId.systemDefault()
    private val client by lazy { HealthConnectClient.getOrCreate(context) }
    private val seeded = mutableListOf<String>()
    private val tag = "EmulatorChecks"
    private lateinit var cutoff: Instant

    @Before
    fun readCutoff() {
        // Also writes the anchor now if there is none.
        val access = blocking { healthConnectHistoryLimit(context).access() }
        assertTrue("READ_EXERCISE not granted", access is HistoryAccess.Since)
        cutoff = (access as HistoryAccess.Since).cutoff
        Log.i(tag, "history anchor cutoff: $cutoff")
    }

    @After
    fun clean() {
        if (seeded.isNotEmpty()) blocking { client.deleteRecords(ExerciseSessionRecord::class, seeded, emptyList()) }
        seeded.clear()
    }

    @Test
    fun sessionAcrossMidnightIsReturnedWhole() {
        val day = LocalDate.now(zone).minusDays(5)
        val start = day.minusDays(1).atTime(23, 30).atZone(zone).toInstant()
        val end = day.atTime(0, 30).atZone(zone).toInstant()
        seed(start to end)

        val read = blocking { healthConnectSessions(context).sessions(DayRange(day, day), zone) }

        val sessions = (read as SessionRead.Read).sessions
        Log.i(tag, "midnight: $sessions")
        assertTrue(sessions.any { it.start == start && it.end == end })
    }

    /**
     * Health Connect skips its own 30-day cutoff for records written by the calling app, so the platform
     * returns the hidden session seeded here. That is not a bug: [TodayAndStreak] must drop it itself through
     * `readableFrom` (ADR 0005), and this test checks that it does: the hidden session is on the day just before
     * the readable run, so keeping it would raise the streak by one day.
     */
    @Test
    fun todayAndStreakCountOnlyWhatIsReadable() {
        val today = LocalDate.now(zone)
        val now = Instant.now()
        // Today's session ends 5 minutes ago and lasts 30: keep clear of midnight.
        assumeTrue(now.atZone(zone).toLocalTime().isAfter(LocalTime.of(1, 0)))
        val firstDay = cutoff.atZone(zone).toLocalDate().let { if (it.atStartOfDay(zone).toInstant() >= cutoff) it else it.plusDays(1) }
        // Hidden: start of the day before the first readable day: before the cutoff, and no empty day between it and
        // the readable run, so keeping it would lengthen the streak. Readable: 30 minutes at noon on every day from
        // the first readable day to yesterday, and 30 minutes ending 5 minutes ago today.
        val noon = { d: LocalDate -> d.atTime(12, 0).atZone(zone).toInstant() }
        val thirty = Duration.ofMinutes(30)
        seed(
            listOf(firstDay.minusDays(1).atStartOfDay(zone).toInstant().let { it to it.plus(thirty) }) +
                firstDay.datesUntil(today).map { noon(it) to noon(it).plus(thirty) }.toList() +
                (now.minus(Duration.ofMinutes(35)) to now.minus(Duration.ofMinutes(5))),
        )
        val goal = Goal(minutes = 20, chosenDays = emptySet())
        val days = firstDay.datesUntil(today.plusDays(1)).count().toInt()

        val result = blocking { TodayAndStreak(healthConnectSessions(context), healthConnectHistoryLimit(context)).of(goal, today, zone) }

        Log.i(tag, "today and streak: $result")
        val ready = result as TodayResult.Ready
        assertEquals(30, ready.minutes)
        assertEquals(days, ready.streak.current)
        assertEquals(days, ready.streak.best)
        assertTrue(ready.streak.isAtLeast)
    }

    private fun seed(vararg spans: Pair<Instant, Instant>) = seed(spans.toList())

    private fun seed(spans: List<Pair<Instant, Instant>>) {
        val records = spans.map { (start, end) ->
            ExerciseSessionRecord(
                startTime = start,
                startZoneOffset = zone.rules.getOffset(start),
                endTime = end,
                endZoneOffset = zone.rules.getOffset(end),
                metadata = Metadata.manualEntry(),
                exerciseType = ExerciseSessionRecord.EXERCISE_TYPE_RUNNING,
            )
        }
        seeded += blocking { client.insertRecords(records) }.recordIdsList
    }
}
