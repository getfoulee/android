package com.eno33.foulee.adapter.healthconnect

import android.content.Context
import android.os.RemoteException
import com.eno33.foulee.usecase.AccessCheck
import com.eno33.foulee.usecase.AccessState
import com.eno33.foulee.usecase.DayType
import com.eno33.foulee.usecase.DayTypesRead
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

internal class HealthConnectAccessCheck(private val grants: Grants) : AccessCheck {
    override suspend fun state(): AccessState =
        when (val read = readOrNull()) {
            null -> AccessState.Failed
            GrantRead.Unavailable -> AccessState.Unavailable
            is GrantRead.Granted ->
                if (PERMISSIONS.getValue(DayType.Exercise) in read.permissions) AccessState.Granted else AccessState.Missing
        }

    override suspend fun missingDayTypes(): DayTypesRead =
        when (val read = readOrNull()) {
            null -> DayTypesRead.Failed
            GrantRead.Unavailable -> DayTypesRead.Unavailable
            is GrantRead.Granted -> DayTypesRead.Read(DayType.entries.filterNot { PERMISSIONS.getValue(it) in read.permissions }.toSet())
        }

    /** The grants, or null when reading them failed in an expected way. */
    private suspend fun readOrNull(): GrantRead? = try {
        grants.read()
    } catch (e: CancellationException) {
        // Before IllegalStateException, of which it is a subclass.
        throw e
    } catch (e: SecurityException) {
        null
    } catch (e: IOException) {
        null
    } catch (e: RemoteException) {
        null
    } catch (e: IllegalStateException) {
        null
    } catch (e: IllegalArgumentException) {
        null
    }

    private companion object {
        val PERMISSIONS = mapOf(
            DayType.Exercise to "android.permission.health.READ_EXERCISE",
            DayType.Steps to "android.permission.health.READ_STEPS",
            DayType.Distance to "android.permission.health.READ_DISTANCE",
            DayType.Calories to "android.permission.health.READ_ACTIVE_CALORIES_BURNED",
        )
    }
}

fun healthConnectAccessCheck(context: Context): AccessCheck = HealthConnectAccessCheck(ClientGrants(context.applicationContext))
