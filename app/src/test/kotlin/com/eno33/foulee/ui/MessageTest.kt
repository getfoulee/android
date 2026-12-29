package com.eno33.foulee.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.unit.dp
import androidx.activity.compose.setContent
import com.eno33.foulee.R
import com.eno33.foulee.ui.theme.FouleeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "notnight")
class MessageTest {
    @get:Rule
    val rule = createAndroidComposeRule<PrivacyActivity>()

    private fun left(message: @Composable () -> Unit): Dp {
        rule.runOnUiThread { rule.activity.setContent {
            FouleeTheme {
                message()
            }
        } }
        rule.waitForIdle()
        return rule.onNodeWithText("action").getBoundsInRoot().left
    }

    @Test
    fun `message uses the plain gutter unless the caller passes one`() {
        assertEquals(20.dp, left { Message(R.string.home_failed_title, emptyList()) { Text("action") } })
    }

    @Test
    fun `message uses the gutter the caller passes`() {
        assertEquals(24.dp, left { Message(R.string.home_failed_title, emptyList(), 24.dp) { Text("action") } })
    }
}
