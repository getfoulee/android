package com.eno33.foulee.usecase

import com.eno33.foulee.domain.Bpm
import com.eno33.foulee.domain.Distance
import com.eno33.foulee.domain.Elevation
import com.eno33.foulee.domain.Energy
import com.eno33.foulee.domain.Session
import com.eno33.foulee.domain.SessionId
import com.eno33.foulee.domain.Speed
import com.eno33.foulee.domain.Steps
import java.time.Instant

/** One session read by id, and its figures over its own interval, from the app that wrote it (ADR 0014). */
interface SessionDetails {
    suspend fun session(id: SessionId): SessionLookup

    suspend fun distance(session: Session): Reading<Distance>

    suspend fun steps(session: Session): Reading<Steps>

    suspend fun energy(session: Session): Reading<Energy>

    suspend fun heartRate(session: Session): Reading<HeartRateSummary>

    /** Every heart rate sample of the session, in time order, for the curve. */
    suspend fun heartRateSamples(session: Session): Reading<List<HeartRateSample>>

    suspend fun topSpeed(session: Session): Reading<Speed>

    suspend fun elevation(session: Session): Reading<Elevation>

    /**
     * Which of `READ_HEART_RATE`, `READ_SPEED`, `READ_ELEVATION_GAINED` are still to ask.
     * Empty when the grants cannot be read: there is nothing to ask then.
     */
    suspend fun missingDetailPermissions(): Set<DetailFigure>
}

/** The outcome of reading one session by id. */
sealed interface SessionLookup {
    data class Found(val session: Session) : SessionLookup

    /** Deleted, or no longer readable. */
    data object Gone : SessionLookup

    data object NotAllowed : SessionLookup

    data object Unavailable : SessionLookup

    data object Failed : SessionLookup
}

data class HeartRateSummary(val average: Bpm, val min: Bpm, val max: Bpm)

data class HeartRateSample(val time: Instant, val bpm: Bpm)

/** The figures of a session detail that need a permission of their own. */
enum class DetailFigure { HeartRate, Speed, Elevation }
