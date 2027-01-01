package com.eno33.foulee.adapter.storage

import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.eno33.foulee.domain.AppVersion
import com.eno33.foulee.domain.FavoriteSports
import com.eno33.foulee.domain.Sport
import com.eno33.foulee.usecase.FirstLaunchStep
import com.eno33.foulee.usecase.PreferenceSave
import com.eno33.foulee.usecase.Preferences
import com.eno33.foulee.usecase.PreferencesRead
import com.eno33.foulee.usecase.PreferencesStore
import com.eno33.foulee.usecase.Theme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import androidx.datastore.preferences.core.Preferences as StoredPreferences

/**
 * Keeps the M4 preferences in their own Preferences DataStore (ADR 0012). The [goal] and [access] files
 * are only read, to tell an M3 install (first launch already done) from a fresh one.
 */
class DataStorePreferencesStore(
    private val store: DataStore<StoredPreferences>,
    private val goal: DataStore<StoredPreferences>,
    private val access: DataStore<StoredPreferences>,
) : PreferencesStore {
    override val preferences: Flow<PreferencesRead> = combine(store.data, goal.data, access.data) { own, goalFile, accessFile ->
        val m3 = goalFile.contains(GoalMinutes) || accessFile[DayTypesAsked] == true
        PreferencesRead.Read(toPreferences(own, m3)) as PreferencesRead
    }.catch { e -> if (e is IOException) emit(PreferencesRead.Failed) else throw e }

    override suspend fun saveFavorites(favorites: FavoriteSports) =
        write { it[Favorites] = favorites.sports.mapTo(mutableSetOf()) { sport -> rawValue(sport) } }

    override suspend fun saveTheme(theme: Theme) = write { it[ThemeKey] = theme.name.lowercase() }

    override suspend fun saveFirstLaunchStep(step: FirstLaunchStep) = write {
        it[StepKey] = step.name.lowercase()
        if (Done !in it) it[Done] = false
    }

    override suspend fun finishFirstLaunch() = write { it[Done] = true }

    override suspend fun saveWhatsNewSeen(version: AppVersion) = write { it[WhatsNew] = version.name }

    override suspend fun clear() = write { it.clear() }

    private suspend fun write(change: (MutablePreferences) -> Unit): PreferenceSave = try {
        store.edit(change)
        PreferenceSave.Saved
    } catch (_: IOException) {
        PreferenceSave.Failed
    }

    private fun toPreferences(prefs: StoredPreferences, m3: Boolean) = Preferences(
        favorites = FavoriteSports.of(prefs[Favorites].orEmpty().mapNotNull(::sportOf).toSet()),
        theme = Theme.entries.firstOrNull { it.name.lowercase() == prefs[ThemeKey] } ?: Theme.System,
        firstLaunchStep = FirstLaunchStep.entries.firstOrNull { it.name.lowercase() == prefs[StepKey] } ?: FirstLaunchStep.Welcome,
        firstLaunchDone = prefs[Done] ?: m3,
        whatsNewLastSeen = prefs[WhatsNew]?.let(::AppVersion),
    )

    private fun sportOf(raw: String): Sport? = Sport.entries.firstOrNull { rawValue(it) == raw }

    /** The iOS raw value: the case name in lower camel case. */
    private fun rawValue(sport: Sport): String = sport.name.replaceFirstChar { it.lowercase() }

    private companion object {
        val Favorites = stringSetPreferencesKey("favoriteSports")
        val ThemeKey = stringPreferencesKey("theme")
        val StepKey = stringPreferencesKey("firstLaunchStep")
        val Done = booleanPreferencesKey("firstLaunchDone")
        val WhatsNew = stringPreferencesKey("whatsNewLastSeen")

        // Keys owned by the goal and access stores.
        val GoalMinutes = intPreferencesKey("minutes")
        val DayTypesAsked = booleanPreferencesKey("dayTypesAsked")
    }
}
