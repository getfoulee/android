package com.eno33.foulee.ui.components

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.TextLayoutResult
import com.eno33.foulee.setSliderProgress
import com.eno33.foulee.sliderMatcher
import com.eno33.foulee.ui.PrivacyActivity
import com.eno33.foulee.ui.theme.FouleeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "fr-w412dp-h915dp-notnight-mdpi")
class ValueSliderTest {
    @get:Rule
    val rule = createAndroidComposeRule<PrivacyActivity>()

    private val calls = mutableListOf<Int>()
    private val slider = sliderMatcher

    private fun setProgress(target: Float) = rule.setSliderProgress(target)

    private fun show(value: Int, enabled: Boolean = true, applyChange: Boolean = true, choices: IntProgression = 10..60 step 5,
        unitText: String = "minutes", figureText: (Int) -> String = { "$it" },
    ) {
        calls.clear()
        rule.runOnUiThread {
            rule.activity.setContent {
                FouleeTheme {
                    var shown by remember { mutableIntStateOf(value) }
                    Box(Modifier.width(372.dp)) {
                        ValueSlider(
                            value = shown, choices = choices, unitText = unitText,
                            label = "Objectif", style = ValueSliderStyle.Centered("10 min", "60 min"), color = Color.Red,
                            onChange = { calls += it; if (applyChange) shown = it }, enabled = enabled, figureText = figureText,
                        )
                    }
                }
            }
        }
    }

    @Test
    fun `figureText writes the shown figure and the state description`() {
        show(8000, choices = 2000..10000 step 2000, unitText = "steps", figureText = { "<$it>" })
        rule.onNodeWithText("<8000>").assertIsDisplayed()
        assertEquals("<8000> steps", rule.onNode(slider).fetchSemanticsNode().config[SemanticsProperties.StateDescription])
    }

    @Test
    fun `figureText formats the figure under the thumb while dragging`() {
        show(8000, applyChange = false, choices = 2000..10000 step 2000, unitText = "steps", figureText = { "<$it>" })
        rule.onNode(slider).performTouchInput { down(Offset(centerX, centerY)); moveTo(Offset(right - 1f, centerY)) }
        rule.onNodeWithText("<10000>").assertIsDisplayed()
        assertEquals("<10000> steps", rule.onNode(slider).fetchSemanticsNode().config[SemanticsProperties.StateDescription])
        assertEquals(emptyList<Int>(), calls)
        rule.onNode(slider).performTouchInput { up() }
        assertEquals(listOf(10000), calls)
    }

    @Test
    fun `shows the figure, the unit and the end labels`() {
        show(30)
        rule.onNodeWithText("30").assertIsDisplayed()
        rule.onNodeWithText("minutes").assertIsDisplayed()
        rule.onNodeWithText("10 min").assertIsDisplayed()
        rule.onNodeWithText("60 min").assertIsDisplayed()
    }

    private fun textLayout(text: String): TextLayoutResult {
        val results = ArrayList<TextLayoutResult>()
        rule.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(results).let { assertEquals(true, it) }
        return results.single()
    }

    @Test
    fun `the figure and the unit share their first baseline`() {
        show(30)
        val figure = rule.onNodeWithText("30", useUnmergedTree = true).fetchSemanticsNode()
        val unit = rule.onNodeWithText("minutes", useUnmergedTree = true).fetchSemanticsNode()
        val figureBaseline = figure.positionInRoot.y + textLayout("30").firstBaseline
        val unitBaseline = unit.positionInRoot.y + textLayout("minutes").firstBaseline
        assertEquals(figureBaseline, unitBaseline, 0.5f)
    }

    @Test
    fun `the end labels use the caption style`() {
        show(30)
        for (text in listOf("10 min", "60 min")) {
            val style = textLayout(text).layoutInput.style
            assertEquals(12.sp, style.fontSize)
            assertEquals(16.sp, style.lineHeight)
        }
    }

    @Test
    fun `thumb sits at 40 percent and the node reads the value and the unit`() {
        show(30)
        val node = rule.onNode(slider).fetchSemanticsNode()
        assertEquals(ProgressBarRangeInfo(30f, 10f..60f, 9), node.config[SemanticsProperties.ProgressBarRangeInfo])
        assertEquals("30 minutes", node.config[SemanticsProperties.StateDescription])
    }

    @Test
    fun `the slider is named and the figure and end labels are left to it`() {
        show(30)
        val node = rule.onNode(slider).fetchSemanticsNode()
        assertEquals(listOf("Objectif"), node.config[SemanticsProperties.ContentDescription])
        for (text in listOf("30", "minutes", "10 min", "60 min")) {
            rule.onNode(hasText(text) and hasAnyAncestor(SemanticsMatcher.keyIsDefined(SemanticsProperties.HideFromAccessibility)), useUnmergedTree = true)
                .assertExists()
        }
    }

    @Test
    fun `drag to the far right calls onChange with the last choice once`() {
        show(30)
        rule.onNode(slider).performTouchInput { swipeRight() }
        assertEquals(listOf(60), calls)
    }

    @Test
    fun `swipe left to the far left calls onChange with the first choice`() {
        show(30)
        rule.onNode(slider).performTouchInput { swipeLeft() }
        assertEquals(listOf(10), calls)
    }

    @Test
    fun `set progress snaps to a choice and ignores the value already shown`() {
        show(30, applyChange = false)
        setProgress(35f)
        setProgress(30f)
        assertEquals(listOf(35), calls)
    }

    @Test
    fun `the arrow keys step by one choice`() {
        show(30, applyChange = false)
        rule.onNode(slider).performSemanticsAction(SemanticsActions.RequestFocus)
        rule.onNode(slider).performKeyInput { pressKey(Key.DirectionRight) }
        assertEquals(listOf(35), calls)
        calls.clear()
        rule.onNode(slider).performKeyInput { pressKey(Key.DirectionLeft) }
        assertEquals(listOf(25), calls)
    }

    @Test
    fun `at the maximum a step up calls nothing`() {
        show(60)
        setProgress(65f)
        assertEquals(emptyList<Int>(), calls)
    }


    @Test
    fun `a drag inside the same step calls nothing`() {
        show(30)
        rule.onNode(slider).performTouchInput { down(Offset(width * 0.4f, centerY)); moveBy(Offset(5f, 0f)); up() }
        assertEquals(emptyList<Int>(), calls)
    }

    @Test
    fun `the thumb returns to the value when the parent ignores the change`() {
        show(30, applyChange = false)
        rule.onNode(slider).performTouchInput { swipeRight() }
        rule.waitForIdle()
        assertEquals(listOf(60), calls)
        assertEquals(30f, rule.onNode(slider).fetchSemanticsNode().config[SemanticsProperties.ProgressBarRangeInfo].current)
    }
    @Test
    fun `disabled slider ignores drags`() {
        show(30, enabled = false)
        rule.onNode(slider).performTouchInput { swipeRight() }
        assertEquals(emptyList<Int>(), calls)
    }

    @Test
    fun `the figure and the spoken value follow the thumb before the release`() {
        show(30)
        rule.onNode(slider).performTouchInput { down(Offset(centerX, centerY)); moveTo(Offset(right - 1f, centerY)) }
        rule.onNodeWithText("60").assertIsDisplayed()
        assertEquals("60 minutes", rule.onNode(slider).fetchSemanticsNode().config[SemanticsProperties.StateDescription])
        assertEquals(emptyList<Int>(), calls)
        rule.onNode(slider).performTouchInput { up() }
        assertEquals(listOf(60), calls)
    }

    @Test
    fun `a value that is not a choice fails with a clear message`() {
        val error = assertThrows(IllegalArgumentException::class.java) {
            show(33)
            rule.waitForIdle()
        }
        assertTrue(error.message.orEmpty().contains("choices"))
    }

    @Test
    fun `two choices snap to the nearest one`() {
        show(10, choices = 10..20 step 10)
        rule.onNode(slider).performTouchInput { swipeRight() }
        assertEquals(listOf(20), calls)
    }
}
