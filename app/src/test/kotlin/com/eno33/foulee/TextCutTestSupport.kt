package com.eno33.foulee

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
 * Fails when any text is cut: a line reaching past its node or a layout taller than its node.
 * `didOverflowWidth` is not used: it compares with the constraint and is true for any text narrower than its box.
 * Line width, not the right edge: a centred line has its right edge past its node. Returns the layouts so the caller can add its own checks. [expected] is the number of texts, when it matters.
 */
fun ComposeTestRule.assertNoTextCut(expected: Int? = null): List<TextLayoutResult> {
    val nodes = textNodes()
    if (expected != null) assertEquals(expected, nodes.size) else assertTrue(nodes.isNotEmpty())
    return nodes.map { node ->
        val layout = node.textLayout()
        val text = layout.layoutInput.text
        val widest = (0 until layout.lineCount).maxOf { layout.getLineRight(it) - layout.getLineLeft(it) }
        // One pixel of slack for the rounding of weighted widths.
        assertTrue("$text cut in width: $widest > ${node.size.width}", widest <= node.size.width + 1)
        assertFalse("$text cut in height", layout.didOverflowHeight)
        layout
    }
}
