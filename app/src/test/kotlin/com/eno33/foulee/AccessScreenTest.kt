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
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performClick
import com.eno33.foulee.ui.AccessScreen
import com.eno33.foulee.ui.theme.FouleeSpace
import com.eno33.foulee.ui.theme.FouleeTheme
import com.eno33.foulee.usecase.AccessState
import androidx.compose.ui.test.assertHeightIsAtLeast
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
    private fun show(state: AccessState, canOpenSettings: Boolean = true, fontScale: Float? = null) = rule.runOnUiThread {
        rule.activity.setContent {
            WithFontScale(fontScale) {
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
    }

    @Test
    fun `every access state sits on the onboarding gutter`() {
        listOf(AccessState.Missing to "Allow access", AccessState.Unavailable to "Open Health Connect settings", AccessState.Failed to "Try again").forEach { (state, button) ->
            show(state)
            assertEquals(24.dp, rule.onNodeWithText(button).getBoundsInRoot().left)
        }
    }

    @Test
    fun `missing says what is read and fires both buttons`() {
        show(AccessState.Missing)
        rule.onNodeWithText("start, end and pauses", substring = true).assertExists()
        rule.onNodeWithText("Allow access").performClick()
        rule.onNodeWithText("Open Health Connect").performClick()
        assertEquals(listOf("ask", "settings"), calls)
    }

    @Test
    fun `unavailable without a settings screen reserves no gap below the scroll`() {
        show(AccessState.Unavailable, canOpenSettings = false)
        val root = rule.onRoot().getBoundsInRoot()
        val viewport = rule.scrollViewport().getBoundsInRoot()
        assertEquals(FouleeSpace().onboardingBottom, root.bottom - viewport.bottom)
    }

    @Test
    fun `missing without a settings screen has no second pill`() {
        show(AccessState.Missing, canOpenSettings = false)
        rule.onNodeWithText("Allow access").assertExists()
        rule.onNodeWithText("Open Health Connect").assertDoesNotExist()
    }

    @Test
    fun `the title is a heading and a row reads as one element, title then detail`() {
        show(AccessState.Missing)
        rule.onNode(isHeading()).assertTextContains("Let’s connect", substring = true)
        rule.onNode(hasText("Exercise sessions") and hasText("start, end and pauses", substring = true)).assertExists()
        rule.onNode(hasText("Your health data stays here") and hasText("Nothing leaves your phone", substring = true)).assertExists()
    }

    @Test
    fun `missing shows three rows in order, the steps row reads as one element`() {
        show(AccessState.Missing)
        rule.onNode(hasText("Steps") and hasText("If you decline, your streak still works", substring = true)).assertExists()
        val top = { text: String -> rule.onNodeWithText(text).fetchSemanticsNode().positionInRoot.y }
        val tops = listOf("Exercise sessions", "Steps", "Your health data stays here").map(top)
        assertEquals(tops.toString(), tops.sorted().distinct(), tops)
    }

    private fun shownTexts(): List<String> =
        rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true)
            .fetchSemanticsNodes().flatMap { it.config[SemanticsProperties.Text] }.map { it.text }

    @Test
    fun `the screen names nothing it does not read`() {
        val forbidden = Regex("route|weather|forecast|maps?", RegexOption.IGNORE_CASE)
        for (state in listOf(AccessState.Missing, AccessState.Unavailable, AccessState.Failed)) {
            show(state)
            shownTexts().forEach { assertTrue("$state says \"$it\"", !forbidden.containsMatchIn(it)) }
        }
    }

    @Test
    @Config(qualifiers = "fr")
    fun `the French screen names nothing it does not read`() {
        show(AccessState.Missing)
        val forbidden = Regex("parcours|météo|cartes?\\b", RegexOption.IGNORE_CASE)
        val texts = shownTexts()
        texts.forEach { assertTrue("says \"$it\"", !forbidden.containsMatchIn(it)) }
        assertTrue(texts.any { it == "Pas" })
        assertTrue(texts.any { it.startsWith("Connectons") })
    }

    @Test
    @Config(qualifiers = "en-h915dp")
    fun `the pills sit at the bottom edge when the content fits`() {
        show(AccessState.Missing)
        val rootHeight = rule.onRoot().getBoundsInRoot().bottom
        assertEquals(rootHeight - 32.dp, rule.onNodeWithText("Open Health Connect").getBoundsInRoot().bottom)
    }

    @Test
    fun `at font scale 2 both pills can be reached`() {
        show(AccessState.Missing, fontScale = 2f)
        rule.onNodeWithText("Open Health Connect").assertIsDisplayed()
        rule.onNodeWithText("Allow access").assertIsDisplayed()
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
    fun `granted draws nothing to ask`() {
        show(AccessState.Granted)
        rule.onNodeWithText("Allow access").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "fr")
    fun `missing is in French`() {
        show(AccessState.Missing)
        rule.onNodeWithText("Autoriser l’accès").assertExists()
        rule.onNodeWithText("Ouvrir Santé Connect").assertExists()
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
    @Config(qualifiers = "en-h915dp")
    fun `missing content sits between the system bars`() = assertBetweenTheBars(titleInView = true)

    @Test
    @Config(qualifiers = "en-w412dp-h500dp")
    fun `missing content sits between the system bars in a short window`() = assertBetweenTheBars(titleInView = false)

    private fun assertBetweenTheBars(titleInView: Boolean) {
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
        // The title can be scrolled out of a short window: the scrolling viewport is what must clear the status bar.
        val viewport = rule.scrollViewport().fetchSemanticsNode().boundsInRoot
        val lastButton = rule.onNodeWithText("Open Health Connect").fetchSemanticsNode().boundsInRoot
        val rootHeight = rule.onRoot().fetchSemanticsNode().size.height
        if (titleInView) {
            val title = rule.onNodeWithText("Let’s connect", substring = true).fetchSemanticsNode().boundsInRoot
            assertTrue("title ${title.top} is under the status bar", title.top >= STATUS_BAR)
        }
        assertTrue("viewport ${viewport.top} is under the status bar", viewport.top >= STATUS_BAR)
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

    @Test
    @Config(qualifiers = "en-w412dp-h600dp")
    fun `the last card ends at least the onboarding gap above the pill`() {
        show(AccessState.Missing)
        val scrolling = rule.scrollViewport()
        assertTrue("content must overflow for this guard to mean anything", scrolling.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].maxValue() > 0f)
        val card = rule.onNode(hasText("Your health data stays here") and hasText("Nothing leaves your phone", substring = true))
        // Scroll to the very end: performScrollTo only brings the card to the viewport edge.
        scrolling.performSemanticsAction(SemanticsActions.ScrollBy) { check(it(0f, 100_000f)) }
        rule.waitForIdle()
        val gap = rule.onNodeWithText("Allow access").getBoundsInRoot().top - card.getBoundsInRoot().bottom
        assertTrue("gap $gap", gap >= 28.dp)
    }

    @Test
    @Config(qualifiers = "en-w412dp-h500dp")
    fun `at font scale 2 in a short window the scrolling viewport keeps a line of body text`() {
        show(AccessState.Missing, fontScale = 2f)
        // One body line: 22 sp at font scale 2.
        rule.scrollViewport().assertHeightIsAtLeast(44.dp)
    }

    @Test
    @Config(qualifiers = "en-w412dp-h600dp")
    fun `at font scale 2 in a short window the pills are in view without scrolling`() {
        listOf(
            Triple(AccessState.Missing, "Your health data stays here", listOf("Allow access", "Open Health Connect")),
            Triple(AccessState.Unavailable, "Health Connect is missing or needs an update. Update or install it, then come back.", listOf("Open Health Connect settings")),
            Triple(AccessState.Failed, "Foulée could not check its access to Health Connect. Try again.", listOf("Try again")),
        ).forEach { (state, last, pills) ->
            show(state, fontScale = 2f)
            // The content above the pills scrolls: its last line is reached by scrolling, the pills stay in view.
            rule.onNodeWithText(last).performScrollTo().assertIsDisplayed()
            val root = rule.onRoot().getBoundsInRoot()
            pills.forEach {
                val pill = rule.onNodeWithText(it).getBoundsInRoot()
                assertTrue("$state $it $pill root $root", pill.bottom <= root.bottom && pill.bottom - pill.top >= 48.dp)
            }
        }
    }

    @Test
    @Config(qualifiers = "en-w412dp-h500dp")
    fun `at font scale 2 the onboarding gap stays above the pill when scrolled to the middle`() {
        show(AccessState.Missing, fontScale = 2f)
        rule.scrollViewportToMiddle()
        val gap = rule.onNodeWithText("Allow access").getBoundsInRoot().top - rule.scrollViewport().getBoundsInRoot().bottom
        assertEquals(28.dp, gap)
    }

    @Test
    @Config(qualifiers = "en-w412dp-h300dp")
    fun `at font scale 2 the gap stays above the pill for unavailable with a settings screen`() {
        show(AccessState.Unavailable, fontScale = 2f)
        rule.scrollViewportToMiddle()
        val gap = rule.onNodeWithText("Open Health Connect settings").getBoundsInRoot().top - rule.scrollViewport().getBoundsInRoot().bottom
        assertEquals(28.dp, gap)
    }

    @Test
    @Config(qualifiers = "en-w412dp-h300dp")
    fun `at font scale 2 the gap stays above the pill for failed`() {
        show(AccessState.Failed, fontScale = 2f)
        rule.scrollViewportToMiddle()
        val gap = rule.onNodeWithText("Try again").getBoundsInRoot().top - rule.scrollViewport().getBoundsInRoot().bottom
        assertEquals(28.dp, gap)
    }
}
