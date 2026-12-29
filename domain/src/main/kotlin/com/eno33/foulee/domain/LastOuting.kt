package com.eno33.foulee.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * The latest outing, for the "Dernière séance" banner. Port of iOS `RecapStore.keep` (getfoulee/foulee at 76babaf).
 *
 * The day total truncates ([ActiveMinutes]) while the last outing rounds to the nearest minute, so
 * 18 min 30 s shows 18 for the day and 19 for the outing, as iOS `LastOutingCard`.
 * A null [sport] is a sport Foulée cannot name; such a session counts its minutes and can be the last one.
 * A session that rounds to 0 minutes is not an outing (ADR 0002: it gave no minute).
 */
data class LastOuting(val sport: Sport?, val start: Instant, val activeMinutes: Int) {
    companion object {
        /**
         * The outing row with the latest start among those that start at or after the later of [readableFrom] and the
         * first day of the month before [today]'s month. Null when there is none.
         * Rows are deduplicated over every session first, so a copy starting just before the window still merges.
         */
        fun of(sessions: List<Session>, readableFrom: LocalDate, today: LocalDate, zone: ZoneId): LastOuting? {
            val monthBefore = today.withDayOfMonth(1).minusMonths(1)
            val from = maxOf(readableFrom, monthBefore).atStartOfDay(zone).toInstant()
            // Rows come newest first, so the first one that qualifies is the last outing.
            return OutingRows.of(sessions).firstNotNullOfOrNull { row ->
                val minutes = roundedMinutes(row)
                if (row.start >= from && minutes > 0) LastOuting(row.sport, row.start, minutes) else null
            }
        }

        private fun roundedMinutes(row: Session): Int = ((row.active.seconds + 30) / 60).toInt()
    }
}
