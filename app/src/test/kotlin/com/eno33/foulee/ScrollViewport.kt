package com.eno33.foulee

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.Density
import org.junit.Assert.assertTrue

/** Renders [content] at [fontScale]; null keeps the scale of the host. */
@Composable
fun WithFontScale(fontScale: Float?, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale ?: density.fontScale), content = content)
}

/** The vertical scroll viewport of a first-launch page. */
fun ComposeTestRule.scrollViewport(): SemanticsNodeInteraction =
    onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))

/** Scrolls the viewport to half of its range, where only a gap outside the scroll is still visible. */
fun ComposeTestRule.scrollViewportToMiddle() {
    val viewport = scrollViewport()
    val max = viewport.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].maxValue()
    assertTrue("content must overflow for this guard to mean anything", max > 0f)
    viewport.performSemanticsAction(SemanticsActions.ScrollBy) { check(it(0f, max / 2)) }
    waitForIdle()
}
