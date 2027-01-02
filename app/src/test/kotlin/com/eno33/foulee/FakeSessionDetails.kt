package com.eno33.foulee

import com.eno33.foulee.domain.Distance
import com.eno33.foulee.domain.Elevation
import com.eno33.foulee.domain.Energy
import com.eno33.foulee.domain.Session
import com.eno33.foulee.domain.SessionId
import com.eno33.foulee.domain.Speed
import com.eno33.foulee.domain.Steps
import com.eno33.foulee.usecase.DetailFigure
import com.eno33.foulee.usecase.HeartRateSample
import com.eno33.foulee.usecase.HeartRateSummary
import com.eno33.foulee.usecase.Reading
import com.eno33.foulee.usecase.SessionDetails
import com.eno33.foulee.usecase.SessionLookup

/** A [SessionDetails] for the screens: set what each read answers. Nothing is recorded by default. */
open class FakeSessionDetails(
    var lookup: SessionLookup = SessionLookup.Gone,
    var distance: Reading<Distance> = Reading.NoData,
    var steps: Reading<Steps> = Reading.NoData,
    var energy: Reading<Energy> = Reading.NoData,
    var heartRate: Reading<HeartRateSummary> = Reading.NoData,
    var heartRateSamples: Reading<List<HeartRateSample>> = Reading.NoData,
    var topSpeed: Reading<Speed> = Reading.NoData,
    var elevation: Reading<Elevation> = Reading.NoData,
    var missing: Set<DetailFigure> = emptySet(),
) : SessionDetails {
    override suspend fun session(id: SessionId): SessionLookup = lookup

    override suspend fun distance(session: Session): Reading<Distance> = distance

    override suspend fun steps(session: Session): Reading<Steps> = steps

    override suspend fun energy(session: Session): Reading<Energy> = energy

    override suspend fun heartRate(session: Session): Reading<HeartRateSummary> = heartRate

    override suspend fun heartRateSamples(session: Session): Reading<List<HeartRateSample>> = heartRateSamples

    override suspend fun topSpeed(session: Session): Reading<Speed> = topSpeed

    override suspend fun elevation(session: Session): Reading<Elevation> = elevation

    override suspend fun missingDetailPermissions(): Set<DetailFigure> = missing
}
