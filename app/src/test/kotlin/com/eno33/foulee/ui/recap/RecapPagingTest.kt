package com.eno33.foulee.ui.recap

import androidx.activity.compose.setContent
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.eno33.foulee.WithFontScale
import com.eno33.foulee.assertNoTextCut
import com.eno33.foulee.domain.PeriodKind
import com.eno33.foulee.domain.RecapPeriod
import com.eno33.foulee.domain.Streak
import com.eno33.foulee.ui.PrivacyActivity
import com.eno33.foulee.ui.theme.FouleeTheme
import com.eno33.foulee.usecase.AccessState
import com.eno33.foulee.usecase.RecapResult
import java.time.LocalDate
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
class RecapPagingTest {
    @get:Rule
    val rule = createAndroidComposeRule<PrivacyActivity>()

    private val earlier = mutableListOf<RecapPeriod>()
    private val later = mutableListOf<RecapPeriod>()
    private var askedWhole = 0

    private fun week(first: String) = RecapPeriod(PeriodKind.Week, LocalDate.parse(first), LocalDate.parse(first).plusDays(6))

    private fun show(result: RecapResult, fontScale: Float? = null) = rule.runOnUiThread {
        rule.activity.setContent {
            WithFontScale(fontScale) {
                FouleeTheme {
                    RecapScreen(
                        result, AccessState.Granted, RecapFixtures.today, ZoneOffset.UTC,
                        onClose = {}, onRetry = {}, onAsk = {}, onOpenSettings = {}, canOpenSettings = true,
                        onEarlier = { earlier += it }, onLater = { later += it }, onAskWhole = { askedWhole++ },
                    )
                }
            }
        }
    }

    @Test
    fun `previous asks for the page before and next is disabled and hidden from TalkBack on the week in progress`() {
        show(RecapFixtures.ready())
        rule.onNodeWithContentDescription("Période précédente").performClick()
        assertEquals(listOf(week("2026-12-21")), earlier)
        val next = rule.onNodeWithContentDescription("Période suivante")
        next.assertIsNotEnabled().performClick()
        assertTrue(next.fetchSemanticsNode().config.contains(SemanticsProperties.HideFromAccessibility))
        assertEquals(emptyList<RecapPeriod>(), later)
    }

    @Test
    fun `a past week has its dates as title and next works`() {
        show(RecapFixtures.ready(period = week("2026-12-14"), canGoLater = true, minutes = emptyMap()))
        rule.onNodeWithText("14 – 20 décembre").assertExists()
        rule.onNodeWithContentDescription("Période suivante").assertIsEnabled().performClick()
        assertEquals(listOf(week("2026-12-21")), later)
    }

    @Test
    fun `a week across two months names both months`() {
        show(RecapFixtures.ready(period = week("2026-11-30"), canGoLater = true, minutes = emptyMap()))
        rule.onNodeWithText("30 nov. – 6 déc.").assertExists()
    }

    @Test
    fun `previous is disabled on the oldest page`() {
        show(RecapFixtures.ready(canGoEarlier = false))
        rule.onNodeWithContentDescription("Période précédente").assertIsNotEnabled()
    }

    @Test
    fun `days before the first readable one are spoken unknown and not counted`() {
        show(RecapFixtures.ready(minutes = mapOf(RecapFixtures.today to 18), readableFrom = RecapFixtures.today))
        rule.onNodeWithText("0/1 jour tenu", useUnmergedTree = true).performScrollTo().assertExists()
        rule.onNodeWithContentDescription("Lundi\u00A0: inconnu", substring = true, useUnmergedTree = true).assertExists()
    }

    @Test
    fun `the limited history notice shows once and asks for the whole history`() {
        show(RecapFixtures.ready(canAskWhole = true, streak = Streak(12, 19, isAtLeast = true), readableFrom = RecapFixtures.today.minusDays(30)))
        rule.onNodeWithText("Lire tout l’historique").performScrollTo().performClick()
        assertEquals(1, askedWhole)
    }

    @Test
    fun `the notice waits for a streak that can grow, as on the home`() {
        show(RecapFixtures.ready(canAskWhole = true, readableFrom = RecapFixtures.today.minusDays(30)))
        rule.onNodeWithText("Lire tout l’historique").assertDoesNotExist()
    }

    @Test
    fun `no notice without a limited history`() {
        show(RecapFixtures.ready())
        rule.onNodeWithText("Lire tout l’historique").assertDoesNotExist()
    }

    @Test
    fun `arrows are 48 dp targets and nothing is cut at the largest font scale`() {
        show(RecapFixtures.ready(period = week("2026-11-30"), canGoLater = true, canAskWhole = true, streak = Streak(12, 19, isAtLeast = true), minutes = emptyMap()), fontScale = 2f)
        rule.onNodeWithContentDescription("Période précédente").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        rule.assertNoTextCut()
    }
}
