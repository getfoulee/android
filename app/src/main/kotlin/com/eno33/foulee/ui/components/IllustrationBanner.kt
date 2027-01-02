package com.eno33.foulee.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.width
import com.eno33.foulee.ui.theme.FouleeTheme

private const val RATIO_WIDTH = 432f
private const val RATIO_HEIGHT = 176f

// Above this font scale the texts wrap at full size and the card grows (iOS #1420); below, they shrink to fit.
private const val WRAP_FROM_FONT_SCALE = 1.3f
private const val MIN_TEXT_SCALE = 0.6f

/** What the banner paints: a sport picture, or without one a tint. A picture has no tint to ignore. */
sealed interface BannerArt {
    data class Picture(@DrawableRes val id: Int) : BannerArt
    data class Tint(val color: Color) : BannerArt
}

/**
 * The sport picture of `design/screens/Main.png` ("Dernière sortie"): the [art] picture cropped to a 432 x 176 card,
 * the panorama shade, then [eyebrow], [title] and [line] at the bottom left. A [BannerArt.Tint] shows its colour as a 35 % to 80 % gradient.
 * [titleStyle] and [titleWidth] draw the first-day card (28/34 title wrapping in 220 dp). It reads [contentDescription] only; the picture is decoration.
 */
@Composable
fun IllustrationBanner(
    art: BannerArt,
    eyebrow: String,
    title: String,
    line: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    titleStyle: TextStyle = FouleeTheme.type.largeTitle,
    titleWidth: Dp = Dp.Unspecified,
) {
    val wrap = LocalDensity.current.fontScale > WRAP_FROM_FONT_SCALE
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    // No picture: iOS `SportPanorama.fallback`, the tint from 35 % to 80 % opacity, leading to trailing.
    val fallback = when (art) {
        is BannerArt.Picture -> Modifier
        is BannerArt.Tint -> {
            val from = art.color.copy(alpha = 0.35f)
            val to = art.color.copy(alpha = 0.8f)
            Modifier.background(Brush.horizontalGradient(if (rtl) listOf(to, from) else listOf(from, to)))
        }
    }
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .clip(FouleeTheme.shapes.card)
            .then(fallback)
            .clearAndSetSemantics { this.contentDescription = contentDescription },
    ) {
        Box(Modifier.fillMaxWidth().heightIn(min = maxWidth * (RATIO_HEIGHT / RATIO_WIDTH))) {
            when (art) {
                is BannerArt.Picture ->
                    Image(painterResource(art.id), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
                is BannerArt.Tint -> Unit
            }
            Box(
                Modifier.matchParentSize().background(panoramaShade()),
            )
            Column(Modifier.align(Alignment.BottomStart).padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                BannerText(eyebrow.uppercase(), FouleeTheme.type.eyebrow, wrap)
                BannerText(title, titleStyle, wrap || titleWidth != Dp.Unspecified, Modifier.width(titleWidth))
                if (line != null) BannerText(line, FouleeTheme.type.headline, wrap)
            }
        }
    }
}

@Composable
private fun BannerText(text: String, style: TextStyle, wrap: Boolean, modifier: Modifier = Modifier) {
    // Shadow offset and blur are pixels: convert the iOS points (y 1, radius 4) with the density.
    val scale = LocalDensity.current.density
    val shadow = Shadow(FouleeTheme.colors.panoramaShade.copy(alpha = 0.8f), Offset(0f, scale), 4f * scale)
    val color = FouleeTheme.colors.onIllustration
    val styled = style.copy(shadow = shadow)
    if (wrap) {
        Text(text, modifier, style = styled, color = color)
    } else {
        Text(
            text,
            style = styled,
            color = color,
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(minFontSize = style.fontSize * MIN_TEXT_SCALE, maxFontSize = style.fontSize),
        )
    }
}

/** The shade over an illustration, `design/TOKENS.md`: it sits behind the leading edge, so it mirrors in RTL (iOS `.leading`). */
@Composable
internal fun panoramaShade(): Brush {
    val shade = FouleeTheme.colors.panoramaShade
    val clear = shade.copy(alpha = 0f)
    return if (LocalLayoutDirection.current == LayoutDirection.Rtl) {
        Brush.horizontalGradient(0.2f to clear, 0.6f to shade.copy(alpha = 0.75f), 1f to shade.copy(alpha = 0.85f))
    } else {
        Brush.horizontalGradient(0f to shade.copy(alpha = 0.85f), 0.4f to shade.copy(alpha = 0.75f), 0.8f to clear)
    }
}
