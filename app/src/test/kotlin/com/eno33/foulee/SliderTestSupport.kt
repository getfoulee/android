package com.eno33.foulee

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.ComposeTestRule

/** Finds a `ValueSlider` by its range semantics. Shared by the slider and goal screen tests. */
val sliderMatcher: SemanticsMatcher = SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)

/** Sets the slider to [value] through its accessibility action. Fails when the slider has no such action. */
fun ComposeTestRule.setSliderProgress(value: Float, matcher: SemanticsMatcher = sliderMatcher) {
    val action = checkNotNull(onNode(matcher).fetchSemanticsNode().config[SemanticsActions.SetProgress].action) {
        "the slider has no SetProgress action"
    }
    runOnUiThread { action(value) }
    waitForIdle()
}
