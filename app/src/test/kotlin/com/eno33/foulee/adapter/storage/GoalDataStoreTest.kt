package com.eno33.foulee.adapter.storage

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.eno33.foulee.domain.Goal
import com.eno33.foulee.usecase.GoalRead
import com.eno33.foulee.usecase.GoalSave
import java.io.File
import java.time.DayOfWeek
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GoalDataStoreTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()

    @Test
    fun `a corrupt goal file reads as the default and the next save works`() = runBlocking {
        val file = File(context.cacheDir, "corrupt-goal.preferences_pb")
        file.writeBytes(byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8, 9))
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        try {
            val store = DataStoreGoalStore(goalDataStore(scope) { file })
            assertEquals(GoalRead.Read(Goal.Default), store.goal.first())
            val goal = Goal(30, setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY))
            assertEquals(GoalSave.Saved, store.save(goal))
            assertEquals(GoalRead.Read(goal), store.goal.first())
        } finally {
            scope.cancel()
        }
    }
}
