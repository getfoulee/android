package com.eno33.foulee.adapter.healthconnect

import android.content.Context
import android.os.RemoteException
import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.HealthConnectFeatures
import androidx.health.connect.client.permission.HealthPermission
import com.eno33.foulee.usecase.HistoryAccess
import com.eno33.foulee.usecase.HistoryLimit
import java.io.IOException
import java.time.Duration
import java.time.Instant
import java.time.temporal.ChronoUnit
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal sealed interface GrantRead {
    data object Unavailable : GrantRead

    /** [historyFeature]: the phone offers `READ_HEALTH_DATA_HISTORY` at all. */
    data class Granted(val permissions: Set<String>, val historyFeature: Boolean) : GrantRead
}

/** Seam towards Health Connect: the granted permissions, or why they cannot be read. */
internal fun interface Grants {
    suspend fun read(): GrantRead
}

/** The instant the app first saw a health permission granted. */
internal interface AnchorStore {
    fun read(): Instant?

    fun write(instant: Instant)

    /** True when the removal is durable: the process may end right after. */
    suspend fun clear(): Boolean
}

internal class HealthConnectHistoryLimit(
    private val grants: Grants,
    private val anchors: AnchorStore,
    private val now: () -> Instant,
) : HistoryLimit {
    override suspend fun access(): HistoryAccess {
        val read = try {
            grants.read()
        } catch (e: CancellationException) {
            // Before IllegalStateException, of which it is a subclass.
            throw e
        } catch (e: SecurityException) {
            return HistoryAccess.Failed
        } catch (e: IOException) {
            return HistoryAccess.Failed
        } catch (e: RemoteException) {
            return HistoryAccess.Failed
        } catch (e: IllegalStateException) {
            return HistoryAccess.Failed
        } catch (e: IllegalArgumentException) {
            return HistoryAccess.Failed
        }
        return when (read) {
            GrantRead.Unavailable -> HistoryAccess.Unavailable
            is GrantRead.Granted -> decide(read)
        }
    }

    private suspend fun decide(read: GrantRead.Granted): HistoryAccess {
        if (read.permissions.none { it.startsWith(HEALTH_PREFIX) }) {
            return if (anchors.clear()) HistoryAccess.NotAllowed else HistoryAccess.Failed
        }
        // Millis, as the store keeps them, so the first and later calls agree.
        val current = now().truncatedTo(ChronoUnit.MILLIS)
        val stored = anchors.read()
        if (stored == null) anchors.write(current)
        // An anchor after now means the clock is wrong: treat it as now, but keep it (ADR 0005).
        val anchor = minOf(stored ?: current, current)
        val whole = HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY in read.permissions && read.historyFeature
        return if (whole) HistoryAccess.Whole else HistoryAccess.Since(anchor - WINDOW, canAskWhole = read.historyFeature)
    }

    private companion object {
        const val HEALTH_PREFIX = "android.permission.health."

        // Platform: 30 x 86 400 s, not a calendar period.
        val WINDOW: Duration = Duration.ofHours(30 * 24)
    }
}

/** Private preferences file, instant as epoch milliseconds. Never backed up (ADR 0005). */
internal class PreferencesAnchorStore(
    private val prefs: SharedPreferences,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : AnchorStore {
    constructor(context: Context) : this(context.applicationContext.getSharedPreferences("history_anchor", Context.MODE_PRIVATE))

    override fun read(): Instant? = if (prefs.contains(KEY)) Instant.ofEpochMilli(prefs.getLong(KEY, 0)) else null

    override fun write(instant: Instant) = prefs.edit { putLong(KEY, instant.toEpochMilli()) }

    // commit(), not apply(): a removal still in memory comes back if the process ends first (#116).
    // Off the main thread: access() runs there, and commit() waits for the disk (ADR 0005).
    override suspend fun clear(): Boolean = withContext(io) {
        var durable = false
        // KTX edit() drops the result of commit() (lint wants it), so commit inside the block.
        prefs.edit { remove(KEY); durable = commit() }
        durable
    }

    private companion object {
        const val KEY = "anchor_epoch_ms"
    }
}

/** Forwards to Health Connect and nothing else: to be checked on an emulator (#4, docs/knowledge/EMULATOR_CHECKS.md), not by unit tests. */
internal class ClientGrants(private val context: Context) : Grants {
    override suspend fun read(): GrantRead {
        if (HealthConnectClient.getSdkStatus(context) != HealthConnectClient.SDK_AVAILABLE) return GrantRead.Unavailable
        val client = HealthConnectClient.getOrCreate(context)
        val feature = client.features.getFeatureStatus(HealthConnectFeatures.FEATURE_READ_HEALTH_DATA_HISTORY)
        return GrantRead.Granted(
            client.permissionController.getGrantedPermissions(),
            feature == HealthConnectFeatures.FEATURE_STATUS_AVAILABLE,
        )
    }
}

fun healthConnectHistoryLimit(context: Context, now: () -> Instant = Instant::now): HistoryLimit {
    val app = context.applicationContext
    return HealthConnectHistoryLimit(ClientGrants(app), PreferencesAnchorStore(app), now)
}
