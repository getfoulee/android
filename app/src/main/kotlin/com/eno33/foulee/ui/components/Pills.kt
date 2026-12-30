package com.eno33.foulee.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.eno33.foulee.ui.theme.FouleeColors
import com.eno33.foulee.ui.theme.FouleeTheme

/** The gradient of the primary pill, shared with the selected day chip: CSS `linear-gradient(135deg, ...)` of the drawings. */
internal val FouleeColors.pillGradient: Brush get() = Css135Gradient(pillStart, pillEnd)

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

private const val DISABLED_ALPHA = 0.4f

/** Gradient pill of `design/TOKENS.md`. Full width of its parent, grows with the text. */
@Composable
fun PrimaryPill(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val colors = FouleeTheme.colors
    Pill(text, colors.pillText, colors.pillGradient, onClick, modifier, enabled)
}

/** Quiet pill, same sizes as [PrimaryPill]. */
@Composable
fun SecondaryPill(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val colors = FouleeTheme.colors
    Pill(text, colors.ink, SolidColor(colors.quietControl), onClick, modifier, enabled)
}

@Composable
private fun Pill(
    text: String,
    textColor: Color,
    fill: Brush,
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .heightIn(min = FouleeTheme.space.pillHeight)
            .clip(FouleeTheme.shapes.full)
            .background(fill)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = FouleeTheme.type.headline, color = textColor, textAlign = TextAlign.Center)
    }
}
