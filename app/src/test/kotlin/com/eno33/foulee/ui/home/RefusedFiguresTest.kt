package com.eno33.foulee.ui.home

import androidx.activity.compose.setContent
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.eno33.foulee.R
import com.eno33.foulee.domain.Distance
import com.eno33.foulee.domain.Energy
import com.eno33.foulee.domain.Goal
import com.eno33.foulee.domain.Steps
import com.eno33.foulee.domain.distanceText
import com.eno33.foulee.domain.Streak
import com.eno33.foulee.domain.WeekStrip
import com.eno33.foulee.ui.HomeScreen
import com.eno33.foulee.ui.PrivacyActivity
import com.eno33.foulee.ui.theme.FouleeTheme
import com.eno33.foulee.usecase.DayFigures
import com.eno33.foulee.usecase.Reading
import com.eno33.foulee.usecase.TodayResult
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** One "open settings" action under the day figures when a type is refused, and nothing otherwise (issue 291). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en")
class RefusedFiguresTest {
    @get:Rule
    val rule = createAndroidComposeRule<PrivacyActivity>()

    private val today = LocalDate.of(2026, 12, 29)
    private val goal = Goal(20, setOf(java.time.DayOfWeek.TUESDAY))
    private val week = WeekStrip.of(emptyMap(), goal, today)
    private val calls = mutableListOf<String>()
    private val why = "Foulée cannot read some of today's figures. Allow them in Health Connect to see them."
    private val settings = "Open Health Connect settings"

    private fun figures(
        steps: Reading<Steps> = Reading.Value(Steps(4_000)),
        distance: Reading<Distance> = Reading.Value(Distance(4_100.0)),
        energy: Reading<Energy> = Reading.Value(Energy(286.4)),
    ) = DayFigures(steps, distance, energy)

    private val ready = TodayResult.Ready(12, goal, Streak(4, 9, false), null, false, week = week, lastOuting = null)
    private val nothing = TodayResult.NothingRecorded(goal, today, canAskWhole = false, week = week)

    private fun show(result: TodayResult, figures: DayFigures?, canOpenSettings: Boolean = true) = rule.runOnUiThread {
        rule.activity.setContent {
            FouleeTheme {
                HomeScreen(
                    result, today, ZoneOffset.UTC,
                    onRetry = {}, onAsk = {}, onAskWhole = { calls += "whole" },
                    onOpenSettings = { calls += "settings" }, onOpenAppSettings = {}, onOpenRecap = {},
                    canOpenSettings = canOpenSettings, figures = figures,
                )
            }
        }
    }

    private fun assertOneAction() {
        rule.onNodeWithText(why).assertExists()
        rule.onAllNodesWithText(settings).assertCountEquals(1)
    }

    private fun assertAbsent() {
        rule.onNodeWithText(why).assertDoesNotExist()
        rule.onNodeWithText(settings).assertDoesNotExist()
    }

    @Test
    fun `a refused distance shows the reason and one button that opens the settings`() {
        show(ready, figures(distance = Reading.Refused))
        assertOneAction()
        rule.onNodeWithText(settings).performScrollTo().performClick()
        assertEquals(listOf("settings"), calls)
    }

    @Test
    fun `a refused type alone or all three still show exactly one button`() {
        show(ready, figures(steps = Reading.Refused))
        assertOneAction()
        show(ready, figures(energy = Reading.Refused))
        assertOneAction()
        show(ready, figures(Reading.Refused, Reading.Refused, Reading.Refused))
        assertOneAction()
    }

    @Test
    fun `nothing recorded shows it too`() {
        show(nothing, figures(distance = Reading.Refused))
        assertOneAction()
    }

    @Test
    fun `values and no data show nothing`() {
        show(ready, figures(steps = Reading.NoData, energy = Reading.NoData))
        assertAbsent()
    }

    @Test
    fun `still reading, failed or unavailable show nothing`() {
        show(ready, null)
        assertAbsent()
        show(ready, figures(Reading.Failed, Reading.Unavailable, Reading.Failed))
        assertAbsent()
    }

    @Test
    fun `without a handler for the settings only the reason shows`() {
        show(ready, figures(distance = Reading.Refused), canOpenSettings = false)
        rule.onNodeWithText(why).assertExists()
        rule.onNodeWithText(settings).assertDoesNotExist()
    }

    @Test
    fun `the block comes before the whole history prompt`() {
        val asking = TodayResult.Ready(12, goal, Streak(30, 30, true), today.minusDays(29), true, week = week, lastOuting = null)
        show(asking, figures(distance = Reading.Refused))
        val refused = rule.onNodeWithText(why).getBoundsInRoot()
        val whole = rule.onNodeWithText("Read the full history").getBoundsInRoot()
        assertTrue(refused.bottom <= whole.top)
    }

    @Test
    fun `the reason exists in French`() {
        val fr = "Foulée ne peut pas lire certains chiffres du jour. Autorise-les dans Santé Connect pour les voir."
        val res = rule.activity.resources
        val id = R.string.home_refused_why
        assertEquals(why, res.getString(id))
        val config = android.content.res.Configuration(res.configuration).apply { setLocale(java.util.Locale.FRENCH) }
        assertEquals(fr, rule.activity.createConfigurationContext(config).getString(id))
    }

    private fun shownTexts(): Set<String> = rule
        .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true)
        .fetchSemanticsNodes()
        .flatMap { node -> node.config[SemanticsProperties.Text].map { it.text } }
        .toSet()

    @Test
    fun `a refused distance changes nothing else on the page`() {
        show(ready, figures())
        val before = shownTexts()
        show(ready, figures(distance = Reading.Refused))
        val after = shownTexts()
        val dash = rule.activity.getString(R.string.home_figure_unknown)
        assertEquals(setOf(distanceText(Distance(4_100.0), java.util.Locale.ENGLISH)), before - after)
        assertEquals(setOf(dash, why, settings), after - before)
        assertTrue(shownTexts().any { it.contains("286") })
    }
}
