package com.eno33.foulee.adapter.healthconnect

import android.content.Context
import android.os.RemoteException
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.aggregate.AggregateMetric
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.metadata.DataOrigin
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.eno33.foulee.domain.Distance
import com.eno33.foulee.domain.Energy
import com.eno33.foulee.domain.Session
import com.eno33.foulee.domain.SessionId
import com.eno33.foulee.domain.Steps
import com.eno33.foulee.usecase.Reading
import com.eno33.foulee.usecase.SessionDetails
import com.eno33.foulee.usecase.SessionLookup
import java.io.IOException
import java.time.Instant
import kotlin.coroutines.cancellation.CancellationException

/**
 * The only seam towards Health Connect: one record by id (null when there is none), and one `aggregate`
 * per type over `[from, until)` restricted to the [origin] package, or to no origin when null.
 */
internal interface SessionRecords {
    suspend fun record(id: String): ExerciseSessionRecord?

    suspend fun steps(from: Instant, until: Instant, origin: String?): Long?

    suspend fun distanceMetres(from: Instant, until: Instant, origin: String?): Double?

    suspend fun activeKilocalories(from: Instant, until: Instant, origin: String?): Double?
}

internal class HealthConnectSessionDetails(
    private val records: SessionRecords,
    private val isAvailable: () -> Boolean,
) : SessionDetails {
    override suspend fun session(id: SessionId): SessionLookup {
        if (!isAvailable()) return SessionLookup.Unavailable
        return try {
            records.record(id.value)?.let { SessionLookup.Found(it.toSession()) } ?: SessionLookup.Gone
        } catch (e: CancellationException) {
            // Before IllegalStateException, of which it is a subclass.
            throw e
        } catch (e: SecurityException) {
            SessionLookup.NotAllowed
        } catch (e: IOException) {
            SessionLookup.Failed
        } catch (e: RemoteException) {
            SessionLookup.Failed
        } catch (e: IllegalStateException) {
            SessionLookup.Failed
        } catch (e: IllegalArgumentException) {
            SessionLookup.Failed
        }
    }

    override suspend fun distance(session: Session): Reading<Distance> = read(session, records::distanceMetres, ::Distance)

    override suspend fun steps(session: Session): Reading<Steps> =
        read(session, records::steps) { Steps(it.coerceIn(0, Int.MAX_VALUE.toLong()).toInt()) }

    override suspend fun energy(session: Session): Reading<Energy> = read(session, records::activeKilocalories, ::Energy)

    private suspend fun <R : Any, T> read(
        session: Session,
        total: suspend (Instant, Instant, String?) -> R?,
        wrap: (R) -> T,
    ): Reading<T> {
        if (!isAvailable()) return Reading.Unavailable
        return try {
            total(session.start, session.end, session.origin?.packageName)?.let { Reading.Value(wrap(it)) } ?: Reading.NoData
        } catch (e: CancellationException) {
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

/**
 * Forwards to Health Connect and nothing else: to be checked on an emulator (docs/knowledge/EMULATOR_CHECKS.md), not by unit tests.
 * connect-client 1.1.0 (`HealthConnectClientUpsideDownImpl.readRecord`) throws `RemoteException("No records")`
 * when the id matches nothing; the same message is the only way to tell it from a dead service. Before API 34 the
 * service path is not verified.
 */
internal class ClientSessionRecords(private val client: () -> HealthConnectClient) : SessionRecords {
    override suspend fun record(id: String): ExerciseSessionRecord? = try {
        client().readRecord(ExerciseSessionRecord::class, id).record
    } catch (e: RemoteException) {
        if (e.message == NO_RECORDS) null else throw e
    }

    private suspend fun <T : Any> total(metric: AggregateMetric<T>, from: Instant, until: Instant, origin: String?): T? =
        client().aggregate(
            AggregateRequest(
                setOf(metric),
                TimeRangeFilter.between(from, until),
                origin?.let { setOf(DataOrigin(it)) }.orEmpty(),
            ),
        )[metric]

    override suspend fun steps(from: Instant, until: Instant, origin: String?) = total(StepsRecord.COUNT_TOTAL, from, until, origin)

    override suspend fun distanceMetres(from: Instant, until: Instant, origin: String?) =
        total(DistanceRecord.DISTANCE_TOTAL, from, until, origin)?.inMeters

    override suspend fun activeKilocalories(from: Instant, until: Instant, origin: String?) =
        total(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL, from, until, origin)?.inKilocalories

    private companion object {
        const val NO_RECORDS = "No records"
    }
}

fun healthConnectSessionDetails(context: Context): SessionDetails {
    val app = context.applicationContext
    val available = { HealthConnectClient.getSdkStatus(app) == HealthConnectClient.SDK_AVAILABLE }
    // Built on each read, and only when available: getOrCreate would throw otherwise.
    return HealthConnectSessionDetails(ClientSessionRecords { HealthConnectClient.getOrCreate(app) }, available)
}
