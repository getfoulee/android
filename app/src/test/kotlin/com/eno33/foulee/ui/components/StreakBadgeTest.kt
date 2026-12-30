package com.eno33.foulee.ui.components

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.eno33.foulee.assertNoTextCut
import com.eno33.foulee.ui.PrivacyActivity
import com.eno33.foulee.ui.theme.FouleeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Real font metrics (NATIVE): the badge text must stay whole at font scale 2. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "fr-w412dp-h915dp-notnight-mdpi")
class StreakBadgeTest {
    @get:Rule
    val rule = createAndroidComposeRule<PrivacyActivity>()

    @Test
    fun `streak badge stays on one line at font scale 2 in a narrow box`() {
        rule.runOnUiThread {
            rule.activity.setContent {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                    FouleeTheme { Box(Modifier.width(100.dp)) { StreakBadge("30+ j", "30 jours") } }
                }
            }
        }
        assertEquals(1, rule.assertNoTextCut(expected = 1).single().lineCount)
    }
}
