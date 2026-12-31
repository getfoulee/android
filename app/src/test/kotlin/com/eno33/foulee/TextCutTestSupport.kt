package com.eno33.foulee

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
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
 * through `didOverflowHeight`) or a node, or any of its ancestors, reaching past its layout parent horizontally (except a scroll area's content against the scroll area).
 * Not checked against the node's own width: a text node is as wide as its layout, so that check can never fail
 * (seen with Robolectric and compose ui-text 1.13.1). `didOverflowWidth` is not used either: it is true for any text narrower than its box.
 * Returns the layouts so the caller can add its own checks. [expected] is the number of texts, when it matters.
 */
fun ComposeTestRule.assertNoTextCut(expected: Int? = null): List<TextLayoutResult> {
    val nodes = textNodes()
    val scrolled = horizontalScrollAreas()
    if (expected != null) assertEquals(expected, nodes.size) else assertTrue(nodes.isNotEmpty())
    return nodes.map { node ->
        val layout = node.textLayout()
        val text = layout.layoutInput.text
        assertInsideAncestors(text.text, node.layoutInfo, scrolled)
        assertFalse("$text cut in height", layout.didOverflowHeight)
        layout
    }
}

private fun ComposeTestRule.horizontalScrollAreas(): List<LayoutInfo> =
    onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.HorizontalScrollAxisRange), useUnmergedTree = true)
        .fetchSemanticsNodes()
        .map { it.layoutInfo }

/**
 * Walks up from [start]: each layout must stay inside its parent, so a parent sticking out past a grandparent is caught too.
 * Skips only the step from content to a horizontal scroll area (matched by layout node identity), whose content may legitimately be wider;
 * the scroll area itself is still checked against its own parents.
 */
private fun assertInsideAncestors(text: String, start: LayoutInfo, scrolled: List<LayoutInfo>) {
    var child = start
    while (true) {
        val parent = child.parentInfo ?: return
        if (scrolled.any { it === parent }) {
            child = parent
            continue
        }
        val left = parent.coordinates.localPositionOf(child.coordinates, Offset.Zero).x
        // A scroll area's inner coordinates are as wide as its content: its own width is the outer one.
        val right = left + if (scrolled.any { it === child }) child.width else child.coordinates.size.width
        // One pixel of slack for the rounding of weighted widths.
        assertTrue("$text cut in width: $left..$right outside 0..${parent.coordinates.size.width}", left >= -1 && right <= parent.coordinates.size.width + 1)
        child = parent
    }
}
