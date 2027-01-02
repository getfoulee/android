package com.eno33.foulee

import android.app.Application
import com.eno33.foulee.adapter.healthconnect.healthConnectAccessCheck
import com.eno33.foulee.adapter.healthconnect.healthConnectDayTotals
import com.eno33.foulee.adapter.healthconnect.healthConnectPeriodFigures
import com.eno33.foulee.adapter.healthconnect.healthConnectSessionDetails
import com.eno33.foulee.adapter.healthconnect.healthConnectHistoryLimit
import com.eno33.foulee.adapter.healthconnect.healthConnectSessions
import com.eno33.foulee.adapter.storage.DataStoreAccessAsked
import com.eno33.foulee.adapter.storage.DataStoreGoalStore
import com.eno33.foulee.adapter.storage.DataStorePreferencesStore
import com.eno33.foulee.adapter.storage.goalDataStore
import com.eno33.foulee.adapter.system.uiModeAppTheme
import com.eno33.foulee.usecase.applyStoredTheme
import kotlinx.coroutines.runBlocking
import androidx.datastore.preferences.preferencesDataStoreFile
import com.eno33.foulee.domain.AppVersion
import com.eno33.foulee.ui.whatsnew.releaseNotes
import java.time.Clock

/** Composition root: the only place that knows both the adapters and the screens. Tests subclass it. */
open class FouleeApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        applyThemeAtStart()
    }

    /** Blocks on one small DataStore read: the theme must be set before the first activity draws, or it would flash and restart. Tests turn it off: it would build the lazy ports before the test sets its fakes. */
    protected open fun applyThemeAtStart() {
        runBlocking { applyStoredTheme(ports.preferences, ports.theme) }
    }

    open val ports: Ports by lazy {
        val clock = { Clock.systemDefaultZone() }
        val goalStore = goalDataStore { preferencesDataStoreFile("goal") }
        val accessStore = goalDataStore { preferencesDataStoreFile("access") }
        Ports(
            access = healthConnectAccessCheck(this),
            history = healthConnectHistoryLimit(this) { clock().instant() },
            sessions = healthConnectSessions(this),
            dayTotals = healthConnectDayTotals(this),
            sessionDetails = healthConnectSessionDetails(this),
            periodFigures = healthConnectPeriodFigures(this),
            goals = DataStoreGoalStore(goalStore),
            asked = DataStoreAccessAsked(accessStore),
            preferences = DataStorePreferencesStore(goalDataStore { preferencesDataStoreFile("preferences") }, goalStore, accessStore),
            theme = uiModeAppTheme(this),
            releases = releaseNotes,
            version = AppVersion(BuildConfig.VERSION_NAME),
            clock = clock,
        )
    }
}
