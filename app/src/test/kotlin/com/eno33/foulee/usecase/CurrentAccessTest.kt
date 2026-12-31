package com.eno33.foulee.usecase

import com.eno33.foulee.FakeAccess
import com.eno33.foulee.FakeAsked
import java.time.Instant
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class CurrentAccessTest {
    private class CountingHistory(private val answer: HistoryAccess) : HistoryLimit {
        var calls = 0

        override suspend fun access(): HistoryAccess {
            calls++
            return answer
        }
    }

    private suspend fun run(check: AccessState, history: HistoryAccess, asked: FakeAsked = FakeAsked()): Pair<AccessState, Int> {
        val counting = CountingHistory(history)
        return CurrentAccess(FakeAccess(check), counting, asked).state() to counting.calls
    }

    @Test
    fun `granted skips the history`() = runTest {
        assertEquals(AccessState.Granted to 0, run(AccessState.Granted, HistoryAccess.Whole))
    }

    @Test
    fun `unavailable and failed skip the history`() = runTest {
        assertEquals(AccessState.Unavailable to 0, run(AccessState.Unavailable, HistoryAccess.Whole))
        assertEquals(AccessState.Failed to 0, run(AccessState.Failed, HistoryAccess.Whole))
    }

    @Test
    fun `missing gives the history one call`() = runTest {
        assertEquals(AccessState.Missing to 1, run(AccessState.Missing, HistoryAccess.NotAllowed))
    }

    @Test
    fun `missing stays missing for any other history answer`() = runTest {
        listOf(
            HistoryAccess.Since(Instant.EPOCH, canAskWhole = true),
            HistoryAccess.Whole,
            HistoryAccess.Unavailable,
        ).forEach { assertEquals(AccessState.Missing, run(AccessState.Missing, it).first) }
    }

    @Test
    fun `missing with a failed history is failed`() = runTest {
        assertEquals(AccessState.Failed, run(AccessState.Missing, HistoryAccess.Failed).first)
    }

    @Test
    fun `granted and never asked gives DayTypesNotAsked`() = runTest {
        assertEquals(AccessState.DayTypesNotAsked, run(AccessState.Granted, HistoryAccess.Whole, FakeAsked(AskedRead.Read(false))).first)
    }

    @Test
    fun `granted and asked stays granted`() = runTest {
        assertEquals(AccessState.Granted, run(AccessState.Granted, HistoryAccess.Whole, FakeAsked(AskedRead.Read(true))).first)
    }

    @Test
    fun `granted with a failed flag read stays granted`() = runTest {
        assertEquals(AccessState.Granted, run(AccessState.Granted, HistoryAccess.Whole, FakeAsked(AskedRead.Failed)).first)
    }

    @Test
    fun `the flag is read only on granted`() = runTest {
        listOf(AccessState.Missing, AccessState.Unavailable, AccessState.Failed).forEach {
            val asked = FakeAsked(AskedRead.Read(false))
            assertEquals(it, run(it, HistoryAccess.NotAllowed, asked).first)
            assertEquals(0, asked.reads)
        }
    }
}
