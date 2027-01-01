package com.eno33.foulee.ui.settings

import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.eno33.foulee.TestApplication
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
    fun `the row shows the goal and the page follows a change`() {
        runBlocking { app.goals.save(Goal(30, DayOfWeek.entries.take(5).toSet())) }
        start()
        rule.onNodeWithText("Weekdays · 30 min · 6,000 steps").assertExists()
        runBlocking { app.goals.save(Goal(45, setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY))) }
        rule.waitForIdle()
        rule.onNodeWithText("Weekends · 45 min · 6,000 steps").assertExists()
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
    fun `close leaves`() {
        start()
        rule.onNodeWithContentDescription("Close").performClick()
        assertFinishing()
    }
}
