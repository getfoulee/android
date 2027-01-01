package com.eno33.foulee.ui.settings

import android.content.ComponentName
import android.content.Intent
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.health.connect.client.HealthConnectClient
import com.eno33.foulee.assertNoTextCut
import com.eno33.foulee.ui.PrivacyActivity
import com.eno33.foulee.ui.theme.FouleeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "en-w412dp-h915dp-notnight-mdpi")
class AccessPageTest {
    @get:Rule
    val rule = createAndroidComposeRule<PrivacyActivity>()

    private var backs = 0

    private fun show(largestFont: Boolean = false) {
        rule.runOnUiThread {
            rule.activity.setContent {
                FouleeTheme {
                    CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, if (largestFont) 2f else 1f)) {
                        AccessRoute(onBack = { backs++ })
                    }
                }
            }
        }
    }

    /** An app that handles the Health Connect settings action. */
    private fun installHealthConnect() {
        val component = ComponentName("healthconnect", "healthconnect.Settings")
        shadowOf(rule.activity.packageManager).run {
            addActivityIfNotPresent(component)
            addIntentFilterForActivity(
                component,
                android.content.IntentFilter(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS).apply { addCategory(Intent.CATEGORY_DEFAULT) },
            )
        }
    }

    @Test
    fun `title is a heading and back goes back`() {
        show()
        rule.onNode(isHeading() and hasText("Permissions")).assertExists()
        rule.onNodeWithContentDescription("Back").performClick()
        assertEquals(1, backs)
    }

    @Test
    fun `the pill opens the Health Connect settings`() {
        installHealthConnect()
        show()
        rule.onNodeWithText("Open Health Connect").performClick()
        val started = shadowOf(rule.activity).nextStartedActivity
        assertEquals(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS, started.action)
    }

    @Test
    fun `nothing handles the settings so the pill is hidden and the text stays`() {
        show()
        rule.onNodeWithText("Open Health Connect").assertDoesNotExist()
        rule.onNodeWithText("If a figure is missing, check Foulée’s access in Health Connect.").assertExists()
        assertNull(shadowOf(rule.activity).nextStartedActivity)
    }

    @Test
    fun `the pill is a button`() {
        installHealthConnect()
        show()
        rule.onNode(hasText("Open Health Connect") and hasClickAction()).assertExists()
    }

    @Test
    fun `largest font scale cuts no text`() {
        installHealthConnect()
        show(largestFont = true)
        rule.assertNoTextCut()
    }
}
