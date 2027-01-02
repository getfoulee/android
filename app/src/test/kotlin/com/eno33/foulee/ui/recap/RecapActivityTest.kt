package com.eno33.foulee.ui.recap

import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.eno33.foulee.TestApplication
import com.eno33.foulee.domain.Goal
import com.eno33.foulee.domain.Session
import com.eno33.foulee.domain.Sport
import com.eno33.foulee.usecase.AccessState
import com.eno33.foulee.usecase.DayRange
import com.eno33.foulee.usecase.SessionRead
import com.eno33.foulee.usecase.SessionSource
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// The fixed clock of TestApplication is Monday 2026-12-28 10:00 UTC.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en", application = TestApplication::class)
class RecapActivityTest {
    private val app get() = ApplicationProvider.getApplicationContext<TestApplication>()

    @get:Rule
    val rule = createEmptyComposeRule()

    private lateinit var scenario: ActivityScenario<RecapActivity>

    @After
    fun closeScenario() = scenario.close()

    private fun start() {
        scenario = ActivityScenario.launch(RecapActivity::class.java)
        rule.waitForIdle()
    }

    @Test
    fun `it opens on the week in progress with the sessions read`() {
        app.goals.let { kotlinx.coroutines.runBlocking { it.save(Goal(20, setOf(DayOfWeek.MONDAY))) } }
        app.sessions = object : SessionSource {
            override suspend fun sessions(days: DayRange, zone: ZoneId) =
                SessionRead.Read(listOf(Session(Instant.parse("2026-12-28T08:00:00Z"), Duration.ofMinutes(25), sport = Sport.Running)))
        }
        start()
        rule.onNodeWithText("Recap").assertExists()
        rule.onNodeWithText("This week").assertExists()
        rule.onNodeWithText("25 min of activity").assertExists()
        rule.onNodeWithText("Run").assertExists()
        rule.onNodeWithText("1/1 day kept").assertExists()
    }


    @Test
    fun `access granted but the read refused offers a retry, not the permission again`() {
        app.sessions = object : SessionSource {
            override suspend fun sessions(days: DayRange, zone: ZoneId) = SessionRead.NotAllowed
        }
        start()
        rule.onNodeWithText("Try again").assertExists()
        rule.onNodeWithText("Allow", substring = true).assertDoesNotExist()
    }

    @Test
    fun `access missing shows the access screen`() {
        app.access.next = AccessState.Missing
        start()
        rule.onNodeWithText("Allow", substring = true).assertExists()
    }
    @Test
    fun `the close button finishes the screen`() {
        start()
        rule.onNodeWithContentDescription("Close").performClick()
        scenario.onActivity { assertTrue(it.isFinishing) }
    }

    @Test
    fun `the system back gesture finishes the screen`() {
        start()
        scenario.onActivity {
            assertFalse(it.isFinishing)
            it.onBackPressedDispatcher.onBackPressed()
            assertTrue(it.isFinishing)
        }
    }

    @Test
    fun `previous shows the whole week before, it survives a recreation and next comes back to this week`() {
        start()
        rule.onNodeWithContentDescription("Previous period").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("21 – 27 December").assertExists()
        scenario.recreate()
        rule.waitForIdle()
        rule.onNodeWithText("21 – 27 December").assertExists()
        rule.onNodeWithContentDescription("Next period").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("This week").assertExists()
        rule.onNodeWithText("This week").assertExists()
        // Back on the week in progress nothing is pinned: a week later it is still "This week", not last week.
        app.clock = java.time.Clock.fixed(Instant.parse("2027-01-04T10:00:00Z"), ZoneId.of("UTC"))
        scenario.recreate()
        rule.waitForIdle()
        rule.onNodeWithText("This week").assertExists()
    }
}
