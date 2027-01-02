package com.eno33.foulee.domain

import java.time.Duration

/** What one sport added up to over a period. A null [sport] is a sport Foulée cannot name (iOS `.other`). */
data class SportTotal(val sport: Sport?, val sessions: Int, val active: Duration, val distance: Distance?)

/** "Par sport" of the weekly summary. Port of iOS `Recap.sportTotals` (getfoulee/foulee at 4e8c9d2), without legs. */
object SportTotals {
    /**
     * Empty unless the rows hold two sports or more (one sport's totals are the period's). Most time
     * first; on equal time the smaller iOS raw value first (A to Z), as iOS does. A null distance was not read
     * or not recorded: a sport none of whose rows has one shows null, not 0.
     */
    fun of(rows: List<Pair<Session, Distance?>>): List<SportTotal> {
        val bySport = rows.groupBy { it.first.sport }
        if (bySport.size < 2) return emptyList()
        return bySport.map { (sport, group) ->
            val distances = group.mapNotNull { it.second }
            SportTotal(
                sport = sport,
                sessions = group.size,
                active = group.fold(Duration.ZERO) { sum, row -> sum + row.first.active },
                distance = if (distances.isEmpty()) null else Distance(distances.sumOf { it.metres }),
            )
        }.sortedWith(compareByDescending<SportTotal> { it.active }.thenBy { rawValue(it.sport) })
    }

    /** The iOS `RecordedActivity` raw value: the case name in lower camel case, "other" for null. */
    private fun rawValue(sport: Sport?): String = sport?.name?.replaceFirstChar { it.lowercase() } ?: "other"
}
