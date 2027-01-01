package com.eno33.foulee.usecase

sealed interface ResetResult {
    data object Done : ResetResult

    /** At least one store failed; what was cleared stays cleared. */
    data object Failed : ResetResult
}

/**
 * Puts every setting of Foulée back to a new install's. Health Connect is not reachable from here: no data, no grant.
 * Order: goal, access flag, theme, preferences last. The first launch reads as "done" until the preferences file is
 * cleared, so a failure on the way never sends the user through it with half-old settings. Stops at the first failure.
 */
class ResetFoulee(
    private val preferences: PreferencesStore,
    private val goals: GoalStore,
    private val asked: AccessAsked,
    private val theme: AppTheme,
) {
    suspend fun reset(): ResetResult {
        if (goals.clear() != GoalSave.Saved) return ResetResult.Failed
        if (asked.clear() != AskedSave.Saved) return ResetResult.Failed
        theme.apply(Theme.System)
        return if (preferences.clear() == PreferenceSave.Saved) ResetResult.Done else ResetResult.Failed
    }
}
