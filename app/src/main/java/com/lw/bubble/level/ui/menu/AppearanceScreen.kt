package com.lw.bubble.level.ui.menu

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lw.bubble.level.R
import com.lw.bubble.level.data.PremiumFeature
import com.lw.bubble.level.ui.theme.AppTheme
import com.lw.bubble.level.ui.theme.LevelTheme

@Composable
fun AppearanceScreen(
    vm: MenuViewModel,
    onBack: () -> Unit,
    onShowPaywall: (PremiumFeature) -> Unit,
) {
    val c = LevelTheme.colors
    val settings by vm.settings.collectAsStateWithLifecycle()

    Column(
        Modifier.fillMaxSize().background(c.background).safeDrawingPadding().padding(16.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().border(1.dp, c.outline, RoundedCornerShape(16.dp)).padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(48.dp).clickable(onClick = onBack), contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back), tint = c.textPrimary)
            }
            Text(stringResource(R.string.appearance), color = c.textPrimary, fontSize = 20.sp,
                fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 12.dp))
        }

        Spacer(Modifier.height(24.dp))

        Row(
            Modifier.fillMaxWidth().border(1.dp, c.outline, RoundedCornerShape(16.dp)).padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ThemeCard(
                label = stringResource(R.string.theme_deep_blue),
                selected = settings.theme == AppTheme.DEEP_BLUE,
                locked = false,
                previewBg = Color(0xFF0B1622),
                accent = c.accent,
                modifier = Modifier.weight(1f),
                onClick = { vm.trySetTheme(AppTheme.DEEP_BLUE) },
            )
            ThemeCard(
                label = stringResource(R.string.theme_vibrant_yellow),
                selected = settings.theme == AppTheme.VIBRANT_YELLOW,
                locked = true,
                previewBg = Color(0xFF12100A),
                accent = Color(0xFFB8A61E),
                modifier = Modifier.weight(1f),
                onClick = {
                    if (!vm.trySetTheme(AppTheme.VIBRANT_YELLOW)) {
                        onShowPaywall(PremiumFeature.VIBRANT_YELLOW)
                    }
                },
            )
        }
    }
}

@Composable
private fun ThemeCard(
    label: String,
    selected: Boolean,
    locked: Boolean,
    previewBg: Color,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val c = LevelTheme.colors
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .border(3.dp, if (selected) c.accent else accent, RoundedCornerShape(14.dp))
                .background(previewBg, RoundedCornerShape(14.dp))
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            if (locked) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Star, contentDescription = null, tint = c.accent)
                    Spacer(Modifier.size(4.dp))
                    Text(stringResource(R.string.premium).uppercase(), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(label, color = if (selected) c.accent else c.textMuted, fontSize = 18.sp)
    }
}
