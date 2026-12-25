package com.xp2z.backbeat.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.xp2z.backbeat.MatrixFont
import com.xp2z.backbeat.MatrixRenderer

/**
 * The real toy frame drawn as round LEDs. Consecutive frames are blended over
 * ~120 ms so the preview looks continuous even though frames arrive at 10 fps.
 */
@Composable
fun MatrixPreview(frame: IntArray, description: String, modifier: Modifier = Modifier, size: Dp = 248.dp) {
    val from = remember { IntArray(MatrixRenderer.MATRIX_CELL_COUNT) }
    val to = remember { IntArray(MatrixRenderer.MATRIX_CELL_COUNT) }
    val blend = remember { Animatable(1f) }
    LaunchedEffect(frame) {
        val t = blend.value
        for (i in from.indices) from[i] = (from[i] + (to[i] - from[i]) * t).toInt()
        frame.copyInto(to)
        blend.snapTo(0f)
        blend.animateTo(1f, tween(120, easing = LinearEasing))
    }

    val off = MaterialTheme.colorScheme.outline
    val on = MaterialTheme.colorScheme.onBackground
    Canvas(modifier.size(size).semantics { contentDescription = description }) {
        val t = blend.value
        drawMatrix(off, on) { i -> from[i] + (to[i] - from[i]) * t }
    }
}

/** A plain dot matrix without blending, for small previews that redraw every frame. */
@Composable
fun DotMatrix(frame: IntArray, modifier: Modifier = Modifier) {
    val off = MaterialTheme.colorScheme.outline
    val on = MaterialTheme.colorScheme.onBackground
    Canvas(modifier) { drawMatrix(off, on) { frame[it].toFloat() } }
}

private inline fun DrawScope.drawMatrix(off: Color, on: Color, brightness: (Int) -> Float) {
    val n = MatrixRenderer.MATRIX_SIZE
    val pitch = size.minDimension / n
    val radius = pitch * 0.36f
    for (row in 0 until n) for (col in 0 until n) {
        if (!MatrixRenderer.isWithinCircle(row, col)) continue
        val v = brightness(row * n + col) / MatrixRenderer.MAX_BRIGHTNESS
        drawCircle(
            color = lerp(off, on, v.coerceIn(0f, 1f)),
            radius = radius,
            center = Offset((col + 0.5f) * pitch, (row + 0.5f) * pitch),
        )
    }
}

/** "BACKBEAT" in the matrix font; the dots sweep in from the left once, ending on a red dot. */
@Composable
fun DotWordmark(modifier: Modifier = Modifier, pitch: Dp = 4.dp) {
    val text = remember { MatrixFont.normalize("Backbeat") }
    val width = MatrixFont.widthOf(text) + 2 // gap + red dot
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(Unit) { reveal.animateTo(1f, tween(1100, easing = FastOutSlowInEasing)) }

    val color = MaterialTheme.colorScheme.onBackground
    Canvas(modifier.size(pitch * width, pitch * MatrixFont.HEIGHT)) {
        val p = pitch.toPx()
        val r = p * 0.38f
        val front = reveal.value * (width + SWEEP_SOFTNESS)
        fun alphaAt(x: Int) = ((front - x) / SWEEP_SOFTNESS).coerceIn(0f, 1f)
        for (y in 0 until MatrixFont.HEIGHT) for (x in 0 until width - 2) {
            if (!MatrixFont.isLit(text, x, y)) continue
            drawCircle(color, r, Offset((x + 0.5f) * p, (y + 0.5f) * p), alpha = alphaAt(x))
        }
        val dotX = width - 1
        drawCircle(Accent, r, Offset((dotX + 0.5f) * p, (MatrixFont.HEIGHT - 0.5f) * p), alpha = alphaAt(dotX))
    }
}

private const val SWEEP_SOFTNESS = 8f
