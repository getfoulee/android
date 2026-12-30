package com.eno33.foulee.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

private val LocalColors = staticCompositionLocalOf { LightColors }
private val LocalType = staticCompositionLocalOf { FouleeType() }
internal val LocalShapes = staticCompositionLocalOf { FouleeShapes() }
internal val LocalSpace = staticCompositionLocalOf { FouleeSpace() }

/**
 * Foulée tokens. Stock Material `Card` reads `shapes.medium`, which is the `inner` radius here (16 dp), not the `card` radius
 * (22 dp), and `extraSmall` stays at the Material default of 4 dp: screens must use [FouleeTheme.shapes], not these.
 * Checked in the material3 1.5.0 sources (`Card.kt`, `FilledCardTokens.kt`, `Shapes.kt`).
 */
object FouleeTheme {
    val colors: FouleeColors @Composable @ReadOnlyComposable get() = LocalColors.current
    val type: FouleeType @Composable @ReadOnlyComposable get() = LocalType.current
    val shapes: FouleeShapes @Composable @ReadOnlyComposable get() = LocalShapes.current
    val space: FouleeSpace @Composable @ReadOnlyComposable get() = LocalSpace.current
}

internal fun FouleeColors.toMaterial(dark: Boolean): ColorScheme {
    val onAccent = if (dark) background else card
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = quietControl,
        onPrimaryContainer = ink,
        secondary = accentText,
        onSecondary = onAccent,
        secondaryContainer = quietControl,
        onSecondaryContainer = ink,
        tertiary = minutes,
        onTertiary = pillText,
        background = background,
        onBackground = ink,
        surface = background,
        onSurface = ink,
        surfaceVariant = quietControl,
        onSurfaceVariant = secondaryText,
        surfaceTint = accent,
        surfaceBright = card,
        surfaceDim = background,
        surfaceContainerLowest = card,
        surfaceContainerLow = card,
        surfaceContainer = card,
        surfaceContainerHigh = quietControl,
        surfaceContainerHighest = quietControl,
        error = danger,
        onError = onAccent,
        outline = secondaryText,
        outlineVariant = track,
    )
}

internal fun FouleeType.toMaterial() = Typography(
    displayLarge = display,
    displayMedium = display,
    displaySmall = display,
    headlineLarge = largeTitle,
    headlineMedium = title2,
    headlineSmall = title3,
    titleLarge = title2,
    titleMedium = title3,
    titleSmall = headline,
    bodyLarge = body,
    bodyMedium = callout,
    bodySmall = footnote,
    labelLarge = headline,
    labelMedium = subheadline,
    labelSmall = caption,
)

internal fun FouleeShapes.toMaterial() = Shapes(
    small = chip,
    medium = inner,
    large = card,
    extraLarge = hero,
)

private val Type = FouleeType()
private val Radii = FouleeShapes()
private val Space = FouleeSpace()
private val MaterialType = Type.toMaterial()
private val MaterialShapes = Radii.toMaterial()
private val LightScheme = LightColors.toMaterial(dark = false)
private val DarkScheme = DarkColors.toMaterial(dark = true)

/** Light or dark from the system. No dynamic colour: the palette is ours (`design/TOKENS.md`). */
@Composable
fun FouleeTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    CompositionLocalProvider(
        LocalColors provides if (dark) DarkColors else LightColors,
        LocalType provides Type,
        LocalShapes provides Radii,
        LocalSpace provides Space,
    ) {
        MaterialTheme(
            colorScheme = if (dark) DarkScheme else LightScheme,
            typography = MaterialType,
            shapes = MaterialShapes,
            content = content,
        )
    }
}
