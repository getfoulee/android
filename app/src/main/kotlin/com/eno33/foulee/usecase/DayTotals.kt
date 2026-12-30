package com.eno33.foulee.usecase

import com.eno33.foulee.domain.Distance
import com.eno33.foulee.domain.Energy
import com.eno33.foulee.domain.Steps
import java.time.LocalDate

/** The day's figures, one read per type so that a refused or failed type never hides another (ADR 0011). */
interface DayTotals {
    suspend fun steps(day: LocalDate): Reading<Steps>

    suspend fun distance(day: LocalDate): Reading<Distance>

    suspend fun energy(day: LocalDate): Reading<Energy>
}

/** The outcome of reading one figure. */
sealed interface Reading<out T> {
    data class Value<T>(val value: T) : Reading<T>

    /** Permission granted, nothing recorded that day. */
    data object NoData : Reading<Nothing>

    /** The permission of that type is not granted. */
    data object Refused : Reading<Nothing>

    /** Health Connect is missing or needs an update. */
    data object Unavailable : Reading<Nothing>

    /** I/O, IPC or rate limit. */
    data object Failed : Reading<Nothing>
}

data class DayFigures(val steps: Reading<Steps>, val distance: Reading<Distance>, val energy: Reading<Energy>)
