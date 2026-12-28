package com.eno33.foulee.adapter.healthconnect

import android.content.Context
import android.os.RemoteException
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.records.ExerciseSegment
import androidx.health.connect.client.records.ExerciseSessionRecord
import com.eno33.foulee.domain.Session
import com.eno33.foulee.usecase.DayRange
import com.eno33.foulee.usecase.SessionRead
import com.eno33.foulee.usecase.SessionSource
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.io.IOException
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import kotlin.coroutines.cancellation.CancellationException

internal data class SessionPage(val records: List<ExerciseSessionRecord>, val next: String?)

/** The only seam towards Health Connect: one page of records whose start is in `[from, until)`. */
internal fun interface SessionPages {
    suspend fun read(from: Instant, until: Instant, pageToken: String?): SessionPage
}

internal class HealthConnectSessions(
    private val pages: SessionPages,
    private val isAvailable: () -> Boolean,
) : SessionSource {
    override suspend fun sessions(days: DayRange, zone: ZoneId): SessionRead {
        if (!isAvailable()) return SessionRead.Unavailable
        return try {
            read(days, zone)
        } catch (e: CancellationException) {
            // Before IllegalStateException, of which it is a subclass.
            throw e
        } catch (e: SecurityException) {
            SessionRead.NotAllowed
        } catch (e: IOException) {
            SessionRead.Failed
        } catch (e: RemoteException) {
            SessionRead.Failed
        } catch (e: IllegalStateException) {
            SessionRead.Failed
        } catch (e: IllegalArgumentException) {
            // A foreign invalid record must not crash every launch (ADR 0004, #32).
            SessionRead.Failed
        }
    }

    private suspend fun read(days: DayRange, zone: ZoneId): SessionRead {
        if (days.first.isAfter(days.last)) return SessionRead.Read(emptyList())
        val rangeStart = days.first.atStartOfDay(zone).toInstant()
        // The platform matches on start time only: look one day back for sessions that began earlier.
        val from = days.first.minusDays(1).atStartOfDay(zone).toInstant()
        val until = days.last.plusDays(1).atStartOfDay(zone).toInstant()
        val sessions = mutableListOf<Session>()
        val seen = mutableSetOf<String>()
        var token: String? = null
        do {
            val page = pages.read(from, until, token)
            page.records.filter { it.endTime.isAfter(rangeStart) }.mapTo(sessions) { it.toSession() }
            val next = page.next?.takeIf { it.isNotEmpty() }
            // A token that comes back, even in a cycle, would loop for ever.
            if (next != null && !seen.add(next)) return SessionRead.Failed
            token = next
        } while (token != null)
        return SessionRead.Read(sessions)
    }

    private fun ExerciseSessionRecord.toSession(): Session {
        val paused = segments
            .filter { it.segmentType == ExerciseSegment.EXERCISE_SEGMENT_TYPE_PAUSE }
            .fold(Duration.ZERO) { total, s -> total + Duration.between(s.startTime, s.endTime) }
        return Session(start = startTime, active = Duration.between(startTime, endTime) - paused, end = endTime)
    }
}

/** Forwards to Health Connect and nothing else: to be checked on an emulator (#4, docs/knowledge/EMULATOR_CHECKS.md), not by unit tests. */
internal class ClientSessionPages(private val client: HealthConnectClient) : SessionPages {
    override suspend fun read(from: Instant, until: Instant, pageToken: String?): SessionPage {
        val response = client.readRecords(
            ReadRecordsRequest(
                recordType = ExerciseSessionRecord::class,
                timeRangeFilter = TimeRangeFilter.between(from, until),
                pageToken = pageToken,
            ),
        )
        return SessionPage(response.records, response.pageToken)
    }
}

fun healthConnectSessions(context: Context): SessionSource {
    val app = context.applicationContext
    val available = { HealthConnectClient.getSdkStatus(app) == HealthConnectClient.SDK_AVAILABLE }
    // Built on each page read, and only when available: getOrCreate would throw otherwise.
    val pages = SessionPages { from, until, token ->
        ClientSessionPages(HealthConnectClient.getOrCreate(app)).read(from, until, token)
    }
    return HealthConnectSessions(pages, available)
}
