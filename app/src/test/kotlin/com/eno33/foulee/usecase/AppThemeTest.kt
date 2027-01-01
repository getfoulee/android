package com.eno33.foulee.usecase

import com.eno33.foulee.FakeAppTheme
import com.eno33.foulee.FakePreferencesStore
import com.eno33.foulee.domain.FavoriteSports
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class AppThemeTest {
    private fun stored(theme: Theme) = FakePreferencesStore(Preferences(FavoriteSports.Default, theme, FirstLaunchStep.Welcome, false, null))

    @Test
    fun `a stored dark theme is applied once`() = runTest {
        val appTheme = FakeAppTheme()
        applyStoredTheme(stored(Theme.Dark), appTheme)
        assertEquals(listOf(Theme.Dark), appTheme.applied)
    }

    @Test
    fun `a stored light theme is applied`() = runTest {
        val appTheme = FakeAppTheme()
        applyStoredTheme(stored(Theme.Light), appTheme)
        assertEquals(listOf(Theme.Light), appTheme.applied)
    }

    @Test
    fun `system, the fresh install default, applies nothing`() = runTest {
        val appTheme = FakeAppTheme()
        applyStoredTheme(stored(Theme.System), appTheme)
        assertEquals(emptyList<Theme>(), appTheme.applied)
    }

    @Test
    fun `an unreadable store applies nothing`() = runTest {
        val appTheme = FakeAppTheme()
        val store = stored(Theme.Dark).also { it.failReads() }
        applyStoredTheme(store, appTheme)
        assertEquals(emptyList<Theme>(), appTheme.applied)
    }
}
