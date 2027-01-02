package com.eno33.foulee.adapter.healthconnect

import android.content.Context
import android.os.RemoteException
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.aggregate.AggregateMetric
import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ElevationGainedRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateGroupByDurationRequest
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.eno33.foulee.domain.Distance
import com.eno33.foulee.domain.Elevation
import com.eno33.foulee.domain.Energy
import com.eno33.foulee.domain.Steps
import com.eno33.foulee.usecase.DayRange
import com.eno33.foulee.usecase.LocalDay
import com.eno33.foulee.usecase.PeriodFigures
import com.eno33.foulee.usecase.Reading
import java.io.IOException
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Period
import java.time.ZoneId
import kotlin.coroutines.cancellation.CancellationException

/**
 * The only seam towards Health Connect: one grouped call per type. The daily maps hold only the days with a value,
 * over the local days `[from, until)`; the hourly list holds the start of each bucket with a value.
 */
internal interface PeriodAggregates {
    suspend fun steps(from: LocalDateTime, until: LocalDateTime): Map<LocalDate, Long>

    suspend fun distanceMetres(from: LocalDateTime, until: LocalDateTime): Map<LocalDate, Double>

    suspend fun activeKilocalories(from: LocalDateTime, until: LocalDateTime): Map<LocalDate, Double>

    suspend fun elevationMetres(from: LocalDateTime, until: LocalDateTime): Map<LocalDate, Double>

    suspend fun hourlySteps(from: Instant, until: Instant): List<Pair<Instant, Long>>
}

internal class HealthConnectPeriodFigures(
    private val aggregates: PeriodAggregates,
    private val isAvailable: () -> Boolean,
) : PeriodFigures {
    // The grouping is on local date-times of the records, so the zone has no part in the request.
    override suspend fun steps(days: DayRange, zone: ZoneId): Reading<Map<LocalDate, Steps>> =
        daily(days, aggregates::steps) { Steps(it.coerceIn(0, Int.MAX_VALUE.toLong()).toInt()) }

    override suspend fun distance(days: DayRange, zone: ZoneId): Reading<Map<LocalDate, Distance>> =
        daily(days, aggregates::distanceMetres, ::Distance)

    override suspend fun energy(days: DayRange, zone: ZoneId): Reading<Map<LocalDate, Energy>> =
        daily(days, aggregates::activeKilocalories, ::Energy)

    override suspend fun elevation(days: DayRange, zone: ZoneId): Reading<Map<LocalDate, Elevation>> =
        daily(days, aggregates::elevationMetres, ::Elevation)

    override suspend fun stepsByHour(day: LocalDay): Reading<Map<Int, Steps>> {
        val from = day.date.atStartOfDay(day.zone).toInstant()
        val until = day.date.plusDays(1).atStartOfDay(day.zone).toInstant()
        return guarded {
            val hours = aggregates.hourlySteps(from, until)
                .groupingBy { (start, _) -> start.atZone(day.zone).hour }
                // Two buckets share a local hour when the clocks go back.
                .fold(0L) { sum, (_, count) -> sum + count }
            hours.mapValues { Steps(it.value.coerceIn(0, Int.MAX_VALUE.toLong()).toInt()) }
        }
    }

    private suspend fun <R : Any, T> daily(
        days: DayRange,
        read: suspend (LocalDateTime, LocalDateTime) -> Map<LocalDate, R>,
        wrap: (R) -> T,
    ): Reading<Map<LocalDate, T>> {
        if (days.first.isAfter(days.last)) return Reading.NoData
        val from = days.first.atStartOfDay()
        val until = days.last.plusDays(1).atStartOfDay()
        return guarded { read(from, until).mapValues { wrap(it.value) } }
    }

    private suspend fun <K, V> guarded(read: suspend () -> Map<K, V>): Reading<Map<K, V>> {
        if (!isAvailable()) return Reading.Unavailable
        return try {
            val map = read()
            if (map.isEmpty()) Reading.NoData else Reading.Value(map)
        } catch (e: CancellationException) {
            // Before IllegalStateException, of which it is a subclass.
            throw e
        } catch (e: SecurityException) {
            Reading.Refused
        } catch (e: IOException) {
            Reading.Failed
        } catch (e: RemoteException) {
            Reading.Failed
        } catch (e: IllegalStateException) {
            Reading.Failed
        } catch (e: IllegalArgumentException) {
            Reading.Failed
        }
    }
}

/** Forwards to Health Connect and nothing else: to be checked on an emulator (docs/knowledge/EMULATOR_CHECKS.md), not by unit tests. */
internal class ClientPeriodAggregates(private val client: () -> HealthConnectClient) : PeriodAggregates {
    private suspend fun <T : Any> perDay(metric: AggregateMetric<T>, from: LocalDateTime, until: LocalDateTime): Map<LocalDate, T> {
        val request = AggregateGroupByPeriodRequest(setOf(metric), TimeRangeFilter.between(from, until), Period.ofDays(1))
        return buildMap {
            for (bucket in client().aggregateGroupByPeriod(request)) {
                bucket.result.valueOf(metric)?.let { put(bucket.startTime.toLocalDate(), it) }
            }
        }
    }

    private fun <T : Any> AggregationResult.valueOf(metric: AggregateMetric<T>): T? = if (contains(metric)) get(metric) else null

    override suspend fun steps(from: LocalDateTime, until: LocalDateTime) = perDay(StepsRecord.COUNT_TOTAL, from, until)

    override suspend fun distanceMetres(from: LocalDateTime, until: LocalDateTime) =
        perDay(DistanceRecord.DISTANCE_TOTAL, from, until).mapValues { it.value.inMeters }

    override suspend fun activeKilocalories(from: LocalDateTime, until: LocalDateTime) =
        perDay(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL, from, until).mapValues { it.value.inKilocalories }

    override suspend fun elevationMetres(from: LocalDateTime, until: LocalDateTime) =
        perDay(ElevationGainedRecord.ELEVATION_GAINED_TOTAL, from, until).mapValues { it.value.inMeters }

    override suspend fun hourlySteps(from: Instant, until: Instant): List<Pair<Instant, Long>> {
        val request = AggregateGroupByDurationRequest(
            setOf(StepsRecord.COUNT_TOTAL),
            TimeRangeFilter.between(from, until),
            Duration.ofHours(1),
        )
        return client().aggregateGroupByDuration(request).mapNotNull { bucket ->
            bucket.result.valueOf(StepsRecord.COUNT_TOTAL)?.let { bucket.startTime to it }
        }
    }
}

fun healthConnectPeriodFigures(context: Context): PeriodFigures {
    val app = context.applicationContext
    val available = { HealthConnectClient.getSdkStatus(app) == HealthConnectClient.SDK_AVAILABLE }
    // Built on each read, and only when available: getOrCreate would throw otherwise.
    return HealthConnectPeriodFigures(ClientPeriodAggregates { HealthConnectClient.getOrCreate(app) }, available)
}
