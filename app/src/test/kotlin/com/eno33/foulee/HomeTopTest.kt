package com.eno33.foulee

import androidx.activity.compose.setContent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.eno33.foulee.domain.Goal
import com.eno33.foulee.domain.Steps
import com.eno33.foulee.domain.Streak
import com.eno33.foulee.usecase.DayFigures
import com.eno33.foulee.usecase.Reading
import com.eno33.foulee.domain.WeekStrip
import com.eno33.foulee.ui.HomeScreen
import com.eno33.foulee.ui.PrivacyActivity
import com.eno33.foulee.ui.theme.FouleeTheme
import com.eno33.foulee.usecase.TodayResult
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "fr")
class HomeTopTest {
    @get:Rule
    val rule = createAndroidComposeRule<PrivacyActivity>()

    private val tuesday = LocalDate.of(2026, 12, 29)
    private val weekdays = setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)
    private val goal = Goal(30, weekdays)
    private val week = WeekStrip.of(emptyMap(), goal, tuesday)
    private val calls = mutableListOf<String>()

    private fun show(result: TodayResult, today: LocalDate = tuesday, steps: Reading<Steps>? = null) = rule.runOnUiThread {
        rule.activity.setContent {
            FouleeTheme {
                HomeScreen(
                    result, today, ZoneOffset.UTC, onRetry = {}, onAsk = {}, onAskWhole = {}, onOpenSettings = {}, onOpenRecap = {},
                    onOpenAppSettings = { calls += "goal" }, canOpenSettings = true, figures = steps?.let { DayFigures(it, Reading.NoData, Reading.NoData) },
                )
            }
        }
    }

    private fun ready(minutes: Int, streak: Streak, readableFrom: LocalDate? = null, goal: Goal = this.goal) =
        TodayResult.Ready(minutes, goal, streak, readableFrom, canAskWhole = false, week = week, lastOuting = null)

    private fun text(s: String) = rule.onNodeWithText(s, useUnmergedTree = true)

    @Test
    fun `goal not reached`() {
        show(ready(18, Streak(12, 12, false)))
        listOf("Foulée", "Mardi 29 décembre", "Aujourd’hui", "12 j", "Encore 12 min", "pour atteindre ton objectif", "18 / 30 min")
            .forEach { text(it).assertExists() }
    }

    @Test
    fun `goal reached`() {
        show(ready(34, Streak(30, 30, true), readableFrom = tuesday.minusDays(29)))
        listOf("Objectif atteint", "Bravo, 34 min d’activité", "30+ j", "34 / 30 min").forEach { text(it).assertExists() }
    }

    @Test
    fun `a rest day says so`() {
        show(ready(0, Streak(3, 3, false)), today = LocalDate.of(2026, 12, 27))
        text("Jour de repos").assertExists()
        text("Pas de séance prévue aujourd’hui — profite de ta pause.").assertExists()
    }

    @Test
    fun `a rest day with minutes says well done`() {
        show(ready(10, Streak(3, 3, false)), today = LocalDate.of(2026, 12, 27))
        text("Pas de séance prévue, et tu bouges quand même\u00A0: bravo.").assertExists()
    }

    @Test
    fun `no badge at zero`() {
        show(ready(5, Streak(0, 4, false), readableFrom = tuesday.minusDays(20)))
        text("0 j").assertDoesNotExist()
    }

    @Test
    fun `the count starts today has no badge`() {
        show(ready(5, Streak(0, 0, false), readableFrom = tuesday))
        text("0 j").assertDoesNotExist()
    }

    @Test
    fun `nothing recorded shows the whole goal left and no badge`() {
        show(TodayResult.NothingRecorded(goal, tuesday, canAskWhole = false, week = week))
        text("Encore 30 min").assertExists()
        text("0 / 30 min").assertExists()
        rule.onNodeWithContentDescription("Réglages").assertExists()
    }

    @Test
    fun `the round button opens the goal and is a button`() {
        show(ready(18, Streak(12, 12, false)))
        rule.onNodeWithContentDescription("Réglages").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(listOf("goal"), calls)
    }

    @Test
    @Config(qualifiers = "en")
    fun `english`() {
        show(ready(18, Streak(12, 12, false)))
        listOf("Tuesday, December 29", "Today", "12 days", "12 min to go", "to reach your goal", "18 / 30 min").forEach { text(it).assertExists() }
    }

    @Test
    fun `the date heading is read before the brand name and the settings button`() {
        show(ready(18, Streak(12, 12, false)))
        val group = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.IsTraversalGroup)).fetchSemanticsNodes().single { it.config[SemanticsProperties.IsTraversalGroup] && it.children.any { c -> c.config.contains(SemanticsProperties.Heading) } }
        fun index(n: androidx.compose.ui.semantics.SemanticsNode) = n.config.getOrElse(SemanticsProperties.TraversalIndex) { 0f }
        val heading = group.children.first { it.config.contains(SemanticsProperties.Heading) && "Aujourd’hui, mardi 29 décembre" in it.config.getOrElse(SemanticsProperties.ContentDescription) { emptyList() } }
        val others = group.children.filter { it.id != heading.id }
        assertTrue(others.isNotEmpty())
        others.forEach { assertTrue("${it.config} must come after the heading", index(heading) < index(it)) }
    }

    private fun assertHeroSpeaks(spoken: String) =
        rule.onNode(isHeading() and hasContentDescription(spoken), useUnmergedTree = true).assertExists()

    @Test
    fun `minutes left are the whole spoken hero`() {
        show(ready(18, Streak(12, 12, false)))
        assertHeroSpeaks("Encore 12 minutes d’activité")
    }

    @Test
    fun `the reached hero speaks title then the words`() {
        show(ready(34, Streak(30, 30, true), readableFrom = tuesday.minusDays(29)))
        assertHeroSpeaks("Objectif atteint, Bravo, 34 minutes d’activité")
    }

    @Test
    fun `one minute and an hour five are in the singular`() {
        show(ready(29, Streak(12, 12, false)))
        assertHeroSpeaks("Encore 1 minute d’activité")
        show(ready(65, Streak(12, 12, false)))
        assertHeroSpeaks("Objectif atteint, Bravo, 1 heure et 5 minutes d’activité")
    }

    @Test
    fun `the rest hero speaks title then subtitle`() {
        show(ready(0, Streak(3, 3, false)), today = LocalDate.of(2026, 12, 27))
        assertHeroSpeaks("Jour de repos, Pas de séance prévue aujourd’hui — profite de ta pause.")
    }

    @Test
    fun `the heading says the date after the title, in lower case`() {
        show(ready(5, Streak(0, 0, false), readableFrom = tuesday))
        rule.onNode(isHeading() and hasContentDescription("Aujourd’hui, mardi 29 décembre"), useUnmergedTree = true).assertExists()
    }

    private val stepsGoal = Goal(30, weekdays, Steps(8_000))
    private val unknown = "— / 8 000 pas"

    private fun assertStepsTrack(label: String, spoken: String) {
        text(label).assertExists()
        rule.onNode(hasContentDescription("Pas") and hasStateDescription(spoken), useUnmergedTree = true).assertExists()
    }

    @Test
    fun `the steps track sits under the minutes track`() {
        show(ready(18, Streak(12, 12, false), goal = stepsGoal), steps = Reading.Value(Steps(5_240)))
        text("18 / 30 min").assertExists()
        assertStepsTrack("5 240 / 8 000 pas", "5 240 sur 8 000")
    }

    @Test
    fun `a first day shows the steps track`() {
        show(TodayResult.NothingRecorded(stepsGoal, tuesday, canAskWhole = false, week = week), steps = Reading.Value(Steps(1_200)))
        assertStepsTrack("1 200 / 8 000 pas", "1 200 sur 8 000")
    }

    @Test
    fun `no data reads zero steps`() {
        show(ready(18, Streak(12, 12, false), goal = stepsGoal), steps = Reading.NoData)
        assertStepsTrack("0 / 8 000 pas", "0 sur 8 000")
    }

    @Test
    fun `a refused, unavailable, failed or unanswered read is unknown and leaves the rest unchanged`() {
        listOf(Reading.Refused, Reading.Unavailable, Reading.Failed, null).forEach { steps ->
            show(ready(18, Streak(12, 12, false), goal = stepsGoal), steps = steps)
            assertStepsTrack(unknown, "indisponible")
            listOf("12 j", "Encore 12 min", "18 / 30 min").forEach { text(it).assertExists() }
        }
    }

    @Test
    fun `a rest day with the steps goal reached says well done`() {
        show(ready(0, Streak(3, 3, false), goal = stepsGoal), today = LocalDate.of(2026, 12, 27), steps = Reading.Value(Steps(8_000)))
        text("Pas de séance prévue, et tu bouges quand même : bravo.").assertExists()
    }

    @Test
    fun `a rest day with unknown steps says the plain line`() {
        show(ready(0, Streak(3, 3, false), goal = stepsGoal), today = LocalDate.of(2026, 12, 27), steps = Reading.Refused)
        text("Pas de séance prévue aujourd’hui — profite de ta pause.").assertExists()
    }

    @Test
    fun `the steps track follows the resources language, not the first device locale`() {
        val devices = android.os.LocaleList(java.util.Locale.GERMANY, java.util.Locale.FRANCE)
        rule.runOnUiThread {
            rule.activity.setContent {
                val configuration = android.content.res.Configuration(androidx.compose.ui.platform.LocalConfiguration.current)
                configuration.setLocales(devices)
                androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalConfiguration provides configuration) {
                    FouleeTheme {
                        HomeScreen(
                            ready(18, Streak(12, 12, false), goal = stepsGoal), tuesday, ZoneOffset.UTC, onRetry = {}, onAsk = {},
                            onAskWhole = {}, onOpenSettings = {}, onOpenRecap = {}, onOpenAppSettings = {}, canOpenSettings = true,
                            figures = DayFigures(Reading.Value(Steps(5_240)), Reading.NoData, Reading.NoData),
                        )
                    }
                }
            }
        }
        text("5\u202f240 / 8\u202f000 pas").assertExists()
    }

    @Test
    @Config(qualifiers = "en")
    fun `english steps track`() {
        show(ready(18, Streak(12, 12, false), goal = stepsGoal), steps = Reading.Value(Steps(5_240)))
        text("5,240 / 8,000 steps").assertExists()
        rule.onNode(hasContentDescription("Steps") and hasStateDescription("5,240 of 8,000"), useUnmergedTree = true).assertExists()
    }
}
