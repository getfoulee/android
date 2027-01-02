package com.eno33.foulee.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush

/** One field per role of `design/TOKENS.md`, "Colours". The `hero*` roles and the pill are the same in both themes. */
@Immutable
data class FouleeColors(
    val background: Color,
    val ink: Color,
    val secondaryText: Color,
    val card: Color,
    val quietControl: Color,
    val pillStart: Color,
    val pillEnd: Color,
    val pillText: Color,
    val accent: Color,
    val accentEnd: Color,
    val accentText: Color,
    val minutes: Color,
    val minutesText: Color,
    val steps: Color,
    val success: Color,
    val successText: Color,
    val danger: Color,
    val water: Color,
    val track: Color,
    /** Outline of the upcoming, rest and unselected day chips, read from the drawings: TOKENS has no role for it. */
    val outline: Color,
    /** Unselected goal chip outline: light from `Objectif.html`; dark is iOS `FouleeColor.hairline` (gray at 25 %), no drawing. */
    val goalOutline: Color,
    /** Step dots still ahead: `ChoixSports.html` in light; dark is the quiet control, as iOS `controlFill`. */
    val stepAhead: Color,
    val heroCard: Color,
    val heroTrack: Color,
    val highlight: Color,
    val heroMinutes: Color,
    val heroSteps: Color,
    /** Glyph of the distance in the day figures row: the cycling colour of `design/TOKENS.md`, "Sports". */
    val distanceGlyph: Color,
    /** Tint of a session row by sport family, `design/TOKENS.md` "Sports": running, walking and snow, hiking, cycling, and strength. */
    val sportRun: Color,
    val sportWalk: Color,
    val sportHike: Color,
    val sportRide: Color,
    val sportStrength: Color,
    /** Glyph of the calories in the day figures row: the flame of `design/html/Main.html`. */
    val caloriesGlyph: Color,
    /** Tint of an outing whose sport has no name: iOS `ActivityPalette.neutral`, SwiftUI `Color.gray` (system gray). */
    val neutralTint: Color,
    /** Tint of the À propos row icon: `Reglages.html` in light; the drawing has no dark, so it is the secondary text there. */
    val aboutTint: Color,
    /** Tint of the Autorisations row icon: `Reglages.html` in light; the drawing has no dark, so it is kept. */
    val accessTint: Color,
    /** Tint of the Affichage row icon: `Reglages.html` in light; the drawing has no dark, so it is kept. */
    val displayTint: Color,
    /** Rule between the rows of a settings card: `ReglageApropos.html` in light; no dark drawing, so the track colour. */
    val divider: Color,
    val panoramaShade: Color,
    /** Text over a picture (the illustration banner): white in both themes, like the HTML drawings. */
    val onIllustration: Color,
    /** Thumb of the Settings goals sliders: white with a shadow in both themes, `ReglageObjectifs.html`. */
    val sliderThumb: Color,
)

val LightColors = FouleeColors(
    background = Color(0xFFFBF7F0),
    ink = Color(0xFF241731),
    secondaryText = Color(0xFF5F566B),
    card = Color(0xFFFFFFFF),
    quietControl = Color(0xFFEFE9E2),
    pillStart = Color(0xFFFF6036),
    pillEnd = Color(0xFFF2502A),
    pillText = Color(0xFF241731),
    accent = Color(0xFF7254D6),
    accentEnd = Color(0xFF6A4BD0),
    accentText = Color(0xFF6A4BD0),
    minutes = Color(0xFFE8521F),
    minutesText = Color(0xFFB83A14),
    steps = Color(0xFF7254D6),
    success = Color(0xFF239F42),
    successText = Color(0xFF15632A),
    danger = Color(0xFFC01E43),
    water = Color(0xFF30B0C7),
    track = Color(0xFFE9E1DC),
    outline = Color(0xFFB5ADB4),
    goalOutline = Color(0xFFC9C1C6),
    stepAhead = Color(0xFFD9D0C7),
    heroCard = Color(0xFF241731),
    heroTrack = Color(0xFF48374E),
    highlight = Color(0xFFFFE67B),
    heroMinutes = Color(0xFFFF6036),
    heroSteps = Color(0xFFC5AFFF),
    distanceGlyph = Color(0xFF0050A5),
    sportRun = Color(0xFFD96C00),
    sportWalk = Color(0xFF0097B7),
    sportHike = Color(0xFF239F42),
    sportRide = Color(0xFF0050A5),
    sportStrength = Color(0xFF3230DF),
    caloriesGlyph = Color(0xFF894000),
    panoramaShade = Color(0xFF1A0E2E),
    neutralTint = Color(0xFF8E8E93),
    aboutTint = Color(0xFF6B6570),
    accessTint = Color(0xFFD96C00),
    displayTint = Color(0xFF5E5CE6),
    divider = Color(0xFFD9D2CF),
    onIllustration = Color(0xFFFFFFFF),
    sliderThumb = Color(0xFFFFFFFF),
)

// TOKENS gives one dark value for the accent gradient and the success text: both repeat it.
private val DarkSecondaryText = Color(0xFFB8AEC4)
private val DarkTrack = Color(0xFF40354A)
private val DarkQuiet = Color(0xFF33273F)

val DarkColors = LightColors.copy(
    background = Color(0xFF17101F),
    ink = Color(0xFFFBF7F0),
    secondaryText = DarkSecondaryText,
    aboutTint = DarkSecondaryText,
    divider = DarkTrack,
    card = Color(0xFF241731),
    quietControl = DarkQuiet,
    accent = Color(0xFFC5AFFF),
    accentEnd = Color(0xFFC5AFFF),
    accentText = Color(0xFFC5AFFF),
    minutes = Color(0xFFFF6036),
    minutesText = Color(0xFFFF7A55),
    steps = Color(0xFFC5AFFF),
    success = Color(0xFF30D158),
    successText = Color(0xFF30D158),
    danger = Color(0xFFFF5C7A),
    water = Color(0xFF40C8E0),
    track = DarkTrack,
    outline = Color(0xFF6B5F76),
    goalOutline = Color(0x408E8E93),
    stepAhead = DarkQuiet,
    distanceGlyph = Color(0xFF4DA3FF),
    sportRun = Color(0xFFFF9F0A),
    sportWalk = Color(0xFF64D2FF),
    sportHike = Color(0xFF30D158),
    sportRide = Color(0xFF4DA3FF),
    sportStrength = Color(0xFF8E8CFF),
    caloriesGlyph = Color(0xFFFF9F0A),
)

/** The gradient of the primary pill, shared with the selected day chip: CSS `linear-gradient(135deg, ...)` of the drawings. */
val FouleeColors.pillGradient: Brush get() = Css135Gradient(pillStart, pillEnd)

/** The accent gradient of a ticked sport row, same angle as [pillGradient]. */
val FouleeColors.accentGradient: Brush get() = Css135Gradient(accent, accentEnd)

/** Runs toward the bottom right at 45 degrees, its length reaching both corners, as CSS does for 135deg whatever the box. */
private data class Css135Gradient(val start: Color, val end: Color) : ShaderBrush() {
    override fun createShader(size: Size): Shader {
        val half = (size.width + size.height) * SQRT_HALF / 2
        val axis = Offset(SQRT_HALF, SQRT_HALF) * half
        val center = Offset(size.width / 2, size.height / 2)
        return LinearGradientShader(center - axis, center + axis, listOf(start, end))
    }
}

private const val SQRT_HALF = 0.70710678f
