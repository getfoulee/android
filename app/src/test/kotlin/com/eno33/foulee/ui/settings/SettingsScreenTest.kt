package com.eno33.foulee.ui.settings

import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.eno33.foulee.assertNoTextCut
import com.eno33.foulee.ui.PrivacyActivity
import com.eno33.foulee.ui.theme.FouleeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "en-w412dp-h915dp-notnight-mdpi")
class SettingsScreenTest {
    @get:Rule
    val rule = createAndroidComposeRule<PrivacyActivity>()

    private var goalsOpened = 0
    private var accessOpened = 0
    private var displayOpened = 0
    private var aboutOpened = 0
    private var closed = 0

    private fun show(summary: String? = "Weekdays · 30 min · 8,000 steps", accessSummary: String? = "All allowed") {
        rule.runOnUiThread {
            rule.activity.setContent {
                FouleeTheme {
                    CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 2f)) {
                        SettingsScreen(summary, accessSummary, "System", "Version 0.1.0", onOpenGoals = { goalsOpened++ }, onOpenDisplay = { displayOpened++ }, onOpenAccess = { accessOpened++ }, onOpenAbout = { aboutOpened++ }, onClose = { closed++ })
                    }
                }
            }
        }
    }

    @Test
    fun `title is a heading, the eyebrow is not`() {
        show()
        rule.onNode(isHeading() and hasText("Settings")).assertExists()
        rule.onNode(isHeading() and hasText("FOULÉE")).assertDoesNotExist()
    }

    @Test
    fun `the goals row is one button read as title then summary`() {
        show()
        val row = rule.onNode(hasText("Goals") and hasText("Weekdays · 30 min · 8,000 steps"))
        row.assertHasClickAction()
        row.performClick()
        assertEquals(1, goalsOpened)
    }

    @Test
    fun `the about row is one button read as title then version`() {
        show()
        val row = rule.onNode(hasText("About") and hasText("Version 0.1.0"))
        row.assertHasClickAction()
        row.performClick()
        assertEquals(1, aboutOpened)
    }

    @Test
    fun `the access row is one button read as title then summary`() {
        show()
        val row = rule.onNode(hasText("Permissions") and hasText("All allowed"))
        row.assertHasClickAction()
        row.performClick()
        assertEquals(1, accessOpened)
    }

    @Test
    fun `an unknown access summary leaves the row without summary`() {
        show(accessSummary = null)
        rule.onNodeWithText("Permissions").assertHasClickAction()
    }

    @Test
    fun `close button closes`() {
        show()
        rule.onNodeWithContentDescription("Close").performClick()
        assertEquals(1, closed)
    }

    @Test
    fun `a goal that could not be read leaves the row without summary`() {
        show(summary = null)
        rule.onNodeWithText("Goals").assertHasClickAction()
    }

    @Test
    fun `largest font scale cuts no text`() {
        show()
        rule.assertNoTextCut()
    }
}
