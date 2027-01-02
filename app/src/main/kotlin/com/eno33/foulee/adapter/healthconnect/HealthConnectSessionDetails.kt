package com.eno33.foulee.adapter.healthconnect

import android.content.Context
import android.os.RemoteException
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.aggregate.AggregateMetric
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ElevationGainedRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.SpeedRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.metadata.DataOrigin
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.eno33.foulee.domain.Bpm
import com.eno33.foulee.domain.Distance
import com.eno33.foulee.domain.Elevation
import com.eno33.foulee.domain.Energy
import com.eno33.foulee.domain.Session
import com.eno33.foulee.domain.SessionId
import com.eno33.foulee.domain.Speed
import com.eno33.foulee.domain.Steps
import com.eno33.foulee.usecase.DetailFigure
import com.eno33.foulee.usecase.HeartRateSample
import com.eno33.foulee.usecase.HeartRateSummary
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

    suspend fun heartRate(from: Instant, until: Instant, origin: String?): HeartRateTotals?

    suspend fun topSpeedMetresPerSecond(from: Instant, until: Instant, origin: String?): Double?

    suspend fun elevationMetres(from: Instant, until: Instant, origin: String?): Double?

    /** One page of samples (any order), and the token of the next page, null on the last. */
    suspend fun heartRatePage(from: Instant, until: Instant, origin: String?, pageToken: String?): SamplesPage
}

internal class HealthConnectSessionDetails(
    private val records: SessionRecords,
    private val grants: Grants,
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

    override suspend fun heartRate(session: Session): Reading<HeartRateSummary> =
        read(session, records::heartRate) { HeartRateSummary(Bpm(it.average.toInt()), Bpm(it.min.toInt()), Bpm(it.max.toInt())) }

    override suspend fun heartRateSamples(session: Session): Reading<List<HeartRateSample>> =
        read(session, { from, until, origin -> allSamples(from, until, origin).takeIf { it.isNotEmpty() } }) { it }

    override suspend fun topSpeed(session: Session): Reading<Speed> = read(session, records::topSpeedMetresPerSecond, ::Speed)

    override suspend fun elevation(session: Session): Reading<Elevation> = read(session, records::elevationMetres, ::Elevation)

    override suspend fun missingDetailPermissions(): Set<DetailFigure> {
        val read = try {
            grants.read()
        } catch (e: CancellationException) {
            throw e
        } catch (e: SecurityException) {
            return emptySet()
        } catch (e: IOException) {
            return emptySet()
        } catch (e: RemoteException) {
            return emptySet()
        } catch (e: IllegalStateException) {
            return emptySet()
        } catch (e: IllegalArgumentException) {
            return emptySet()
        }
        return when (read) {
            GrantRead.Unavailable -> emptySet()
            is GrantRead.Granted -> DetailFigure.entries.filterNot { readPermission(it) in read.permissions }.toSet()
        }
    }

    private suspend fun allSamples(from: Instant, until: Instant, origin: String?): List<HeartRateSample> {
        val all = mutableListOf<HeartRateSample>()
        var token: String? = null
        do {
            val page = records.heartRatePage(from, until, origin, token)
            all += page.samples
            token = page.nextPageToken
        } while (token != null)
        return all.sortedBy { it.time }
    }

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

    override suspend fun heartRate(from: Instant, until: Instant, origin: String?): HeartRateTotals? {
        val result = client().aggregate(
            AggregateRequest(
                setOf(HeartRateRecord.BPM_AVG, HeartRateRecord.BPM_MIN, HeartRateRecord.BPM_MAX),
                TimeRangeFilter.between(from, until),
                origin?.let { setOf(DataOrigin(it)) }.orEmpty(),
            ),
        )
        val average = result[HeartRateRecord.BPM_AVG] ?: return null
        val min = result[HeartRateRecord.BPM_MIN] ?: return null
        val max = result[HeartRateRecord.BPM_MAX] ?: return null
        return HeartRateTotals(average, min, max)
    }

    override suspend fun topSpeedMetresPerSecond(from: Instant, until: Instant, origin: String?) =
        total(SpeedRecord.SPEED_MAX, from, until, origin)?.inMetersPerSecond

    override suspend fun elevationMetres(from: Instant, until: Instant, origin: String?) =
        total(ElevationGainedRecord.ELEVATION_GAINED_TOTAL, from, until, origin)?.inMeters

    override suspend fun heartRatePage(from: Instant, until: Instant, origin: String?, pageToken: String?): SamplesPage {
        val response = client().readRecords(
            ReadRecordsRequest(
                HeartRateRecord::class,
                TimeRangeFilter.between(from, until),
                origin?.let { setOf(DataOrigin(it)) }.orEmpty(),
                pageToken = pageToken,
            ),
        )
        val samples = response.records.flatMap { record -> record.samples.map { HeartRateSample(it.time, Bpm(it.beatsPerMinute.toInt())) } }
        return SamplesPage(samples, response.pageToken)
    }

    private companion object {
        const val NO_RECORDS = "No records"
    }
}

fun healthConnectSessionDetails(context: Context): SessionDetails {
    val app = context.applicationContext
    val available = { HealthConnectClient.getSdkStatus(app) == HealthConnectClient.SDK_AVAILABLE }
    // Built on each read, and only when available: getOrCreate would throw otherwise.
    return HealthConnectSessionDetails(ClientSessionRecords { HealthConnectClient.getOrCreate(app) }, ClientGrants(app), available)
}

internal data class HeartRateTotals(val average: Long, val min: Long, val max: Long)

internal data class SamplesPage(val samples: List<HeartRateSample>, val nextPageToken: String?)

/** The permission behind each figure of a session detail. */
internal fun readPermission(figure: DetailFigure): String = when (figure) {
    DetailFigure.HeartRate -> HealthPermission.getReadPermission(HeartRateRecord::class)
    DetailFigure.Speed -> HealthPermission.getReadPermission(SpeedRecord::class)
    DetailFigure.Elevation -> HealthPermission.getReadPermission(ElevationGainedRecord::class)
}
