package com.eno33.foulee

import androidx.activity.ComponentActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadow.api.Shadow

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = TestApplication::class, shadows = [RecentsScreenshotShadow::class])
class MainActivityRecentsTest {
    @Test
    fun `the home screen stays out of the recent apps thumbnail`() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()

        assertEquals(false, Shadow.extract<RecentsScreenshotShadow>(activity).recentsScreenshotEnabled)
    }

    @Test
    fun `an activity that never calls it leaves the value null`() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()

        assertNull(Shadow.extract<RecentsScreenshotShadow>(activity).recentsScreenshotEnabled)
    }
}
