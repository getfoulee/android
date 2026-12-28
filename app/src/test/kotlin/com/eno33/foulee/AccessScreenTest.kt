package com.eno33.foulee

import androidx.activity.compose.setContent
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.eno33.foulee.ui.PrivacyActivity
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.eno33.foulee.ui.AccessScreen
import com.eno33.foulee.ui.FouleeTheme
import com.eno33.foulee.usecase.AccessState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en")
class AccessScreenTest {
    @get:Rule
    val rule = createAndroidComposeRule<PrivacyActivity>()

    private val calls = mutableListOf<String>()

    // Any host activity does: the screen replaces its content.
    private fun show(state: AccessState?) = rule.runOnUiThread {
        rule.activity.setContent {
            FouleeTheme {
                AccessScreen(
                    state,
                    onAsk = { calls += "ask" },
                    onOpenSettings = { calls += "settings" },
                    onRetry = { calls += "retry" },
                )
            }
        }
    }

    @Test
    fun `missing says what is read and why and fires both buttons`() {
        show(AccessState.Missing)
        rule.onNodeWithText("Foulée reads your exercise sessions", substring = true).assertExists()
        rule.onNodeWithText("minutes you moved today", substring = true).assertExists()
        rule.onNodeWithText("Allow access").performClick()
        rule.onNodeWithText("Open Health Connect settings").performClick()
        assertEquals(listOf("ask", "settings"), calls)
    }

    @Test
    fun `unavailable says Health Connect is missing and offers settings only`() {
        show(AccessState.Unavailable)
        rule.onNodeWithText("missing or needs an update", substring = true).assertExists()
        rule.onNodeWithText("Allow access").assertDoesNotExist()
        rule.onNodeWithText("Open Health Connect settings").performClick()
        assertEquals(listOf("settings"), calls)
    }

    @Test
    fun `failed offers a retry`() {
        show(AccessState.Failed)
        rule.onNodeWithText("Reading failed").assertExists()
        rule.onNodeWithText("Try again").performClick()
        assertEquals(listOf("retry"), calls)
    }

    @Test
    fun `granted shows the placeholder content`() {
        show(AccessState.Granted)
        rule.onNodeWithText("Foulée").assertExists()
        rule.onNodeWithText("Allow access").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "fr")
    fun `missing is in French`() {
        show(AccessState.Missing)
        rule.onNodeWithText("Autoriser l’accès").assertExists()
        rule.onNodeWithText("Ouvrir les paramètres de Health Connect").assertExists()
    }

    @Test
    @Config(qualifiers = "fr")
    fun `unavailable and failed are in French`() {
        show(AccessState.Unavailable)
        rule.onNodeWithText("Health Connect n’est pas disponible").assertExists()
    }
}
