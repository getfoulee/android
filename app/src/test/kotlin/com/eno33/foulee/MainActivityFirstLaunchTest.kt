package com.eno33.foulee

import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.eno33.foulee.domain.FavoriteSports
import com.eno33.foulee.domain.Sport
import com.eno33.foulee.usecase.AccessState
import com.eno33.foulee.usecase.FirstLaunchStep
import com.eno33.foulee.usecase.Preferences
import com.eno33.foulee.usecase.ResetFoulee
import com.eno33.foulee.usecase.ResetResult
import com.eno33.foulee.usecase.Theme
import java.time.Duration
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import org.robolectric.shadows.ShadowSystemClock

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en", application = TestApplication::class)
class MainActivityFirstLaunchTest {
    private val app get() = ApplicationProvider.getApplicationContext<TestApplication>()
    private var scenario: ActivityScenario<MainActivity>? = null

    @get:Rule
    val rule = createEmptyComposeRule()

    @After
    fun closeScenario() {
        scenario?.close()
    }

    private fun launch(step: FirstLaunchStep = FirstLaunchStep.Welcome, done: Boolean = false, access: AccessState = AccessState.Missing) {
        app.preferences.seed(Preferences(FavoriteSports.Default, Theme.System, step, done, null))
        app.access.next = access
        scenario = ActivityScenario.launch(MainActivity::class.java)
        rule.waitForIdle()
    }

    private fun tap(text: String) {
        // Past the 400 ms minimum between two steps.
        ShadowSystemClock.advanceBy(Duration.ofMillis(500))
        rule.onNodeWithText(text).performSemanticsAction(SemanticsActions.OnClick)
        ShadowLooper.idleMainLooper()
        rule.waitForIdle()
    }

    private fun back() {
        scenario?.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    @Test
    fun freshInstallWalksToTheAccessScreen() {
        launch()
        rule.onNodeWithText("Get started").assertExists()
        tap("Get started")
        rule.onNodeWithText("What are\nyour sports?").assertExists()
        tap("Continue")
        rule.onNodeWithText("The days you want to move, and how much.").assertExists()
        tap("Continue")
        assertTrue(app.preferences.current.firstLaunchDone)
        assertEquals(app.version, app.preferences.current.whatsNewLastSeen)
        rule.onNodeWithText("Allow access").assertExists()
    }

    @Test
    fun aResetShowsTheWelcomeAgain() {
        launch(done = true)
        rule.onNodeWithText("Get started").assertDoesNotExist()
        val reset = ResetFoulee(app.ports.preferences, app.ports.goals, app.ports.asked, app.ports.theme)
        assertEquals(ResetResult.Done, kotlinx.coroutines.runBlocking { reset.reset() })
        ShadowLooper.idleMainLooper()
        rule.waitForIdle()
        rule.onNodeWithText("Get started").assertExists()
    }

    @Test
    fun aResetMakesNoHealthConnectCallWhileTheWelcomeShows() {
        launch(done = true)
        val before = app.access.stateCalls
        val reset = ResetFoulee(app.ports.preferences, app.ports.goals, app.ports.asked, app.ports.theme)
        kotlinx.coroutines.runBlocking { reset.reset() }
        ShadowLooper.idleMainLooper()
        rule.waitForIdle()
        rule.onNodeWithText("Get started").assertExists()
        scenario?.moveToState(androidx.lifecycle.Lifecycle.State.STARTED)
        scenario?.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED)
        rule.waitForIdle()
        assertEquals(before, app.access.stateCalls)
    }

    @Test
    fun doneGoesStraightToTheGate() {
        launch(done = true)
        rule.onNodeWithText("Allow access").assertExists()
        rule.onNodeWithText("Get started").assertDoesNotExist()
    }

    @Test
    fun failedReadGoesToTheGate() {
        app.preferences.failReads()
        launch()
        rule.onNodeWithText("Allow access").assertExists()
    }

    @Test
    fun backGoesToThePreviousStepAndSavesIt() {
        launch(step = FirstLaunchStep.Goal)
        back()
        assertEquals(FirstLaunchStep.Sports, app.preferences.current.firstLaunchStep)
        rule.onNodeWithText("What are\nyour sports?").assertExists()
        back()
        assertEquals(FirstLaunchStep.Welcome, app.preferences.current.firstLaunchStep)
        rule.onNodeWithText("Get started").assertExists()
    }

    @Test
    fun recreationKeepsTheStep() {
        launch(step = FirstLaunchStep.Goal)
        scenario?.recreate()
        rule.waitForIdle()
        rule.onNodeWithText("The days you want to move, and how much.").assertExists()
    }

    @Test
    fun aSecondTapWithin400MsPassesOneStep() {
        launch(step = FirstLaunchStep.Sports)
        ShadowSystemClock.advanceBy(Duration.ofMillis(500))
        rule.onNodeWithText("Continue").performSemanticsAction(SemanticsActions.OnClick)
        rule.onNodeWithText("Continue").performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
        assertEquals(FirstLaunchStep.Goal, app.preferences.current.firstLaunchStep)
        assertEquals(false, app.preferences.current.firstLaunchDone)
    }

    @Test
    fun tickingSportsInARowKeepsEveryOne() {
        launch(step = FirstLaunchStep.Sports)
        rule.onNodeWithText("Run").performSemanticsAction(SemanticsActions.OnClick)
        rule.onNodeWithText("Trail").performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
        assertEquals(setOf(Sport.Walking, Sport.Running, Sport.TrailRunning), app.preferences.current.favorites.sports)
    }

    @Test
    fun backOnTheWelcomeLeavesTheAppAndWritesNothing() {
        launch()
        back()
        var finishing = false
        scenario?.onActivity { finishing = it.isFinishing }
        assertTrue(finishing)
        assertEquals(FirstLaunchStep.Welcome, app.preferences.current.firstLaunchStep)
        assertEquals(0, app.preferences.saveCount)
    }
}
