package com.eno33.foulee.adapter.storage

import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import com.eno33.foulee.usecase.AccessAsked
import com.eno33.foulee.usecase.AskedRead
import com.eno33.foulee.usecase.AskedSave
import kotlinx.coroutines.flow.first

/** Keeps "the day types were asked" in a Preferences DataStore, in its own file (not the goal's). */
class DataStoreAccessAsked(private val store: DataStore<Preferences>) : AccessAsked {
    // shortcut: a failed save shows the screen once more on the next launch; upgrade if a save failure is ever seen in practice.
    @Volatile
    private var askedInProcess = false

    override suspend fun asked(): AskedRead {
        if (askedInProcess) return AskedRead.Read(true)
        return try {
            AskedRead.Read(store.data.first()[Key] == true)
        } catch (_: IOException) {
            AskedRead.Failed
        }
    }

    override suspend fun markAsked(): AskedSave {
        // Set before the write: the resumed check right after the result callback must already see it.
        askedInProcess = true
        return try {
            store.edit { it[Key] = true }
            AskedSave.Saved
        } catch (_: IOException) {
            AskedSave.Failed
        }
    }

    override suspend fun clear(): AskedSave {
        askedInProcess = false
        return try {
            store.edit { it.clear() }
            AskedSave.Saved
        } catch (_: IOException) {
            AskedSave.Failed
        }
    }

    private companion object {
        val Key = booleanPreferencesKey("dayTypesAsked")
    }
}
