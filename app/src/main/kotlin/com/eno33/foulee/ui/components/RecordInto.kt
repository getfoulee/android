package com.eno33.foulee.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer

/**
 * Records what a composable draws into [layer] while still drawing it; read the result with `layer.toImageBitmap()`.
 * `record` sizes the layer from the DrawScope by default (ui-graphics-android 1.13.1 bytecode: `getSize` then `toIntSize`).
 */
fun Modifier.recordInto(layer: GraphicsLayer): Modifier = drawWithContent {
    layer.record { this@drawWithContent.drawContent() }
    drawLayer(layer)
}
