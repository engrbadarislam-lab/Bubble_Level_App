package com.lw.bubble.level.ui.ruler

import android.content.pm.ActivityInfo
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lw.bubble.level.R
import com.lw.bubble.level.ui.common.LockScreenOrientation
import com.lw.bubble.level.ui.theme.LevelTheme

// Standard ISO/IEC 7810 ID-1 card (credit / ATM card), in millimetres.
private const val CARD_W_MM = 85.6f
private const val CARD_H_MM = 53.98f

@Composable
fun RulerCalibrationScreen(
    vm: RulerViewModel,
    onDone: () -> Unit,
) {
    LockScreenOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE)

    val c = LevelTheme.colors
    val settings by vm.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val xdpi = remember {
        val dm = context.resources.displayMetrics
        if (dm.xdpi.isFinite() && dm.xdpi > 40f) dm.xdpi else dm.densityDpi.toFloat().coerceAtLeast(120f)
    }

    var factor by remember { mutableFloatStateOf(settings.rulerCalibration) }

    Box(Modifier.fillMaxSize().background(c.background).safeDrawingPadding()) {

        Canvas(Modifier.fillMaxSize()) {
            val pxPerMm = xdpi / 25.4f * factor
            val w = CARD_W_MM * pxPerMm
            val h = CARD_H_MM * pxPerMm
            val left = (size.width - w) / 2f
            val top = (size.height - h) / 2.4f
            drawRoundRect(
                color = c.accent,
                topLeft = Offset(left, top),
                size = Size(w, h),
                cornerRadius = CornerRadius(h * 0.08f, h * 0.08f),
                style = Stroke(width = 4f),
            )
        }

        // Back
        Box(
            Modifier.align(Alignment.TopStart).padding(12.dp).size(48.dp)
                .background(c.surface, CircleShape).border(1.dp, c.outline, CircleShape)
                .clickable(onClick = onDone),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back), tint = c.textPrimary) }

        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                stringResource(R.string.ruler_calibrate_hint),
                color = c.textPrimary, fontSize = 16.sp, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Slider(
                value = factor,
                onValueChange = { factor = it; vm.setCalibration(it) },
                valueRange = 0.5f..2.0f,
                colors = SliderDefaults.colors(
                    thumbColor = c.accent,
                    activeTrackColor = c.accent,
                ),
                modifier = Modifier.fillMaxWidth(0.7f),
            )
            Spacer(Modifier.height(4.dp))
            Box(
                Modifier.background(c.accent, RoundedCornerShape(14.dp))
                    .clickable(onClick = onDone).padding(horizontal = 40.dp, vertical = 14.dp),
            ) {
                Text(stringResource(R.string.done), color = androidx.compose.ui.graphics.Color.Black,
                    fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
