package com.lw.bubble.level.ui.menu

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lw.bubble.level.R
import com.lw.bubble.level.i18n.LocaleStore
import com.lw.bubble.level.ui.common.findActivity
import com.lw.bubble.level.ui.theme.LevelTheme

/**
 * Language picker. Selecting a language writes it to [LocaleStore] and recreates
 * the Activity — recreation is what makes Compose re-read the string resources
 * through the new configuration context.
 */
@Composable
fun LanguageScreen(onBack: () -> Unit) {
    val c = LevelTheme.colors
    val context = LocalContext.current
    var current by remember { mutableStateOf(LocaleStore.get(context)) }

    Column(
        Modifier.fillMaxSize().background(c.background).safeDrawingPadding().padding(16.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().border(1.dp, c.outline, RoundedCornerShape(16.dp)).padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(48.dp).clickable(onClick = onBack), contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back), tint = c.textPrimary)
            }
            Text(stringResource(R.string.language), color = c.textPrimary, fontSize = 22.sp,
                fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 12.dp))
        }

        Spacer(Modifier.height(16.dp))

        LazyColumn {
            items(LocaleStore.supported, key = { it.tag }) { lang ->
                val selected = lang.tag == current
                Row(
                    Modifier.fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .background(c.surface, RoundedCornerShape(14.dp))
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) c.accent else c.outline,
                            shape = RoundedCornerShape(14.dp),
                        )
                        .clickable {
                            if (lang.tag != current) {
                                LocaleStore.set(context, lang.tag)
                                current = lang.tag
                                // Recreate so every string re-resolves in the new locale.
                                context.findActivity()?.recreate()
                            } else {
                                onBack()
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Flag in a round chip
                    Box(
                        Modifier
                            .size(44.dp)
                            .background(c.surfaceHi, CircleShape)
                            .border(1.dp, if (selected) c.accent else c.outline, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(lang.flag, fontSize = 24.sp)
                    }

                    Spacer(Modifier.width(14.dp))

                    Column(Modifier.weight(1f)) {
                        Text(lang.native, color = c.textPrimary, fontSize = 18.sp,
                            fontWeight = FontWeight.Medium)
                        Text(lang.english, color = c.textMuted, fontSize = 13.sp)
                    }
                    if (selected) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = c.accent)
                    }
                }
            }
        }
    }
}