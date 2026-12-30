package com.eno33.foulee.ui.components

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.dp
import com.eno33.foulee.ui.PrivacyActivity
import com.eno33.foulee.ui.theme.FouleeTheme
import com.eno33.foulee.ui.theme.LightColors
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Without a picture the banner is the tint from 35 % to 80 % opacity, as iOS `SportPanorama.fallback`. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h400dp-mdpi")
class IllustrationBannerTintTest {
    @get:Rule
    val rule = createAndroidComposeRule<PrivacyActivity>()

    @Test
    fun `no picture draws the neutral gradient up to 80 percent at the trailing edge`() {
        val tint = LightColors.neutralTint
        rule.runOnUiThread {
            rule.activity.setContent {
                FouleeTheme { IllustrationBanner(null, tint, "Last session", "Session", null, "Session", Modifier.width(300.dp)) }
            }
        }
        val image = rule.onNodeWithContentDescription("Session").captureToImage().toPixelMap()
        val right = image[image.width * 99 / 100, image.height / 2]
        val expected = tint.copy(alpha = 0.8f - 0.45f * 0.01f).compositeOver(LightColors.background)
        assertEquals(expected.red, right.red, 0.02f)
        assertEquals(expected.green, right.green, 0.02f)
        assertEquals(expected.blue, right.blue, 0.02f)
    }
}
