package com.eno33.foulee

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MainActivityTest {
    @Test
    fun `starts and shows the app name as title`() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()

        assertEquals("Foulée", activity.title.toString())
    }
}
