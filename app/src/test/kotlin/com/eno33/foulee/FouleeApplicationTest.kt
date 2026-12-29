package com.eno33.foulee

import android.content.ComponentName
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.eno33.foulee.adapter.storage.goalDataStore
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
    fun `the goal DataStore is the one of the process`() {
        val app = ApplicationProvider.getApplicationContext<FouleeApplication>()
        assertSame(app.goalDataStore, app.applicationContext.goalDataStore)
    }
}
