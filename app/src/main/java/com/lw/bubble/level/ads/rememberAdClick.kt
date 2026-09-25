package com.lw.bubble.level.ads

import android.app.Activity
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.lw.bubble.level.billing.PremiumManager

/**
 * Global click → interstitial every Nth click, LOAD ON DEMAND with a
 * loading dialog shown while the ad loads.
 *
 *   val adClick = rememberAdClick()
 *   Button(onClick = { adClick { onOpenTools() } }) { ... }
 *
 * ROBUST: the caller's action (navigation, or launching a file picker /
 * ActivityResultLauncher) is NOT executed inside the ad-dismiss callback —
 * that fires at an unpredictable lifecycle moment where the launcher may be
 * unregistered / the NavController not RESUMED, causing IllegalStateException.
 * The callback queues the action, and a LaunchedEffect runs it within the
 * composition lifecycle, where it's always valid.
 */

private var globalClickCount = 0

@Composable
fun rememberAdClick(
    screenKey: String = "ads_global_click"
): (action: () -> Unit) -> Unit {
    val activity = LocalContext.current as Activity
    var loading by remember { mutableStateOf(false) }

    // Action queued by the ad callback, run safely by the effect below.
    var pending by remember { mutableStateOf<(() -> Unit)?>(null) }

    if (loading) AdLoadingDialog()

    LaunchedEffect(pending) {
        pending?.let { action ->
            pending = null
            action()
        }
    }

    return remember {
        { action ->
            if (PremiumManager.isPremium || !AdConfig.isEnabled(screenKey)) {
                action()
            } else {
                globalClickCount++
                val threshold = AdConfig.globalClickThreshold()
                if (globalClickCount >= threshold) {
                    globalClickCount = 0
                    AdManager.showInterstitial(
                        activity = activity,
                        screenKey = screenKey,
                        onLoading = { loading = it },
                        onDone = { pending = action }   // defer → run in LaunchedEffect
                    )
                } else {
                    action()
                }
            }
        }
    }
}