package com.lw.bubble.level.ads

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lw.bubble.level.ui.theme.LevelTheme
import kotlinx.coroutines.delay

/**
 * Full-screen "Welcome Back" overlay. Mount ONCE at the app root
 * (wrapping the nav graph). It watches AppOpenAdManager and, when a
 * return-to-foreground is detected, covers the UI, loads + shows the
 * App Open ad, then disappears.
 */
@Composable
fun WelcomeBackHost(content: @Composable () -> Unit) {
    var showing by remember { mutableStateOf(false) }

    // Poll the manager's flag (it's set from a process-lifecycle callback).
    LaunchedEffect(Unit) {
        while (true) {
            if (AppOpenAdManager.welcomeBackRequested && !showing) {
                AppOpenAdManager.consumeWelcomeBackRequest()
                showing = true
            }
            delay(200)
        }
    }

    // Keyed on `showing`, so it is NOT cancelled by a recomposition mid-load
    // (the old version launched it inside an `if` that flipped straight back
    // to false, which could cancel it before the ad was even requested).
    LaunchedEffect(showing) {
        if (!showing) return@LaunchedEffect
        // Overlay is up; now load + show the ad (no preload).
        AppOpenAdManager.loadAndShow { showing = false }
        // Safety: never trap the user if the SDK stalls. Slightly longer than
        // the manager's own 10s slow-network timeout so the two don't race.
        delay(11_000)
        showing = false
    }

    Box(Modifier.fillMaxSize()) {
        content()

        if (showing) WelcomeBackOverlay()
    }
}

@Composable
private fun WelcomeBackOverlay() {
    val c = LevelTheme.colors
    Column(
        Modifier
            .fillMaxSize()
            .background(c.background)
            // Swallow taps so nothing underneath can be pressed while loading.
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        BullseyeMark()
        Spacer(Modifier.height(28.dp))
        Text(
            "Welcome Back",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = c.textPrimary,
        )
        Spacer(Modifier.height(24.dp))
        CircularProgressIndicator(
            color = c.accent,
            trackColor = c.surfaceHi,
            strokeWidth = 4.dp,
            strokeCap = StrokeCap.Round,
            modifier = Modifier.size(40.dp),
        )
        Spacer(Modifier.height(16.dp))
        Text(
            "Loading…",
            fontSize = 15.sp,
            color = c.textMuted,
        )
    }
}

/** Small version of the app's bullseye logo (same as the splash). */
@Composable
private fun BullseyeMark() {
    val c = LevelTheme.colors
    val ring = Color(0x8C3C5008)
    Canvas(Modifier.size(96.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension / 2f
        drawCircle(c.accent, radius = r, center = center)
        for (k in listOf(0.35f, 0.65f)) {
            drawCircle(ring, radius = r * k, center = center, style = Stroke(width = 2.5f))
        }
        drawLine(ring, Offset(center.x - r, center.y), Offset(center.x + r, center.y), strokeWidth = 2.5f)
        drawLine(ring, Offset(center.x, center.y - r), Offset(center.x, center.y + r), strokeWidth = 2.5f)
        drawCircle(c.bubbleGood, radius = r * 0.18f, center = center)
    }
}