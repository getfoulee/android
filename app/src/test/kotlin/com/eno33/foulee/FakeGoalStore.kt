package com.eno33.foulee

import com.eno33.foulee.domain.Goal
import com.eno33.foulee.usecase.GoalRead
import com.eno33.foulee.usecase.GoalSave
import com.eno33.foulee.usecase.GoalStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

class FakeGoalStore(initial: Goal = Goal.Default) : GoalStore {
    private val state = MutableStateFlow<GoalRead>(GoalRead.Read(initial))
    private var failing = false
    private var failingSaves = false

    /** Number of times the goal flow was subscribed to. */
    var reads = 0
        private set

    // Like the real adapter: a read error emits Failed, then the flow ends.
    override val goal: Flow<GoalRead> = flow {
        reads++
        if (failing) emit(GoalRead.Failed) else emitAll(state)
    }

    /** Every new subscription to the goal reads as a read error, until [recover]. */
    fun fail() {
        failing = true
    }

    fun recover() {
        failing = false
    }

    /** Every write fails and stores nothing. */
    fun failSaves() {
        failingSaves = true
    }

    /** When set, [clear] waits for it: lets a test cancel or leave while a reset is pending. */
    var clearGate: kotlinx.coroutines.CompletableDeferred<Unit>? = null

    override suspend fun clear(): GoalSave {
        clearGate?.await()
        if (failingSaves) return GoalSave.Failed
        state.value = GoalRead.Read(Goal.Default)
        return GoalSave.Saved
    }

    override suspend fun save(goal: Goal): GoalSave {
        if (failingSaves) return GoalSave.Failed
        state.value = GoalRead.Read(goal)
        return GoalSave.Saved
    }
}
