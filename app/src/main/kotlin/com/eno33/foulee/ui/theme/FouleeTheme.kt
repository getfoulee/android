package com.eno33.foulee.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

private val LocalColors = staticCompositionLocalOf { LightColors }
private val LocalType = staticCompositionLocalOf { FouleeType() }
private val LocalShapes = staticCompositionLocalOf { FouleeShapes() }
private val LocalSpace = staticCompositionLocalOf { FouleeSpace() }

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
        onTertiary = onAccent,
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

/** Light or dark from the system. No dynamic colour: the palette is ours (`design/TOKENS.md`). */
@Composable
fun FouleeTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val colors = if (dark) DarkColors else LightColors
    val type = FouleeType()
    CompositionLocalProvider(
        LocalColors provides colors,
        LocalType provides type,
    ) {
        MaterialTheme(colorScheme = colors.toMaterial(dark), typography = type.toMaterial(), content = content)
    }
}
