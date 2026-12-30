package com.eno33.foulee.adapter.storage

import com.eno33.foulee.domain.Goal
import com.eno33.foulee.usecase.GoalRead
import com.eno33.foulee.usecase.GoalSave
import java.time.DayOfWeek
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class GoalDataStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `a corrupt goal file reads as the default and the next save works`() = runBlocking {
        val file = folder.newFile("corrupt-goal.preferences_pb")
        file.writeBytes(byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8, 9))
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        try {
            val store = DataStoreGoalStore(goalDataStore(scope) { file })
            assertEquals(GoalRead.Read(Goal.Default), store.goal.first())
            val goal = Goal(30, setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY))
            assertEquals(GoalSave.Saved, store.save(goal))
            assertEquals(GoalRead.Read(goal), store.goal.first())
        } finally {
            scope.coroutineContext[Job]?.cancelAndJoin()
        }
    }
}
