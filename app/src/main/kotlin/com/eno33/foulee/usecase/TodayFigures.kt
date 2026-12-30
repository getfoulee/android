package com.eno33.foulee.usecase

import java.time.LocalDate
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

/** Steps, distance and energy of a day. Apart from [TodayAndStreak] on purpose: no figure here can reach the streak. */
class TodayFigures(private val totals: DayTotals) {
    suspend fun of(day: LocalDate): DayFigures = coroutineScope {
        val steps = async { totals.steps(day) }
        val distance = async { totals.distance(day) }
        val energy = async { totals.energy(day) }
        DayFigures(steps.await(), distance.await(), energy.await())
    }
}
