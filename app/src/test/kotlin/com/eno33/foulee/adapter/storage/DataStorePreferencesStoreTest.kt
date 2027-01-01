package com.eno33.foulee.adapter.storage

import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.Preferences as Stored
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.eno33.foulee.domain.AppVersion
import com.eno33.foulee.domain.FavoriteSports
import com.eno33.foulee.domain.Goal
import com.eno33.foulee.domain.Sport
import com.eno33.foulee.usecase.FirstLaunchStep
import com.eno33.foulee.usecase.PreferenceSave
import com.eno33.foulee.usecase.Preferences
import com.eno33.foulee.usecase.PreferencesRead
import com.eno33.foulee.usecase.Theme
import java.io.File
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DataStorePreferencesStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val scopes = mutableListOf<CoroutineScope>()

    @After
    fun cancelScopes() = runBlocking { scopes.forEach { it.coroutineContext[Job]?.cancelAndJoin() } }

    private fun dataStore(name: String): DataStore<Stored> =
        goalDataStore(CoroutineScope(SupervisorJob() + Dispatchers.IO).also { scopes += it }) { File(folder.root, "$name.preferences_pb") }

    private val own = dataStore("preferences")
    private val goalFile = dataStore("goal")
    private val accessFile = dataStore("access")
    private fun store(preferences: DataStore<Stored> = own) = DataStorePreferencesStore(preferences, goalFile, accessFile)

    private val defaults = Preferences(FavoriteSports.Default, Theme.System, FirstLaunchStep.Welcome, false, null)

    private suspend fun DataStorePreferencesStore.read() = (preferences.first() as PreferencesRead.Read).preferences

    @Test
    fun `an empty file reads as the defaults`() = runBlocking {
        assertEquals(defaults, store().read())
    }

    @Test
    fun `each save reads back`() = runBlocking {
        val store = store()
        val favorites = FavoriteSports.of(setOf(Sport.Running, Sport.TrailRunning))
        assertEquals(PreferenceSave.Saved, store.saveFavorites(favorites))
        assertEquals(PreferenceSave.Saved, store.saveTheme(Theme.Dark))
        assertEquals(PreferenceSave.Saved, store.saveFirstLaunchStep(FirstLaunchStep.Sports))
        assertEquals(PreferenceSave.Saved, store.finishFirstLaunch())
        assertEquals(PreferenceSave.Saved, store.saveWhatsNewSeen(AppVersion("1.59")))
        assertEquals(Preferences(favorites, Theme.Dark, FirstLaunchStep.Sports, true, AppVersion("1.59")), store.read())
    }

    @Test
    fun `a collector receives a later save`(): Unit = runBlocking {
        val store = store()
        val seen = Channel<PreferencesRead>(Channel.UNLIMITED)
        val job = launch(Dispatchers.IO) { store.preferences.collect { seen.send(it) } }
        assertEquals(PreferencesRead.Read(defaults), seen.receive())
        store.saveTheme(Theme.Light)
        assertEquals(PreferencesRead.Read(defaults.copy(theme = Theme.Light)), seen.receive())
        job.cancel()
    }

    @Test
    fun `favourites are stored as iOS raw values`() = runBlocking {
        store().saveFavorites(FavoriteSports.of(setOf(Sport.TrailRunning, Sport.OpenWaterSwimming)))
        assertEquals(setOf("trailRunning", "openWaterSwimming"), own.data.first()[stringSetPreferencesKey("favoriteSports")])
    }

    @Test
    fun `every sport survives a round trip`() = runBlocking {
        val all = FavoriteSports.of(Sport.entries.toSet())
        val store = store()
        store.saveFavorites(all)
        assertEquals(all, store.read().favorites)
    }

    @Test
    fun `unknown favourites are dropped and an empty result is walking`() = runBlocking {
        val store = store()
        own.edit { it[stringSetPreferencesKey("favoriteSports")] = setOf("padel", "running") }
        assertEquals(FavoriteSports.of(setOf(Sport.Running)), store.read().favorites)
        own.edit { it[stringSetPreferencesKey("favoriteSports")] = setOf("padel") }
        assertEquals(FavoriteSports.Default, store.read().favorites)
        own.edit { it[stringSetPreferencesKey("favoriteSports")] = emptySet() }
        assertEquals(FavoriteSports.Default, store.read().favorites)
    }

    @Test
    fun `an unknown theme or step reads as System and Welcome`() = runBlocking {
        own.edit {
            it[stringPreferencesKey("theme")] = "sepia"
            it[stringPreferencesKey("firstLaunchStep")] = "tour"
        }
        assertEquals(defaults, store().read())
    }

    @Test
    fun `a corrupt file reads as the defaults and the next save works`() = runBlocking {
        File(folder.root, "preferences.preferences_pb").writeBytes(byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8, 9))
        val store = store()
        assertEquals(defaults, store.read())
        assertEquals(PreferenceSave.Saved, store.saveTheme(Theme.Dark))
        assertEquals(Theme.Dark, store.read().theme)
    }

    @Test
    fun `a failing read emits Failed and completes`() = runBlocking {
        assertEquals(listOf(PreferencesRead.Failed), store(readThrowing(IOException("read"))).preferences.toList())
    }

    @Test
    fun `another read exception is not caught`() {
        assertThrows(IllegalStateException::class.java) {
            runBlocking { store(readThrowing(IllegalStateException("bug"))).preferences.toList() }
        }
    }

    @Test
    fun `a cancellation is not caught`() {
        assertThrows(CancellationException::class.java) {
            runBlocking { store(readThrowing(CancellationException("stop"))).preferences.toList() }
        }
    }

    @Test
    fun `a failing write returns Failed`() = runBlocking {
        val failing = object : DataStore<Stored> {
            override val data = flow<Stored> { emit(emptyPreferences()) }
            override suspend fun updateData(transform: suspend (Stored) -> Stored): Stored = throw IOException("disk full")
        }
        val store = store(failing)
        assertEquals(PreferenceSave.Failed, store.saveFavorites(FavoriteSports.Default))
        assertEquals(PreferenceSave.Failed, store.saveTheme(Theme.Dark))
        assertEquals(PreferenceSave.Failed, store.saveFirstLaunchStep(FirstLaunchStep.Goal))
        assertEquals(PreferenceSave.Failed, store.finishFirstLaunch())
        assertEquals(PreferenceSave.Failed, store.saveWhatsNewSeen(AppVersion("1.0")))
    }

    @Test
    fun `an M3 goal file means the first launch is done`() = runBlocking {
        goalFile.edit { it[intPreferencesKey("minutes")] = 30 }
        assertEquals(true, store().read().firstLaunchDone)
    }

    @Test
    fun `an M3 access file means the first launch is done`() = runBlocking {
        accessFile.edit { it[booleanPreferencesKey("dayTypesAsked")] = true }
        assertEquals(true, store().read().firstLaunchDone)
    }

    @Test
    fun `no key and no other file means not done`() = runBlocking {
        accessFile.edit { it[booleanPreferencesKey("dayTypesAsked")] = false }
        assertEquals(false, store().read().firstLaunchDone)
    }

    @Test
    fun `a stored false wins over the other files`() = runBlocking {
        goalFile.edit { it[intPreferencesKey("minutes")] = 30 }
        accessFile.edit { it[booleanPreferencesKey("dayTypesAsked")] = true }
        own.edit { it[booleanPreferencesKey("firstLaunchDone")] = false }
        assertEquals(false, store().read().firstLaunchDone)
    }

    @Test
    fun `a goal saved during the first launch does not read as an M3 install`() = runBlocking {
        val store = store()
        store.saveFirstLaunchStep(FirstLaunchStep.Goal)
        DataStoreGoalStore(goalFile).save(Goal.Default)
        val read = store.read()
        assertEquals(false, read.firstLaunchDone)
        assertEquals(FirstLaunchStep.Goal, read.firstLaunchStep)
    }

    @Test
    fun `saving a step does not undo a finished first launch`() = runBlocking {
        val store = store()
        store.finishFirstLaunch()
        store.saveFirstLaunchStep(FirstLaunchStep.Sports)
        assertEquals(true, store.read().firstLaunchDone)
    }

    @Test
    fun `a stored done keeps reading when the goal or access file fails`() = runBlocking {
        own.edit { it[booleanPreferencesKey("firstLaunchDone")] = true }
        val failingGoal = DataStorePreferencesStore(own, readThrowing(IOException("goal")), accessFile)
        val failingAccess = DataStorePreferencesStore(own, goalFile, readThrowing(IOException("access")))
        assertEquals(true, failingGoal.read().firstLaunchDone)
        assertEquals(true, failingAccess.read().firstLaunchDone)
    }

    @Test
    fun `no stored done and a failing goal file gives Failed`() = runBlocking {
        val store = DataStorePreferencesStore(own, readThrowing(IOException("goal")), accessFile)
        assertEquals(listOf(PreferencesRead.Failed), store.preferences.toList())
    }

    @Test
    fun `a goal saved after done is stored emits nothing new`(): Unit = runBlocking {
        val store = store()
        store.finishFirstLaunch()
        val seen = Channel<PreferencesRead>(Channel.UNLIMITED)
        val job = launch(Dispatchers.IO) { store.preferences.collect { seen.send(it) } }
        assertEquals(PreferencesRead.Read(defaults.copy(firstLaunchDone = true)), seen.receive())
        DataStoreGoalStore(goalFile).save(Goal.Default)
        store.saveTheme(Theme.Dark)
        assertEquals(PreferencesRead.Read(defaults.copy(firstLaunchDone = true, theme = Theme.Dark)), seen.receive())
        job.cancel()
    }

    @Test
    fun `done stored during the first launch stops the flow depending on the other files`(): Unit = runBlocking {
        val failGoal = Channel<Unit>(Channel.UNLIMITED)
        val goalThatFailsOnSignal = object : DataStore<Stored> {
            override val data = flow {
                emit(emptyPreferences())
                failGoal.receive()
                throw IOException("goal")
            }
            override suspend fun updateData(transform: suspend (Stored) -> Stored): Stored = emptyPreferences()
        }
        val store = DataStorePreferencesStore(own, goalThatFailsOnSignal, accessFile)
        val seen = Channel<PreferencesRead>(Channel.UNLIMITED)
        val job = launch(Dispatchers.IO) { store.preferences.collect { seen.send(it) } }
        assertEquals(PreferencesRead.Read(defaults), seen.receive())
        store.saveFirstLaunchStep(FirstLaunchStep.Goal)
        val atGoalStep = defaults.copy(firstLaunchStep = FirstLaunchStep.Goal)
        assertEquals(PreferencesRead.Read(atGoalStep), seen.receive())
        store.finishFirstLaunch()
        assertEquals(PreferencesRead.Read(atGoalStep.copy(firstLaunchDone = true)), seen.receive())
        failGoal.send(Unit)
        store.saveTheme(Theme.Dark)
        assertEquals(PreferencesRead.Read(atGoalStep.copy(firstLaunchDone = true, theme = Theme.Dark)), seen.receive())
        job.cancel()
    }

    private fun readThrowing(e: Throwable) = object : DataStore<Stored> {
        override val data = flow<Stored> { throw e }
        override suspend fun updateData(transform: suspend (Stored) -> Stored): Stored = emptyPreferences()
    }

    @Test
    fun `clear puts the defaults back and leaves the goal and access files alone`() = runBlocking {
        val store = store()
        store.saveTheme(Theme.Dark)
        store.finishFirstLaunch()
        store.saveWhatsNewSeen(AppVersion("1.59"))
        goalFile.edit { it[intPreferencesKey("minutes")] = 30 }
        assertEquals(PreferenceSave.Saved, store.clear())
        assertEquals(30, goalFile.data.first()[intPreferencesKey("minutes")])
        goalFile.edit { it.clear() }
        assertEquals(defaults, store.read())
    }

    @Test
    fun `an M3 install stays done once the goal is cleared, until the preferences clear`() = runBlocking {
        val store = store()
        goalFile.edit { it[intPreferencesKey("minutes")] = 30 }
        assertEquals(true, store.read().firstLaunchDone)
        store.finishFirstLaunch()
        goalFile.edit { it.clear() }
        assertEquals(true, store.read().firstLaunchDone)
        store.clear()
        assertEquals(false, store.read().firstLaunchDone)
    }

    @Test
    fun `a clear failure gives Failed`() = runBlocking {
        val failing = object : DataStore<Stored> {
            override val data = flow<Stored> { emit(emptyPreferences()) }
            override suspend fun updateData(transform: suspend (Stored) -> Stored): Stored = throw IOException("disk full")
        }
        assertEquals(PreferenceSave.Failed, store(failing).clear())
    }
}
