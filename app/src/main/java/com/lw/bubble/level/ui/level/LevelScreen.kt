package com.lw.bubble.level.ui.level

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.outlined.Grain
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lw.bubble.level.data.SlopeUnit
import com.lw.bubble.level.core.LevelReading
import com.lw.bubble.level.R
import com.lw.bubble.level.ads.AdaptiveBannerAd
import com.lw.bubble.level.ui.common.rememberTorch
import com.lw.bubble.level.ui.theme.LevelTheme
import kotlin.math.abs

@Composable
fun LevelScreen(
    vm: LevelViewModel,
    adsEnabled: Boolean,
    laserLocked: Boolean,
    onOpenRuler: () -> Unit,
    onOpenLaser: () -> Unit,
    onOpenRecords: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenPremium: () -> Unit,
) {
    val c = LevelTheme.colors
    val reading by vm.reading.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val (torchOn, toggleTorch) = rememberTorch()

    // Outer column: background + system-bar insets only, NO side padding.
    Column(
        Modifier
            .fillMaxSize()
            .background(c.background)
            .safeDrawingPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Inner column: all screen content, with the 16dp side padding.
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top row: flashlight sits beside the horizontal tube (matches the reference).
            Row(
                Modifier.fillMaxWidth().padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RoundIconButton(
                    icon = if (torchOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
                    onClick = toggleTorch,
                )
                HorizontalTube(
                    rollDeg = reading.rollDeg,
                    isLevel = abs(reading.rollDeg) <= 0.4f,
                    modifier = Modifier.weight(1f),
                )
            }

            // Premium pill below it.
            PremiumPill(
                Modifier.fillMaxWidth().padding(top = 14.dp),
                onClick = onOpenPremium,
            )

            // Vertical tube + bullseye
            Row(
                Modifier.weight(1f).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                VerticalTube(
                    pitchDeg = reading.pitchDeg,
                    isLevel = abs(reading.pitchDeg) <= 0.4f,
                )
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    BullseyeLevel(
                        pitchDeg = reading.pitchDeg,
                        rollDeg = reading.rollDeg,
                        isLevel = reading.isLevel(),
                    )
                }
            }

            // Readout row
            Row(
                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                AxisReadout("X", reading.rollDeg, settings.slopeUnit)
                RoundIconButton(icon = Icons.Filled.GpsFixed, onClick = vm::calibrate)
                AxisReadout("Y", reading.pitchDeg, settings.slopeUnit)
            }

            // Bottom toolbar
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .border(1.5.dp, c.accent, RoundedCornerShape(18.dp))
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ToolbarIcon(Icons.Outlined.Grain, onClick = onOpenLaser,
                    showPremiumBadge = laserLocked)                          // laser (gated)
                ToolbarIcon(Icons.Filled.Straighten, onClick = onOpenRuler)  // ruler
                ToolbarIcon(Icons.Filled.EditNote, onClick = onOpenRecords)  // notes + tasks
                ToolbarIcon(Icons.Filled.Menu, onClick = onOpenMenu)         // menu
            }
        }

        // Banner OUTSIDE the padded column → full screen width, edge to edge.
        if (adsEnabled) {
            AdaptiveBannerAd("ads_levelsceen_banner", modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun AxisReadout(label: String, valueDeg: Float, unit: SlopeUnit) {
    val c = LevelTheme.colors
    val text = when (unit) {
        SlopeUnit.DEGREES -> String.format("%04.1f\u00B0", abs(valueDeg))
        SlopeUnit.PERCENT -> String.format("%.1f%%", abs(LevelReading.toPercent(valueDeg)))
    }
    Text(
        text = "$label:$text",
        color = c.textPrimary,
        fontSize = 30.sp,
        fontWeight = FontWeight.Bold,
    )
}

@Composable
private fun RoundIconButton(icon: ImageVector, onClick: () -> Unit) {
    val c = LevelTheme.colors
    Box(
        Modifier
            .size(56.dp)
            .background(c.surface, CircleShape)
            .border(1.dp, c.outline, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = c.textPrimary)
    }
}

@Composable
private fun ToolbarIcon(
    icon: ImageVector,
    onClick: () -> Unit,
    showPremiumBadge: Boolean = false,
) {
    val c = LevelTheme.colors
    Box(Modifier.size(48.dp).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = c.textPrimary)
        if (showPremiumBadge) {
            // Small lime star, top-right — tells the user this one is premium
            // BEFORE they tap it, instead of surprising them with a paywall.
            Icon(
                Icons.Filled.Star,
                contentDescription = null,
                tint = c.accent,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 4.dp, end = 4.dp)
                    .size(14.dp),
            )
        }
    }
}

@Composable
private fun PremiumPill(modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = LevelTheme.colors
    Box(
        modifier
            .background(c.surface, RoundedCornerShape(14.dp))
            .border(1.dp, c.accent, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.Star, contentDescription = null, tint = c.accent)
            Text(stringResource(R.string.premium), color = c.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
