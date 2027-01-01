package com.eno33.foulee.usecase

import com.eno33.foulee.FakePreferencesStore
import com.eno33.foulee.domain.AppVersion
import com.eno33.foulee.domain.FavoriteSports
import com.eno33.foulee.domain.Release
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WhatsNewTest {
    private val v010 = AppVersion("0.1.0")
    private val v020 = AppVersion("0.2.0")
    private val r010 = Release(v010, listOf("a"))
    private val r020 = Release(v020, listOf("b"))

    private fun store(lastSeen: AppVersion?) =
        FakePreferencesStore(Preferences(FavoriteSports.Default, Theme.System, FirstLaunchStep.Welcome, false, lastSeen))

    @Test
    fun `nothing is due and nothing written when last seen is current`() = runTest {
        val store = store(v020)
        assertNull(WhatsNew(store, listOf(r020), v020).pending())
        assertEquals(0, store.saveCount)
    }

    @Test
    fun `a newer release is returned and last seen is not written`() = runTest {
        val store = store(v010)
        assertEquals(r020, WhatsNew(store, listOf(r010, r020), v020).pending())
        assertEquals(0, store.saveCount)
    }

    @Test
    fun `no release marks current as seen at once`() = runTest {
        val store = store(v010)
        assertNull(WhatsNew(store, emptyList<Release<String>>(), v020).pending())
        assertEquals(v020, store.current.whatsNewLastSeen)
    }

    @Test
    fun `unknown last seen returns the newest release up to current`() = runTest {
        val store = store(null)
        assertEquals(r010, WhatsNew(store, listOf(r010, r020), v010).pending())
        assertEquals(0, store.saveCount)
    }

    @Test
    fun `markSeen writes current and returns the result`() = runTest {
        val store = store(v010)
        assertEquals(PreferenceSave.Saved, WhatsNew(store, listOf(r020), v020).markSeen())
        assertEquals(v020, store.current.whatsNewLastSeen)
    }

    @Test
    fun `a failed save is returned`() = runTest {
        val store = store(v010).apply { failSaves() }
        assertEquals(PreferenceSave.Failed, WhatsNew(store, listOf(r020), v020).markSeen())
    }

    @Test
    fun `a read failure shows nothing and writes nothing`() = runTest {
        val store = store(v010).apply { failReads() }
        assertNull(WhatsNew(store, listOf(r020), v020).pending())
        assertEquals(0, store.saveCount)
    }

    @Test
    fun `an empty newer release does not hide an older one with notes`() = runTest {
        val store = store(null)
        assertEquals(r010, WhatsNew(store, listOf(r010, Release(v020, emptyList())), v020).pending())
    }
}
