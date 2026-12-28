package com.eno33.foulee.usecase

import com.eno33.foulee.domain.Goal
import kotlinx.coroutines.flow.Flow

interface GoalStore {
    /** The saved goal, then every later change. [Goal.Default] until a first save, and when the stored data is invalid, corrupt or unreadable (a read error ends the flow after it). */
    val goal: Flow<Goal>

    suspend fun save(goal: Goal): GoalSave
}

sealed interface GoalSave {
    data object Saved : GoalSave

    data object Failed : GoalSave
}
