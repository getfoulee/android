package com.eno33.foulee.adapter.healthconnect

import android.content.Context
import android.os.RemoteException
import com.eno33.foulee.usecase.AccessCheck
import com.eno33.foulee.usecase.AccessState
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

internal class HealthConnectAccessCheck(private val grants: Grants) : AccessCheck {
    override suspend fun state(): AccessState {
        val read = try {
            grants.read()
        } catch (e: CancellationException) {
            // Before IllegalStateException, of which it is a subclass.
            throw e
        } catch (e: SecurityException) {
            return AccessState.Failed
        } catch (e: IOException) {
            return AccessState.Failed
        } catch (e: RemoteException) {
            return AccessState.Failed
        } catch (e: IllegalStateException) {
            return AccessState.Failed
        } catch (e: IllegalArgumentException) {
            return AccessState.Failed
        }
        return when (read) {
            GrantRead.Unavailable -> AccessState.Unavailable
            is GrantRead.Granted ->
                if (EXERCISE in read.permissions) AccessState.Granted else AccessState.Missing
        }
    }

    private companion object {
        const val EXERCISE = "android.permission.health.READ_EXERCISE"
    }
}

fun healthConnectAccessCheck(context: Context): AccessCheck = HealthConnectAccessCheck(ClientGrants(context.applicationContext))
