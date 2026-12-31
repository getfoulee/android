package com.eno33.foulee

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** `home_steps_track` must take the unit as an argument: a word inside it is a second source (#308). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StepsTrackStringTest {
    private fun track(locale: Locale): String {
        val base = ApplicationProvider.getApplicationContext<Context>()
        val config = Configuration(base.resources.configuration).apply { setLocale(locale) }
        return base.createConfigurationContext(config).getString(R.string.home_steps_track, "A", "B", "C")
    }

    @Test
    fun `english track has no unit word of its own`() = assertEquals("A / B C", track(Locale.ENGLISH))

    @Test
    fun `french track has no unit word of its own`() = assertEquals("A / B C", track(Locale.FRENCH))
}
