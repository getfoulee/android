package com.eno33.foulee.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/** Radii of `design/TOKENS.md`, "Shape and space". */
@Immutable
data class FouleeShapes(
    val hero: RoundedCornerShape = RoundedCornerShape(28.dp),
    val card: RoundedCornerShape = RoundedCornerShape(22.dp),
    val inner: RoundedCornerShape = RoundedCornerShape(16.dp),
    val chip: RoundedCornerShape = RoundedCornerShape(12.dp),
    /** Bars of the week chart: the kept bar and the flat mark. */
    val recapBar: RoundedCornerShape = RoundedCornerShape(7.dp),
    val recapFlatBar: RoundedCornerShape = RoundedCornerShape(2.dp),
    val full: Shape = CircleShape,
)
