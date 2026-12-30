package com.eno33.foulee.ui.home

import androidx.activity.compose.setContent
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import com.eno33.foulee.domain.LastOuting
import com.eno33.foulee.ui.PrivacyActivity
import com.eno33.foulee.ui.theme.FouleeTheme
import com.eno33.foulee.ui.theme.LightColors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** A session of a sport Foulée cannot name shows the neutral gradient, not the hero card colour. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "en-w400dp-h400dp-notnight-mdpi")
class LastOutingBannerTest {
    @get:Rule
    val rule = createAndroidComposeRule<PrivacyActivity>()

    @Test
    fun `a null sport draws the neutral gradient`() {
        val now = Instant.parse("2026-12-30T12:00:00Z")
        val outing = LastOuting(sport = null, start = now.minusSeconds(3600), activeMinutes = 30)
        rule.runOnUiThread {
            rule.activity.setContent {
                FouleeTheme { LastOutingBanner(outing, LocalDate.of(2026, 12, 30), ZoneOffset.UTC) }
            }
        }
        val pixels = rule.onRoot().captureToImage().toPixelMap()
        // Far right of the banner, the shade is gone: the tint is at about 80 % minus the gradient slope.
        val actual = pixels[pixels.width * 99 / 100, pixels.height / 4]
        val expected = LightColors.neutralTint.copy(alpha = 0.8f - 0.45f * 0.01f).compositeOver(LightColors.background)
        assertEquals(expected.red, actual.red, 0.03f)
        assertEquals(expected.green, actual.green, 0.03f)
        assertEquals(expected.blue, actual.blue, 0.03f)
    }
}
