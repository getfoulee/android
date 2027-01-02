package com.eno33.foulee.usecase

import com.eno33.foulee.domain.Distance
import com.eno33.foulee.domain.Energy
import com.eno33.foulee.domain.Session
import com.eno33.foulee.domain.SessionId
import com.eno33.foulee.domain.Steps

/** One session read by id, and its figures over its own interval, from the app that wrote it (ADR 0014). */
interface SessionDetails {
    suspend fun session(id: SessionId): SessionLookup

    suspend fun distance(session: Session): Reading<Distance>

    suspend fun steps(session: Session): Reading<Steps>

    suspend fun energy(session: Session): Reading<Energy>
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
