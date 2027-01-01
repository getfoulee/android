package com.eno33.foulee.ui.components

import androidx.activity.compose.setContent
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.assertIsDisplayed
import com.eno33.foulee.ui.PrivacyActivity
import com.eno33.foulee.ui.theme.FouleeTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "fr-w412dp-h915dp-notnight-mdpi")
class StepIndicatorTest {
    @get:Rule
    val rule = createAndroidComposeRule<PrivacyActivity>()

    private fun show(current: Int, count: Int) = rule.runOnUiThread {
        rule.activity.setContent { FouleeTheme { StepIndicator(current, count) } }
    }

    @Test
    fun `reads the step as one element`() {
        show(1, 3)
        rule.onAllNodesWithContentDescription("Étape 1 sur 3", useUnmergedTree = true).assertCountEquals(1)
        rule.onNodeWithContentDescription("Étape 1 sur 3").assertIsDisplayed()
    }

    @Test
    fun `follows the current step`() {
        show(2, 4)
        rule.onNodeWithContentDescription("Étape 2 sur 4").assertContentDescriptionEquals("Étape 2 sur 4")
    }

    @Test
    @Config(qualifiers = "en-w412dp-h915dp-notnight-mdpi")
    fun `English wording is that of iOS`() {
        show(1, 3)
        rule.onNodeWithContentDescription("Step 1 of 3").assertIsDisplayed()
    }
}
