package com.lw.bubble.level.ui.ruler

import android.content.pm.ActivityInfo
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lw.bubble.level.R
import com.lw.bubble.level.ui.common.LockScreenOrientation
import com.lw.bubble.level.ui.common.rememberTorch
import com.lw.bubble.level.ui.theme.LevelTheme

@Composable
fun RulerScreen(
    vm: RulerViewModel,
    onBack: () -> Unit,
    onCalibrate: () -> Unit,
) {
    LockScreenOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE)

    val c = LevelTheme.colors
    val settings by vm.settings.collectAsStateWithLifecycle()
    val (torchOn, toggleTorch) = rememberTorch()

    val context = LocalContext.current
    val density = LocalDensity.current
    // Physical dots-per-inch. Some devices report 0/garbage for xdpi, which would
    // make pixels-per-mm zero and spin the draw loop forever — fall back to the
    // density bucket in that case.
    val xdpi = remember {
        val dm = context.resources.displayMetrics
        if (dm.xdpi.isFinite() && dm.xdpi > 40f) dm.xdpi else dm.densityDpi.toFloat().coerceAtLeast(120f)
    }
    val labelPx = remember(density) { with(density) { 16.sp.toPx() } }

    val accentArgb = c.accent.toArgb()

    val majorPaint = remember(labelPx) {
        Paint().apply {
            color = accentArgb
            textSize = labelPx
            isAntiAlias = true
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
    }

    Box(Modifier.fillMaxSize().background(c.background).safeDrawingPadding()) {

        Canvas(Modifier.fillMaxSize()) {
            val pxPerMm = (xdpi / 25.4f * settings.rulerCalibration).coerceAtLeast(1f)
            val inches = settings.rulerUnitInches

            // Draw one edge of the ruler. top=true hangs ticks from y=0.
            fun drawEdge(top: Boolean) {
                if (inches) {
                    val pxPerInch = (xdpi * settings.rulerCalibration).coerceAtLeast(16f)
                    val sixteenth = (pxPerInch / 16f).coerceAtLeast(1f)
                    var i = 0
                    var x = 0f
                    while (x <= size.width) {
                        val lenFactor = when {
                            i % 16 == 0 -> 0.60f
                            i % 8 == 0 -> 0.42f
                            i % 4 == 0 -> 0.30f
                            i % 2 == 0 -> 0.20f
                            else -> 0.12f
                        }
                        val isMajor = i % 16 == 0
                        val tickLen = size.height * 0.5f * lenFactor
                        val y0 = if (top) 0f else size.height
                        val y1 = if (top) tickLen else size.height - tickLen
                        drawLine(
                            color = if (isMajor) c.accent else Color(0xFFB9C4CE),
                            start = androidx.compose.ui.geometry.Offset(x, y0),
                            end = androidx.compose.ui.geometry.Offset(x, y1),
                            strokeWidth = if (isMajor) 3f else 1.5f,
                        )
                        if (isMajor) {
                            val label = (i / 16).toString()
                            val ty = if (top) tickLen + labelPx else size.height - tickLen - labelPx * 0.4f
                            drawContext.canvas.nativeCanvas.drawText(label, x + 6f, ty, majorPaint)
                        }
                        i++; x = i * sixteenth
                    }
                } else {
                    var mm = 0
                    var x = 0f
                    while (x <= size.width) {
                        val lenFactor = when {
                            mm % 10 == 0 -> 0.60f
                            mm % 5 == 0 -> 0.36f
                            else -> 0.20f
                        }
                        val isMajor = mm % 10 == 0
                        val tickLen = size.height * 0.5f * lenFactor
                        val y0 = if (top) 0f else size.height
                        val y1 = if (top) tickLen else size.height - tickLen
                        drawLine(
                            color = if (isMajor) c.accent else Color(0xFFB9C4CE),
                            start = androidx.compose.ui.geometry.Offset(x, y0),
                            end = androidx.compose.ui.geometry.Offset(x, y1),
                            strokeWidth = if (isMajor) 3f else 1.5f,
                        )
                        if (isMajor) {
                            val label = (mm / 10).toString()
                            val ty = if (top) tickLen + labelPx else size.height - tickLen - labelPx * 0.4f
                            drawContext.canvas.nativeCanvas.drawText(label, x + 6f, ty, majorPaint)
                        }
                        mm++; x = mm * pxPerMm
                    }
                }
            }

            drawEdge(top = true)
            drawEdge(top = false)
        }

        // Top-start: back
        RoundBtn(Icons.AutoMirrored.Filled.ArrowBack, Modifier.align(Alignment.TopStart).padding(12.dp), onBack)

        // Center controls
        Row(
            Modifier.align(Alignment.Center),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .background(c.surface, RoundedCornerShape(12.dp))
                    .border(1.dp, c.accent, RoundedCornerShape(12.dp))
                    .clickable { vm.setUnitInches(!settings.rulerUnitInches) }
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                Text(stringResource(if (settings.rulerUnitInches) R.string.unit_inch else R.string.unit_cm), color = c.accent,
                    fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            RoundBtn(Icons.Filled.Tune, Modifier, onCalibrate)
            RoundBtn(if (torchOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff, Modifier, toggleTorch)
        }
    }
}

@Composable
private fun RoundBtn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val c = LevelTheme.colors
    Box(
        modifier
            .size(48.dp)
            .background(c.surface, CircleShape)
            .border(1.dp, c.outline, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = c.textPrimary)
    }
}
