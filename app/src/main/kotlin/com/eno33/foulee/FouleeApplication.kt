package com.eno33.foulee

import android.app.Application
import com.eno33.foulee.adapter.healthconnect.healthConnectAccessCheck
import com.eno33.foulee.adapter.healthconnect.healthConnectDayTotals
import com.eno33.foulee.adapter.healthconnect.healthConnectHistoryLimit
import com.eno33.foulee.adapter.healthconnect.healthConnectSessions
import com.eno33.foulee.adapter.storage.DataStoreAccessAsked
import com.eno33.foulee.adapter.storage.DataStoreGoalStore
import com.eno33.foulee.adapter.storage.goalDataStore
import androidx.datastore.preferences.preferencesDataStoreFile
import java.time.Clock

/** Composition root: the only place that knows both the adapters and the screens. Tests subclass it. */
open class FouleeApplication : Application() {
    open val ports: Ports by lazy {
        val clock = { Clock.systemDefaultZone() }
        Ports(
            access = healthConnectAccessCheck(this),
            history = healthConnectHistoryLimit(this) { clock().instant() },
            sessions = healthConnectSessions(this),
            dayTotals = healthConnectDayTotals(this),
            goals = DataStoreGoalStore(goalDataStore { preferencesDataStoreFile("goal") }),
            asked = DataStoreAccessAsked(goalDataStore { preferencesDataStoreFile("access") }),
            clock = clock,
        )
    }
}
