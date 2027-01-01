package com.eno33.foulee.usecase

import com.eno33.foulee.domain.FavoriteSports
import com.eno33.foulee.domain.Sport
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** What MainActivity draws before the access gate. */
sealed interface Entry {
    data object Loading : Entry

    data class FirstLaunch(val step: FirstLaunchStep, val favorites: FavoriteSports) : Entry

    /** The existing access gate, then the home. */
    data object App : Entry

    /** The preferences could not be read: go on to [App] rather than trap the user in the first launch. */
    data object Failed : Entry
}

/** Step logic of the first launch over [PreferencesStore]. [nowMillis] is a monotonic clock. */
class FirstLaunch(
    private val store: PreferencesStore,
    private val markWhatsNewSeen: suspend () -> PreferenceSave,
    private val nowMillis: () -> Long,
) {
    private var lastNext: Long? = null

    val entry: Flow<Entry> = store.preferences.map { read ->
        when (read) {
            PreferencesRead.Failed -> Entry.Failed
            is PreferencesRead.Read ->
                if (read.preferences.firstLaunchDone) Entry.App
                else Entry.FirstLaunch(read.preferences.firstLaunchStep, read.preferences.favorites)
        }
    }

    /** Saves the step after [from], or finishes after the goal. A call within 400 ms of the last one is ignored (iOS `minimumInterval`). */
    suspend fun next(from: FirstLaunchStep): PreferenceSave {
        val now = nowMillis()
        val last = lastNext
        if (last != null && now - last < MINIMUM_INTERVAL_MS) return PreferenceSave.Saved
        lastNext = now
        return when (from) {
            FirstLaunchStep.Welcome -> store.saveFirstLaunchStep(FirstLaunchStep.Sports)
            FirstLaunchStep.Sports -> store.saveFirstLaunchStep(FirstLaunchStep.Goal)
            FirstLaunchStep.Goal -> {
                // Before finishing: `entry` flips to App at once and the home reads the marker. A failed write costs one sheet at most.
                val _ = markWhatsNewSeen()
                store.finishFirstLaunch()
            }
        }
    }

    /** Saves the step before [from]; nothing to save on the welcome. */
    suspend fun back(from: FirstLaunchStep): PreferenceSave = when (from) {
        FirstLaunchStep.Welcome -> PreferenceSave.Saved
        FirstLaunchStep.Sports -> store.saveFirstLaunchStep(FirstLaunchStep.Welcome)
        FirstLaunchStep.Goal -> store.saveFirstLaunchStep(FirstLaunchStep.Sports)
    }

    suspend fun toggle(favorites: FavoriteSports, sport: Sport): PreferenceSave = store.saveFavorites(favorites.toggling(sport))

    private companion object {
        const val MINIMUM_INTERVAL_MS = 400L
    }
}
