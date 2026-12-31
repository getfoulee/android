package com.eno33.foulee

import androidx.activity.compose.setContent
import com.eno33.foulee.ui.PrivacyActivity
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.Alignment
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue

import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Each way `assertNoTextCut` can fail is seen failing here, so a green layout test means something. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "en-w412dp-h500dp-notnight-mdpi")
class TextCutTestSupportTest {
    @get:Rule
    val rule = createAndroidComposeRule<PrivacyActivity>()

    private fun assertCut(message: String) {
        val error = assertThrows(AssertionError::class.java) { rule.assertNoTextCut() }
        assertTrue("unexpected message: ${error.message}", error.message.orEmpty().contains(message))
    }

    private val long = "A very long line of text that cannot fit in a narrow box"

    @Composable
    private fun Narrow(content: @Composable () -> Unit) = Box(Modifier.width(100.dp)) { content() }

    @Test
    fun `passes on a text that fits`() {
        rule.runOnUiThread { rule.activity.setContent { Narrow { Text("Short") } } }
        rule.assertNoTextCut()
    }

    @Test
    fun `fails when a wrapped text is taller than its node`() {
        rule.runOnUiThread { rule.activity.setContent { Box(Modifier.height(10.dp)) { Narrow { Text(long) } } } }
        assertCut("cut in height")
    }

    @Test
    fun `fails when a text node reaches past its parent`() {
        rule.runOnUiThread { rule.activity.setContent { Box(Modifier.width(100.dp)) { Text(long, softWrap = false, maxLines = 1, modifier = Modifier.wrapContentWidth(align = Alignment.Start, unbounded = true)) } } }
        assertCut("cut in width")
    }

    @Test
    fun `fails on an ellipsized single line`() {
        rule.runOnUiThread { rule.activity.setContent { Narrow { Text(long, maxLines = 1, overflow = TextOverflow.Ellipsis) } } }
        assertCut("cut in height")
    }

    @Test
    fun `fails when the parent of a text reaches past its own parent`() {
        rule.runOnUiThread { rule.activity.setContent { Box(Modifier.width(100.dp)) { Box(Modifier.wrapContentWidth(Alignment.Start, unbounded = true)) { Text(long, softWrap = false) } } } }
        assertCut("cut in width")
    }

    @Test
    fun `fails when a parent sticks out on the left only`() {
        rule.runOnUiThread { rule.activity.setContent { Box(Modifier.width(100.dp)) { Box(Modifier.wrapContentWidth(Alignment.End, unbounded = true)) { Text(long, softWrap = false) } } } }
        assertCut("cut in width")
    }

    @Test
    fun `passes on content that scrolls horizontally`() {
        rule.runOnUiThread { rule.activity.setContent { Box(Modifier.width(100.dp).horizontalScroll(rememberScrollState())) { Text(long, softWrap = false) } } }
        rule.assertNoTextCut()
    }

    @Test
    fun `fails on a horizontal scroll area sticking out of its parent`() {
        rule.runOnUiThread {
            rule.activity.setContent {
                Box(Modifier.width(100.dp)) { Box(Modifier.requiredWidth(300.dp).horizontalScroll(rememberScrollState())) { Text(long, softWrap = false) } }
            }
        }
        assertCut("cut in width")
    }

    @Test
    fun `passes on a padded horizontal scroll area that fits`() {
        rule.runOnUiThread {
            rule.activity.setContent {
                Box(Modifier.width(100.dp)) { Box(Modifier.fillMaxWidth().padding(start = 16.dp).horizontalScroll(rememberScrollState())) { Text(long, softWrap = false) } }
            }
        }
        rule.assertNoTextCut()
    }

    @Test
    fun `passes on a horizontal scroll area scrolled away from the start`() {
        rule.runOnUiThread {
            rule.activity.setContent {
                Box(Modifier.width(100.dp)) { Box(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState(initial = 50))) { Text(long, softWrap = false) } }
            }
        }
        rule.assertNoTextCut()
    }

    @Test
    fun `passes on a reversed horizontal scroll area that fits`() {
        rule.runOnUiThread {
            rule.activity.setContent {
                Box(Modifier.width(100.dp)) { Box(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState(), reverseScrolling = true)) { Text(long, softWrap = false) } }
            }
        }
        rule.assertNoTextCut()
    }

    @Test
    fun `fails on a horizontal scroll area sticking out on the right only`() {
        rule.runOnUiThread {
            rule.activity.setContent {
                Box(Modifier.width(100.dp)) {
                    Box(Modifier.wrapContentWidth(Alignment.Start, unbounded = true).width(300.dp).horizontalScroll(rememberScrollState())) { Text(long, softWrap = false) }
                }
            }
        }
        assertCut("cut in width")
    }

    @Test
    fun `passes on a scroll area with padding after horizontalScroll`() {
        rule.runOnUiThread {
            rule.activity.setContent {
                Box(Modifier.width(100.dp)) { Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp)) { Text(long, softWrap = false) } }
            }
        }
        rule.assertNoTextCut()
    }

    @Test
    fun `passes on a scrolled area with padding after horizontalScroll`() {
        rule.runOnUiThread {
            rule.activity.setContent {
                Box(Modifier.width(100.dp)) { Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState(initial = 50)).padding(horizontal = 16.dp)) { Text(long, softWrap = false) } }
            }
        }
        rule.assertNoTextCut()
    }

    @Test
    fun `passes on a lazy row that fits`() {
        rule.runOnUiThread {
            rule.activity.setContent { Narrow { LazyRow(Modifier.fillMaxWidth()) { item { Text("Short") } } } }
        }
        rule.assertNoTextCut()
    }

    @Test
    fun `fails on a horizontal scroll area sticking out under a vertical scroll`() {
        rule.runOnUiThread {
            rule.activity.setContent {
                Narrow {
                    Box(Modifier.verticalScroll(rememberScrollState()).requiredWidth(300.dp).horizontalScroll(rememberScrollState())) { Text(long, softWrap = false) }
                }
            }
        }
        assertCut("cut in width")
    }
}
