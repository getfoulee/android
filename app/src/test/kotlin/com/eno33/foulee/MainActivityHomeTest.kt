package com.eno33.foulee

import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import android.content.ComponentName
import com.eno33.foulee.domain.Goal
import com.eno33.foulee.domain.Session
import com.eno33.foulee.ui.GoalActivity
import org.robolectric.Shadows.shadowOf
import com.eno33.foulee.usecase.AccessState
import com.eno33.foulee.usecase.DayRange
import com.eno33.foulee.usecase.SessionRead
import com.eno33.foulee.usecase.SessionSource
import java.time.Clock
import java.time.Duration
import java.time.ZoneOffset
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// The fixed clock is Monday 2026-12-28 10:00 UTC; Goal.Default is 20 minutes on weekdays.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en", application = TestApplication::class)
class MainActivityHomeTest {
    private val app get() = ApplicationProvider.getApplicationContext<TestApplication>()

    @get:Rule
    val rule = createEmptyComposeRule()

    private class Source(private val read: suspend () -> SessionRead) : SessionSource {
        var calls = 0

        override suspend fun sessions(days: DayRange, zone: ZoneId): SessionRead {
            calls++
            return read()
        }
    }

    private fun today(minutes: Long) =
        SessionRead.Read(listOf(Session(Instant.parse("2026-12-28T08:00:00Z"), Duration.ofMinutes(minutes))))

    private lateinit var scenario: ActivityScenario<MainActivity>

    @After
    fun closeScenario() {
        if (this::scenario.isInitialized) scenario.close()
    }

    // Launched after the fakes are set, so the first refresh sees them.
    private fun start() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        rule.waitForIdle()
    }

    private fun comeBack() {
        scenario.moveToState(Lifecycle.State.CREATED)
        scenario.moveToState(Lifecycle.State.RESUMED)
        rule.waitForIdle()
    }

    @Test
    fun `shows loading while the sessions never answer`() {
        app.sessions = Source { CompletableDeferred<SessionRead>().await() }
        start()
        rule.onNodeWithContentDescription("Loading").assertExists()
        rule.onNodeWithText("Nothing since", substring = true).assertDoesNotExist()
        rule.onNodeWithText("Foulée").assertDoesNotExist()
    }

    @Test
    fun `shows today's goal met`() {
        app.sessions = Source { today(25) }
        start()
        rule.onNodeWithContentDescription("25 of 20 minutes today").assertExists()
    }

    @Test
    fun `shows the new minutes after coming back`() {
        app.sessions = Source { today(25) }
        start()
        rule.onNodeWithContentDescription("25 of 20 minutes today").assertExists()
        app.sessions = Source { today(40) }
        comeBack()
        rule.onNodeWithContentDescription("40 of 20 minutes today").assertExists()
        rule.onNodeWithContentDescription("25 of 20 minutes today").assertDoesNotExist()
    }

    @Test
    fun `the slow first read does not overwrite the second`() {
        val first = CompletableDeferred<SessionRead>()
        var n = 0
        app.sessions = Source { if (n++ == 0) first.await() else today(40) }
        start()
        comeBack()
        rule.onNodeWithContentDescription("40 of 20 minutes today").assertExists()
        first.complete(today(25))
        rule.waitForIdle()
        rule.onNodeWithContentDescription("40 of 20 minutes today").assertExists()
        rule.onNodeWithContentDescription("25 of 20 minutes today").assertDoesNotExist()
    }

    @Test
    fun `not allowed runs the access check again and shows its answer`() {
        app.sessions = Source {
            app.access.next = AccessState.Unavailable
            SessionRead.NotAllowed
        }
        start()
        // HomeScreen alone would show "Allow access" for NotAllowed: only the re-check gives Unavailable.
        rule.onNodeWithText("missing or needs an update", substring = true).assertExists()
    }

    @Test
    fun `a result from before a lost grant is not shown under the new grant`() {
        var n = 0
        val never = CompletableDeferred<SessionRead>()
        app.sessions = Source {
            if (n++ == 0) {
                app.access.next = AccessState.Missing
                SessionRead.NotAllowed
            } else {
                never.await()
            }
        }
        start()
        rule.onNodeWithText("Allow access").assertExists()
        app.access.next = AccessState.Granted
        comeBack()
        rule.onNodeWithContentDescription("Loading").assertExists()
        rule.onNodeWithText("Allow access").assertDoesNotExist()
    }

    @Test
    fun `minutes from before a revoked grant are not shown while the new read is pending`() {
        var n = 0
        val never = CompletableDeferred<SessionRead>()
        app.sessions = Source { if (n++ == 0) today(25) else never.await() }
        start()
        rule.onNodeWithContentDescription("25 of 20 minutes today").assertExists()
        app.access.next = AccessState.Missing
        comeBack()
        rule.onNodeWithText("Allow access").assertExists()
        app.access.next = AccessState.Granted
        comeBack()
        rule.onNodeWithContentDescription("Loading").assertExists()
        rule.onNodeWithContentDescription("25 of 20 minutes today").assertDoesNotExist()
    }

    @Test
    fun `yesterday's figures are not shown as today's after midnight`() {
        var n = 0
        val never = CompletableDeferred<SessionRead>()
        app.sessions = Source { if (n++ == 0) today(25) else never.await() }
        start()
        rule.onNodeWithContentDescription("25 of 20 minutes today").assertExists()
        app.clock = Clock.fixed(Instant.parse("2026-12-29T10:00:00Z"), ZoneOffset.UTC)
        comeBack()
        rule.onNodeWithContentDescription("Loading").assertExists()
        rule.onNodeWithContentDescription("25 of 20 minutes today").assertDoesNotExist()
    }

    @Test
    fun `the same day keeps the previous result while the new read runs`() {
        var n = 0
        val never = CompletableDeferred<SessionRead>()
        app.sessions = Source { if (n++ == 0) today(25) else never.await() }
        start()
        comeBack()
        rule.onNodeWithContentDescription("25 of 20 minutes today").assertExists()
        rule.onNodeWithContentDescription("Loading").assertDoesNotExist()
    }

    @Test
    fun `not allowed with access still granted shows the failed state`() {
        app.sessions = Source { SessionRead.NotAllowed }
        start()
        rule.onNodeWithText("Try again").assertExists()
        rule.onNodeWithText("Allow access").assertDoesNotExist()
    }

    @Test
    fun `not allowed does not show allow access while the re-check is pending`() {
        app.sessions = Source {
            app.access.hold = CompletableDeferred()
            SessionRead.NotAllowed
        }
        start()
        rule.onNodeWithText("Allow access").assertDoesNotExist()
    }

    @Test
    fun `leaving the resumed state cancels the read`() {
        var cancelled = false
        app.sessions = Source {
            try {
                CompletableDeferred<SessionRead>().await()
            } catch (e: CancellationException) {
                cancelled = true
                throw e
            }
        }
        start()
        scenario.moveToState(Lifecycle.State.STARTED)
        rule.waitForIdle()
        assertTrue(cancelled)
    }

    @Test
    fun `retry after a failure reads again`() {
        val source = Source { SessionRead.Failed }
        app.sessions = source
        start()
        val before = source.calls
        rule.onNodeWithText("Try again").performClick()
        rule.waitForIdle()
        assertEquals(before + 1, source.calls)
    }

    @Test
    fun `a saved goal shows at once without a resume`() {
        app.sessions = Source { today(15) }
        start()
        rule.onNodeWithContentDescription("15 of 20 minutes today").assertExists()
        runBlocking { app.goals.save(Goal(10, Goal.Default.activeDays)) }
        rule.waitForIdle()
        rule.onNodeWithContentDescription("15 of 10 minutes today").assertExists()
        rule.onNodeWithContentDescription("15 of 20 minutes today").assertDoesNotExist()
    }

    @Test
    fun `the goal action opens the goal screen`() {
        app.sessions = Source { today(15) }
        start()
        rule.onNodeWithText("Change your goal").performClick()
        scenario.onActivity {
            val started = shadowOf(it).nextStartedActivity
            assertEquals(ComponentName(it, GoalActivity::class.java), started.component)
        }
    }
}
