package com.eno33.foulee

import com.eno33.foulee.domain.Goal
import com.eno33.foulee.usecase.GoalRead
import com.eno33.foulee.usecase.GoalSave
import com.eno33.foulee.usecase.GoalStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeGoalStore(initial: Goal = Goal.Default) : GoalStore {
    private val state = MutableStateFlow<GoalRead>(GoalRead.Read(initial))
    override val goal: Flow<GoalRead> = state

    /** The goal reads as a read error until the next save. */
    fun fail() {
        state.value = GoalRead.Failed
    }

    override suspend fun save(goal: Goal): GoalSave {
        state.value = GoalRead.Read(goal)
        return GoalSave.Saved
    }
}
