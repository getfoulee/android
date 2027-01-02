package com.eno33.foulee.adapter.healthconnect

import android.os.RemoteException
import java.io.IOException
import java.util.concurrent.CancellationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HealthConnectCallTest {
    private fun call(e: Throwable?): String = healthConnectCall(refused = "refused", failed = "failed") {
        if (e != null) throw e
        "ok"
    }

    @Test
    fun `a block that returns is passed through`() {
        assertEquals("ok", call(null))
    }

    @Test
    fun `a security exception is refused`() {
        assertEquals("refused", call(SecurityException()))
    }

    @Test
    fun `the four other expected exceptions fail`() {
        assertEquals("failed", call(IOException()))
        assertEquals("failed", call(RemoteException("dead")))
        assertEquals("failed", call(IllegalStateException()))
        assertEquals("failed", call(IllegalArgumentException()))
    }

    @Test
    fun `cancellation is rethrown, not failed`() {
        assertThrows(CancellationException::class.java) { call(CancellationException()) }
    }

    @Test
    fun `an unexpected exception propagates`() {
        assertThrows(UnsupportedOperationException::class.java) { call(UnsupportedOperationException()) }
    }

    @Test
    fun `no records message is recognised`() {
        assertTrue(RemoteException("No records").isNoRecords())
        assertFalse(RemoteException("dead").isNoRecords())
        assertFalse(RemoteException().isNoRecords())
    }
}
