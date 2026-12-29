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

/** Fakes for every port. Tests reach the access fake through [access]. */
class TestApplication : FouleeApplication() {
    val access = FakeAccess()

    override val ports: Ports by lazy {
        Ports(
            access = access,
            history = object : HistoryLimit {
                override suspend fun access() = HistoryAccess.Whole
            },
            sessions = object : SessionSource {
                override suspend fun sessions(days: DayRange, zone: ZoneId) = SessionRead.Read(emptyList())
            },
            goals = FakeGoalStore(),
            clock = { fixedClock },
        )
    }
}
