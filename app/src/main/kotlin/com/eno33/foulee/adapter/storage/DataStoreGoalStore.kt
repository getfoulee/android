package com.eno33.foulee.adapter.storage

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import com.eno33.foulee.domain.Goal
import com.eno33.foulee.usecase.GoalSave
import com.eno33.foulee.usecase.GoalStore
import java.time.DayOfWeek
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

/** Keeps the goal in a Preferences DataStore. Days are the iOS bitmask, Monday on bit 0. */
class DataStoreGoalStore(private val store: DataStore<Preferences>) : GoalStore {
    override val goal: Flow<Goal> = store.data
        .map(::toGoal)
        .catch { e -> if (e is IOException) emit(Goal.Default) else throw e }

    override suspend fun save(goal: Goal): GoalSave = try {
        store.edit {
            it[Minutes] = goal.minutes
            it[Days] = goal.activeDays.fold(0) { mask, day -> mask or (1 shl day.ordinal) }
        }
        GoalSave.Saved
    } catch (_: IOException) {
        GoalSave.Failed
    }

    private fun toGoal(prefs: Preferences): Goal {
        val minutes = prefs[Minutes]
        val mask = prefs[Days]
        if (minutes == null || minutes !in Goal.MinuteChoices || mask == null || mask !in 1..127) return Goal.Default
        return Goal(minutes, DayOfWeek.entries.filter { mask and (1 shl it.ordinal) != 0 }.toSet())
    }

    private companion object {
        val Minutes = intPreferencesKey("minutes")
        val Days = intPreferencesKey("days")
    }
}

/**
 * Build once per process (in the application): two DataStores on one file throw.
 * A corrupt file reads as empty, so the next save works.
 */
fun goalDataStore(context: Context, scope: CoroutineScope): DataStore<Preferences> =
    PreferenceDataStoreFactory.create(
        corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
        scope = scope,
        produceFile = { context.preferencesDataStoreFile("goal") },
    )
