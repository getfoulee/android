package com.eno33.foulee.domain

import java.time.Duration
import java.time.Instant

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
     * One row per stretch of clock exercised, newest first. On the same start the shortest comes
     * first, as iOS (`startsFirst` reversed). Android then puts a named sport before null, then
     * the [Sport] ordinal, then the earlier `end`, so the order never depends on the input order (iOS ends on the sample
     * id, which Android does not have).
     *
     * A span is `start ..< start + active`. Two spans overlap when each starts strictly before the
     * other ends, so touching sessions stay apart (unlike `ActiveMinutes`, which folds them to
     * count). Chains merge. A session with no active time (or a negative one) covers no clock and keeps its own row.
     * A group of one is returned untouched.
     *
     * A merged row has the sport of the preferred session, the group's first start and the clock
     * of the union of the spans as [Session.active]. Nothing is summed.
     *
     * Preferred: longest `active`, then earliest `start`. iOS then breaks on the sample UUID;
     * this is an Android choice: a named sport before null, then the [Sport] ordinal.
     */
    fun of(sessions: List<Session>): List<Session> {
        val (empty, spanning) = sessions.partition { it.active <= Duration.ZERO }
        val groups = mutableListOf<MutableList<Session>>()
        var groupEnd = Instant.MIN
        for (next in spanning.sortedBy { it.start }) {
            if (groups.isNotEmpty() && next.start < groupEnd) {
                groups.last() += next
                groupEnd = maxOf(groupEnd, next.start.plus(next.active))
            } else {
                groups += mutableListOf(next)
                groupEnd = next.start.plus(next.active)
            }
        }
        return (groups.map(::row) + empty).sortedWith(rowOrder)
    }

    private val rowOrder = compareByDescending<Session> { it.start }
        .thenBy { it.active }
        .thenBy(nullsLast()) { it.sport }
        .thenBy { it.end }

    private val preference = compareByDescending<Session> { it.active }
        .thenBy { it.start }
        .thenBy(nullsLast()) { it.sport }

    private fun row(group: List<Session>): Session {
        val best = group.minWith(preference)
        if (group.size == 1) return best
        val start = group.minOf { it.start }
        val active = Duration.between(start, group.maxOf { it.start.plus(it.active) })
        return Session(start = start, active = active, sport = best.sport, id = best.id, origin = best.origin)
    }
}
