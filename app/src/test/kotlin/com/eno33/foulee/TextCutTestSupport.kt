package com.eno33.foulee

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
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
 * Every coordinator of a node, from its innermost to its outermost, is measured in the parent's frame with its own position and size,
 * so padding, scroll offset and scroll direction cannot skew the result.
 * Skips the step from content to a horizontal scroll area (matched by layout node identity), whose content may legitimately be wider,
 * and every coordinator of the scroll area inside its viewport: the innermost one and the modifiers placed after `horizontalScroll`, such as content padding.
 */
private fun assertInsideAncestors(text: String, start: LayoutInfo, scrolled: List<LayoutInfo>) {
    var child = start
    while (true) {
        val parent = child.parentInfo ?: return
        if (scrolled.any { it === parent }) {
            child = parent
            continue
        }
        val insideViewport = if (scrolled.any { it === child }) child.insideScrollViewport() else emptyList()
        var coordinator: LayoutCoordinates? = child.coordinates
        while (coordinator != null && coordinator !== parent.coordinates) {
            if (insideViewport.none { it === coordinator }) {
                val left = parent.coordinates.localPositionOf(coordinator, Offset.Zero).x
                val right = left + coordinator.size.width
                // One pixel of slack for the rounding of weighted widths.
                assertTrue("$text cut in width: $left..$right outside 0..${parent.coordinates.size.width}", left >= -1 && right <= parent.coordinates.size.width + 1)
            }
            coordinator = coordinator.parentCoordinates
        }
        child = parent
    }
}

/**
 * Coordinators of a scroll area that sit inside its viewport: the innermost one and every modifier after the horizontal scrolling layout.
 * That layout is the last `ScrollingLayoutElement` (internal, matched by simple name) whose inner neighbour is wider than it:
 * a vertical one inside it never is, one outside it is skipped by the last pick, and a lazy list has none, so everything is checked there. A Compose rename makes the scroll tests fail, not skip silently.
 */
private fun LayoutInfo.insideScrollViewport(): List<LayoutCoordinates> {
    val infos = getModifierInfo()
    val inner = infos.map { it.coordinates } + coordinates
    val scrolling = infos.indices.lastOrNull { infos[it].modifier.javaClass.simpleName == "ScrollingLayoutElement" && inner[it + 1].size.width > inner[it].size.width }
        ?: return emptyList()
    return listOf(coordinates) + infos.drop(scrolling + 1).map { it.coordinates }
}
