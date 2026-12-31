package com.eno33.foulee.adapter.healthconnect

import android.content.Context
import android.os.RemoteException
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.aggregate.AggregateMetric
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.eno33.foulee.domain.Distance
import com.eno33.foulee.domain.Energy
import com.eno33.foulee.domain.Steps
import com.eno33.foulee.usecase.DayTotals
import com.eno33.foulee.usecase.LocalDay
import com.eno33.foulee.usecase.Reading
import java.io.IOException
import java.time.Instant
import kotlin.coroutines.cancellation.CancellationException

/** The only seam towards Health Connect: one `aggregate` call per type over `[from, until)`; null when nothing is recorded. */
internal interface DayAggregates {
    suspend fun steps(from: Instant, until: Instant): Long?

    suspend fun distanceMetres(from: Instant, until: Instant): Double?

    suspend fun activeKilocalories(from: Instant, until: Instant): Double?
}

internal class HealthConnectDayTotals(
    private val aggregates: DayAggregates,
    private val isAvailable: () -> Boolean,
) : DayTotals {
    override suspend fun steps(day: LocalDay): Reading<Steps> =
        read(day, aggregates::steps) { Steps(it.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()) }

    override suspend fun distance(day: LocalDay): Reading<Distance> = read(day, aggregates::distanceMetres, ::Distance)

    override suspend fun energy(day: LocalDay): Reading<Energy> = read(day, aggregates::activeKilocalories, ::Energy)

    private suspend fun <R : Any, T> read(
        day: LocalDay,
        total: suspend (Instant, Instant) -> R?,
        wrap: (R) -> T,
    ): Reading<T> {
        if (!isAvailable()) return Reading.Unavailable
        val from = day.date.atStartOfDay(day.zone).toInstant()
        val until = day.date.plusDays(1).atStartOfDay(day.zone).toInstant()
        return try {
            total(from, until)?.let { Reading.Value(wrap(it)) } ?: Reading.NoData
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
internal class ClientDayAggregates(private val client: HealthConnectClient) : DayAggregates {
    private suspend fun <T : Any> total(metric: AggregateMetric<T>, from: Instant, until: Instant): T? =
        client.aggregate(AggregateRequest(setOf(metric), TimeRangeFilter.between(from, until)))[metric]

    override suspend fun steps(from: Instant, until: Instant) = total(StepsRecord.COUNT_TOTAL, from, until)

    override suspend fun distanceMetres(from: Instant, until: Instant) =
        total(DistanceRecord.DISTANCE_TOTAL, from, until)?.inMeters

    override suspend fun activeKilocalories(from: Instant, until: Instant) =
        total(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL, from, until)?.inKilocalories
}

fun healthConnectDayTotals(context: Context): DayTotals {
    val app = context.applicationContext
    val available = { HealthConnectClient.getSdkStatus(app) == HealthConnectClient.SDK_AVAILABLE }
    // Built on each read, and only when available: getOrCreate would throw otherwise.
    val aggregates = object : DayAggregates {
        private fun client() = ClientDayAggregates(HealthConnectClient.getOrCreate(app))

        override suspend fun steps(from: Instant, until: Instant) = client().steps(from, until)

        override suspend fun distanceMetres(from: Instant, until: Instant) = client().distanceMetres(from, until)

        override suspend fun activeKilocalories(from: Instant, until: Instant) = client().activeKilocalories(from, until)
    }
    return HealthConnectDayTotals(aggregates, available)
}
