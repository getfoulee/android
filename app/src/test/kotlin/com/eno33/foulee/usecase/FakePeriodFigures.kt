package com.eno33.foulee.usecase

import com.eno33.foulee.domain.Distance
import com.eno33.foulee.domain.Elevation
import com.eno33.foulee.domain.Energy
import com.eno33.foulee.domain.Steps
import java.time.LocalDate
import java.time.ZoneId

/** Returns what the test sets, for the use case stories. */
class FakePeriodFigures(
    var steps: Reading<Map<LocalDate, Steps>> = Reading.NoData,
    var distance: Reading<Map<LocalDate, Distance>> = Reading.NoData,
    var energy: Reading<Map<LocalDate, Energy>> = Reading.NoData,
    var elevation: Reading<Map<LocalDate, Elevation>> = Reading.NoData,
    var stepsByHour: Reading<Map<Int, Steps>> = Reading.NoData,
) : PeriodFigures {
    override suspend fun steps(days: DayRange, zone: ZoneId) = steps

    override suspend fun distance(days: DayRange, zone: ZoneId) = distance

    override suspend fun energy(days: DayRange, zone: ZoneId) = energy

    override suspend fun elevation(days: DayRange, zone: ZoneId) = elevation

    override suspend fun stepsByHour(day: LocalDay) = stepsByHour
}
