package com.eno33.foulee.domain

import java.time.Duration

/**
 * Collapses sessions that cover the same stretch of clock, so one walk written by a watch and an
 * app is one outing. Port of the row rule of iOS `WorkoutDeduplication.collapsingOverlaps`
 * (getfoulee/foulee at 76babaf).
 *
 * Out of scope: the "Foulée's own first" preference (iOS #1221; Android records nothing yet) and
 * leg regrouping (`OutingGrouping`; it needs the source and the outing id, which [Session] does
 * not carry, see #175).
 */
object OutingRows {
    /**
     * One row per stretch of clock exercised, newest first (then longest first).
     *
     * A span is `start ..< start + active`. Two spans overlap when each starts strictly before the
     * other ends, so touching sessions stay apart (unlike `ActiveMinutes`, which folds them to
     * count). Chains merge. A session with no active time covers no clock and keeps its own row.
     * A group of one is returned untouched.
     *
     * A merged row has the sport of the preferred session, the group's first start and the clock
     * of the union of the spans as [Session.active]. Nothing is summed.
     *
     * Preferred: longest `active`, then earliest `start`. iOS then breaks on the sample UUID,
     * which Android does not have; this is an Android choice: a named sport before null, then
     * the [Sport] ordinal.
     */
    fun of(sessions: List<Session>): List<Session> {
        val (empty, spanning) = sessions.partition { it.active <= Duration.ZERO }
        val groups = spanning.sortedBy { it.start }.fold(emptyList<List<Session>>()) { groups, next ->
            val last = groups.lastOrNull()
            if (last != null && next.start < last.maxOf { it.start.plus(it.active) }) {
                groups.dropLast(1) + listOf(last + next)
            } else {
                groups + listOf(listOf(next))
            }
        }
        return (groups.map(::row) + empty)
            .sortedWith(compareByDescending<Session> { it.start }.thenByDescending { it.active })
    }

    private val preference = compareByDescending<Session> { it.active }
        .thenBy { it.start }
        .thenBy { it.sport == null }
        .thenBy { it.sport?.ordinal ?: 0 }

    private fun row(group: List<Session>): Session {
        val best = group.minWith(preference)
        if (group.size == 1) return best
        val start = group.minOf { it.start }
        val active = Duration.between(start, group.maxOf { it.start.plus(it.active) })
        return Session(start = start, active = active, sport = best.sport)
    }
}
