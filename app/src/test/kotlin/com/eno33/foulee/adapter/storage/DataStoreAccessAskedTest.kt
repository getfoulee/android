package com.eno33.foulee.adapter.storage

import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.eno33.foulee.usecase.AskedRead
import com.eno33.foulee.usecase.AskedSave
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DataStoreAccessAskedTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val scopes = mutableListOf<CoroutineScope>()
    private val file get() = File(folder.root, "access.preferences_pb")

    @After
    fun cancelScopes() = runBlocking { scopes.forEach { it.coroutineContext[Job]?.cancelAndJoin() } }

    private fun dataStore(): DataStore<Preferences> {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO).also { scopes += it }
        return PreferenceDataStoreFactory.create(
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
            scope = scope,
            produceFile = { file },
        )
    }

    private fun failing(read: Throwable? = null, write: Throwable? = null) = object : DataStore<Preferences> {
        override val data = flow<Preferences> { read?.let { throw it }; emit(emptyPreferences()) }
        override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
            write?.let { throw it } ?: emptyPreferences()
    }

    @Test
    fun `nothing saved reads false`() = runBlocking {
        assertEquals(AskedRead.Read(false), DataStoreAccessAsked(dataStore()).asked())
    }

    @Test
    fun `a marked flag survives a new store on the same file`() = runBlocking {
        assertEquals(AskedSave.Saved, DataStoreAccessAsked(dataStore()).markAsked())
        scopes.forEach { it.coroutineContext[Job]?.cancelAndJoin() }
        scopes.clear()
        assertEquals(AskedRead.Read(true), DataStoreAccessAsked(dataStore()).asked())
    }

    @Test
    fun `a corrupt file reads false and a later mark succeeds`() = runBlocking {
        file.writeBytes(byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8, 9))
        val store = DataStoreAccessAsked(dataStore())
        assertEquals(AskedRead.Read(false), store.asked())
        assertEquals(AskedSave.Saved, store.markAsked())
        assertEquals(AskedRead.Read(true), store.asked())
    }

    @Test
    fun `a read failure gives Failed`() = runBlocking {
        assertEquals(AskedRead.Failed, DataStoreAccessAsked(failing(read = IOException("read"))).asked())
    }

    @Test
    fun `a write failure gives Failed but the same instance remembers, a new one does not`() = runBlocking {
        val store = DataStoreAccessAsked(failing(write = IOException("disk full")))
        assertEquals(AskedSave.Failed, store.markAsked())
        assertEquals(AskedRead.Read(true), store.asked())
        assertEquals(AskedRead.Read(false), DataStoreAccessAsked(failing(write = IOException("disk full"))).asked())
    }

    @Test
    fun `clear forgets the flag, also in the process`() = runBlocking {
        val raw = dataStore()
        val store = DataStoreAccessAsked(raw)
        store.markAsked()
        assertEquals(AskedSave.Saved, store.clear())
        assertEquals(AskedRead.Read(false), store.asked())
        assertEquals(emptyPreferences(), raw.data.first())
    }

    @Test
    fun `a clear failure gives Failed`() = runBlocking {
        assertEquals(AskedSave.Failed, DataStoreAccessAsked(failing(write = IOException("disk full"))).clear())
    }
}
