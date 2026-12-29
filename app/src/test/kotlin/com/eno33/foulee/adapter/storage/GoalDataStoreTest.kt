package com.eno33.foulee.adapter.storage

import android.app.Application
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import com.eno33.foulee.domain.Goal
import com.eno33.foulee.usecase.GoalRead
import com.eno33.foulee.usecase.GoalSave
import java.io.File
import java.time.DayOfWeek
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GoalDataStoreTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()

    @Test
    fun `the production DataStore reads a corrupt file as the default and saves next`() = runBlocking {
        // A fresh DataStore: the process one may already be cached by another test of the run.
        val file = File(context.cacheDir, "corrupt-goal.preferences_pb")
        file.writeBytes(byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8, 9))
        val store = DataStoreGoalStore(
            PreferenceDataStoreFactory.create(corruptionHandler = goalCorruptionHandler) { file },
        )
        assertEquals(GoalRead.Read(Goal.Default), store.goal.first())
        val goal = Goal(30, setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY))
        assertEquals(GoalSave.Saved, store.save(goal))
        assertEquals(GoalRead.Read(goal), store.goal.first())
    }

    @Test
    fun `one DataStore per process whatever the context asks`() {
        assertSame(context.goalDataStore, context.applicationContext.goalDataStore)
    }
}
