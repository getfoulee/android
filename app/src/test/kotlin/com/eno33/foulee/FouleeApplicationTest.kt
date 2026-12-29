package com.eno33.foulee

import androidx.test.core.app.ApplicationProvider
import com.eno33.foulee.adapter.storage.DataStoreGoalStore
import com.eno33.foulee.adapter.storage.goalDataStore
import com.eno33.foulee.domain.Goal
import java.time.DayOfWeek
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FouleeApplicationTest {
    @Test
    fun `the manifest names FouleeApplication`() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).get()
        assertTrue(activity.application is FouleeApplication)
    }

    @Test
    fun `ports is built once`() {
        val app = ApplicationProvider.getApplicationContext<FouleeApplication>()
        assertSame(app.ports, app.ports)
    }

    @Test
    fun `ports goals saves into the goal DataStore of the process`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<FouleeApplication>()
        val goal = Goal(45, setOf(DayOfWeek.MONDAY, DayOfWeek.SUNDAY))
        app.ports.goals.save(goal)
        assertEquals(goal, DataStoreGoalStore(app.goalDataStore).goal.first())
    }
}
