package com.eno33.foulee.usecase

import com.eno33.foulee.domain.Goal
import kotlinx.coroutines.flow.Flow

interface GoalStore {
    /** The saved goal, then every later change. A read error emits [GoalRead.Failed], then the flow ends. */
    val goal: Flow<GoalRead>

    suspend fun save(goal: Goal): GoalSave

    /** Forgets the saved goal: the next read is [Goal.Default]. */
    suspend fun clear(): GoalSave
}

sealed interface GoalRead {
    /**
     * [goal] is [Goal.Default] when no valid `minutes` or `days` is stored: no save yet, either key
     * missing or out of range, or a corrupt file. When `minutes` and `days` are valid, a
     * missing or invalid `steps` gives [Goal.Default].steps and keeps the stored minutes and days.
     */
    data class Read(val goal: Goal) : GoalRead

    /** An `IOException` other than corruption: the stored goal is unknown. */
    data object Failed : GoalRead
}

sealed interface GoalSave {
    data object Saved : GoalSave

    data object Failed : GoalSave
}
