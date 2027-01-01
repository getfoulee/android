package com.eno33.foulee.adapter.storage

import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import com.eno33.foulee.domain.Goal
import com.eno33.foulee.domain.Steps
import com.eno33.foulee.usecase.GoalRead
import com.eno33.foulee.usecase.GoalSave
import com.eno33.foulee.usecase.GoalStore
import java.io.File
import java.time.DayOfWeek
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

/** Keeps the goal in a Preferences DataStore. Days are the iOS bitmask, Monday on bit 0. */
class DataStoreGoalStore(private val store: DataStore<Preferences>) : GoalStore {
    override val goal: Flow<GoalRead> = store.data
        .map<Preferences, GoalRead> { GoalRead.Read(toGoal(it)) }
        .catch { e -> if (e is IOException) emit(GoalRead.Failed) else throw e }

    override suspend fun save(goal: Goal): GoalSave = try {
        store.edit {
            it[Minutes] = goal.minutes
            it[StepsKey] = goal.steps.count
            it[Days] = goal.activeDays.fold(0) { mask, day -> mask or (1 shl day.ordinal) }
        }
        GoalSave.Saved
    } catch (_: IOException) {
        GoalSave.Failed
    }

    override suspend fun clear(): GoalSave = try {
        store.edit { it.clear() }
        GoalSave.Saved
    } catch (_: IOException) {
        GoalSave.Failed
    }

    private fun toGoal(prefs: Preferences): Goal {
        val minutes = prefs[Minutes]
        val mask = prefs[Days]
        if (minutes == null || minutes !in Goal.MinuteChoices || mask == null || mask !in 1..127) return Goal.Default
        // A missing or invalid steps key (an M2 install) must not reset the stored minutes and days.
        val steps = prefs[StepsKey]?.takeIf { it in Goal.StepChoices }?.let(::Steps) ?: Goal.Default.steps
        return Goal(minutes, DayOfWeek.entries.filter { mask and (1 shl it.ordinal) != 0 }.toSet(), steps)
    }

    private companion object {
        val Minutes = intPreferencesKey("minutes")
        val Days = intPreferencesKey("days")
        val StepsKey = intPreferencesKey("steps")
    }
}

/** A corrupt goal file reads as empty, so the next save works. */
private val goalCorruptionHandler = ReplaceFileCorruptionHandler<Preferences> { emptyPreferences() }

/** The goal DataStore with its corruption handler. Built once per process, by the application. */
internal fun goalDataStore(
    scope: CoroutineScope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
    produceFile: () -> File,
): DataStore<Preferences> =
    PreferenceDataStoreFactory.create(corruptionHandler = goalCorruptionHandler, scope = scope, produceFile = produceFile)
