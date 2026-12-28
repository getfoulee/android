package com.eno33.foulee.adapter.healthconnect

import android.os.RemoteException
import com.eno33.foulee.usecase.AccessState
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
}
