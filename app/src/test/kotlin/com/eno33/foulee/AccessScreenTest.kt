package com.eno33.foulee

import androidx.activity.compose.setContent
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import android.content.Context
import android.view.WindowInsets
import android.widget.FrameLayout
import androidx.compose.ui.platform.ComposeView
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import com.eno33.foulee.ui.PrivacyActivity
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.eno33.foulee.ui.AccessScreen
import com.eno33.foulee.ui.theme.FouleeTheme
import com.eno33.foulee.usecase.AccessState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
    private fun show(state: AccessState?, canOpenSettings: Boolean = true) = rule.runOnUiThread {
        rule.activity.setContent {
            FouleeTheme {
                AccessScreen(
                    state,
                    onAsk = { calls += "ask" },
                    onOpenSettings = { calls += "settings" },
                    onRetry = { calls += "retry" },
                    canOpenSettings = canOpenSettings,
                )
            }
        }
    }

    @Test
    fun `every access state sits on the onboarding gutter`() {
        listOf(AccessState.Missing to "Allow access", AccessState.Unavailable to "Open Health Connect settings", AccessState.Failed to "Try again").forEach { (state, button) ->
            show(state)
            assertEquals(24.dp, rule.onNodeWithText(button).getBoundsInRoot().left)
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
        rule.onNodeWithText("Ouvrir les paramètres de Santé Connect").assertExists()
    }

    @Test
    @Config(qualifiers = "fr")
    fun `unavailable and failed are in French`() {
        show(AccessState.Unavailable)
        rule.onNodeWithText("Santé Connect n’est pas disponible").assertExists()
        show(AccessState.Failed)
        rule.onNodeWithText("Réessayer").assertExists()
    }

    @Test
    fun `missing content sits between the system bars`() {
        rule.runOnUiThread {
            val host = FixedInsetsHost(rule.activity)
            host.addView(
                ComposeView(rule.activity).apply {
                    setContent {
                        FouleeTheme { AccessScreen(AccessState.Missing, {}, {}, {}, canOpenSettings = true) }
                    }
                },
            )
            rule.activity.setContentView(host)
        }
        rule.waitForIdle()
        val title = rule.onNodeWithText("Allow access to your exercise sessions").fetchSemanticsNode().boundsInRoot
        val lastButton = rule.onNodeWithText("Open Health Connect settings").fetchSemanticsNode().boundsInRoot
        val rootHeight = rule.onRoot().fetchSemanticsNode().size.height
        assertTrue("title ${title.top} is under the status bar", title.top >= STATUS_BAR)
        assertTrue("button ${lastButton.bottom} is under the navigation bar", lastButton.bottom <= rootHeight - NAVIGATION_BAR)
    }

    /** Robolectric resets the insets on every layout pass: this host always hands the same bars to its children. */
    private class FixedInsetsHost(context: Context) : FrameLayout(context) {
        override fun dispatchApplyWindowInsets(insets: WindowInsets): WindowInsets {
            val bars = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, STATUS_BAR, 0, 0))
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, NAVIGATION_BAR))
                .setVisible(WindowInsetsCompat.Type.statusBars(), true)
                .setVisible(WindowInsetsCompat.Type.navigationBars(), true)
                .build()
            return super.dispatchApplyWindowInsets(checkNotNull(bars.toWindowInsets()))
        }
    }

    private companion object {
        const val STATUS_BAR = 100
        const val NAVIGATION_BAR = 150
    }
}
