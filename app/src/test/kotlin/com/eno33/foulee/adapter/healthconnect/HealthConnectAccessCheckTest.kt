package com.eno33.foulee.adapter.healthconnect

import android.os.RemoteException
import com.eno33.foulee.usecase.AccessState
import com.eno33.foulee.usecase.DayType
import com.eno33.foulee.usecase.DayTypesRead
import java.io.IOException
import java.util.concurrent.CancellationException
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class HealthConnectAccessCheckTest {
    private val exercise = "android.permission.health.READ_EXERCISE"
    private val steps = "android.permission.health.READ_STEPS"

    private fun state(grants: Grants): AccessState {
        var result: Result<AccessState>? = null
        suspend { HealthConnectAccessCheck(grants).state() }
            .startCoroutine(Continuation(EmptyCoroutineContext) { result = it })
        return requireNotNull(result).getOrThrow()
    }

    private fun granted(vararg p: String) = Grants { GrantRead.Granted(p.toSet(), historyFeature = false) }

    @Test
    fun `exercise among the permissions is granted`() =
        assertEquals(AccessState.Granted, state(granted(steps, exercise)))

    @Test
    fun `other health permissions only is missing`() = assertEquals(AccessState.Missing, state(granted(steps)))

    @Test
    fun `no permission is missing`() = assertEquals(AccessState.Missing, state(granted()))

    @Test
    fun `unavailable health connect`() = assertEquals(AccessState.Unavailable, state { GrantRead.Unavailable })

    @Test
    fun `expected failures give failed`() {
        val errors = listOf(
            IOException(),
            RemoteException(),
            SecurityException(),
            IllegalStateException(),
            IllegalArgumentException(),
        )
        for (e in errors) assertEquals(e.toString(), AccessState.Failed, state { throw e })
    }

    @Test
    fun `cancellation propagates`() {
        assertThrows(CancellationException::class.java) { state { throw CancellationException() } }
    }

    private fun missing(grants: Grants): DayTypesRead {
        var result: Result<DayTypesRead>? = null
        suspend { HealthConnectAccessCheck(grants).missingDayTypes() }
            .startCoroutine(Continuation(EmptyCoroutineContext) { result = it })
        return requireNotNull(result).getOrThrow()
    }

    private val distance = "android.permission.health.READ_DISTANCE"
    private val calories = "android.permission.health.READ_ACTIVE_CALORIES_BURNED"

    @Test
    fun `all four granted misses nothing`() =
        assertEquals(DayTypesRead.Read(emptySet()), missing(granted(exercise, steps, distance, calories)))

    @Test
    fun `steps and distance not granted are missing`() =
        assertEquals(DayTypesRead.Read(setOf(DayType.Steps, DayType.Distance)), missing(granted(exercise, calories)))

    @Test
    fun `no permission misses all four`() = assertEquals(DayTypesRead.Read(DayType.entries.toSet()), missing(granted()))

    @Test
    fun `missing types unavailable health connect`() = assertEquals(DayTypesRead.Unavailable, missing { GrantRead.Unavailable })

    @Test
    fun `missing types expected failures give failed`() {
        val errors = listOf(IOException(), RemoteException(), SecurityException(), IllegalStateException(), IllegalArgumentException())
        for (e in errors) assertEquals(e.toString(), DayTypesRead.Failed, missing { throw e })
    }

    @Test
    fun `missing types cancellation propagates`() {
        assertThrows(CancellationException::class.java) { missing { throw CancellationException() } }
    }
}
