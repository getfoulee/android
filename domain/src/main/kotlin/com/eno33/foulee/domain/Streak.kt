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
 * This set with [day] added, or removed if present. With [keepingOne], removing the last day
 * returns the set unchanged.
 */
fun Set<DayOfWeek>.toggling(day: DayOfWeek, keepingOne: Boolean = false): Set<DayOfWeek> = when {
    day !in this -> this + day
    keepingOne && size == 1 -> this
    else -> this - day
}

/**
 * The streak: active days in a row whose goal was met.
 *
 * A rest day neither extends nor breaks it. An unfinished today does not break it either.
 * Same rules as the iOS app, pinned by `contract/streak.json`.
 */
data class Streak(
    val current: Int,
    val best: Int,
    /** Health Connect hides older days and the streak runs back to the first readable one. */
    val isAtLeast: Boolean,
) {
    companion object {
        /** [readableFrom] is the first day the app may read, null with the whole history. */
        fun of(
            history: Map<LocalDate, Int>,
            goal: Goal,
            today: LocalDate,
            readableFrom: LocalDate? = null,
        ): Streak {
            val current = current(history, goal, today)
            return Streak(
                current = current,
                best = best(history, goal),
                isAtLeast = readableFrom != null && reachesStart(current, history, goal, today, readableFrom),
            )
        }

        private fun current(history: Map<LocalDate, Int>, goal: Goal, today: LocalDate): Int {
            val earliest = history.keys.minOrNull() ?: return 0
            val lastCounted = if (goal.isActive(today) && !history.meets(goal, today)) today.minusDays(1) else today
            return generateSequence(lastCounted) { it.minusDays(1) }
                .takeWhile { it >= earliest }
                .filter(goal::isActive)
                .takeWhile { history.meets(goal, it) }
                .count()
        }

        private fun best(history: Map<LocalDate, Int>, goal: Goal): Int {
            val first = history.keys.minOrNull() ?: return 0
            val last = history.keys.max()
            return daysBetween(first, last)
                .filter(goal::isActive)
                .runningFold(0) { run, day -> if (history.meets(goal, day)) run + 1 else 0 }
                .max()
        }

        /** Whether [current] is as long as the readable days allow, today counted as it stands. */
        private fun reachesStart(
            current: Int,
            history: Map<LocalDate, Int>,
            goal: Goal,
            today: LocalDate,
            readableFrom: LocalDate,
        ): Boolean {
            // A week back is enough: some day in it is active, so nothing older can lengthen the run.
            val from = maxOf(readableFrom, (history.keys.minOrNull() ?: today).minusWeeks(1))
            val everyDayMet = daysBetween(from, today)
                .associateWith { if (it == today) history[today] ?: 0 else goal.minutes }
            val longest = current(everyDayMet, goal, today)
            return longest > 0 && current >= longest
        }

        private fun Map<LocalDate, Int>.meets(goal: Goal, day: LocalDate): Boolean = (this[day] ?: 0) >= goal.minutes
    }
}
