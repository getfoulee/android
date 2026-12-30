package com.eno33.foulee.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.setContent
import com.eno33.foulee.ui.PrivacyActivity
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "notnight")
class FouleeThemeTest {
    @get:Rule
    val rule = createAndroidComposeRule<PrivacyActivity>()

    private fun hex(v: Int) = Color(0xFF000000.toInt() or v)

    @Test
    fun `light palette has the TOKENS values`() {
        val c = LightColors
        assertEquals(
            listOf(
                0xFBF7F0, 0x241731, 0x5F566B, 0xFFFFFF, 0xEFE9E2, 0xFF6036, 0xF2502A, 0x241731, 0x7254D6, 0x6A4BD0,
                0x6A4BD0, 0xE8521F, 0xB83A14, 0x7254D6, 0x239F42, 0x15632A, 0xC01E43, 0x30B0C7, 0xE9E1DC,
                0x241731, 0x48374E, 0xFFE67B, 0xFF6036, 0xC5AFFF, 0x1A0E2E,
            ).map(::hex),
            listOf(
                c.background, c.ink, c.secondaryText, c.card, c.quietControl, c.pillStart, c.pillEnd, c.pillText,
                c.accent, c.accentEnd, c.accentText, c.minutes, c.minutesText, c.steps, c.success, c.successText,
                c.danger, c.water, c.track, c.heroCard, c.heroTrack, c.highlight, c.heroMinutes, c.heroSteps,
                c.panoramaShade,
            ),
        )
    }

    @Test
    fun `dark palette has the TOKENS values and keeps the same roles`() {
        val c = DarkColors
        assertEquals(
            listOf(
                0x17101F, 0xFBF7F0, 0xB8AEC4, 0x241731, 0x33273F, 0xFF6036, 0xF2502A, 0x241731, 0xC5AFFF, 0xC5AFFF,
                0xC5AFFF, 0xFF6036, 0xFF7A55, 0xC5AFFF, 0x30D158, 0x30D158, 0xFF5C7A, 0x40C8E0, 0x40354A,
                0x241731, 0x48374E, 0xFFE67B, 0xFF6036, 0xC5AFFF, 0x1A0E2E,
            ).map(::hex),
            listOf(
                c.background, c.ink, c.secondaryText, c.card, c.quietControl, c.pillStart, c.pillEnd, c.pillText,
                c.accent, c.accentEnd, c.accentText, c.minutes, c.minutesText, c.steps, c.success, c.successText,
                c.danger, c.water, c.track, c.heroCard, c.heroTrack, c.highlight, c.heroMinutes, c.heroSteps,
                c.panoramaShade,
            ),
        )
    }

    @Test
    fun `the neutral tint is the iOS system gray in both themes`() {
        assertEquals(hex(0x8E8E93), LightColors.neutralTint)
        assertEquals(hex(0x8E8E93), DarkColors.neutralTint)
    }

    @Test
    fun `every style is DM Sans with the TOKENS size, line and weight`() {
        val t = FouleeType()
        val expected = listOf(
            Triple(t.largeTitle, 34 to 41, FontWeight.Bold),
            Triple(t.title1, 28 to 34, FontWeight.Bold),
            Triple(t.title2, 22 to 28, FontWeight.Bold),
            Triple(t.title3, 20 to 25, FontWeight.Bold),
            Triple(t.headline, 17 to 22, FontWeight.Bold),
            Triple(t.body, 17 to 22, FontWeight.Normal),
            Triple(t.callout, 16 to 21, FontWeight.Normal),
            Triple(t.subheadline, 15 to 20, FontWeight.Normal),
            Triple(t.footnote, 13 to 18, FontWeight.Normal),
            Triple(t.caption, 12 to 16, FontWeight.Normal),
            Triple(t.eyebrow, 13 to 18, FontWeight.Bold),
        )
        for ((style, size, weight) in expected) {
            assertEquals(DmSans, style.fontFamily)
            assertEquals(size.first.sp, style.fontSize)
            assertEquals(size.second.sp, style.lineHeight)
            assertEquals(weight, style.fontWeight)
        }
        assertEquals(DmSans, t.display.fontFamily)
        assertEquals(FontWeight.Bold, t.display.fontWeight)
        assertEquals(1.2.sp, t.eyebrow.letterSpacing)
        assertEquals(DmSans, t.displayGoal.fontFamily)
        assertEquals(44.sp, t.displayGoal.fontSize)
        assertEquals(52.sp, t.displayGoal.lineHeight)
        assertEquals("tnum", t.displayGoal.fontFeatureSettings)
        assertEquals(FontWeight.Bold, t.displayGoal.fontWeight)
    }

    @Test
    fun `shapes and space have the TOKENS values`() {
        val s = FouleeSpace()
        assertEquals(listOf(20, 24, 20, 16, 8, 56, 48, 58, 48).map { it.dp },
            listOf(s.gutter, s.onboardingGutter, s.sectionGap, s.cardGap, s.tightGap, s.pillHeight, s.roundButton, s.roundButtonBesidePill, s.touchTarget))
        val r = FouleeShapes()
        assertEquals(listOf(28, 22, 16, 12).map { RoundedCornerShape(it.dp) }, listOf(r.hero, r.card, r.inner, r.chip))
        assertEquals(CircleShape, r.full)
    }

    @Test
    fun `material shapes and the provided tokens come from the theme`() {
        var shapes: Shapes? = null
        var space: FouleeSpace? = null
        var radii: FouleeShapes? = null
        var onTertiary: Color? = null
        rule.runOnUiThread { rule.activity.setContent {
            FouleeTheme {
                shapes = MaterialTheme.shapes
                space = FouleeTheme.space
                radii = FouleeTheme.shapes
                onTertiary = MaterialTheme.colorScheme.onTertiary
            }
        } }
        rule.waitForIdle()
        assertEquals(RoundedCornerShape(12.dp), shapes?.small)
        assertEquals(RoundedCornerShape(16.dp), shapes?.medium)
        assertEquals(RoundedCornerShape(22.dp), shapes?.large)
        assertEquals(RoundedCornerShape(28.dp), shapes?.extraLarge)
        assertEquals(FouleeSpace(), space)
        assertEquals(FouleeShapes(), radii)
        assertEquals(LightColors.pillText, onTertiary)
    }

    @Test
    fun `the theme provides its own shapes and space over any outer value`() {
        var space: FouleeSpace? = null
        var radii: FouleeShapes? = null
        rule.runOnUiThread { rule.activity.setContent {
            // Non-default values from outside: they leak through unless FouleeTheme provides its own.
            CompositionLocalProvider(LocalShapes provides FouleeShapes(card = RoundedCornerShape(1.dp)), LocalSpace provides FouleeSpace(gutter = 1.dp)) {
                FouleeTheme {
                    space = FouleeTheme.space
                    radii = FouleeTheme.shapes
                }
            }
        } }
        rule.waitForIdle()
        assertEquals(FouleeSpace(), space)
        assertEquals(FouleeShapes(), radii)
    }

    @Test
    fun `material components get our palette and type`() {
        var colors: FouleeColors? = null
        var scheme: androidx.compose.material3.ColorScheme? = null
        var body: androidx.compose.ui.text.TextStyle? = null
        rule.runOnUiThread { rule.activity.setContent {
            FouleeTheme {
                colors = FouleeTheme.colors
                scheme = MaterialTheme.colorScheme
                body = MaterialTheme.typography.bodyLarge
            }
        } }
        rule.waitForIdle()
        assertEquals(LightColors, colors)
        assertEquals(LightColors.background, scheme?.background)
        assertEquals(LightColors.ink, scheme?.onBackground)
        assertEquals(FouleeType().body, body)
    }

    @Test
    @Config(qualifiers = "night")
    fun `dark system gets the dark palette`() {
        var colors: FouleeColors? = null
        var background = Color.Unspecified
        var onTertiary = Color.Unspecified
        rule.runOnUiThread { rule.activity.setContent {
            FouleeTheme {
                colors = FouleeTheme.colors
                background = MaterialTheme.colorScheme.background
                onTertiary = MaterialTheme.colorScheme.onTertiary
            }
        } }
        rule.waitForIdle()
        assertEquals(DarkColors, colors)
        assertEquals(DarkColors.background, background)
        assertEquals(DarkColors.pillText, onTertiary)
    }

    @Test
    fun `font files and their licence are bundled`() {
        assertTrue(File("src/main/res/font/dm_sans_regular.ttf").length() > 0)
        assertTrue(File("src/main/res/font/dm_sans_bold.ttf").length() > 0)
        assertTrue(File("src/main/assets/licences/DMSans-OFL.txt").readText().contains("SIL Open Font License"))
    }
}
