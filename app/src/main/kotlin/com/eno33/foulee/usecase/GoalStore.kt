package com.eno33.foulee.usecase

import com.eno33.foulee.domain.Goal
import kotlinx.coroutines.flow.Flow

interface GoalStore {
    /** The saved goal, then every later change. [Goal.Default] until a first save. */
    val goal: Flow<Goal>

    suspend fun save(goal: Goal): GoalSave
}

sealed interface GoalSave {
    data object Saved : GoalSave

    data object Failed : GoalSave
}
