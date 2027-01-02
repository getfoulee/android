package com.eno33.foulee.ui.recap

import androidx.activity.compose.setContent
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.eno33.foulee.R
import com.eno33.foulee.WithFontScale
import com.eno33.foulee.assertNoTextCut
import com.eno33.foulee.domain.Streak
import com.eno33.foulee.ui.PrivacyActivity
import com.eno33.foulee.ui.theme.FouleeTheme
import com.eno33.foulee.usecase.AccessState
import com.eno33.foulee.usecase.RecapResult
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "fr-w412dp-h915dp-mdpi")
class RecapScreenTest {
    @get:Rule
    val rule = createAndroidComposeRule<PrivacyActivity>()

    private var closed = 0
    private var asked = 0
    private var retried = 0

    private fun show(result: RecapResult?, access: AccessState = AccessState.Granted, canOpenSettings: Boolean = true, fontScale: Float? = null) = rule.runOnUiThread {
        rule.activity.setContent {
            WithFontScale(fontScale) {
                FouleeTheme {
                    RecapScreen(
                        result, access, RecapFixtures.today, ZoneOffset.UTC,
                        onClose = { closed++ }, onRetry = { retried++ }, onAsk = { asked++ }, onOpenSettings = {}, canOpenSettings = canOpenSettings, onEarlier = {}, onLater = {}, onAskWhole = {},
                    )
                }
            }
        }
    }

    private fun text(id: Int, vararg args: Any) = rule.activity.getString(id, *args)

    @Test
    fun `a week with sessions shows the blocks of the picture`() {
        show(RecapFixtures.ready())
        for (shown in listOf(
            "Bilan", "Jours d’affilée", "12", "Record : 19 jours", "Cette semaine", "1 h d’activité", "1/2 jours tenus",
            "Tes séances", "Course", "Mardi · 08:12", "18 min", "Renfo", "Lundi · 18:20", "42 min", "Ouvrir Santé Connect",
        )) {
            rule.onNodeWithText(shown, useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun `the streak and its record are the ones of the result`() {
        show(RecapFixtures.ready(streak = Streak(current = 30, best = 30, isAtLeast = true), readableFrom = RecapFixtures.today.minusDays(30)))
        rule.onNodeWithText("30", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("Record d’au moins 30 jours", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `a week with no session says so and invents no figure`() {
        show(RecapFixtures.empty())
        for (shown in listOf("0 min d’activité", "0/2 jours tenus", "Commence tes jours d’affilée", "Pas encore d’activité cette semaine")) {
            rule.onNodeWithText(shown, useUnmergedTree = true).performScrollTo().assertExists()
        }
        rule.onNodeWithText("Tes séances", useUnmergedTree = true).assertDoesNotExist()
        rule.onNodeWithText("Record", substring = true, useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `the close button closes`() {
        show(RecapFixtures.ready())
        rule.onNodeWithContentDescription("Fermer").assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(1, closed)
    }

    @Test
    fun `the chart has one spoken summary and the bars are not read one by one`() {
        show(RecapFixtures.ready())
        val chart = rule.onAllNodes(hasContentDescription("Lundi", substring = true)).fetchSemanticsNodes().single()
        val said = chart.config[SemanticsProperties.ContentDescription].single()
        assertTrue(said, "Lundi\u00A0: 42 minutes" in said && "Mardi\u00A0: 18 minutes" in said)
    }

    @Test
    fun `headings are the title, the streak and the sessions`() {
        show(RecapFixtures.ready())
        val headings = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)).fetchSemanticsNodes()
        assertEquals(3, headings.size)
    }

    @Test
    fun `a broken streak keeps the record, shown and spoken`() {
        show(RecapFixtures.ready(streak = Streak(current = 0, best = 19, isAtLeast = false)))
        rule.onNodeWithText("19 jours", substring = true, useUnmergedTree = true).assertExists()
        rule.onNodeWithText("Commence tes jours d’affilée", useUnmergedTree = true).assertDoesNotExist()
        rule.onNodeWithContentDescription("record de 19 jours", substring = true).assertExists()
    }

    @Test
    fun `an access state other than granted replaces the page`() {
        show(RecapFixtures.ready(), access = AccessState.Failed)
        rule.onNodeWithText(text(R.string.access_failed_title)).assertExists()
        rule.onNodeWithText(text(R.string.access_retry)).performClick()
        assertEquals(1, retried)
        rule.onNodeWithText("Tes séances", useUnmergedTree = true).assertDoesNotExist()
    }

    fun `the streak card is one spoken element`() {
        show(RecapFixtures.ready())
        rule.onNodeWithContentDescription("12 jours d’affilée, record de 19 jours", substring = true).assertExists()
    }

    @Test
    fun `a row is not a button`() {
        show(RecapFixtures.ready())
        rule.onNodeWithText("Course", useUnmergedTree = true).performScrollTo().assertExists()
        assertEquals(listOf("Fermer", "Période précédente", "Période suivante", "Ouvrir Santé Connect"), buttons())
    }

    private fun buttons() = rule.onAllNodes(hasClickAction()).fetchSemanticsNodes().map { node ->
        node.config.getOrNull(SemanticsProperties.ContentDescription)?.single()
            ?: node.config.getOrNull(SemanticsProperties.Text)?.single()?.text.orEmpty()
    }

    @Test
    fun `the Health Connect link is hidden when nothing handles the settings`() {
        show(RecapFixtures.ready(), canOpenSettings = false)
        rule.onNodeWithText("Ouvrir Santé Connect").assertDoesNotExist()
    }

    @Test
    fun `a refused read shows the access screen, never zeros`() {
        show(RecapResult.NotAllowed)
        rule.onNodeWithText(text(R.string.access_missing_title)).assertExists()
        rule.onNodeWithText("0 min", substring = true).assertDoesNotExist()
        rule.onNodeWithText(text(R.string.access_allow)).performClick()
        assertEquals(1, asked)
    }

    @Test
    fun `an unavailable Health Connect shows its notice`() {
        show(RecapResult.Unavailable)
        rule.onNodeWithText(text(R.string.access_unavailable_title)).assertExists()
    }

    @Test
    fun `a failed read offers a retry`() {
        show(RecapResult.Failed)
        rule.onNodeWithText(text(R.string.home_failed_title)).assertExists()
        rule.onNodeWithText(text(R.string.access_retry)).performClick()
        assertEquals(1, retried)
    }

    @Test
    fun `Fermer stays on screen while loading, after a failed read and with an access notice`() {
        var expected = 0
        for ((result, access) in listOf(
            null to AccessState.Granted,
            RecapResult.Failed to AccessState.Granted,
            RecapResult.Failed to AccessState.Missing,
        )) {
            show(result, access)
            rule.onNodeWithContentDescription(text(R.string.recap_close)).performClick()
            expected++
            assertEquals(expected, closed)
        }
    }

    @Test
    fun `nothing is cut at the largest font scale`() {
        show(RecapFixtures.ready(), fontScale = 2f)
        rule.waitForIdle()
        rule.assertNoTextCut()
    }

    @Test
    fun `nothing is cut at the largest font scale with an empty week`() {
        show(RecapFixtures.empty(), fontScale = 2f)
        rule.waitForIdle()
        rule.assertNoTextCut()
    }
}
