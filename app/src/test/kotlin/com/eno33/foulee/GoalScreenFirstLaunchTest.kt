package com.eno33.foulee

import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import com.eno33.foulee.domain.FavoriteSports
import com.eno33.foulee.ui.GoalMode
import com.eno33.foulee.ui.GoalRoute
import com.eno33.foulee.ui.PrivacyActivity
import com.eno33.foulee.ui.firstlaunch.SportsStep
import com.eno33.foulee.ui.theme.FouleeTheme
import com.eno33.foulee.usecase.GoalRead
import com.eno33.foulee.usecase.GoalStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The goal screen in first launch is an onboarding page: one scroll, same title position as the sports step. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "en-w412dp-h915dp-notnight-mdpi")
class GoalScreenFirstLaunchTest {
    @get:Rule
    val rule = createAndroidComposeRule<PrivacyActivity>()

    private fun showGoal(fontScale: Float = 1f, store: GoalStore = FakeGoalStore()) = rule.runOnUiThread {
        rule.activity.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                FouleeTheme { GoalRoute(store, onBack = {}, mode = GoalMode.FirstLaunch {}) }
            }
        }
    }

    private fun showSports(fontScale: Float) = rule.runOnUiThread {
        rule.activity.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                FouleeTheme { SportsStep(FavoriteSports.Default, onToggle = {}, onContinue = {}) }
            }
        }
    }

    @Test
    fun `exactly one node scrolls vertically`() {
        showGoal()
        rule.waitForIdle()
        val scrolling = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)).fetchSemanticsNodes()
        assertEquals(1, scrolling.size)
    }

    private fun positions(indicator: String): Pair<Float, Float> {
        rule.waitForIdle()
        val indicatorTop = rule.onNodeWithContentDescription(indicator).getBoundsInRoot().top.value
        val titleTop = rule.onAllNodes(isHeading()).onFirst().getBoundsInRoot().top.value
        return indicatorTop to titleTop
    }

    private fun assertSameAsSportsStep(fontScale: Float) {
        showSports(fontScale)
        val sports = positions("Step 1 of 3")
        showGoal(fontScale)
        val goal = positions("Step 2 of 3")
        assertEquals("indicator top", sports.first, goal.first, 1f)
        assertEquals("title top", sports.second, goal.second, 1f)
    }

    @Test
    fun `the indicator and the title sit where they do on the sports step`() = assertSameAsSportsStep(1f)

    @Test
    fun `the indicator and the title sit where they do on the sports step at font scale 2`() = assertSameAsSportsStep(2f)

    @Test
    fun `after a read failure the indicator, the message and Continue show, no slider`() {
        showGoal(store = object : GoalStore by FakeGoalStore() {
            override val goal: Flow<GoalRead> = flowOf(GoalRead.Failed)
        })
        rule.onNodeWithContentDescription("Step 2 of 3").assertIsDisplayed()
        rule.onNodeWithText("Your goal could not be read", substring = true).assertIsDisplayed()
        rule.onNodeWithText("Continue").assertIsDisplayed()
        rule.onNode(sliderMatcher).assertDoesNotExist()
        rule.assertNoTextCut()
    }

    @Test
    fun `no text is cut at font scale 1 and 2`() {
        showGoal(1f)
        rule.assertNoTextCut()
        showGoal(2f)
        rule.assertNoTextCut()
    }
}
