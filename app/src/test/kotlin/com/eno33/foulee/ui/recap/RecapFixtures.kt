package com.eno33.foulee.ui.recap

import com.eno33.foulee.domain.Goal
import com.eno33.foulee.domain.PeriodDays
import com.eno33.foulee.domain.PeriodKind
import com.eno33.foulee.domain.RecapPeriod
import com.eno33.foulee.domain.Session
import com.eno33.foulee.domain.Sport
import com.eno33.foulee.domain.Streak
import com.eno33.foulee.usecase.RecapResult
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

/** The week of `BilanSemaine.png`: Tuesday 29 December 2026, goal 30 min on weekdays, Monday kept, Tuesday at 18 min. */
object RecapFixtures {
    val today: LocalDate = LocalDate.of(2026, 12, 29)
    val goal = Goal(30, setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY))
    private val current = RecapPeriod.current(PeriodKind.Week, today)

    fun ready(
        minutes: Map<LocalDate, Int> = mapOf(today.minusDays(1) to 42, today to 18),
        rows: List<Session> = listOf(
            Session(Instant.parse("2026-12-29T08:12:00Z"), Duration.ofMinutes(18), sport = Sport.Running),
            Session(Instant.parse("2026-12-28T18:20:00Z"), Duration.ofMinutes(42), sport = Sport.Strength),
        ),
        streak: Streak = Streak(current = 12, best = 19, isAtLeast = false),
        readableFrom: LocalDate? = null,
        period: RecapPeriod = current,
        canGoEarlier: Boolean = true,
        canGoLater: Boolean = false,
        canAskWhole: Boolean = false,
    ) = RecapResult.Ready(
        period = period,
        streak = streak,
        days = PeriodDays.of(period, minutes, goal, today, readableFrom),
        rows = rows,
        canGoEarlier = canGoEarlier,
        canGoLater = canGoLater,
        readableFrom = readableFrom,
        canAskWhole = canAskWhole,
    )

    fun empty() = ready(minutes = emptyMap(), rows = emptyList(), streak = Streak(0, 0, false))
}
