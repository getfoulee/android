package com.eno33.foulee

import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.eno33.foulee.domain.AppVersion
import com.eno33.foulee.domain.Release
import com.eno33.foulee.ui.whatsnew.Note
import com.eno33.foulee.usecase.AccessState
import androidx.activity.ComponentDialog
import org.robolectric.shadows.ShadowDialog
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en", application = TestApplication::class)
class MainActivityWhatsNewTest {
    private val app get() = ApplicationProvider.getApplicationContext<TestApplication>()

    private var scenario: ActivityScenario<MainActivity>? = null

    @After
    fun closeScenario() {
        scenario?.close()
    }

    @get:Rule
    val rule = createEmptyComposeRule()

    private fun launchWith(release: Release<Note>?, access: AccessState = AccessState.Granted) {
        app.releases = listOfNotNull(release)
        app.version = AppVersion("1.76")
        app.access.next = access
        scenario = ActivityScenario.launch(MainActivity::class.java)
        rule.waitForIdle()
    }

    @Test
    fun showsOnTheHomeAndSavesLastSeenAtOnce() {
        launchWith(sampleRelease)
        rule.onNodeWithText("VERSION 1.76").assertIsDisplayed()
        assertEquals(AppVersion("1.76"), app.preferences.current.whatsNewLastSeen)
    }

    @Test
    fun closingKeepsTheHomeAndItDoesNotComeBack() {
        launchWith(sampleRelease)
        rule.onNodeWithContentDescription("Close").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("VERSION 1.76").assertDoesNotExist()
        val second = ActivityScenario.launch(MainActivity::class.java)
        rule.waitForIdle()
        rule.onNodeWithText("VERSION 1.76").assertDoesNotExist()
        second.close()
    }

    @Test
    fun backClosesTheSheet() {
        launchWith(sampleRelease)
        // The sheet is a dialog with its own back dispatcher, not the activity's.
        rule.runOnUiThread { (ShadowDialog.getLatestDialog() as ComponentDialog).onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        // The sheet slides out first, then leaves the composition.
        rule.waitUntil(5_000) { rule.onAllNodesWithText("VERSION 1.76").fetchSemanticsNodes().isEmpty() }
    }

    @Test
    fun theOpenSheetSurvivesARecreation() {
        launchWith(sampleRelease)
        scenario?.recreate()
        rule.waitForIdle()
        rule.onNodeWithText("VERSION 1.76").assertIsDisplayed()
    }
    @Test
    fun waitsForTheHomeWhenAccessIsMissing() {
        launchWith(sampleRelease, AccessState.Missing)
        rule.onNodeWithText("VERSION 1.76").assertDoesNotExist()
        assertEquals(null, app.preferences.current.whatsNewLastSeen)
    }

    @Test
    fun emptyNotesShowNothing() {
        launchWith(Release(AppVersion("1.76"), emptyList()))
        rule.onNodeWithText("VERSION 1.76").assertDoesNotExist()
    }
}
