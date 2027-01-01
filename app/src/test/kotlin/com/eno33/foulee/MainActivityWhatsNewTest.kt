package com.eno33.foulee

import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.eno33.foulee.domain.AppVersion
import com.eno33.foulee.domain.Release
import com.eno33.foulee.ui.whatsnew.Note
import com.eno33.foulee.usecase.AccessState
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

    @get:Rule
    val rule = createEmptyComposeRule()

    private fun launchWith(release: Release<Note>?, access: AccessState = AccessState.Granted) {
        app.releases = listOfNotNull(release)
        app.version = AppVersion("1.76")
        app.access.next = access
        ActivityScenario.launch(MainActivity::class.java)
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
