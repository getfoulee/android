package com.eno33.foulee

import com.eno33.foulee.domain.Distance
import com.eno33.foulee.domain.Energy
import com.eno33.foulee.domain.Steps
import com.eno33.foulee.usecase.DayRange
import com.eno33.foulee.usecase.DayTotals
import com.eno33.foulee.usecase.LocalDay
import com.eno33.foulee.usecase.Reading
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
    val asked = FakeAsked()
    var clock: Clock = fixedClock
    var history: HistoryLimit = object : HistoryLimit {
        override suspend fun access() = HistoryAccess.Whole
    }
    var steps: Reading<Steps> = Reading.NoData

    /** When set, the steps read waits for it: lets a test look at the screen while the read is pending. */
    var stepsGate: kotlinx.coroutines.CompletableDeferred<Unit>? = null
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
            dayTotals = object : DayTotals {
                override suspend fun steps(day: LocalDay): Reading<Steps> {
                    this@TestApplication.stepsGate?.await()
                    return this@TestApplication.steps
                }

                override suspend fun distance(day: LocalDay): Reading<Distance> = Reading.NoData

                override suspend fun energy(day: LocalDay): Reading<Energy> = Reading.NoData
            },
            goals = goals,
            asked = asked,
            clock = { this@TestApplication.clock },
        )
    }
}
