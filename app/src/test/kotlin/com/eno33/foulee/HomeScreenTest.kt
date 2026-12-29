package com.eno33.foulee

import androidx.activity.compose.setContent
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.eno33.foulee.domain.Goal
import com.eno33.foulee.domain.Streak
import com.eno33.foulee.ui.FouleeTheme
import com.eno33.foulee.ui.HomeScreen
import com.eno33.foulee.ui.PrivacyActivity
import com.eno33.foulee.usecase.TodayResult
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import org.junit.Assert.assertEquals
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
    private val goal = Goal(20, emptySet())
    private val calls = mutableListOf<String>()

    private fun show(result: TodayResult?) = rule.runOnUiThread {
        rule.activity.setContent {
            FouleeTheme {
                HomeScreen(
                    result, today,
                    onRetry = { calls += "retry" },
                    onAsk = { calls += "ask" },
                    onOpenSettings = { calls += "settings" },
                    canOpenSettings = true,
                )
            }
        }
    }

    private fun ready(streak: Streak, readableFrom: LocalDate? = null, minutes: Int = 12) =
        TodayResult.Ready(minutes, goal, streak, readableFrom)

    private fun date(d: LocalDate, locale: Locale = Locale.ENGLISH) =
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).format(d)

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
        rule.onNodeWithText("12").assertExists()
        rule.onNodeWithText("of 20 minutes").assertExists()
        rule.onNodeWithText("4").assertExists()
        rule.onNodeWithText("Record: 9").assertExists()
    }

    @Test
    fun `a streak at least reads with a plus and an at least record`() {
        show(ready(Streak(30, 30, true), readableFrom = today.minusDays(29)))
        rule.onNodeWithText("30+").assertExists()
        rule.onNodeWithText("Record: at least 30").assertExists()
    }

    @Test
    fun `a shorter streak at least reads with a plus`() {
        show(ready(Streak(12, 12, true), readableFrom = today.minusDays(11), minutes = 5))
        rule.onNodeWithText("12+").assertExists()
    }

    @Test
    fun `the count starts today when the first readable day is today`() {
        show(ready(Streak(0, 0, false), readableFrom = today))
        rule.onNodeWithText("The count starts today").assertExists()
        rule.onNodeWithText("0").assertDoesNotExist()
        rule.onNodeWithText("Days in a row").assertDoesNotExist()
    }

    @Test
    fun `a real break shows zero and an at least record`() {
        show(ready(Streak(0, 6, false), readableFrom = today.minusDays(20)))
        rule.onNodeWithText("0").assertExists()
        rule.onNodeWithText("Record: at least 6").assertExists()
        rule.onNodeWithText("The count starts today").assertDoesNotExist()
    }

    @Test
    fun `nothing recorded over the whole history says since the first day`() {
        val since = today.minusDays(378)
        show(TodayResult.NothingRecorded(goal, since))
        rule.onNodeWithText("Nothing since ${date(since)}").assertExists()
        rule.onNodeWithText("Goal: 20 minutes").assertExists()
        rule.onNodeWithText("nothing recorded yet", substring = true, ignoreCase = true).assertDoesNotExist()
    }

    @Test
    fun `nothing recorded with a limited history says since the first readable day`() {
        val since = today.minusDays(29)
        show(TodayResult.NothingRecorded(goal, since))
        rule.onNodeWithText("Nothing since ${date(since)}").assertExists()
        rule.onNodeWithText("Goal: 20 minutes").assertExists()
    }

    @Test
    fun `failed retries once`() {
        show(TodayResult.Failed)
        rule.onNodeWithText("Try again").performClick()
        assertEquals(listOf("retry"), calls)
    }

    @Test
    fun `not allowed asks for access`() {
        show(TodayResult.NotAllowed)
        rule.onNodeWithText("Allow access").performClick()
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
        rule.onNodeWithText("sur 20 minutes").assertExists()
        rule.onNodeWithText("Record : 9").assertExists()
        rule.onNodeWithText("Jours d’affilée").assertExists()
    }

    @Test
    @Config(qualifiers = "fr")
    fun `nothing recorded is in French`() {
        val since = today.minusDays(29)
        show(TodayResult.NothingRecorded(goal, since))
        rule.onNodeWithText("Rien depuis le ${date(since, Locale.FRENCH)}").assertExists()
        rule.onNodeWithText("Objectif : 20 minutes").assertExists()
    }
}
