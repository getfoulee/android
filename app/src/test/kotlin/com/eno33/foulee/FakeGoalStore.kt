package com.eno33.foulee

import com.eno33.foulee.domain.Goal
import com.eno33.foulee.usecase.GoalSave
import com.eno33.foulee.usecase.GoalStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeGoalStore(initial: Goal = Goal.Default) : GoalStore {
    private val state = MutableStateFlow(initial)
    override val goal: Flow<Goal> = state

    override suspend fun save(goal: Goal): GoalSave {
        state.value = goal
        return GoalSave.Saved
    }
}
