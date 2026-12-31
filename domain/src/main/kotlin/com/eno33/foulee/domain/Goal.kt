package com.eno33.foulee.domain

import java.time.DayOfWeek
import java.time.LocalDate

/** A count of steps. */
@JvmInline
value class Steps(val count: Int)

/** What the user aims for. No day chosen means every day. */
data class Goal(val minutes: Int, private val chosenDays: Set<DayOfWeek>, val steps: Steps = Default.steps) {
    val activeDays: Set<DayOfWeek> = chosenDays.ifEmpty { DayOfWeek.entries.toSet() }

    fun isActive(day: LocalDate): Boolean = day.dayOfWeek in activeDays

    /** iOS `DailyGoals(steps:stepsGoal:...)`: met when the goal is positive and reached. */
    fun reachesSteps(today: Steps): Boolean = steps.count > 0 && today.count >= steps.count

    companion object {
        /** The minutes the screen offers. `Goal` itself accepts any value. */
        val MinuteChoices: IntProgression = 10..60 step 5

        /** The steps the screen offers. `Goal` itself accepts any value. */
        val StepChoices: IntProgression = 2_000..15_000 step 500

        /**
         * What a new install starts with, as on iOS. The 8 000 steps of `Objectif.png` come from the
         * iOS screenshot seed, not from the default, which is 6 000.
         */
        // Must stay the first val that builds a Goal: its default argument reads Default, still null before this line.
        val Default = Goal(
            minutes = 20,
            steps = Steps(6_000),
            chosenDays = setOf(
                DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY,
            ),
        )
    }
}

/**
 * Same rule as iOS `TodaySnapshot.movedOnRestDay`: on a rest day only, any minute, or the
 * steps goal reached. `null` steps are unknown and count as not reached.
 */
fun movedOnRestDay(minutes: Int, steps: Steps?, goal: Goal, today: LocalDate): Boolean =
    !goal.isActive(today) && (minutes > 0 || (steps != null && goal.reachesSteps(steps)))
