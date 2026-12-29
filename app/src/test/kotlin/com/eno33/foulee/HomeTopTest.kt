package com.eno33.foulee

import androidx.activity.compose.setContent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.eno33.foulee.domain.Goal
import com.eno33.foulee.domain.Streak
import com.eno33.foulee.domain.WeekStrip
import com.eno33.foulee.ui.HomeScreen
import com.eno33.foulee.ui.PrivacyActivity
import com.eno33.foulee.ui.theme.FouleeTheme
import com.eno33.foulee.usecase.TodayResult
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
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

    private fun show(result: TodayResult, today: LocalDate = tuesday) = rule.runOnUiThread {
        rule.activity.setContent {
            FouleeTheme {
                HomeScreen(
                    result, today, Instant.parse("2026-12-29T10:00:00Z"), ZoneOffset.UTC, onRetry = {}, onAsk = {}, onAskWhole = {}, onOpenSettings = {},
                    onOpenGoal = { calls += "goal" }, canOpenSettings = true,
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
    fun `the count starts today has no badge and is spoken by the title`() {
        show(ready(5, Streak(0, 0, false), readableFrom = tuesday))
        rule.onNode(hasContentDescription("Le compte commence aujourd’hui", substring = true), useUnmergedTree = true).assertExists()
        text("0 j").assertDoesNotExist()
    }

    @Test
    fun `nothing recorded shows the whole goal left and no badge`() {
        show(TodayResult.NothingRecorded(goal, tuesday, canAskWhole = false, week = week))
        text("Encore 30 min").assertExists()
        text("0 / 30 min").assertExists()
        rule.onNodeWithContentDescription("Changer ton objectif").assertExists()
    }

    @Test
    fun `the round button opens the goal and is a button`() {
        show(ready(18, Streak(12, 12, false)))
        rule.onNodeWithContentDescription("Changer ton objectif").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(listOf("goal"), calls)
    }

    @Test
    @Config(qualifiers = "en")
    fun `english`() {
        show(ready(18, Streak(12, 12, false)))
        listOf("Tuesday, December 29", "Today", "12 days", "12 min to go", "to reach your goal", "18 / 30 min").forEach { text(it).assertExists() }
    }

    private fun assertHeroSpeaks(spoken: String) =
        rule.onNode(isHeading() and hasContentDescription(spoken), useUnmergedTree = true).assertExists()

    @Test
    fun `the hero speaks title and line then the minutes`() {
        show(ready(18, Streak(12, 12, false)))
        assertHeroSpeaks("Encore 12 min. pour atteindre ton objectif. 18 sur 30 minutes aujourd’hui")
    }

    @Test
    fun `the reached hero speaks title and line`() {
        show(ready(34, Streak(30, 30, true), readableFrom = tuesday.minusDays(29)))
        assertHeroSpeaks("Objectif atteint. Bravo, 34 min d’activité. 34 sur 30 minutes aujourd’hui")
    }

    @Test
    fun `the rest hero speaks title and line`() {
        show(ready(0, Streak(3, 3, false)), today = LocalDate.of(2026, 12, 27))
        assertHeroSpeaks("Jour de repos. Pas de séance prévue aujourd’hui — profite de ta pause. 0 sur 30 minutes aujourd’hui")
    }

    @Test
    fun `the heading keeps the title when the badge is hidden`() {
        show(ready(5, Streak(0, 0, false), readableFrom = tuesday))
        rule.onNode(isHeading() and hasContentDescription("Aujourd’hui, Le compte commence aujourd’hui"), useUnmergedTree = true).assertExists()
    }
}
