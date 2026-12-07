package com.cookie.glyphreceiver

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color

/**
 * Draws a 25x25 frame (0..2047) the way the Phone (3) shows it: square LEDs inside a circle.
 * Off LEDs stay faintly visible so the matrix shape reads even when it's blank.
 */
@Composable
fun DotMatrix(frame: IntArray?, modifier: Modifier = Modifier, offColor: Color = Color(0xFF1E1E1E)) {
    Canvas(modifier.aspectRatio(1f)) {
        val cell = size.minDimension / 25f
        val gap = cell * 0.08f
        for (r in 0 until 25) for (c in 0 until 25) {
            val dr = r - 12
            val dc = c - 12
            if (dr * dr + dc * dc > 156) continue // outside the round matrix (radius 12.5)
            val v = ((frame?.getOrNull(r * 25 + c) ?: 0) / 2047f).coerceIn(0f, 1f)
            drawRect(
                color = if (v > 0f) Color.White.copy(alpha = 0.25f + 0.75f * v) else offColor,
                topLeft = Offset(c * cell + gap, r * cell + gap),
                size = Size(cell - 2 * gap, cell - 2 * gap)
            )
        }
    }
}
