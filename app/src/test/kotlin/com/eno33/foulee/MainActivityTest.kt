package com.eno33.foulee

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.core.view.WindowCompat
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "notnight")
class MainActivityTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `shows the app name`() {
        rule.onNodeWithText("Foulée").assertExists()
    }

    @Test
    fun `has no platform action bar`() {
        assertNull(rule.activity.actionBar)
    }

    @Test
    fun `status bar icons are dark in light mode`() {
        assertTrue(lightStatusBarIcons(rule.activity))
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "night")
class MainActivityNightTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `status bar icons are light in night mode`() {
        assertFalse(lightStatusBarIcons(rule.activity))
    }
}

private fun lightStatusBarIcons(activity: ComponentActivity): Boolean =
    WindowCompat.getInsetsController(activity.window, activity.window.decorView).isAppearanceLightStatusBars
