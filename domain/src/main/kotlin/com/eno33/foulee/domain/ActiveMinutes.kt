package com.eno33.foulee.domain

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * A recorded session, reduced to what the minutes need.
 *
 * [active] leaves the pauses out, so it can be shorter than the time between [start] and [end].
 * [id] and [origin] are null when the source gives none, in tests, and in day pieces.
 * [sport] is null for a sport Foulée cannot name. Such a session counts its minutes and can be the last one ("Dernière séance").
 */
data class Session(
    val start: Instant,
    val active: Duration,
    val end: Instant = start.plus(active),
    val sport: Sport? = null,
    val id: SessionId? = null,
    val origin: SessionOrigin? = null,
)

/**
 * Active minutes per day, counted from sessions.
 *
 * Same rules as the iOS app, pinned by `contract/active-minutes.json`:
 * overlapping sessions count once, a session is cut at midnight, and seconds are summed over the
 * day before they are truncated to minutes.
 */
object ActiveMinutes {
    const val DAILY_CAP = 1_440

    /** Whole minutes per day. A day without any session is absent. */
    fun byDay(sessions: List<Session>, zone: ZoneId): Map<LocalDate, Int> =
        union(sessions.flatMap { it.cutAtMidnights(zone) }.mapNotNull { it.span() })
            .flatMap { it.splitByDay(zone) }
            .groupingBy { (day, _) -> day }
            .fold(Duration.ZERO) { total, (_, length) -> total + length }
            .mapValues { (_, length) -> length.toMinutes().toInt().coerceIn(0, DAILY_CAP) }

    /** One value per day from [first] to [last] included, zero where nothing was recorded. */
    fun daily(sessions: List<Session>, first: LocalDate, last: LocalDate, zone: ZoneId): Map<LocalDate, Int> {
        val recorded = byDay(sessions, zone)
        return daysBetween(first, last).associateWith { recorded[it] ?: 0 }
    }

    private data class Span(val start: Instant, val end: Instant)

    private fun Session.span(): Span? = Span(start, start.plus(active)).takeIf { it.start < it.end }

    /**
     * A paused session that crossed midnight, as one piece per day. Where the pauses fell is
     * unknown, so each day gets the share of the activity that its share of the clock is.
     */
    private fun Session.cutAtMidnights(zone: ZoneId): List<Session> {
        val clock = Duration.between(start, end)
        val wasPaused = active > Duration.ZERO && clock > active
        val pieces = Span(start, end).takeIf { wasPaused }?.splitByDay(zone).orEmpty()
        if (pieces.size < 2) return listOf(this)
        return pieces.map { (day, length) ->
            val share = length.toMillis() * active.toMillis() / clock.toMillis()
            Session(start = maxOf(start, day.atStartOfDay(zone).toInstant()), active = Duration.ofMillis(share))
        }
    }

    private fun Span.splitByDay(zone: ZoneId): List<Pair<LocalDate, Duration>> =
        daysBetween(start.atZone(zone).toLocalDate(), end.atZone(zone).toLocalDate())
            .map { day ->
                val from = maxOf(start, day.atStartOfDay(zone).toInstant())
                val until = minOf(end, day.plusDays(1).atStartOfDay(zone).toInstant())
                day to Duration.between(from, until)
            }
            .filter { (_, length) -> length > Duration.ZERO }
            .toList()

    private fun union(spans: List<Span>): List<Span> =
        spans.sortedBy { it.start }.fold(emptyList()) { merged, span ->
            val last = merged.lastOrNull()
            if (last == null || span.start > last.end) merged + span
            else merged.dropLast(1) + Span(last.start, maxOf(last.end, span.end))
        }
}

internal fun daysBetween(first: LocalDate, last: LocalDate): Sequence<LocalDate> =
    generateSequence(first) { it.plusDays(1) }.takeWhile { it <= last }

/** The Health Connect record id of a [Session]. */
@JvmInline
value class SessionId(val value: String)

/** Where a [Session] was written: the app's package and [device], e.g. "Garmin Forerunner 265", null when Health Connect gives neither manufacturer nor model. */
data class SessionOrigin(val packageName: String, val device: String?)
