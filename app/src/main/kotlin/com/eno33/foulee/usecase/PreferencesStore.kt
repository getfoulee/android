package com.eno33.foulee.usecase

import com.eno33.foulee.domain.AppVersion
import com.eno33.foulee.domain.FavoriteSports
import kotlinx.coroutines.flow.Flow

enum class Theme { Light, Dark, System }

enum class FirstLaunchStep { Welcome, Sports, Goal }

/** The M4 preferences. [firstLaunchDone] is true for an M3 install that already set a goal or saw the day types. */
data class Preferences(
    val favorites: FavoriteSports,
    val theme: Theme,
    val firstLaunchStep: FirstLaunchStep,
    val firstLaunchDone: Boolean,
    val whatsNewLastSeen: AppVersion?,
)

sealed interface PreferencesRead {
    data class Read(val preferences: Preferences) : PreferencesRead

    /** A read error other than corruption. The flow ends after it. */
    data object Failed : PreferencesRead
}

sealed interface PreferenceSave {
    data object Saved : PreferenceSave

    data object Failed : PreferenceSave
}

interface PreferencesStore {
    val preferences: Flow<PreferencesRead>

    suspend fun saveFavorites(favorites: FavoriteSports): PreferenceSave

    suspend fun saveTheme(theme: Theme): PreferenceSave

    /** Also writes `firstLaunchDone = false` when the key is absent, so a goal saved on the way is not read as M3. */
    suspend fun saveFirstLaunchStep(step: FirstLaunchStep): PreferenceSave

    suspend fun finishFirstLaunch(): PreferenceSave

    suspend fun saveWhatsNewSeen(version: AppVersion): PreferenceSave

    /** Removes every M4 preference of the own file; the goal and access files belong to their stores. */
    suspend fun clear(): PreferenceSave
}
