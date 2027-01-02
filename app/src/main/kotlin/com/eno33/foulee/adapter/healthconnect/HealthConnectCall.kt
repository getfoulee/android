package com.eno33.foulee.adapter.healthconnect

import android.os.RemoteException
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

/**
 * Runs a Health Connect read. A refused permission gives [refused]; every other expected failure gives [failed].
 * Anything else propagates. The only place of the adapter that holds this catch chain.
 */
internal inline fun <T> healthConnectCall(refused: T, failed: T, block: () -> T): T = try {
    block()
} catch (e: CancellationException) {
    // Before IllegalStateException, of which it is a subclass.
    throw e
} catch (e: SecurityException) {
    refused
} catch (e: IOException) {
    failed
} catch (e: RemoteException) {
    failed
} catch (e: IllegalStateException) {
    failed
} catch (e: IllegalArgumentException) {
    // A foreign invalid record must not crash every launch (ADR 0004, #32).
    failed
}

private const val NO_RECORDS = "No records"

/** connect-client 1.1.0 reports an unknown record id as this message: the only way to tell it from a dead service. */
internal fun RemoteException.isNoRecords(): Boolean = message == NO_RECORDS
