package com.eno33.foulee.usecase

sealed interface ResetResult {
    data object Done : ResetResult

    /** At least one store failed; what was cleared stays cleared. */
    data object Failed : ResetResult
}

/**
 * Puts every setting of Foulée back to a new install's. Health Connect is not reachable from here: no data, no grant.
 * Order: first launch marked done, goal, access flag, preferences, theme. An M3 install never wrote the done flag: it
 * reads as done only from the goal and access files, so the flag is written first and the preferences clear, last of
 * the stores, takes it away. A failure on the way never sends the user through the first launch with half-old settings,
 * and the theme is only reset once the stored one is. Stops at the first failure.
 */
class ResetFoulee(
    private val preferences: PreferencesStore,
    private val goals: GoalStore,
    private val asked: AccessAsked,
    private val theme: AppTheme,
) {
    suspend fun reset(): ResetResult {
        if (preferences.finishFirstLaunch() != PreferenceSave.Saved) return ResetResult.Failed
        if (goals.clear() != GoalSave.Saved) return ResetResult.Failed
        if (asked.clear() != AskedSave.Saved) return ResetResult.Failed
        if (preferences.clear() != PreferenceSave.Saved) return ResetResult.Failed
        theme.apply(Theme.System)
        return ResetResult.Done
    }
}
