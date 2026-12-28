package com.eno33.foulee.adapter.healthconnect

import androidx.health.connect.client.records.ExerciseSegment
import androidx.health.connect.client.records.ExerciseSessionRecord
import com.eno33.foulee.domain.Session
import com.eno33.foulee.usecase.DayRange
import com.eno33.foulee.usecase.SessionRead
import com.eno33.foulee.usecase.SessionSource
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

internal data class SessionPage(val records: List<ExerciseSessionRecord>, val next: String?)

/** The only seam towards Health Connect: one page of records whose start is in `[from, until)`. */
internal fun interface SessionPages {
    suspend fun read(from: Instant, until: Instant, pageToken: String?): SessionPage
}

internal class HealthConnectSessions(private val pages: SessionPages) : SessionSource {
    override suspend fun sessions(days: DayRange, zone: ZoneId): SessionRead {
        if (days.first.isAfter(days.last)) return SessionRead.Read(emptyList())
        val rangeStart = days.first.atStartOfDay(zone).toInstant()
        // The platform matches on start time only: look one day back for sessions that began earlier.
        val from = days.first.minusDays(1).atStartOfDay(zone).toInstant()
        val until = days.last.plusDays(1).atStartOfDay(zone).toInstant()
        val sessions = mutableListOf<Session>()
        var token: String? = null
        do {
            val page = pages.read(from, until, token)
            page.records.filter { it.endTime.isAfter(rangeStart) }.mapTo(sessions) { it.toSession() }
            token = page.next?.takeIf { it.isNotEmpty() }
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
