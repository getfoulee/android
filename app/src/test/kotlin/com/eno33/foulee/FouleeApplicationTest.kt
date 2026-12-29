package com.eno33.foulee

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FouleeApplicationTest {
    @Test
    fun `the manifest names FouleeApplication`() {
        val app = ApplicationProvider.getApplicationContext<Context>()
        assertTrue(app is FouleeApplication)
    }
}
