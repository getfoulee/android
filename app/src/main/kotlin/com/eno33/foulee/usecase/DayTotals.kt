package com.eno33.foulee.usecase

import com.eno33.foulee.domain.Distance
import com.eno33.foulee.domain.Energy
import com.eno33.foulee.domain.Steps

/** The figures of a [LocalDay] (date and zone), one read per type so that a refused or failed type never hides another (ADR 0011). */
interface DayTotals {
    suspend fun steps(day: LocalDay): Reading<Steps>

    suspend fun distance(day: LocalDay): Reading<Distance>

    suspend fun energy(day: LocalDay): Reading<Energy>
}

/** The outcome of reading one figure. */
sealed interface Reading<out T> {
    data class Value<T>(val value: T) : Reading<T>

    /** Permission granted but nothing to show: nothing recorded that day, no step source, or only total calories (ADR 0011). */
    data object NoData : Reading<Nothing>

    /** The permission of that type is not granted. */
    data object Refused : Reading<Nothing>

    /** Health Connect is missing or needs an update. */
    data object Unavailable : Reading<Nothing>

    /** I/O, IPC or rate limit. */
    data object Failed : Reading<Nothing>
}

data class DayFigures(val steps: Reading<Steps>, val distance: Reading<Distance>, val energy: Reading<Energy>)
