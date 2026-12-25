package com.lw.bubble.level.ui.level

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.lw.bubble.level.ui.theme.LevelTheme
import kotlin.math.min

private const val TUBE_RANGE_DEG = 8f   // angle mapped across the full tube travel
private const val DISH_RANGE_DEG = 6f   // angle mapped across the bullseye radius

/**
 * Sensor maths can produce NaN/Infinity (e.g. asin() of a value just over 1.0,
 * or dividing by a zero gravity vector). NaN survives coerceIn(), so sanitise first.
 */
private fun Float.safeDeg(): Float = if (isFinite()) this else 0f

private fun Offset.isUsable(): Boolean = x.isFinite() && y.isFinite()

private fun DrawScope.glossyBubble(center: Offset, radius: Float, color: Color) {
    // RadialGradient's native constructor throws IllegalArgumentException for a
    // NaN/Infinite center or radius, or a non-positive radius. Skip the frame instead.
    if (!radius.isFinite() || radius < 1f || !center.isUsable()) return

    drawCircle(color = color, radius = radius, center = center)
    // highlight for the glossy look
    val highlightRadius = radius * 0.9f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.55f), Color.Transparent),
            center = Offset(center.x - radius * 0.3f, center.y - radius * 0.35f),
            radius = highlightRadius,
        ),
        radius = highlightRadius,
        center = Offset(center.x - radius * 0.25f, center.y - radius * 0.3f),
    )
}

/** Horizontal tube level: bubble slides left/right with roll. */
@Composable
fun HorizontalTube(rollDeg: Float, isLevel: Boolean, modifier: Modifier = Modifier) {
    val c = LevelTheme.colors
    Box(modifier.fillMaxWidth().height(56.dp)) {
        Canvas(Modifier.fillMaxWidth().height(56.dp)) {
            if (size.width <= 0f || size.height <= 0f) return@Canvas
            val h = size.height
            val corner = h / 2f
            drawRoundRect(
                color = c.accent,
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(corner, corner),
            )
            // center reference marks
            val cx = size.width / 2f
            val markGap = h * 0.55f
            listOf(cx - markGap, cx + markGap).forEach { x ->
                drawLine(Color.Black.copy(alpha = 0.55f), Offset(x, h * 0.15f), Offset(x, h * 0.85f), strokeWidth = 3f)
            }
            val frac = (rollDeg.safeDeg() / TUBE_RANGE_DEG).coerceIn(-1f, 1f)
            val travel = ((size.width / 2f) - h).coerceAtLeast(0f)
            val bubbleX = cx + frac * travel
            glossyBubble(Offset(bubbleX, h / 2f), h * 0.36f, if (isLevel) c.bubbleGood else c.bubbleBad)
        }
    }
}

/** Vertical tube level: bubble slides up/down with pitch. */
@Composable
fun VerticalTube(pitchDeg: Float, isLevel: Boolean, modifier: Modifier = Modifier) {
    val c = LevelTheme.colors
    Box(modifier.width(56.dp).height(300.dp)) {
        Canvas(Modifier.width(56.dp).height(300.dp)) {
            if (size.width <= 0f || size.height <= 0f) return@Canvas
            val w = size.width
            val corner = w / 2f
            drawRoundRect(
                color = c.accent,
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(corner, corner),
            )
            val cy = size.height / 2f
            val markGap = w * 0.55f
            listOf(cy - markGap, cy + markGap).forEach { y ->
                drawLine(Color.Black.copy(alpha = 0.55f), Offset(w * 0.15f, y), Offset(w * 0.85f, y), strokeWidth = 3f)
            }
            val frac = (pitchDeg.safeDeg() / TUBE_RANGE_DEG).coerceIn(-1f, 1f)
            val travel = ((size.height / 2f) - w).coerceAtLeast(0f)
            val bubbleY = cy + frac * travel
            glossyBubble(Offset(w / 2f, bubbleY), w * 0.36f, if (isLevel) c.bubbleGood else c.bubbleBad)
        }
    }
}

/** Circular bullseye level: bubble moves in 2D with pitch (Y) and roll (X). */
@Composable
fun BullseyeLevel(pitchDeg: Float, rollDeg: Float, isLevel: Boolean, modifier: Modifier = Modifier) {
    val c = LevelTheme.colors
    Box(modifier.size(300.dp)) {
        Canvas(Modifier.size(300.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = min(size.width, size.height) / 2f - 6f
            if (radius <= 0f) return@Canvas

            drawCircle(color = c.accent, radius = radius, center = center)
            // concentric rings
            for (i in 1..3) {
                drawCircle(
                    color = Color.Black.copy(alpha = 0.35f),
                    radius = radius * (i / 4f),
                    center = center,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.5f),
                )
            }
            // crosshair
            drawLine(Color.Black.copy(alpha = 0.35f), Offset(center.x - radius, center.y), Offset(center.x + radius, center.y), strokeWidth = 2.5f)
            drawLine(Color.Black.copy(alpha = 0.35f), Offset(center.x, center.y - radius), Offset(center.x, center.y + radius), strokeWidth = 2.5f)

            val maxTravel = radius * 0.78f
            val fx = (rollDeg.safeDeg() / DISH_RANGE_DEG).coerceIn(-1f, 1f)
            val fy = (pitchDeg.safeDeg() / DISH_RANGE_DEG).coerceIn(-1f, 1f)
            // clamp combined displacement to a circle
            var dx = fx * maxTravel
            var dy = fy * maxTravel
            val mag = kotlin.math.hypot(dx, dy)
            if (mag > maxTravel && mag > 0f) {
                val s = maxTravel / mag
                dx *= s; dy *= s
            }
            glossyBubble(Offset(center.x + dx, center.y + dy), radius * 0.16f, if (isLevel) c.bubbleGood else c.bubbleBad)
        }
    }
}