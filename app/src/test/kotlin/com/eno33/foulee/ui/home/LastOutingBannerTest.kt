package com.eno33.foulee.ui.home

import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import com.eno33.foulee.domain.LastOuting
import com.eno33.foulee.ui.PrivacyActivity
import com.eno33.foulee.ui.assertColorNear
import com.eno33.foulee.ui.theme.DarkColors
import com.eno33.foulee.ui.theme.FouleeColors
import com.eno33.foulee.ui.theme.FouleeTheme
import com.eno33.foulee.ui.theme.LightColors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** A session of a sport Foulée cannot name shows the neutral gradient, not the hero card colour. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "en-w400dp-h400dp-mdpi")
class LastOutingBannerTest {
    @get:Rule
    val rule = createAndroidComposeRule<PrivacyActivity>()

    private fun assertNeutralGradient(colors: FouleeColors) {
        val now = Instant.parse("2026-12-30T12:00:00Z")
        val outing = LastOuting(sport = null, start = now.minusSeconds(3600), activeMinutes = 30)
        rule.runOnUiThread {
            rule.activity.setContent {
                FouleeTheme {
                    Box(Modifier.background(FouleeTheme.colors.background)) {
                        LastOutingBanner(outing, LocalDate.of(2026, 12, 30), ZoneOffset.UTC)
                    }
                }
            }
        }
        val pixels = rule.onRoot().captureToImage().toPixelMap()
        // Far right of the banner, the shade is gone: the tint is at about 80 % minus the gradient slope.
        val actual = pixels[pixels.width * 99 / 100, pixels.height / 4]
        val expected = colors.neutralTint.copy(alpha = 0.8f - 0.45f * 0.01f).compositeOver(colors.background)
        assertColorNear(expected, actual)
    }

    @Test
    @Config(qualifiers = "en-w400dp-h400dp-notnight-mdpi")
    fun `a null sport draws the neutral gradient`() = assertNeutralGradient(LightColors)

    @Test
    @Config(qualifiers = "en-w400dp-h400dp-night-mdpi")
    fun `a null sport draws the neutral gradient in dark`() = assertNeutralGradient(DarkColors)
}
