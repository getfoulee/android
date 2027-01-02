package com.eno33.foulee.usecase

import com.eno33.foulee.domain.Distance
import com.eno33.foulee.domain.Elevation
import com.eno33.foulee.domain.Energy
import com.eno33.foulee.domain.Steps
import java.time.LocalDate
import java.time.ZoneId

/**
 * The figures of each day of a period, one read per type so that a refused or failed type hides only its own figures (ADR 0014).
 * The Health Connect adapter ignores `zone` and groups days by each record's own offset (ADR 0014).
 * A day absent from a map has no record; the whole reading is [Reading.NoData] when no day has one.
 */
interface PeriodFigures {
    suspend fun steps(days: DayRange, zone: ZoneId): Reading<Map<LocalDate, Steps>>

    suspend fun distance(days: DayRange, zone: ZoneId): Reading<Map<LocalDate, Distance>>

    suspend fun energy(days: DayRange, zone: ZoneId): Reading<Map<LocalDate, Energy>>

    suspend fun elevation(days: DayRange, zone: ZoneId): Reading<Map<LocalDate, Elevation>>

    /** The steps of each local hour (0..23) of [day]. */
    suspend fun stepsByHour(day: LocalDay): Reading<Map<Int, Steps>>
}
