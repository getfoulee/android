package com.eno33.foulee.ui

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals

/** Pixels are compared to a computed colour within a tolerance, since gradient slopes and rasterising blur them. */
fun assertColorNear(expected: Color, actual: Color, tolerance: Float = 0.03f) {
    assertEquals("red", expected.red, actual.red, tolerance)
    assertEquals("green", expected.green, actual.green, tolerance)
    assertEquals("blue", expected.blue, actual.blue, tolerance)
}
