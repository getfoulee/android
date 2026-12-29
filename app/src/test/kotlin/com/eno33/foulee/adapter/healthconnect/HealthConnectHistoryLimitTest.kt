package com.eno33.foulee.adapter.healthconnect

import android.content.SharedPreferences
import android.os.RemoteException
import org.robolectric.RuntimeEnvironment
import com.eno33.foulee.usecase.HistoryAccess
import java.io.File
import java.io.IOException
import java.time.Duration
import java.time.Instant
import java.util.concurrent.CancellationException
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.startCoroutine
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HealthConnectHistoryLimitTest {
    private val exercise = "android.permission.health.READ_EXERCISE"
    private val history = "android.permission.health.READ_HEALTH_DATA_HISTORY"
    private val n = Instant.parse("2026-12-28T10:00:00Z")
    private val window = Duration.ofHours(30 * 24)

    private class FakeAnchor(var value: Instant?) : AnchorStore {
        var writes = 0
        var clears = 0
        var clearFails = false

        override fun read() = value

        override fun write(instant: Instant) {
            writes++
            value = instant
        }

        override suspend fun clear(): Boolean {
            clears++
            if (clearFails) return false
            value = null
            return true
        }
    }

    private fun access(
        grants: Grants,
        anchor: FakeAnchor,
        now: Instant = n,
    ): HistoryAccess {
        var result: Result<HistoryAccess>? = null
        suspend { HealthConnectHistoryLimit(grants, anchor) { now }.access() }
            .startCoroutine(Continuation(EmptyCoroutineContext) { result = it })
        return requireNotNull(result).getOrThrow()
    }

    private fun granted(vararg p: String, feature: Boolean = true) = Grants { GrantRead.Granted(p.toSet(), feature) }

    @Test
    fun `history permission gives whole and writes a missing anchor`() {
        val anchor = FakeAnchor(null)
        assertEquals(HistoryAccess.Whole, access(granted(history, exercise), anchor))
        assertEquals(n, anchor.value)
    }

    @Test
    fun `history permission without the feature gives since`() {
        val anchor = FakeAnchor(null)
        assertEquals(HistoryAccess.Since(n - window, canAskWhole = false), access(granted(history, feature = false), anchor))
    }

    @Test
    fun `first grant stores now and cuts 30 days before`() {
        val anchor = FakeAnchor(null)
        assertEquals(HistoryAccess.Since(n - window, canAskWhole = true), access(granted(exercise), anchor))
        assertEquals(n, anchor.value)
    }

    @Test
    fun `stored anchor is kept`() {
        val a = n.minus(Duration.ofDays(5))
        val anchor = FakeAnchor(a)
        assertEquals(HistoryAccess.Since(a - window, canAskWhole = true), access(granted(exercise), anchor))
        assertEquals(0, anchor.writes)
    }

    @Test
    fun `anchor after now is used as now and kept`() {
        val stored = n.plusSeconds(3600)
        val anchor = FakeAnchor(stored)
        assertEquals(HistoryAccess.Since(n - window, canAskWhole = true), access(granted(exercise), anchor))
        assertEquals(stored, anchor.value)
        assertEquals(0, anchor.writes)
        assertEquals(HistoryAccess.Since(stored - window, canAskWhole = true), access(granted(exercise), anchor, stored.plusSeconds(1)))
    }

    @Test
    fun `whole with a stored anchor does not write`() {
        val anchor = FakeAnchor(n.minusSeconds(60))
        assertEquals(HistoryAccess.Whole, access(granted(history), anchor))
        assertEquals(0, anchor.writes)
    }

    @Test
    fun `no permission clears the anchor and a new grant restarts the window`() {
        val anchor = FakeAnchor(n.minus(Duration.ofDays(5)))
        assertEquals(HistoryAccess.NotAllowed, access(granted(), anchor))
        assertNull(anchor.value)
        val n2 = n.plusSeconds(86_400)
        assertEquals(HistoryAccess.Since(n2 - window, canAskWhole = true), access(granted(exercise), anchor, n2))
    }

    @Test
    fun `unavailable leaves the anchor`() {
        val anchor = FakeAnchor(n)
        assertEquals(HistoryAccess.Unavailable, access({ GrantRead.Unavailable }, anchor))
        assertEquals(n, anchor.value)
        assertEquals(0, anchor.clears)
    }

    @Test
    fun `expected exceptions give failed and leave the anchor`() {
        listOf(IOException(), RemoteException(), IllegalStateException(), SecurityException(), IllegalArgumentException())
            .forEach { e ->
                val anchor = FakeAnchor(n)
                assertEquals(HistoryAccess.Failed, access({ throw e }, anchor))
                assertEquals(n, anchor.value)
                assertEquals(0, anchor.clears)
            }
    }

    @Test
    fun `lets cancellation propagate`() {
        assertThrows(CancellationException::class.java) { access({ throw CancellationException() }, FakeAnchor(n)) }
    }

    private fun <T> run(block: suspend () -> T): T {
        var result: Result<T>? = null
        block.startCoroutine(Continuation(EmptyCoroutineContext) { result = it })
        return requireNotNull(result).getOrThrow()
    }

    /** Real preferences, but the editor's `commit()` fails and `apply()` is a no-op. */
    private class FailingCommit(private val real: SharedPreferences) : SharedPreferences by real {
        override fun edit(): SharedPreferences.Editor = Editor(real.edit())

        inner class Editor(private val e: SharedPreferences.Editor) : SharedPreferences.Editor by e {
            override fun remove(key: String?) = apply { e.remove(key) }

            override fun commit() = false

            override fun apply() = Unit
        }
    }

    private class CountingDispatcher : CoroutineDispatcher() {
        var dispatched = 0

        override fun dispatch(context: CoroutineContext, block: Runnable) {
            dispatched++
            block.run()
        }
    }

    private fun realPrefs() = RuntimeEnvironment.getApplication().getSharedPreferences("history_anchor", 0)

    @Test
    fun `preferences store writes reads back and clears`() {
        val context = RuntimeEnvironment.getApplication()
        val a = Instant.ofEpochMilli(1_766_916_000_123)
        assertNull(PreferencesAnchorStore(context).read())
        PreferencesAnchorStore(context).write(a)
        assertEquals(a, PreferencesAnchorStore(context).read())
        assertTrue(run { PreferencesAnchorStore(realPrefs(), Dispatchers.Unconfined).clear() })
        assertNull(PreferencesAnchorStore(context).read())
    }

    @Test
    fun `store reports a removal that commit could not write (apply would say true)`() {
        val prefs = FailingCommit(realPrefs())
        val store = PreferencesAnchorStore(prefs, Dispatchers.Unconfined)
        store.write(Instant.ofEpochMilli(1_766_916_000_123))
        assertFalse(run { store.clear() })
    }

    @Test
    fun `store clears on the injected dispatcher`() {
        val io = CountingDispatcher()
        assertTrue(run { PreferencesAnchorStore(realPrefs(), io).clear() })
        assertEquals(1, io.dispatched)
    }

    @Test
    fun `removal that cannot be written gives failed`() {
        val anchor = FakeAnchor(n).also { it.clearFails = true }
        assertEquals(HistoryAccess.Failed, access(granted(), anchor))
    }

    @Test
    fun `clear is on disk when it returns`() {
        val context = RuntimeEnvironment.getApplication()
        val file = File(context.applicationInfo.dataDir, "shared_prefs/history_anchor.xml")
        val store = PreferencesAnchorStore(realPrefs(), Dispatchers.Unconfined)
        store.write(Instant.ofEpochMilli(1_766_916_000_123))
        assertTrue(run { store.clear() })
        assertFalse(file.exists() && file.readText().contains("anchor_epoch_ms"))
    }

    @Test
    fun `feature missing and permission not granted cannot be asked`() {
        assertEquals(HistoryAccess.Since(n - window, canAskWhole = false), access(granted(exercise, feature = false), FakeAnchor(null)))
    }
}
