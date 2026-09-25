package com.lw.bubble.level.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.lw.bubble.level.R
import com.lw.bubble.level.ui.theme.LevelTheme

/**
 * Mirrors the competitor's "Laser level — Premium feature" modal:
 * one path to buy premium (unlock forever) and one to watch a rewarded ad
 * (unlock for 24h). Ad + billing calls are wired in phases 3–4; here the
 * callbacks are exposed so the flow is complete.
 */
@Composable
fun PremiumGateDialog(
    featureTitle: String,
    onDismiss: () -> Unit,
    onGoPremium: () -> Unit,
    onWatchAd: () -> Unit,
) {
    val c = LevelTheme.colors
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(c.surface, RoundedCornerShape(20.dp))
                .border(1.dp, c.outline, RoundedCornerShape(20.dp))
                .padding(20.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Box(Modifier.size(32.dp).clickable(onClick = onDismiss), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.close), tint = c.textPrimary)
                }
            }
            Text(featureTitle, color = c.textPrimary, fontSize = 30.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Text(stringResource(R.string.premium_feature), color = c.textMuted, fontSize = 18.sp,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center)

            Spacer(Modifier.height(20.dp))

            GateOption(
                icon = Icons.Filled.Star,
                title = stringResource(R.string.check_out_premium),
                subtitle = stringResource(R.string.check_out_premium_sub),
                highlighted = true,
                onClick = onGoPremium,
            )
            Spacer(Modifier.height(12.dp))
            GateOption(
                icon = Icons.Filled.Refresh,
                title = stringResource(R.string.try_it_out),
                subtitle = stringResource(R.string.try_it_out_sub),
                highlighted = false,
                onClick = onWatchAd,
            )
        }
    }
}

@Composable
private fun GateOption(
    icon: ImageVector,
    title: String,
    subtitle: String,
    highlighted: Boolean,
    onClick: () -> Unit,
) {
    val c = LevelTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .border(1.5.dp, if (highlighted) c.accent else c.outline, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(icon, contentDescription = null, tint = if (highlighted) c.accent else c.textPrimary)
            Text(title, color = if (highlighted) c.accent else c.textPrimary,
                fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(6.dp))
        Text(subtitle, color = c.textPrimary, fontSize = 18.sp)
    }
}
