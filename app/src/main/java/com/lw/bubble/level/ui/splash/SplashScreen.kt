package com.lw.bubble.level.ui.splash

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.UpdateAvailability
import com.lw.bubble.level.R
import com.lw.bubble.level.ads.AdLoadingDialog
import com.lw.bubble.level.ads.AdManager
import com.lw.bubble.level.ads.AdaptiveBannerAd
import com.lw.bubble.level.billing.PremiumManager
import com.lw.bubble.level.ui.common.findActivity
import com.lw.bubble.level.ui.theme.LevelTheme
import kotlinx.coroutines.delay

/**
 * Splash.
 *
 * Sequence (same flow as the Smart Printer splash):
 *   1. Gather UMP consent via AdManager.ensureConsent (form shows only where
 *      required). Runs in parallel with the progress bar.
 *   2. Force-update check (Play in-app update) also runs in parallel. If an
 *      IMMEDIATE update is available, the Play update screen is shown and the
 *      user cannot proceed — backing out of it closes the app.
 *   3. Run the progress bar. It has a floor (so it never flashes past) and a
 *      ceiling (so a stalled consent/update callback can't trap the user).
 *      The forced-update hold is intentional and NOT capped.
 *   4. Show the splash interstitial through AdManager.showInterstitial
 *      (primary key + fallback key, with the loading dialog), then go to the
 *      level screen.
 *
 * Premium users and users who declined consent skip the interstitial — the
 * splash always proceeds either way.
 */
private const val MIN_SPLASH_MS = 2200L
private const val MAX_SPLASH_MS = 6000L

@Composable
fun SplashScreen(
    onFinished: () -> Unit,
) {
    val c = LevelTheme.colors
    val context = LocalContext.current

    var progress by remember { mutableFloatStateOf(0f) }
    var adLoading by remember { mutableStateOf(false) }
    var navigated by remember { mutableStateOf(false) }

    // ── Force-update state ──
    var updateCheckDone by remember { mutableStateOf(false) }
    var updateForced by remember { mutableStateOf(false) }

    val animated by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 300),
        label = "splashProgress",
    )

    val updateLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        // User dismissed a forced update → close the app
        if (result.resultCode != Activity.RESULT_OK) {
            context.findActivity()?.finish()
        } else {
            updateForced = false
        }
    }

    // 1. Gather consent (and init the SDK) in parallel with the bar.
    LaunchedEffect(Unit) {
        val activity = context.findActivity() ?: return@LaunchedEffect
        AdManager.ensureConsent(activity)
    }

    // 2. Force-update check (runs in parallel with the splash animation).
    LaunchedEffect(Unit) {
        val manager = AppUpdateManagerFactory.create(context)
        manager.appUpdateInfo
            .addOnSuccessListener { info ->
                val mustUpdate =
                    info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE &&
                            info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)
                if (mustUpdate) {
                    updateForced = true
                    manager.startUpdateFlowForResult(
                        info,
                        updateLauncher,
                        AppUpdateOptions.newBuilder(AppUpdateType.IMMEDIATE).build()
                    )
                }
                updateCheckDone = true
            }
            .addOnFailureListener {
                // Offline / sideloaded build → never trap the user
                updateCheckDone = true
            }
    }

    // 3. Drive the bar, then 4. show the interstitial and hand off.
    LaunchedEffect(Unit) {
        val activity = context.findActivity()
        val start = System.currentTimeMillis()

        while (true) {
            val elapsed = System.currentTimeMillis() - start
            // No activity → nothing to wait for on consent.
            val consentReady = activity == null || AdManager.consentResolved
            val ready = consentReady && updateCheckDone

            // Creep to 90% over the minimum window; only complete once
            // consent + update check have both resolved.
            val timeFrac = (elapsed.toFloat() / MIN_SPLASH_MS).coerceIn(0f, 1f)
            progress = if (ready) 1f else timeFrac * 0.9f

            val minElapsed = elapsed >= MIN_SPLASH_MS
            val timedOut = elapsed >= MAX_SPLASH_MS

            if ((ready && minElapsed) || timedOut) {
                progress = 1f
                delay(250)   // let the bar visibly land on 100%
                break
            }
            delay(60)
        }

        // Forced-update hold is intentional and NOT capped.
        while (updateForced) delay(100)

        if (navigated) return@LaunchedEffect
        navigated = true

        // Show the splash interstitial only for free users who allowed ads;
        // otherwise go straight on. Either way the splash always proceeds.
        if (activity != null && !PremiumManager.isPremium && AdManager.canShowAds) {
            AdManager.showInterstitial(
                activity = activity,
                screenKey = "ads_splash_inter",
                fallbackScreenKey = "ads_splash_inter_fallback",
                onLoading = { adLoading = it },
                onDone = {
                    adLoading = false
                    onFinished()
                },
            )
        } else {
            onFinished()
        }
    }

    Column(
        Modifier.fillMaxSize().background(c.background).safeDrawingPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SplashLogo()
            Spacer(Modifier.height(24.dp))
            Text(
                stringResource(R.string.app_name),
                color = c.textPrimary,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        // Progress bar sits just above the banner.
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                stringResource(R.string.splash_loading),
                color = c.textMuted,
                fontSize = 13.sp,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            LinearProgressIndicator(
                progress = { animated },
                modifier = Modifier.fillMaxWidth().height(6.dp),
                color = c.accent,
                trackColor = c.surfaceHi,
                strokeCap = StrokeCap.Round,
            )
        }

        Spacer(Modifier.height(16.dp))

        // Banner at the very bottom of the splash.
        AdaptiveBannerAd(
            screenKey = "ads_splash_banner",
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (adLoading) AdLoadingDialog()
}

/** The bullseye mark, drawn to match the launcher icon. */
@Composable
private fun SplashLogo() {
    val c = LevelTheme.colors
    val ring = Color(0x8C3C5008)
    Canvas(Modifier.size(150.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension / 2f
        drawCircle(c.accent, radius = r, center = center)
        for (k in listOf(0.35f, 0.65f)) {
            drawCircle(
                color = ring,
                radius = r * k, center = center, style = Stroke(width = 3f),
            )
        }
        drawLine(ring, Offset(center.x - r, center.y), Offset(center.x + r, center.y), strokeWidth = 3f)
        drawLine(ring, Offset(center.x, center.y - r), Offset(center.x, center.y + r), strokeWidth = 3f)
        drawCircle(c.bubbleGood, radius = r * 0.18f, center = center)
    }
}