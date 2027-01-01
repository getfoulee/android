package com.eno33.foulee

import android.content.ComponentName
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SettingsActivityManifestTest {
    private val context = ApplicationProvider.getApplicationContext<android.app.Application>()

    @Test
    fun `merged settings activity is not exported`() {
        val info = context.packageManager.getActivityInfo(ComponentName(context, com.eno33.foulee.ui.settings.SettingsActivity::class.java), 0)
        assertFalse(info.exported)
    }
}
