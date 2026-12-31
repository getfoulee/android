package com.eno33.foulee

import androidx.activity.compose.setContent
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.eno33.foulee.domain.Goal
import com.eno33.foulee.domain.Distance
import com.eno33.foulee.domain.Energy
import com.eno33.foulee.domain.LastOuting
import com.eno33.foulee.domain.Sport
import com.eno33.foulee.domain.Streak
import com.eno33.foulee.domain.WeekStrip
import com.eno33.foulee.ui.theme.FouleeTheme
import com.eno33.foulee.ui.HomeLoading
import com.eno33.foulee.ui.HomeScreen
import com.eno33.foulee.ui.PrivacyActivity
import com.eno33.foulee.usecase.DayFigures
import com.eno33.foulee.usecase.Reading
import com.eno33.foulee.usecase.TodayResult
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en")
class HomeScreenTest {
    @get:Rule
    val rule = createAndroidComposeRule<PrivacyActivity>()

    private val today = LocalDate.of(2026, 12, 29)
    private val zone = ZoneOffset.UTC
    private val goal = Goal(20, setOf(java.time.DayOfWeek.TUESDAY))
    private val week = WeekStrip.of(emptyMap(), goal, today)
    private val calls = mutableListOf<String>()

    private var figures: DayFigures? = null

    private fun show(result: TodayResult?, fontScale: Float? = null, canOpenSettings: Boolean = true) = rule.runOnUiThread {
        rule.activity.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale ?: density.fontScale)) {
                FouleeTheme {
                    if (result == null) HomeLoading() else HomeScreen(
                        result, today, zone,
                        onRetry = { calls += "retry" },
                        onAsk = { calls += "ask" },
                        onAskWhole = { calls += "whole" },
                        onOpenSettings = { calls += "settings" },
                        onOpenGoal = { calls += "goal" },
                        canOpenSettings = canOpenSettings,
                        figures = figures,
                    )
                }
            }
        }
    }

    // Substring only where the sentence sits inside a longer description (the streak badge).
    private fun said(sentence: String) = rule.onNode(hasContentDescription(sentence, substring = true))

    private fun saidExactly(sentence: String) = rule.onNode(hasContentDescription(sentence))

    private fun ready(streak: Streak, readableFrom: LocalDate? = null, minutes: Int = 12, canAskWhole: Boolean = false) =
        TodayResult.Ready(minutes, goal, streak, readableFrom, canAskWhole, week = week, lastOuting = null)


    @Test
    fun `null shows a loading indicator and no number`() {
        show(null)
        rule.onNodeWithContentDescription("Loading").assertExists()
        rule.onNodeWithText("12").assertDoesNotExist()
        rule.onNodeWithText("Days in a row").assertDoesNotExist()
    }

    @Test
    fun `ready shows minutes against goal, streak and record`() {
        show(ready(Streak(4, 9, false)))
        rule.onNodeWithText("12 / 20 min", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("8 min to go", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("4 days", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `a streak at least reads with a plus and an at least record`() {
        show(ready(Streak(30, 30, true), readableFrom = today.minusDays(29)))
        rule.onNodeWithText("30+ days", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `a shorter streak at least reads with a plus`() {
        show(ready(Streak(12, 12, true), readableFrom = today.minusDays(11), minutes = 5))
        rule.onNodeWithText("12+ days", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `a real break shows no badge`() {
        show(ready(Streak(0, 6, false), readableFrom = today.minusDays(20)))
        rule.onNodeWithText("0 days", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `nothing recorded over the whole history says since the first day`() {
        val since = today.minusDays(378)
        show(TodayResult.NothingRecorded(goal, since, canAskWhole = false, week = week))
        rule.onNodeWithText("Nothing since Dec 16, 2025", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("nothing recorded yet", substring = true, ignoreCase = true).assertDoesNotExist()
    }

    @Test
    fun `nothing recorded with a limited history says since the first readable day`() {
        val since = today.minusDays(29)
        show(TodayResult.NothingRecorded(goal, since, canAskWhole = false, week = week))
        rule.onNodeWithText("Nothing since Nov 30, 2026", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `failed retries once`() {
        show(TodayResult.Failed)
        rule.onNodeWithText("Try again").performClick()
        assertEquals(listOf("retry"), calls)
    }

    @Test
    fun `failed sits on the plain gutter`() {
        show(TodayResult.Failed)
        assertEquals(20.dp, rule.onNodeWithText("Try again").getBoundsInRoot().left)
    }

    @Test
    fun `not allowed asks for access`() {
        show(TodayResult.NotAllowed)
        rule.onNodeWithText("Allow access").performScrollTo().performClick()
        assertEquals(listOf("ask"), calls)
    }

    @Test
    fun `unavailable shows the access content`() {
        show(TodayResult.Unavailable)
        rule.onNodeWithText("Health Connect is not available").assertExists()
    }

    @Test
    @Config(qualifiers = "fr")
    fun `ready is in French`() {
        show(ready(Streak(4, 9, false)))
        rule.onNodeWithText("12 / 20 min", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("4 j", useUnmergedTree = true).assertExists()
    }

    @Test
    @Config(qualifiers = "fr")
    fun `nothing recorded is in French`() {
        val since = today.minusDays(29)
        show(TodayResult.NothingRecorded(goal, since, canAskWhole = false, week = week))
        rule.onNodeWithText("Rien depuis le 30 nov. 2026", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `today is one sentence`() {
        show(ready(Streak(4, 9, false)))
        saidExactly("8 minutes of activity to go").assertExists()
    }

    @Test
    fun `today uses the singular for one minute`() {
        show(TodayResult.Ready(1, Goal(1, emptySet()), Streak(4, 9, false), null, false, week, lastOuting = null))
        saidExactly("Goal reached, Well done, 1 minute of activity").assertExists()
    }

    @Test
    fun `streak and record are one sentence`() {
        show(ready(Streak(4, 9, false)))
        said("4 days in a row, record 9 days").assertExists()
    }

    @Test
    fun `singular forms of the streak and the record`() {
        show(ready(Streak(1, 1, false)))
        said("1 day in a row, record 1 day").assertExists()
    }

    @Test
    fun `a streak at least says at least for both numbers`() {
        show(ready(Streak(30, 30, true), readableFrom = today.minusDays(29)))
        said("at least 30 days in a row, record at least 30 days").assertExists()
    }

    @Test
    fun `a limited history without a streak at least only limits the record`() {
        show(ready(Streak(2, 6, false), readableFrom = today.minusDays(20)))
        said("2 days in a row, record at least 6 days").assertExists()
    }

    @Test
    fun `hours and minutes are said in words`() {
        show(TodayResult.Ready(65, goal, Streak(4, 9, false), null, false, week, lastOuting = null))
        saidExactly("Goal reached, Well done, 1 hour and 5 minutes of activity").assertExists()
    }

    @Test
    fun `the heading says the title and the date, with the badge hidden too`() {
        show(ready(Streak(0, 0, false), readableFrom = today))
        rule.onNode(isHeading() and hasContentDescription("Today, Tuesday, December 29")).assertExists()
    }

    @Test
    @Config(qualifiers = "fr")
    fun `the French heading has no capital after the comma`() {
        show(ready(Streak(0, 0, false), readableFrom = today))
        rule.onNode(isHeading() and hasContentDescription("Aujourd’hui, mardi 29 décembre")).assertExists()
    }

    @Test
    fun `the track says the minutes done as its own element, with no action`() {
        show(ready(Streak(4, 9, false)))
        val track = hasContentDescription("Minutes") and hasStateDescription("12 of 20 minutes")
        rule.onNode(track).assertExists()
        rule.onNode(track and hasClickAction()).assertDoesNotExist()
    }

    @Test
    fun `a rest day still speaks the track`() {
        show(TodayResult.Ready(0, Goal(20, setOf(java.time.DayOfWeek.MONDAY)), Streak(4, 9, false), null, canAskWhole = false, week = week, lastOuting = null))
        rule.onNode(hasContentDescription("Minutes") and hasStateDescription("0 of 20 minutes")).assertExists()
    }

    @Test
    @Config(qualifiers = "fr")
    fun `the sentences are in French`() {
        show(ready(Streak(4, 9, false)))
        rule.onNode(hasContentDescription("Minutes") and hasStateDescription("12 minutes sur 20")).assertExists()
        saidExactly("Encore 8 minutes d’activité").assertExists()
        said("4 jours d’affilée, record de 9 jours").assertExists()
    }

    private fun assertWholeReadyReachable() {
        listOf("12 / 20 min", "4 days").forEach {
            rule.onNodeWithText(it, useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        }
        rule.onNodeWithContentDescription("Change your goal").performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp")
    fun `ready holds at the largest font size`() {
        show(ready(Streak(4, 9, false)), fontScale = 2f)
        assertWholeReadyReachable()
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp-night")
    fun `ready holds at the largest font size in the dark theme`() {
        show(ready(Streak(4, 9, false)), fontScale = 2f)
        assertWholeReadyReachable()
    }

    @Test
    fun `a streak at least that can ask shows the action with its reason and taps once`() {
        show(ready(Streak(30, 30, true), readableFrom = today.minusDays(29), canAskWhole = true))
        rule.onNodeWithText(streakReasonEn).assertExists()
        rule.onNodeWithText("Read the full history").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(listOf("whole"), calls)
    }


    private fun readyWith(outing: LastOuting?) =
        TodayResult.Ready(12, goal, Streak(4, 9, false), null, false, week = week, lastOuting = outing)

    @Test
    fun `a walk this morning shows the banner`() {
        show(readyWith(LastOuting(Sport.Walking, Instant.parse("2026-12-29T08:00:00Z"), 18)))
        saidExactly("Last outing, Walk, this morning, 18 minutes").assertExists()
        rule.onNodeWithText("LAST OUTING", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("Walk", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("This morning · 18 min", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `a strength session yesterday evening is a session`() {
        show(readyWith(LastOuting(Sport.Strength, Instant.parse("2026-12-28T19:00:00Z"), 45)))
        rule.onNodeWithText("LAST SESSION", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("Yesterday evening · 45 min", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `an unnamed sport is a session`() {
        show(readyWith(LastOuting(null, Instant.parse("2026-12-29T08:00:00Z"), 5)))
        rule.onNodeWithText("LAST SESSION", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("Session", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `above an hour the duration shows hours and minutes`() {
        show(readyWith(LastOuting(Sport.Cycling, Instant.parse("2026-12-29T08:00:00Z"), 68)))
        rule.onNodeWithText("This morning · 1 hr, 8 min", useUnmergedTree = true).assertExists()
        saidExactly("Last outing, Bike, this morning, 1 hour and 8 minutes").assertExists()
    }

    @Test
    @Config(qualifiers = "fr")
    fun `the banner is in French`() {
        show(readyWith(LastOuting(Sport.Running, Instant.parse("2026-12-29T08:00:00Z"), 68)))
        rule.onNodeWithText("DERNIÈRE SORTIE", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("Course", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("Ce matin · 1 h 08", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `no last outing draws no banner`() {
        show(readyWith(null))
        rule.onNodeWithText("LAST", substring = true, useUnmergedTree = true).assertDoesNotExist()
        rule.onNode(hasContentDescription("Last outing", substring = true)).assertDoesNotExist()
    }

    private val older = LastOuting(Sport.Running, Instant.parse("2026-12-06T08:00:00Z"), 30)

    @Test
    @Config(qualifiers = "de-rDE")
    fun `a German device gets English words and its own date order`() {
        show(readyWith(older))
        rule.onNodeWithText("Run", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("6. December · 30 min", useUnmergedTree = true).assertDoesNotExist()
        rule.onNodeWithText("6 December · 30 min", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("Tuesday, 29 December", useUnmergedTree = true).assertExists()
    }

    @Test
    @Config(qualifiers = "en-rGB")
    fun `a British device keeps its day-month order`() {
        show(readyWith(older))
        rule.onNodeWithText("6 December · 30 min", useUnmergedTree = true).assertExists()
    }

    @Test
    @Config(qualifiers = "fa-rIR")
    fun `a Persian device gets English Gregorian dates`() {
        show(readyWith(older))
        rule.onNodeWithText("December 6 · ", substring = true, useUnmergedTree = true).assertExists()
        rule.onNodeWithText("Tuesday, December 29", useUnmergedTree = true).assertExists()
    }

    @Test
    @Config(qualifiers = "fr")
    fun `a French device gets French dates`() {
        show(readyWith(older))
        rule.onNodeWithText("6 décembre · 30 min", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("Mardi 29 décembre", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `the day figures row sits under the banner`() {
        figures = DayFigures(Reading.NoData, Reading.Value(Distance(4_100.0)), Reading.Value(Energy(286.4)))
        show(readyWith(LastOuting(Sport.Running, Instant.parse("2026-12-29T08:00:00Z"), 18)))
        val banner = rule.onNode(hasContentDescription("Last outing", substring = true)).getBoundsInRoot()
        val row = rule.onNodeWithText("286 kcal", useUnmergedTree = true).getBoundsInRoot()
        assertTrue(row.top >= banner.bottom)
        rule.onNodeWithText("4.1 km", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `the day figures row shows without a banner too`() {
        figures = DayFigures(Reading.NoData, Reading.Value(Distance(4_100.0)), Reading.Refused)
        show(readyWith(null))
        rule.onNodeWithText("4.1 km", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("—", useUnmergedTree = true).assertExists()
        show(TodayResult.NothingRecorded(goal, today, canAskWhole = false, week = week))
        rule.onNodeWithText("4.1 km", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `nothing recorded draws the banner with the since title`() {
        val since = today.minusDays(29)
        show(TodayResult.NothingRecorded(goal, since, canAskWhole = false, week = week))
        rule.onNodeWithText("LAST SESSION", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("Nothing since Nov 30, 2026", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `an outing three days ago names the weekday with a capital`() {
        show(readyWith(LastOuting(Sport.Running, Instant.parse("2026-12-26T08:00:00Z"), 30)))
        rule.onNodeWithText("Saturday · 30 min", useUnmergedTree = true).assertExists()
        saidExactly("Last outing, Run, Saturday, 30 minutes").assertExists()
    }

    @Test
    fun `an outing ten days ago names the date`() {
        show(readyWith(LastOuting(Sport.Running, Instant.parse("2026-12-19T08:00:00Z"), 30)))
        rule.onNodeWithText("December 19 · 30 min", useUnmergedTree = true).assertExists()
        saidExactly("Last outing, Run, December 19, 30 minutes").assertExists()
    }

    @Test
    @Config(qualifiers = "fr")
    fun `an outing ten days ago names the date in French`() {
        show(readyWith(LastOuting(Sport.Running, Instant.parse("2026-12-19T08:00:00Z"), 30)))
        rule.onNodeWithText("19 décembre · 30 min", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `a whole hour shows hours only and is spoken as one hour`() {
        show(readyWith(LastOuting(Sport.Cycling, Instant.parse("2026-12-29T08:00:00Z"), 60)))
        rule.onNodeWithText("This morning · 1 hr", useUnmergedTree = true).assertExists()
        saidExactly("Last outing, Bike, this morning, 1 hour").assertExists()
    }

    @Test
    @Config(qualifiers = "fr")
    fun `a whole hour in French`() {
        show(readyWith(LastOuting(Sport.Walking, Instant.parse("2026-12-29T08:00:00Z"), 60)))
        rule.onNodeWithText("Ce matin · 1 h", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("Marche", useUnmergedTree = true).assertExists()
    }

    @Test
    @Config(qualifiers = "fr")
    fun `a walk this morning in French`() {
        show(readyWith(LastOuting(Sport.Walking, Instant.parse("2026-12-29T08:00:00Z"), 18)))
        rule.onNodeWithText("Marche", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("Ce matin · 18 min", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `the banner grows at the largest font size and stays whole`() {
        show(readyWith(LastOuting(Sport.Hiking, Instant.parse("2026-12-29T08:00:00Z"), 68)), fontScale = 2f)
        rule.onNodeWithText("This morning · 1 hr, 8 min", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        assertWholeReadyReachable()
    }

    private val streakReasonEn = "Your streak may go back further than Foulée can read. Allow the full history to let Foulée see more of it."
    private val streakReasonFr = "Tes jours d’affilée peuvent remonter plus loin que ce que Foulée peut lire. Autorise tout l’historique pour que Foulée en voie plus."
    private val nothingReasonFr = "Foulée ne peut pas encore lire tout ton historique. Autorise tout l’historique pour regarder plus loin."
    private val settingsEn = "Open Health Connect settings"
    private val askingStreak = ready(Streak(30, 30, true), readableFrom = today.minusDays(29), canAskWhole = true)

    @Test
    @Config(qualifiers = "fr")
    fun `the streak reason in French claims no further reach and no exact number`() {
        show(askingStreak)
        rule.onNodeWithText(streakReasonFr).assertExists()
    }

    @Test
    @Config(qualifiers = "fr")
    fun `the streak reason in French names no fixed number of days when the span has grown`() {
        show(ready(Streak(130, 130, true), readableFrom = today.minusDays(129), canAskWhole = true))
        rule.onNodeWithText(streakReasonFr).assertExists()
        assertTrue(streakReasonFr.none { it.isDigit() })
    }

    @Test
    fun `the nothing recorded prompt asks for the whole history, not the settings`() {
        show(TodayResult.NothingRecorded(goal, today.minusDays(200), canAskWhole = true, week = week))
        rule.onNodeWithText("Read the full history").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(listOf("whole"), calls)
    }

    @Test
    @Config(qualifiers = "fr")
    fun `the nothing recorded reason in French`() {
        show(TodayResult.NothingRecorded(goal, today.minusDays(200), canAskWhole = true, week = week))
        rule.onNodeWithText(nothingReasonFr).assertExists()
    }

    @Test
    fun `the prompt offers the Health Connect settings and a tap calls once`() {
        show(askingStreak)
        rule.onNodeWithText(settingsEn).performScrollTo().assertIsDisplayed().performClick()
        assertEquals(listOf("settings"), calls)
    }

    @Test
    fun `the nothing recorded prompt offers the Health Connect settings`() {
        show(TodayResult.NothingRecorded(goal, today.minusDays(200), canAskWhole = true, week = week))
        rule.onNodeWithText(settingsEn).assertExists()
    }

    @Test
    fun `the prompt hides the Health Connect settings when nothing handles them`() {
        show(askingStreak, canOpenSettings = false)
        rule.onNodeWithText(settingsEn).assertDoesNotExist()
    }

    @Test
    fun `no settings button without the prompt`() {
        show(ready(Streak(4, 9, false), canAskWhole = true))
        rule.onNodeWithText(settingsEn).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp")
    fun `the prompt buttons are reachable at the largest font size`() {
        show(askingStreak, fontScale = 2f)
        listOf("Read the full history", settingsEn).forEach {
            rule.onNodeWithText(it).performScrollTo().assertIsDisplayed()
        }
        rule.onNodeWithContentDescription("Change your goal").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `no action when the streak is exact`() {
        show(ready(Streak(4, 9, false), canAskWhole = true))
        rule.onNodeWithText("Read the full history").assertDoesNotExist()
    }

    @Test
    fun `no action when the streak is at least but the phone cannot ask`() {
        show(ready(Streak(30, 30, true), readableFrom = today.minusDays(29), canAskWhole = false))
        rule.onNodeWithText("Read the full history").assertDoesNotExist()
    }

    @Test
    fun `nothing recorded that can ask shows the action`() {
        show(TodayResult.NothingRecorded(goal, today.minusDays(200), canAskWhole = true, week = week))
        rule.onNodeWithText("Foulée cannot read all of your history yet. Allow the full history to look further back.").assertExists()
        rule.onNodeWithText("Read the full history").assertExists()
    }

    @Test
    fun `the goal action shows for ready and nothing recorded and calls back once per tap`() {
        listOf(ready(Streak(1, 1, false)), TodayResult.NothingRecorded(goal, today, canAskWhole = false, week = week)).forEach {
            calls.clear()
            show(it)
            rule.onNodeWithContentDescription("Change your goal").performScrollTo().performClick()
            assertEquals(listOf("goal"), calls)
        }
    }

    @Test
    fun `the goal action is absent while loading and after a failure`() {
        listOf(null, TodayResult.Failed).forEach {
            show(it)
            rule.onNodeWithContentDescription("Change your goal").assertDoesNotExist()
        }
    }
}
