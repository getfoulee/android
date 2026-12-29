package com.eno33.foulee.usecase

import com.eno33.foulee.domain.Goal
import kotlinx.coroutines.flow.Flow

interface GoalStore {
    /** The saved goal, then every later change. A read error emits [GoalRead.Failed], then the flow ends. */
    val goal: Flow<GoalRead>

    suspend fun save(goal: Goal): GoalSave
}

sealed interface GoalRead {
    /** [goal] is [Goal.Default] when nothing valid is stored: no save yet, keys missing, values out of range, or a corrupt file. */
    data class Read(val goal: Goal) : GoalRead

    /** An `IOException` other than corruption: the stored goal is unknown. */
    data object Failed : GoalRead
}

sealed interface GoalSave {
    data object Saved : GoalSave

    data object Failed : GoalSave
}
