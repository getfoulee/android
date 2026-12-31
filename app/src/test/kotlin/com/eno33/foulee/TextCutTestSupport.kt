package com.eno33.foulee

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.text.TextLayoutResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue

private fun ComposeTestRule.textNodes(): List<SemanticsNode> =
    onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true).fetchSemanticsNodes()

private fun SemanticsNode.textLayout(): TextLayoutResult {
    val results = mutableListOf<TextLayoutResult>()
    assertTrue(config[SemanticsActions.GetTextLayoutResult].action?.invoke(results) ?: false)
    return results.single()
}

/** Layout of every text on screen, unmerged tree. Fails when a text node gives no layout. */
fun ComposeTestRule.textLayouts(): List<TextLayoutResult> = textNodes().map { it.textLayout() }

/**
 * Fails when any text is cut: a layout taller than its node (this also catches an ellipsized or max-lines-truncated line,
 * through `didOverflowHeight`) or a node reaching past its layout parent horizontally.
 * Not checked against the node's own width: a text node is as wide as its layout, so that check can never fail
 * (seen with Robolectric and compose ui-text 1.13.1). `didOverflowWidth` is not used either: it is true for any text narrower than its box.
 * Returns the layouts so the caller can add its own checks. [expected] is the number of texts, when it matters.
 */
fun ComposeTestRule.assertNoTextCut(expected: Int? = null): List<TextLayoutResult> {
    val nodes = textNodes()
    if (expected != null) assertEquals(expected, nodes.size) else assertTrue(nodes.isNotEmpty())
    return nodes.map { node ->
        val layout = node.textLayout()
        val text = layout.layoutInput.text
        val coordinates = node.layoutInfo.coordinates
        val parent = coordinates.parentLayoutCoordinates
        if (parent != null) {
            val left = parent.localPositionOf(coordinates, Offset.Zero).x
            val right = left + coordinates.size.width
            // One pixel of slack for the rounding of weighted widths.
            assertTrue("$text cut in width: $left..$right outside 0..${parent.size.width}", left >= -1 && right <= parent.size.width + 1)
        }
        assertFalse("$text cut in height", layout.didOverflowHeight)
        layout
    }
}
