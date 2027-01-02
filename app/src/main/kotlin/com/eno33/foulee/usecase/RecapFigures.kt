package com.eno33.foulee.usecase

import com.eno33.foulee.domain.ActiveMinutes
import com.eno33.foulee.domain.Distance
import com.eno33.foulee.domain.Elevation
import com.eno33.foulee.domain.Energy
import com.eno33.foulee.domain.OutingRows
import com.eno33.foulee.domain.PeriodKind
import com.eno33.foulee.domain.RecapPeriod
import com.eno33.foulee.domain.Session
import com.eno33.foulee.domain.SessionId
import com.eno33.foulee.domain.SportTotal
import com.eno33.foulee.domain.SportTotals
import com.eno33.foulee.domain.Steps
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/** A figure of the period and the same figure of the compared period. */
data class ComparedFigure<T>(val now: Reading<T>, val before: Reading<T>)

data class RecapFiguresResult(
    val comparedDays: RecapPeriod,
    val minutes: ComparedFigure<Int>,
    val steps: ComparedFigure<Steps>,
    val distance: ComparedFigure<Distance>,
    val sessions: ComparedFigure<Int>,
    val elevation: ComparedFigure<Elevation>,
    val energy: Reading<Energy>,
    /** From the rows whose distance was read, see [RecapFigures.of]. */
    val sports: List<SportTotal>,
    /** Only the rows shown first; the others are absent until asked. */
    val rowDistances: Map<SessionId, Reading<Distance>>,
)

/**
 * The figures of a summary page (ADR 0014): the totals are the sums of the daily maps of [PeriodFigures]
 * over the readable days, so a refused type hides only its own figures. A compared period the history limit cuts, even partly, is [Reading.NoData] (ADR 0014), never undercounted.
 */
class RecapFigures(
    private val sessions: SessionSource,
    private val figures: PeriodFigures,
    private val details: SessionDetails,
) {
    /** [shownRows]: how many rows, newest first, get their distance read now; the others wait for the screen to ask, through [SessionDetails.distance]. */
    suspend fun of(
        page: RecapResult.Ready,
        zone: ZoneId,
        shownRows: Int = defaultShownRows(page.period.kind),
    ): RecapFiguresResult = coroutineScope {
        val compared = page.period.comparedWith()
        val now = readable(page.period, page.readableFrom)
        val before = compared.takeUnless { page.readableFrom?.isAfter(it.first) == true }?.let { readable(it, page.readableFrom) }

        fun <T> total(days: DayRange?, read: suspend (DayRange) -> Reading<Map<LocalDate, T>>, sum: (List<T>) -> T) =
            async { if (days == null) Reading.NoData else read(days).summed(days, sum) }

        val steps = total(now, { figures.steps(it, zone) }) { Steps(it.sumOf(Steps::count)) }
        val stepsBefore = total(before, { figures.steps(it, zone) }) { Steps(it.sumOf(Steps::count)) }
        val distance = total(now, { figures.distance(it, zone) }) { Distance(it.sumOf(Distance::metres)) }
        val distanceBefore = total(before, { figures.distance(it, zone) }) { Distance(it.sumOf(Distance::metres)) }
        val elevation = total(now, { figures.elevation(it, zone) }) { Elevation(it.sumOf(Elevation::metres)) }
        val elevationBefore = total(before, { figures.elevation(it, zone) }) { Elevation(it.sumOf(Elevation::metres)) }
        val energy = total(now, { figures.energy(it, zone) }) { Energy(it.sumOf(Energy::kilocalories)) }
        val comparedRead = async { before?.let { sessions.sessions(it, zone) } }
        val limit = Semaphore(MAX_IN_FLIGHT)
        val distances = page.rows.take(shownRows).mapNotNull { row ->
            row.id?.let { id -> async { limit.withPermit { id to details.distance(row) } } }
        }.awaitAll().toMap()

        val rowsWithDistance = page.rows.map { it to (it.id?.let(distances::get) as? Reading.Value)?.value }
        val beforeSessions = comparedRead.await()
        RecapFiguresResult(
            comparedDays = compared,
            minutes = ComparedFigure(Reading.Value(page.days.minutes), beforeSessions.reading(before) { list, days ->
                ActiveMinutes.byDay(list, zone).filterKeys { it in days.first..days.last }.values.sum()
            }),
            steps = ComparedFigure(steps.await(), stepsBefore.await()),
            distance = ComparedFigure(distance.await(), distanceBefore.await()),
            sessions = ComparedFigure(Reading.Value(page.rows.size), beforeSessions.reading(before) { list, days ->
                val from = days.first.atStartOfDay(zone).toInstant()
                val until = days.last.plusDays(1).atStartOfDay(zone).toInstant()
                OutingRows.of(list).count { it.start >= from && it.start < until }
            }),
            elevation = ComparedFigure(elevation.await(), elevationBefore.await()),
            energy = energy.await(),
            sports = SportTotals.of(rowsWithDistance),
            rowDistances = distances,
        )
    }

    /** The days of [period] the phone lets the app read; null when there is none. */
    private fun readable(period: RecapPeriod, readableFrom: LocalDate?): DayRange? {
        val first = maxOf(period.first, readableFrom ?: period.first)
        return if (first > period.last) null else DayRange(first, period.last)
    }

    private fun <T> Reading<Map<LocalDate, T>>.summed(days: DayRange, sum: (List<T>) -> T): Reading<T> = when (this) {
        is Reading.Value -> value.filterKeys { it in days.first..days.last }.values.toList()
            .takeIf { it.isNotEmpty() }?.let { Reading.Value(sum(it)) } ?: Reading.NoData
        Reading.NoData -> Reading.NoData
        Reading.Refused -> Reading.Refused
        Reading.Unavailable -> Reading.Unavailable
        Reading.Failed -> Reading.Failed
    }

    private fun <T> SessionRead?.reading(days: DayRange?, of: (List<Session>, DayRange) -> T): Reading<T> = when {
        this == null || days == null -> Reading.NoData
        else -> when (this) {
            is SessionRead.Read -> Reading.Value(of(sessions, days))
            SessionRead.Unavailable -> Reading.Unavailable
            SessionRead.NotAllowed -> Reading.Refused
            SessionRead.Failed -> Reading.Failed
        }
    }

    private fun defaultShownRows(kind: PeriodKind): Int = if (kind == PeriodKind.Month) MONTH_ROWS else Int.MAX_VALUE

    private companion object {
        /** Rate limit, story #429. */
        const val MAX_IN_FLIGHT = 4
        const val MONTH_ROWS = 5
    }
}
