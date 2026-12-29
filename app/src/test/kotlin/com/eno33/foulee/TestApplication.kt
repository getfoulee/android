package com.eno33.foulee

import com.eno33.foulee.usecase.DayRange
import com.eno33.foulee.usecase.HistoryAccess
import com.eno33.foulee.usecase.HistoryLimit
import com.eno33.foulee.usecase.SessionRead
import com.eno33.foulee.usecase.SessionSource
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

private val fixedClock: Clock = Clock.fixed(Instant.parse("2026-12-28T10:00:00Z"), ZoneOffset.UTC)

/** Fakes for every port. Tests reach them through the vars, which are read on every call. */
class TestApplication : FouleeApplication() {
    val access = FakeAccess()
    val goals = FakeGoalStore()
    var clock: Clock = fixedClock
    var history: HistoryLimit = object : HistoryLimit {
        override suspend fun access() = HistoryAccess.Whole
    }
    var sessions: SessionSource = object : SessionSource {
        override suspend fun sessions(days: DayRange, zone: ZoneId) = SessionRead.Read(emptyList())
    }

    override val ports: Ports by lazy {
        Ports(
            access = access,
            history = object : HistoryLimit {
                override suspend fun access() = this@TestApplication.history.access()
            },
            sessions = object : SessionSource {
                override suspend fun sessions(days: DayRange, zone: ZoneId) = this@TestApplication.sessions.sessions(days, zone)
            },
            goals = goals,
            clock = { this@TestApplication.clock },
        )
    }
}
