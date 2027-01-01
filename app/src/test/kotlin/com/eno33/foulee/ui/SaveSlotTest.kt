package com.eno33.foulee.ui

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SaveSlotTest {
    @Test
    fun `a saved change is handed to onSaved and the slot is idle again`() = runBlocking<Unit> {
        val slot = SaveSlot<Int>()
        var saved: Int? = null
        slot.change(this, current = 1, next = 2, save = { true }, onSaved = { saved = it }, start = CoroutineStart.UNDISPATCHED)
        assertEquals(2, saved)
        assertEquals(SaveState.Idle, slot.state)
        assertEquals(5, slot.shown(5))
    }

    @Test
    fun `a failed change reports an attempt and does not call onSaved`() = runBlocking<Unit> {
        val slot = SaveSlot<Int>()
        var called = false
        slot.change(this, 1, 2, save = { false }, onSaved = { called = true }, start = CoroutineStart.UNDISPATCHED)
        assertEquals(false, called)
        assertEquals(1, slot.failure)
        slot.change(this, 1, 2, save = { false }, onSaved = { called = true }, start = CoroutineStart.UNDISPATCHED)
        assertEquals(2, slot.failure)
    }

    @Test
    fun `the value being saved is shown and a second change is ignored`() = runBlocking<Unit> {
        val slot = SaveSlot<Int>()
        val gate = CompletableDeferred<Unit>()
        var saves = 0
        slot.change(this, 1, 2, save = { saves++; gate.await(); true }, onSaved = {}, start = CoroutineStart.UNDISPATCHED)
        assertEquals(2, slot.shown(1))
        assertNull(slot.failure)
        slot.change(this, 2, 3, save = { saves++; true }, onSaved = {}, start = CoroutineStart.UNDISPATCHED)
        assertEquals(1, saves)
        gate.complete(Unit)
    }

    @Test
    fun `a change equal to the current value does nothing`() = runBlocking<Unit> {
        val slot = SaveSlot<Int>()
        var saves = 0
        slot.change(this, 1, 1, save = { saves++; true }, onSaved = {}, start = CoroutineStart.UNDISPATCHED)
        assertEquals(0, saves)
    }

    @Test
    fun `onSaved runs after the save so it sees what changed meanwhile`() = runBlocking<Unit> {
        val slot = SaveSlot<Int>()
        var latest = 10
        var written = 0
        slot.change(this, 1, 2, save = { latest = 20; true }, onSaved = { written = latest + it }, start = CoroutineStart.UNDISPATCHED)
        assertEquals(22, written)
    }
}
