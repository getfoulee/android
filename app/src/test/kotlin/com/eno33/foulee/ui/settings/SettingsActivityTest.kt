package com.eno33.foulee.ui.settings

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.eno33.foulee.TestApplication
import com.eno33.foulee.domain.AppVersion
import com.eno33.foulee.domain.Goal
import com.eno33.foulee.usecase.DayType
import com.eno33.foulee.usecase.DayTypesRead
import com.eno33.foulee.usecase.Theme
import androidx.lifecycle.Lifecycle
import java.time.DayOfWeek
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en", application = TestApplication::class)
class SettingsActivityTest {
    private val app get() = ApplicationProvider.getApplicationContext<TestApplication>()

    @get:Rule
    val rule = createEmptyComposeRule()

    private lateinit var scenario: ActivityScenario<SettingsActivity>

    @After
    fun closeScenario() = scenario.close()

    private fun start() {
        scenario = ActivityScenario.launch(SettingsActivity::class.java)
        rule.waitForIdle()
    }

    private fun assertFinishing() = scenario.onActivity { assertTrue(it.isFinishing) }

    private fun back() {
        scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    @Test
    fun `the row shows the goal and follows a change made on the goals page`() {
        runBlocking { app.goals.save(Goal(30, DayOfWeek.entries.take(5).toSet())) }
        start()
        rule.onNodeWithText("Weekdays · 30 min · 6,000 steps").assertExists()
        rule.onNodeWithText("Goals", substring = true).performClick()
        rule.onNodeWithContentDescription("Saturday").performScrollTo().performClick()
        rule.onNodeWithContentDescription("Sunday").performScrollTo().performClick()
        back()
        rule.onNodeWithText("Every day · 30 min · 6,000 steps").assertExists()
    }

    @Test
    fun `the row opens the goals page, back returns to the list, back again leaves`() {
        start()
        rule.onNodeWithText("Goals", substring = true).performClick()
        rule.onNodeWithText("Active days").assertExists()
        back()
        rule.onNodeWithText("Active days").assertDoesNotExist()
        rule.onNodeWithText("Settings").assertExists()
        back()
        assertFinishing()
    }

    @Test
    fun `the about row opens the about page with the app version, back returns to the list`() {
        app.version = AppVersion("2.3.4")
        start()
        rule.onNodeWithText("Version 2.3.4").assertExists()
        rule.onNodeWithText("About", substring = true).performScrollTo().performClick()
        rule.onNodeWithText("Long press the version to copy it.").assertExists()
        back()
        rule.onNodeWithText("Settings").assertExists()
    }

    @Test
    fun `a confirmed reset clears the stores and closes the settings`() {
        start()
        rule.onNodeWithText("About", substring = true).performScrollTo().performClick()
        rule.onNodeWithText("Reset Foulée").performScrollTo().performClick()
        rule.onNode(hasText("Reset") and hasClickAction()).performClick()
        rule.waitForIdle()
        assertFalse(app.preferences.current.firstLaunchDone)
        assertEquals(listOf(Theme.System), app.theme.applied)
        assertFinishing()
    }


    private fun failReset() {
        rule.onNodeWithText("About", substring = true).performScrollTo().performClick()
        rule.onNodeWithText("Reset Foulée").performScrollTo().performClick()
        rule.onNode(hasText("Reset") and hasClickAction()).performClick()
        rule.waitForIdle()
    }

    @Test
    fun `a failed reset note survives a recreation`() {
        app.preferences.failSaves()
        start()
        failReset()
        rule.onNodeWithText("The reset did not finish", substring = true).assertExists()
        scenario.recreate()
        rule.waitForIdle()
        rule.onNodeWithText("The reset did not finish", substring = true).assertExists()
    }

    @Test
    fun `a failure note is gone when about is opened again and comes back with a new failure`() {
        app.preferences.failSaves()
        start()
        failReset()
        rule.onNodeWithText("The reset did not finish", substring = true).assertExists()
        back()
        rule.onNodeWithText("About", substring = true).performScrollTo().performClick()
        rule.onNodeWithText("The reset did not finish", substring = true).assertDoesNotExist()
        rule.onNodeWithText("Reset Foulée").performScrollTo().performClick()
        rule.onNode(hasText("Reset") and hasClickAction()).performClick()
        rule.waitForIdle()
        rule.onNodeWithText("The reset did not finish", substring = true).assertExists()
    }

    private fun startGatedReset(fail: Boolean = false): kotlinx.coroutines.CompletableDeferred<Unit> {
        val gate = kotlinx.coroutines.CompletableDeferred<Unit>()
        app.goals.clearGate = gate
        if (fail) app.preferences.failSaves()
        start()
        rule.onNodeWithText("About", substring = true).performScrollTo().performClick()
        rule.onNodeWithText("Reset Foulée").performScrollTo().performClick()
        rule.onNode(hasText("Reset") and hasClickAction()).performClick()
        return gate
    }

    @Test
    fun `system back and the header back do nothing on about while a reset runs, then it closes`() {
        val gate = startGatedReset()
        back()
        rule.onNodeWithText("Reset Foulée").assertExists()
        rule.onNodeWithContentDescription("Back").performClick()
        rule.onNodeWithText("Reset Foulée").assertExists()
        gate.complete(Unit)
        rule.waitForIdle()
        assertFinishing()
    }

    @Test
    fun `after a failed reset back returns to the list and the note is gone when about reopens`() {
        val gate = startGatedReset(fail = true)
        gate.complete(Unit)
        rule.waitForIdle()
        rule.onNodeWithText("The reset did not finish", substring = true).assertExists()
        back()
        rule.onNodeWithText("Settings").assertExists()
        rule.onNodeWithText("About", substring = true).performScrollTo().performClick()
        rule.onNodeWithText("The reset did not finish", substring = true).assertDoesNotExist()
    }

    @Test
    fun `a reset still closes the settings when the theme change recreates the activity`() {
        start()
        scenario.onActivity { activity -> app.theme.onApply = { activity.recreate() } }
        rule.onNodeWithText("About", substring = true).performScrollTo().performClick()
        rule.onNodeWithText("Reset Foulée").performScrollTo().performClick()
        rule.onNode(hasText("Reset") and hasClickAction()).performClick()
        rule.waitForIdle()
        assertFalse(app.preferences.current.firstLaunchDone)
        assertFinishing()
    }
    @Test
    fun `the display row shows the theme, opens the page and follows a pick`() {
        start()
        rule.onNodeWithText("System").assertExists()
        rule.onNodeWithText("Display", substring = true).performClick()
        rule.onNodeWithText("Dark").performClick()
        rule.waitForIdle()
        assertEquals(listOf(Theme.Dark), app.theme.applied)
        back()
        rule.onNodeWithText("Dark").assertExists()
        rule.onNodeWithText("Settings").assertExists()
    }

    @Test
    fun `close leaves`() {
        start()
        rule.onNodeWithContentDescription("Close").performClick()
        assertFinishing()
    }

    @Test
    fun `the access row names what is missing and opens the page`() {
        app.access.missing = DayTypesRead.Read(setOf(DayType.Steps, DayType.Distance))
        start()
        rule.onNodeWithText("To allow: Steps and Distance").assertExists()
        rule.onNodeWithText("Permissions", substring = true).performClick()
        rule.onNodeWithText("If a figure is missing, check Foulée’s access in Health Connect.").assertExists()
        back()
        rule.onNodeWithText("Settings").assertExists()
    }

    @Test
    fun `coming back from health connect reads the grants again`() {
        app.access.missing = DayTypesRead.Read(setOf(DayType.Steps))
        start()
        rule.onNodeWithText("To allow: Steps").assertExists()
        app.access.missing = DayTypesRead.Read(emptySet())
        scenario.moveToState(Lifecycle.State.STARTED)
        scenario.moveToState(Lifecycle.State.RESUMED)
        rule.waitForIdle()
        rule.onNodeWithText("All allowed").assertExists()
    }
}
