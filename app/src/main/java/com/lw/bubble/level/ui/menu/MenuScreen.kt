package com.lw.bubble.level.ui.menu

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lw.bubble.level.BuildConfig
import com.lw.bubble.level.R
import com.lw.bubble.level.ads.AdaptiveBannerAd
import com.lw.bubble.level.ads.NativeAdView
import com.lw.bubble.level.data.PremiumFeature
import com.lw.bubble.level.data.SlopeUnit
import com.lw.bubble.level.i18n.LocaleStore
import com.lw.bubble.level.ui.common.AppLinks
import com.lw.bubble.level.ui.theme.AppTheme
import com.lw.bubble.level.ui.theme.LevelTheme

@Composable
fun MenuScreen(
    vm: MenuViewModel,
    adsEnabled: Boolean,
    onBack: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenLanguage: () -> Unit,
    onRemoveAds: () -> Unit,
    onLockedFeature: (PremiumFeature) -> Unit,
    onDebugResetEntitlements: () -> Unit = {},
) {
    val c = LevelTheme.colors
    val settings by vm.settings.collectAsStateWithLifecycle()
    val access by vm.access.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val keepScreenOnUnlocked = access.isUnlocked(PremiumFeature.KEEP_SCREEN_ON)

    Column(Modifier.fillMaxSize().background(c.background).safeDrawingPadding()) {

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
        ) {
            // Header
            Row(
                Modifier.fillMaxWidth().border(1.dp, c.outline, RoundedCornerShape(16.dp)).padding(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(48.dp).clickable(onClick = onBack), contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.back), tint = c.textPrimary)
                }
                Text(stringResource(R.string.menu), color = c.textPrimary, fontSize = 22.sp,
                    fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 12.dp))
            }

            Spacer(Modifier.height(16.dp))

            // Remove Ads — hidden entirely once the user is premium, since there's
            // nothing left to remove.
            if (adsEnabled) {
                Box(
                    Modifier.fillMaxWidth().background(c.accent, RoundedCornerShape(28.dp))
                        .clickable(onClick = onRemoveAds).padding(vertical = 20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringResource(R.string.remove_ads), color = Color.Black,
                        fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(12.dp))
                NativeAdView("ads_menu_native", modifier = Modifier.fillMaxWidth())
            }

            Spacer(Modifier.height(16.dp))
            SectionLabel(stringResource(R.string.settings))

            SettingRow(
                icon = Icons.Filled.GpsFixed,
                title = stringResource(R.string.reset_calibration),
                subtitle = stringResource(R.string.reset_calibration_sub),
                onClick = vm::resetCalibration,
            )

            // PREMIUM: Keep the screen on.
            SettingToggleRow(
                icon = Icons.Filled.Lightbulb,
                title = stringResource(R.string.keep_screen_on),
                subtitle = stringResource(
                    if (settings.keepScreenOn && keepScreenOnUnlocked) R.string.enabled
                    else R.string.disabled
                ),
                checked = settings.keepScreenOn && keepScreenOnUnlocked,
                locked = !keepScreenOnUnlocked,
                onToggle = { want ->
                    if (!vm.trySetKeepScreenOn(want)) {
                        onLockedFeature(PremiumFeature.KEEP_SCREEN_ON)
                    }
                },
                onLockedClick = { onLockedFeature(PremiumFeature.KEEP_SCREEN_ON) },
            )

            SettingRow(
                icon = Icons.Filled.Language,
                title = stringResource(R.string.language),
                subtitle = LocaleStore.displayName(LocaleStore.get(context)),
                onClick = onOpenLanguage,
            )

            SettingRow(
                icon = Icons.Filled.Straighten,
                title = stringResource(R.string.slope_unit),
                subtitle = stringResource(
                    if (settings.slopeUnit == SlopeUnit.DEGREES) R.string.slope_unit_degrees
                    else R.string.slope_unit_percent
                ),
                onClick = {
                    vm.setSlopeUnit(
                        if (settings.slopeUnit == SlopeUnit.DEGREES) SlopeUnit.PERCENT
                        else SlopeUnit.DEGREES
                    )
                },
            )

            SettingToggleRow(
                icon = Icons.Filled.Notifications,
                title = stringResource(R.string.leveling_sound),
                subtitle = stringResource(
                    if (settings.levelingSound) R.string.sound_enabled else R.string.sound_disabled
                ),
                checked = settings.levelingSound,
                onToggle = vm::setLevelingSound,
            )

            SettingRow(
                icon = Icons.Filled.Palette,
                title = stringResource(R.string.appearance),
                subtitle = stringResource(
                    if (settings.theme == AppTheme.DEEP_BLUE) R.string.theme_deep_blue
                    else R.string.theme_vibrant_yellow
                ),
                onClick = onOpenAppearance,
            )

            Spacer(Modifier.height(16.dp))
            SectionLabel(stringResource(R.string.about_us))

            SettingRow(Icons.Filled.SupportAgent, stringResource(R.string.customer_support), "",
                onClick = { AppLinks.emailSupport(context, "support@logicworms.com") })
            SettingRow(Icons.Filled.StarOutline, stringResource(R.string.rate_us),
                stringResource(R.string.rate_us_sub),
                onClick = { AppLinks.rateApp(context) })
            SettingRow(Icons.Filled.Share, stringResource(R.string.share_app),
                stringResource(R.string.share_app_sub),
                onClick = { AppLinks.shareApp(context) })
            SettingRow(Icons.Filled.Shield, stringResource(R.string.privacy_policy), "",
                onClick = { AppLinks.openUrl(context, "https://logicworms.com/privacy") })
            SettingRow(Icons.Filled.Apps, stringResource(R.string.more_apps), "",
                onClick = {
                    AppLinks.openUrl(
                        context,
                        "https://play.google.com/store/apps/dev?id=8833166861341453793"
                    )
                })

            // Debug-only: watching a TEST rewarded ad grants a real 24h unlock, which
            // makes it look like gating broke. This puts you back to locked.
            if (BuildConfig.DEBUG) {
                Spacer(Modifier.height(8.dp))
                SettingRow(
                    icon = Icons.Filled.RestartAlt,
                    title = stringResource(R.string.debug_reset_entitlements),
                    subtitle = stringResource(R.string.debug_reset_entitlements_sub),
                    onClick = onDebugResetEntitlements,
                )
            }

            Spacer(Modifier.height(24.dp))
        }

        AdaptiveBannerAd("ads_menuscreen_banner", modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, color = LevelTheme.colors.textMuted, fontSize = 15.sp,
        modifier = Modifier.padding(vertical = 8.dp))
}

@Composable
private fun SettingRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    val c = LevelTheme.colors
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RingIcon(icon)
        Column(Modifier.padding(start = 16.dp).weight(1f)) {
            Text(title, color = c.textPrimary, fontSize = 19.sp, fontWeight = FontWeight.Medium)
            if (subtitle.isNotBlank()) {
                Text(subtitle, color = c.textMuted, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit,
    locked: Boolean = false,
    onLockedClick: () -> Unit = {},
) {
    val c = LevelTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            // When locked, tapping anywhere on the row opens the gate rather than
            // silently failing to flip the switch.
            .then(if (locked) Modifier.clickable(onClick = onLockedClick) else Modifier)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            RingIcon(icon)
            Column(Modifier.padding(start = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(title, color = c.textPrimary, fontSize = 19.sp, fontWeight = FontWeight.Medium)
                    if (locked) {
                        Spacer(Modifier.size(6.dp))
                        Icon(Icons.Filled.Lock, contentDescription = null,
                            tint = c.accent, modifier = Modifier.size(16.dp))
                    }
                }
                Text(subtitle, color = c.textMuted, fontSize = 14.sp)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = if (locked) null else onToggle,
            enabled = !locked,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = c.accent,
                disabledUncheckedTrackColor = c.surfaceHi,
                disabledUncheckedBorderColor = c.outline,
            ),
        )
    }
}

@Composable
private fun RingIcon(icon: ImageVector) {
    val c = LevelTheme.colors
    Box(
        Modifier.size(44.dp).border(1.5.dp, c.accent, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = c.accent)
    }
}