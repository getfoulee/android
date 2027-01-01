package com.eno33.foulee.adapter.storage

import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import com.eno33.foulee.domain.Goal
import com.eno33.foulee.domain.Steps
import com.eno33.foulee.usecase.GoalRead
import com.eno33.foulee.usecase.GoalSave
import java.io.File
import java.time.DayOfWeek
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import kotlin.coroutines.cancellation.CancellationException
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DataStoreGoalStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val scopes = mutableListOf<CoroutineScope>()
    private val file get() = File(folder.root, "goal.preferences_pb")

    @After
    fun cancelScopes() = runBlocking { scopes.forEach { it.coroutineContext[Job]?.cancelAndJoin() } }

    private fun dataStore(): DataStore<Preferences> {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO).also { scopes += it }
        return PreferenceDataStoreFactory.create(
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
            scope = scope,
            produceFile = { file },
        )
    }

    private val weekendDays = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
    private val weekendMask = 0b1100000

    private fun weekend() = Goal(30, weekendDays)

    @Test
    fun `nothing saved gives the default`() = runBlocking {
        assertEquals(GoalRead.Read(Goal.Default), DataStoreGoalStore(dataStore()).goal.first())
    }

    @Test
    fun `a saved goal survives a restart`() = runBlocking {
        val first = dataStore()
        assertEquals(GoalSave.Saved, DataStoreGoalStore(first).save(weekend()))
        scopes.forEach { it.coroutineContext[Job]?.cancelAndJoin() }
        scopes.clear()
        assertEquals(GoalRead.Read(weekend()), DataStoreGoalStore(dataStore()).goal.first())
    }

    @Test
    fun `a collector receives a later save`(): Unit = runBlocking {
        val store = DataStoreGoalStore(dataStore())
        val seen = Channel<GoalRead>(Channel.UNLIMITED)
        val job = launch(Dispatchers.IO) { store.goal.collect { seen.send(it) } }
        assertEquals(GoalRead.Read(Goal.Default), seen.receive())
        store.save(weekend())
        assertEquals(GoalRead.Read(weekend()), seen.receive())
        job.cancel()
    }

    @Test
    fun `invalid stored values read as the default`() = runBlocking {
        val raw = dataStore()
        val store = DataStoreGoalStore(raw)
        for ((minutes, days) in listOf(0 to 31, 7 to 31, 65 to 31, 30 to 0, 30 to 128, 30 to -1)) {
            raw.edit {
                it[intPreferencesKey("minutes")] = minutes
                it[intPreferencesKey("days")] = days
                it[intPreferencesKey("steps")] = 8_000
            }
            assertEquals("$minutes/$days", GoalRead.Read(Goal.Default), store.goal.first())
        }
    }

    @Test
    fun `a missing minutes or days reads as the default even with valid steps`() = runBlocking {
        val raw = dataStore()
        val store = DataStoreGoalStore(raw)
        val cases = mapOf(
            "missing days" to mapOf("minutes" to 30, "steps" to 8_000),
            "missing minutes" to mapOf("days" to weekendMask, "steps" to 8_000),
        )
        for ((label, values) in cases) {
            raw.edit {
                it.clear()
                for ((key, value) in values) it[intPreferencesKey(key)] = value
            }
            assertEquals(label, GoalRead.Read(Goal.Default), store.goal.first())
        }
    }

    @Test
    fun `a goal saved by M2 without steps keeps its minutes and days`() = runBlocking {
        val raw = dataStore()
        raw.edit {
            it[intPreferencesKey("minutes")] = 30
            it[intPreferencesKey("days")] = weekendMask
        }
        assertEquals(GoalRead.Read(Goal(30, weekendDays, Steps(6_000))), DataStoreGoalStore(raw).goal.first())
    }

    @Test
    fun `a saved steps goal survives a restart`() = runBlocking {
        val goal = Goal(30, weekendDays, Steps(8_000))
        assertEquals(GoalSave.Saved, DataStoreGoalStore(dataStore()).save(goal))
        scopes.forEach { it.coroutineContext[Job]?.cancelAndJoin() }
        scopes.clear()
        assertEquals(GoalRead.Read(goal), DataStoreGoalStore(dataStore()).goal.first())
    }

    @Test
    fun `the accepted steps edges are kept`() = runBlocking {
        val raw = dataStore()
        val store = DataStoreGoalStore(raw)
        for (steps in listOf(2_000, 15_000)) {
            raw.edit {
                it[intPreferencesKey("minutes")] = 30
                it[intPreferencesKey("days")] = weekendMask
                it[intPreferencesKey("steps")] = steps
            }
            assertEquals("$steps", GoalRead.Read(Goal(30, weekendDays, Steps(steps))), store.goal.first())
        }
    }

    @Test
    fun `an invalid steps goal reads as the default steps and keeps minutes and days`() = runBlocking {
        val raw = dataStore()
        val store = DataStoreGoalStore(raw)
        for (steps in listOf(1_500, 15_500, 8_250, 0, -1)) {
            raw.edit {
                it[intPreferencesKey("minutes")] = 30
                it[intPreferencesKey("days")] = weekendMask
                it[intPreferencesKey("steps")] = steps
            }
            assertEquals("$steps", GoalRead.Read(Goal(30, weekendDays, Steps(6_000))), store.goal.first())
        }
    }

    @Test
    fun `a failing write returns Failed`() = runBlocking {
        val failing = object : DataStore<Preferences> {
            override val data = flow<Preferences> { emit(emptyPreferences()) }
            override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
                throw IOException("disk full")
        }
        assertEquals(GoalSave.Failed, DataStoreGoalStore(failing).save(weekend()))
    }

    @Test
    fun `a corrupt file reads as the default and the next save works`() = runBlocking {
        file.writeBytes(byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8, 9))
        val store = DataStoreGoalStore(dataStore())
        assertEquals(GoalRead.Read(Goal.Default), store.goal.first())
        assertEquals(GoalSave.Saved, store.save(weekend()))
        assertEquals(GoalRead.Read(weekend()), store.goal.first())
    }

    @Test
    fun `a failing read emits Failed and completes`() = runBlocking {
        val failing = readThrowing(IOException("read"))
        assertEquals(listOf(GoalRead.Failed), DataStoreGoalStore(failing).goal.toList())
    }

    @Test
    fun `another read exception is not caught`() {
        val failing = readThrowing(IllegalStateException("bug"))
        assertThrows(IllegalStateException::class.java) { runBlocking { DataStoreGoalStore(failing).goal.toList() } }
    }

    @Test
    fun `a cancellation is not caught`() {
        val cancelled = readThrowing(CancellationException("stop"))
        assertThrows(CancellationException::class.java) { runBlocking { DataStoreGoalStore(cancelled).goal.toList() } }
    }

    private fun readThrowing(e: Throwable) = object : DataStore<Preferences> {
        override val data = flow<Preferences> { throw e }
        override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences = emptyPreferences()
    }

    @Test
    fun `clear gives the default goal back`() = runBlocking {
        val store = DataStoreGoalStore(dataStore())
        store.save(weekend())
        assertEquals(GoalSave.Saved, store.clear())
        assertEquals(GoalRead.Read(Goal.Default), store.goal.first())
    }

    @Test
    fun `a clear failure gives Failed`() = runBlocking {
        val failing = object : DataStore<Preferences> {
            override val data = flow<Preferences> { emit(emptyPreferences()) }
            override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences = throw IOException("disk full")
        }
        assertEquals(GoalSave.Failed, DataStoreGoalStore(failing).clear())
    }
}
