package com.eno33.foulee

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.eno33.foulee.domain.FavoriteSports
import com.eno33.foulee.usecase.FirstLaunchStep
import com.eno33.foulee.usecase.Preferences
import com.eno33.foulee.usecase.Theme
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Keeps the real `onCreate` of [FouleeApplication]; only the ports are fakes, set before `onCreate` runs. */
class StartupApplication : FouleeApplication() {
    val theme = FakeAppTheme()
    private val preferences = FakePreferencesStore(
        Preferences(FavoriteSports.Default, Theme.Dark, FirstLaunchStep.Welcome, false, null),
    )

    override val ports: Ports by lazy {
        val base = TestApplication().ports
        Ports(
            access = base.access,
            history = base.history,
            sessions = base.sessions,
            dayTotals = base.dayTotals,
            sessionDetails = base.sessionDetails,
            periodFigures = base.periodFigures,
            goals = base.goals,
            asked = base.asked,
            preferences = preferences,
            theme = theme,
            releases = base.releases,
            version = base.version,
            clock = base.clock,
        )
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = StartupApplication::class)
class StartupThemeTest {
    @Test
    fun `the stored theme is applied once when the application starts`() {
        val app = ApplicationProvider.getApplicationContext<Context>() as StartupApplication
        assertEquals(listOf(Theme.Dark), app.theme.applied)
    }
}
