package com.lw.bubble.level.ui.laser

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lw.bubble.level.R
import com.lw.bubble.level.core.LevelReading
import com.lw.bubble.level.data.SlopeUnit
import com.lw.bubble.level.ui.level.LevelViewModel
import com.lw.bubble.level.ui.theme.LevelTheme
import kotlin.math.abs

@Composable
fun LaserScreen(
    levelVm: LevelViewModel,
    onBack: () -> Unit,
) {
    val c = LevelTheme.colors
    val reading by levelVm.reading.collectAsStateWithLifecycle()
    val settings by levelVm.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted = it }
    LaunchedEffect(Unit) { if (!granted) launcher.launch(Manifest.permission.CAMERA) }

    Box(Modifier.fillMaxSize().background(c.background)) {

        if (granted) {
            CameraPreview(Modifier.fillMaxSize())
        }

        // Gravity-aligned level line + crosshair overlay.
        val isLevel = abs(reading.rollDeg) <= 0.4f
        Canvas(Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val lineColor = if (isLevel) c.bubbleGood else c.bubbleBad

            // Horizontal laser line, counter-rotated by roll so it tracks the true horizon.
            rotate(degrees = -reading.rollDeg, pivot = center) {
                drawLine(
                    color = lineColor,
                    start = Offset(0f, center.y),
                    end = Offset(size.width, center.y),
                    strokeWidth = 5f,
                )
            }
            // Fixed reference crosshair.
            drawLine(c.textMuted, Offset(center.x, center.y - 40f), Offset(center.x, center.y + 40f), strokeWidth = 2f)
            drawCircle(lineColor, radius = 10f, center = center)
        }

        // Controls layer: inset so the back button never sits under the clock and
        // the readout never sits under the nav bar. The camera + laser line above
        // stay deliberately full-bleed.
        Box(Modifier.fillMaxSize().safeDrawingPadding()) {

            // Back button
            Box(
                Modifier.align(Alignment.TopStart).padding(12.dp).size(48.dp)
                    .background(c.surface, CircleShape).border(1.dp, c.outline, CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back), tint = c.textPrimary) }

            if (!granted) {
                Column(
                    Modifier.align(Alignment.Center).padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(stringResource(R.string.camera_rationale),
                        color = c.textPrimary, fontSize = 16.sp, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(12.dp))
                    Box(
                        Modifier.background(c.accent, RoundedCornerShape(12.dp))
                            .clickable { launcher.launch(Manifest.permission.CAMERA) }
                            .padding(horizontal = 24.dp, vertical = 12.dp),
                    ) {
                        Text(stringResource(R.string.grant_camera), color = androidx.compose.ui.graphics.Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Readout
            Row(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                AxisText("X", reading.rollDeg, settings.slopeUnit)
                AxisText("Y", reading.pitchDeg, settings.slopeUnit)
            }
        }
    }
}

@Composable
private fun AxisText(label: String, valueDeg: Float, unit: SlopeUnit) {
    val c = LevelTheme.colors
    val text = when (unit) {
        SlopeUnit.DEGREES -> String.format("%04.1f\u00B0", abs(valueDeg))
        SlopeUnit.PERCENT -> String.format("%.1f%%", abs(LevelReading.toPercent(valueDeg)))
    }
    Text("$label:$text", color = c.textPrimary, fontSize = 28.sp, fontWeight = FontWeight.Bold)
}

/**
 * Camera backdrop for the laser line.
 *
 * Uses [LifecycleCameraController] rather than ProcessCameraProvider on purpose.
 * ProcessCameraProvider.getInstance() returns a Guava ListenableFuture, and Guava
 * only reaches us transitively (on the runtime classpath, not the compile one) —
 * so referencing it either fails to compile or forces us to pull ~2.7 MB of Guava
 * in just for one interface. The controller does the binding internally and never
 * exposes a future, so the problem disappears.
 */
@Composable
private fun CameraPreview(modifier: Modifier = Modifier) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var camController by remember { mutableStateOf<LifecycleCameraController?>(null) }

    DisposableEffect(Unit) {
        onDispose { runCatching { camController?.unbind() } }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            PreviewView(ctx).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
                runCatching {
                    val c = LifecycleCameraController(ctx).apply {
                        cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
                        // Preview only — we don't capture or analyse anything.
                        setEnabledUseCases(0)
                        bindToLifecycle(lifecycleOwner)
                    }
                    this.controller = c      // PreviewView.controller
                    camController = c        // our handle, for unbind on dispose
                }
            }
        },
    )
}
