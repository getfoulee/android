package com.eno33.foulee.ui.settings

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
import java.time.DayOfWeek
import kotlinx.coroutines.runBlocking
import org.junit.After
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
        rule.onNodeWithText("About", substring = true).performClick()
        rule.onNodeWithText("Long press the version to copy it.").assertExists()
        back()
        rule.onNodeWithText("Settings").assertExists()
    }

    @Test
    fun `close leaves`() {
        start()
        rule.onNodeWithContentDescription("Close").performClick()
        assertFinishing()
    }
}
