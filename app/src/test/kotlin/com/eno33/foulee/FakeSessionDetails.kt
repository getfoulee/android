package com.eno33.foulee

import com.eno33.foulee.domain.Distance
import com.eno33.foulee.domain.Energy
import com.eno33.foulee.domain.Session
import com.eno33.foulee.domain.SessionId
import com.eno33.foulee.domain.Steps
import com.eno33.foulee.usecase.Reading
import com.eno33.foulee.usecase.SessionDetails
import com.eno33.foulee.usecase.SessionLookup

/** A [SessionDetails] for the screens: set what each read answers. Nothing is recorded by default. */
class FakeSessionDetails(
    var lookup: SessionLookup = SessionLookup.Gone,
    var distance: Reading<Distance> = Reading.NoData,
    var steps: Reading<Steps> = Reading.NoData,
    var energy: Reading<Energy> = Reading.NoData,
) : SessionDetails {
    override suspend fun session(id: SessionId): SessionLookup = lookup

    override suspend fun distance(session: Session): Reading<Distance> = distance

    override suspend fun steps(session: Session): Reading<Steps> = steps

    override suspend fun energy(session: Session): Reading<Energy> = energy
}
