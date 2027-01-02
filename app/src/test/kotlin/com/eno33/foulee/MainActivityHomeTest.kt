package com.eno33.foulee

import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import android.content.ComponentName
import com.eno33.foulee.domain.Goal
import com.eno33.foulee.domain.Session
import com.eno33.foulee.ui.settings.SettingsActivity
import com.eno33.foulee.ui.recap.RecapActivity
import org.robolectric.Shadows.shadowOf
import com.eno33.foulee.domain.Distance
import com.eno33.foulee.domain.Energy
import com.eno33.foulee.domain.Steps
import com.eno33.foulee.usecase.Reading
import com.eno33.foulee.usecase.AccessState
import com.eno33.foulee.usecase.DayRange
import com.eno33.foulee.usecase.SessionRead
import com.eno33.foulee.usecase.SessionSource
import java.time.Clock
import java.time.DayOfWeek
import java.time.Duration
import java.time.ZoneOffset
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
    private fun said(sentence: String) = hasContentDescription(sentence, substring = true)
    private fun saidExactly(sentence: String) = hasContentDescription(sentence)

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
        rule.onNode(said("Well done, 25 minutes of activity")).assertExists()
    }

    @Test
    fun `a refused steps type leaves the minutes and shows the unknown track`() {
        app.sessions = Source { today(25) }
        app.steps = Reading.Refused
        start()
        rule.onNode(said("Well done, 25 minutes of activity")).assertExists()
        rule.onNodeWithText("— / 6,000 steps", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `read steps show on the track`() {
        app.sessions = Source { today(25) }
        app.steps = Reading.Value(Steps(5_240))
        start()
        rule.onNodeWithText("5,240 / 6,000 steps", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `the day figures row shows the distance and the calories`() {
        app.sessions = Source { today(25) }
        app.distance = Reading.Value(Distance(4_100.0))
        app.energy = Reading.Value(Energy(286.4))
        start()
        rule.onNodeWithText("4.1 km", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("286 kcal", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `a refused distance leaves the calories, the minutes and the steps`() {
        app.sessions = Source { today(25) }
        app.distance = Reading.Refused
        app.energy = Reading.Value(Energy(286.4))
        app.steps = Reading.Value(Steps(5_240))
        start()
        rule.onNode(said("Well done, 25 minutes of activity")).assertExists()
        rule.onNodeWithText("5,240 / 6,000 steps", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("286 kcal", useUnmergedTree = true).assertExists()
        rule.onAllNodesWithText("—", useUnmergedTree = true).assertCountEquals(1)
    }

    @Test
    fun `figures already read stay while the next read runs, each read once`() {
        app.sessions = Source { today(25) }
        app.distance = Reading.Value(Distance(4_100.0))
        app.energy = Reading.Value(Energy(286.4))
        start()
        assertEquals(1, app.distanceReads)
        app.stepsGate = kotlinx.coroutines.CompletableDeferred()
        comeBack()
        rule.onNodeWithText("4.1 km", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("286 kcal", useUnmergedTree = true).assertExists()
        assertEquals(2, app.distanceReads)
    }

    @Test
    fun `steps already read stay on the track while the next read runs`() {
        app.sessions = Source { today(25) }
        app.steps = Reading.Value(Steps(5_240))
        start()
        app.stepsGate = kotlinx.coroutines.CompletableDeferred()
        comeBack()
        rule.onNodeWithText("5,240 / 6,000 steps", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("— / 6,000 steps", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `shows the new minutes after coming back`() {
        app.sessions = Source { today(25) }
        start()
        rule.onNode(said("Well done, 25 minutes of activity")).assertExists()
        app.sessions = Source { today(40) }
        comeBack()
        rule.onNode(said("Well done, 40 minutes of activity")).assertExists()
        rule.onNode(said("Well done, 25 minutes of activity")).assertDoesNotExist()
    }

    @Test
    fun `the slow first read does not overwrite the second`() {
        val first = CompletableDeferred<SessionRead>()
        var n = 0
        app.sessions = Source { if (n++ == 0) first.await() else today(40) }
        start()
        comeBack()
        rule.onNode(said("Well done, 40 minutes of activity")).assertExists()
        first.complete(today(25))
        rule.waitForIdle()
        rule.onNode(said("Well done, 40 minutes of activity")).assertExists()
        rule.onNode(said("Well done, 25 minutes of activity")).assertDoesNotExist()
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
        rule.onNode(said("Well done, 25 minutes of activity")).assertExists()
        app.access.next = AccessState.Missing
        comeBack()
        rule.onNodeWithText("Allow access").assertExists()
        app.access.next = AccessState.Granted
        comeBack()
        rule.onNodeWithContentDescription("Loading").assertExists()
        rule.onNode(said("Well done, 25 minutes of activity")).assertDoesNotExist()
    }

    @Test
    fun `yesterday's figures are not shown as today's after midnight`() {
        var n = 0
        val never = CompletableDeferred<SessionRead>()
        app.sessions = Source { if (n++ == 0) today(25) else never.await() }
        start()
        rule.onNode(said("Well done, 25 minutes of activity")).assertExists()
        app.clock = Clock.fixed(Instant.parse("2026-12-29T10:00:00Z"), ZoneOffset.UTC)
        comeBack()
        rule.onNodeWithContentDescription("Loading").assertExists()
        rule.onNode(said("Well done, 25 minutes of activity")).assertDoesNotExist()
    }

    @Test
    fun `the same day keeps the previous result while the new read runs`() {
        var n = 0
        val never = CompletableDeferred<SessionRead>()
        app.sessions = Source { if (n++ == 0) today(25) else never.await() }
        start()
        comeBack()
        rule.onNode(said("Well done, 25 minutes of activity")).assertExists()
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
        rule.onNodeWithContentDescription("Loading").assertExists()
        rule.onNodeWithText("Allow access").assertDoesNotExist()
    }

    @Test
    fun `leaving the resumed state cancels the read`() {
        var cancelled = false
        app.sessions = Source {
            try {
                CompletableDeferred<SessionRead>().await()
            } finally {
                cancelled = true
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
    fun `an unreadable goal shows the failed state without reading the sessions`() {
        val source = Source { today(15) }
        app.sessions = source
        app.goals.fail()
        start()
        rule.onNodeWithText("Try again").assertExists()
        assertEquals(0, source.calls)
    }

    @Test
    fun `retry reads the goal again before the sessions`() {
        val source = Source { today(15) }
        app.sessions = source
        app.goals.fail()
        start()
        // The goal flow ended after Failed: only the retry can read it again.
        val readsBefore = app.goals.reads
        app.goals.recover()
        assertEquals(0, source.calls)
        rule.onNodeWithText("Try again").performClick()
        rule.waitForIdle()
        assertTrue(app.goals.reads > readsBefore)
        assertEquals(1, source.calls)
        rule.onNode(saidExactly("5 minutes of activity to go")).assertExists()
    }

    @Test
    fun `a saved goal shows at once without a resume`() {
        app.sessions = Source { today(15) }
        start()
        rule.onNode(saidExactly("5 minutes of activity to go")).assertExists()
        runBlocking { app.goals.save(Goal(10, Goal.Default.activeDays)) }
        rule.waitForIdle()
        rule.onNode(said("Well done, 15 minutes of activity")).assertExists()
        rule.onNode(saidExactly("5 minutes of activity to go")).assertDoesNotExist()
    }

    @Test
    fun `the goal action opens the settings screen`() {
        app.sessions = Source { today(15) }
        start()
        rule.onNodeWithContentDescription("Settings").performClick()
        scenario.onActivity {
            val started = shadowOf(it).nextStartedActivity
            assertEquals(ComponentName(it, SettingsActivity::class.java), started.component)
        }
    }

    @Test
    fun `a save that only unticks Monday recomputes the streak at once`() {
        // Thursday, Friday and Monday (today) met: 3 days, until Monday becomes a rest day.
        app.sessions = Source {
            SessionRead.Read(
                listOf("2026-12-24", "2026-12-25", "2026-12-28").map {
                    Session(Instant.parse("${it}T08:00:00Z"), Duration.ofMinutes(25))
                },
            )
        }
        start()
        rule.onNodeWithContentDescription("3 days in a row, record 3 days").assertExists()
        runBlocking { app.goals.save(Goal(20, Goal.Default.activeDays - DayOfWeek.MONDAY)) }
        rule.waitForIdle()
        rule.onNodeWithContentDescription("2 days in a row, record 2 days").assertExists()
        rule.onNode(said("Well done, 25 minutes of activity")).assertExists()
    }

    @Test
    fun `a goal saved before launch shows without any save`() {
        runBlocking { app.goals.save(Goal(10, Goal.Default.activeDays)) }
        app.sessions = Source { today(15) }
        start()
        rule.onNode(said("Well done, 15 minutes of activity")).assertExists()
    }

    @Test
    fun `the week card opens the recap`() {
        app.sessions = Source { today(15) }
        start()
        rule.onNode(hasContentDescription("Your week", substring = true)).performClick()
        scenario.onActivity {
            assertEquals(ComponentName(it, RecapActivity::class.java), shadowOf(it).nextStartedActivity.component)
        }
    }

    @Test
    fun `two quick taps on the goal action start one settings screen`() {
        app.sessions = Source { today(15) }
        start()
        rule.onNodeWithContentDescription("Settings").performClick()
        rule.onNodeWithContentDescription("Settings").performClick()
        scenario.onActivity {
            val shadow = shadowOf(it)
            assertEquals(ComponentName(it, SettingsActivity::class.java), shadow.nextStartedActivity.component)
            assertNull(shadow.nextStartedActivity)
        }
    }

    @Test
    fun `the goal action works again after coming back`() {
        app.sessions = Source { today(15) }
        start()
        rule.onNodeWithContentDescription("Settings").performClick()
        scenario.onActivity { shadowOf(it).nextStartedActivity }
        comeBack()
        rule.onNodeWithContentDescription("Settings").performClick()
        scenario.onActivity {
            assertEquals(ComponentName(it, SettingsActivity::class.java), shadowOf(it).nextStartedActivity.component)
        }
    }

    @Test
    fun `a new goal shows loading, not the streak of the old goal`() {
        var n = 0
        val never = CompletableDeferred<SessionRead>()
        app.sessions = Source { if (n++ == 0) today(25) else never.await() }
        start()
        rule.onNode(said("Well done, 25 minutes of activity")).assertExists()
        runBlocking { app.goals.save(Goal(30, Goal.Default.activeDays)) }
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Loading").assertExists()
        rule.onNode(said("Well done, 25 minutes of activity")).assertDoesNotExist()
    }

    @Test
    fun `a new zone on the same date shows loading`() {
        var n = 0
        val never = CompletableDeferred<SessionRead>()
        app.sessions = Source { if (n++ == 0) today(25) else never.await() }
        start()
        rule.onNode(said("Well done, 25 minutes of activity")).assertExists()
        app.clock = Clock.fixed(Instant.parse("2026-12-28T10:00:00Z"), ZoneId.of("America/New_York"))
        comeBack()
        rule.onNodeWithContentDescription("Loading").assertExists()
        rule.onNode(said("Well done, 25 minutes of activity")).assertDoesNotExist()
    }

    @Test
    fun `try again after a failure shows loading, not the failure`() {
        var n = 0
        val never = CompletableDeferred<SessionRead>()
        app.sessions = Source { if (n++ == 0) SessionRead.NotAllowed else never.await() }
        start()
        rule.onNodeWithText("Try again").performClick()
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Loading").assertExists()
        rule.onNodeWithText("Try again").assertDoesNotExist()
    }

    @Test
    fun `unavailable access on refresh shows the access screen`() {
        app.sessions = Source { today(25) }
        app.access.next = AccessState.Unavailable
        start()
        rule.onNodeWithText("missing or needs an update", substring = true).assertExists()
    }

    private fun advanceMinutes(minutes: Long) {
        shadowOf(android.os.Looper.getMainLooper()).idleFor(Duration.ofMinutes(minutes))
        rule.waitForIdle()
    }

    @Test
    fun `the day changing while resumed shows loading and reads with the new date`() {
        var n = 0
        val seen = mutableListOf<DayRange>()
        val never = CompletableDeferred<SessionRead>()
        app.sessions = object : SessionSource {
            override suspend fun sessions(days: DayRange, zone: ZoneId): SessionRead {
                seen += days
                return if (n++ == 0) today(25) else never.await()
            }
        }
        start()
        rule.onNode(said("Well done, 25 minutes of activity")).assertExists()
        app.clock = Clock.fixed(Instant.parse("2026-12-29T10:00:00Z"), ZoneOffset.UTC)
        advanceMinutes(1)
        rule.onNodeWithContentDescription("Loading").assertExists()
        rule.onNode(said("Well done, 25 minutes of activity")).assertDoesNotExist()
        assertEquals(2, seen.size)
        assertTrue(seen[1] != seen[0])
    }

    @Test
    fun `a read started before midnight is cancelled when the day changes`() {
        var cancelled = false
        var n = 0
        app.sessions = Source {
            if (n++ == 0) {
                try {
                    CompletableDeferred<SessionRead>().await()
                } finally {
                    cancelled = true
                }
            } else {
                CompletableDeferred<SessionRead>().await()
            }
        }
        start()
        app.clock = Clock.fixed(Instant.parse("2026-12-29T10:00:00Z"), ZoneOffset.UTC)
        advanceMinutes(1)
        assertTrue(cancelled)
        assertEquals(2, n)
    }

    @Test
    fun `a new zone on the same date while resumed shows loading and reads with the zone`() {
        var n = 0
        val zones = mutableListOf<ZoneId>()
        val never = CompletableDeferred<SessionRead>()
        app.sessions = object : SessionSource {
            override suspend fun sessions(days: DayRange, zone: ZoneId): SessionRead {
                zones += zone
                return if (n++ == 0) today(25) else never.await()
            }
        }
        start()
        app.clock = Clock.fixed(Instant.parse("2026-12-28T10:00:00Z"), ZoneId.of("America/New_York"))
        advanceMinutes(1)
        rule.onNodeWithContentDescription("Loading").assertExists()
        assertEquals(ZoneId.of("America/New_York"), zones.last())
    }

    @Test
    fun `nothing changing does not read the sessions again`() {
        val source = Source { today(25) }
        app.sessions = source
        start()
        advanceMinutes(5)
        assertEquals(1, source.calls)
    }
}
