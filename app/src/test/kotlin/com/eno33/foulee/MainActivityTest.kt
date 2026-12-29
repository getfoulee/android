package com.eno33.foulee

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.core.view.WindowCompat
import com.eno33.foulee.ui.theme.FouleeTheme
import com.eno33.foulee.ui.theme.DarkColors
import com.eno33.foulee.ui.theme.LightColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "notnight", application = TestApplication::class)
class MainActivityTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `shows the home screen once access is granted`() {
        rule.onNodeWithText("Nothing since", substring = true, useUnmergedTree = true).assertExists()
    }

    @Test
    fun `has no platform action bar`() {
        assertNull(rule.activity.actionBar)
    }

    @Test
    fun `status bar icons are dark in light mode`() {
        assertTrue(lightStatusBarIcons(rule.activity))
    }

    @Test
    fun `uses the light scheme and a matching window background in light mode`() {
        assertEquals(LightColors.background, themeSurface())
        assertEquals(LightColors.background.toArgb(), windowBackground(rule.activity))
    }

    @Test
    @Config(qualifiers = "night")
    fun `status bar icons are light in night mode`() {
        assertFalse(lightStatusBarIcons(rule.activity))
    }

    @Test
    @Config(qualifiers = "night")
    fun `uses the dark scheme and a matching window background in night mode`() {
        assertEquals(DarkColors.background, themeSurface())
        assertEquals(DarkColors.background.toArgb(), windowBackground(rule.activity))
    }

    private fun themeSurface(): Color {
        var surface = Color.Unspecified
        rule.runOnUiThread {
            rule.activity.setContent { FouleeTheme { surface = MaterialTheme.colorScheme.surface } }
        }
        rule.waitForIdle()
        return surface
    }
}

private fun windowBackground(activity: ComponentActivity): Int {
    val attrs = activity.theme.obtainStyledAttributes(intArrayOf(android.R.attr.windowBackground))
    return attrs.getColor(0, 0).also { attrs.recycle() }
}

internal fun lightStatusBarIcons(activity: ComponentActivity): Boolean =
    WindowCompat.getInsetsController(activity.window, activity.window.decorView).isAppearanceLightStatusBars
