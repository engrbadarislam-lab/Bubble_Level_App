package com.lw.bubble.level.ads

import android.app.Activity
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.AdRequest
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.initialization.InitializationConfig
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAd
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.rewarded.OnUserEarnedRewardListener
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardItem
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAd
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAdEventCallback
import com.lw.bubble.level.billing.PremiumManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object AdManager {

    private const val TAG = "AdManager"
    private const val SLOW_NET_TIMEOUT_MS = 10_000L
    private const val INTER_COOLDOWN_MS = 45_000L

    // Google's test app ID, used in debug builds.
    private const val TEST_APP_ID = "ca-app-pub-3940256099942544~3347511713"

    private var initialized = false
    private var sdkStarted = false
    private var lastInterShownAt = 0L
    private val handler = Handler(Looper.getMainLooper())

    /** True once the Next-Gen SDK has finished initializing. Reactive (Compose state). */
    private var sdkReady by mutableStateOf(false)

    // ── Consent (UMP) ───────────────────────────────────────────
    /**
     * Reactive gate: true once consent has resolved AND the Next-Gen SDK is
     * initialized. The Next-Gen SDK must be initialized before any ad is loaded.
     */
    val canShowAds: Boolean get() = ConsentManager.canShowAds && sdkReady

    /** True once the UMP flow finished (consented, declined, or failed). */
    val consentResolved: Boolean get() = ConsentManager.resolved

    /**
     * Gather UMP consent (shows the form only where required), then start the
     * SDK. Call once on the splash. Outside GDPR regions this resolves almost
     * immediately, so there is no added wait.
     */
    fun ensureConsent(activity: Activity) {
        init(activity)
        ConsentManager.start(activity) { startSdk(activity.applicationContext) }
    }

    /** App start: Remote Config only. The SDK itself starts after consent. */
    fun init(context: Context) {
        if (initialized) return
        initialized = true
        runCatching { AdConfig.init(context.applicationContext) }
            .onFailure { Log.w(TAG, "AdConfig init failed: ${it.message}") }
    }

    /** Next-Gen SDK: initialized on a background thread, app ID passed in code. */
    private fun startSdk(appContext: Context) {
        if (sdkStarted) return
        sdkStarted = true
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                MobileAds.initialize(appContext, InitializationConfig.Builder(appId(appContext)).build()) {
                    Log.d(TAG, "MobileAds (Next-Gen) ready")
                    handler.post { sdkReady = true }
                }
            }.onFailure { Log.w(TAG, "MobileAds init failed: ${it.message}") }
        }
    }

    /**
     * App ID: test ID in debug builds; otherwise the same APPLICATION_ID already in the
     * manifest (UMP still needs it there), so there is only one place to set it.
     */
    private fun appId(context: Context): String {
        val debuggable = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        if (debuggable) return TEST_APP_ID
        val meta = context.packageManager
            .getApplicationInfo(context.packageName, PackageManager.GET_META_DATA).metaData
        return meta?.getString("com.google.android.gms.ads.APPLICATION_ID") ?: TEST_APP_ID
    }

    /** Next-Gen requests carry the ad unit ID. */
    fun request(adUnitId: String): AdRequest = AdRequest.Builder(adUnitId).build()

    // ── Quick network check ──
    private fun isOnline(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    // ────────────────────────────────────────────────────────────
    //  Interstitial
    // ────────────────────────────────────────────────────────────
    fun showInterstitial(
        activity: Activity,
        screenKey: String,
        fallbackScreenKey: String? = null,
        onLoading: (Boolean) -> Unit = {},
        onDone: () -> Unit
    ) {
        // Guard: the completion callback must run exactly once, and always on
        // the main thread, so a late/duplicate ad-dismiss can't double-navigate.
        var finished = false
        val done = {
            if (!finished) {
                finished = true
                handler.post { onDone() }
            }
        }

        if (!canShowAds || PremiumManager.isPremium || !AdConfig.isEnabled(screenKey) ||
            System.currentTimeMillis() - lastInterShownAt < INTER_COOLDOWN_MS
        ) { done(); return }

        if (!isOnline(activity)) { done(); return }

        onLoading(true)
        val timeout = Runnable {
            Log.d(TAG, "Slow internet timeout — giving up")
            onLoading(false)
            done()
        }
        handler.postDelayed(timeout, SLOW_NET_TIMEOUT_MS)

        fun cleanup() = handler.removeCallbacks(timeout)

        // Next-Gen callbacks arrive on a background thread → everything is posted to main.
        fun attempt(unitKey: String, isFallback: Boolean = false) {
            InterstitialAd.load(
                request(AdConfig.interstitialUnit(unitKey)),
                object : AdLoadCallback<InterstitialAd> {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        handler.post {
                            cleanup()
                            onLoading(false)
                            // Timed out already (user moved on) → don't pop a late ad over the next screen.
                            if (finished) return@post
                            ad.adEventCallback = object : InterstitialAdEventCallback {
                                override fun onAdShowedFullScreenContent() {
                                    AppOpenAdManager.suppressNextResume = true
                                }

                                override fun onAdDismissedFullScreenContent() {
                                    lastInterShownAt = System.currentTimeMillis()
                                    done()
                                }

                                override fun onAdFailedToShowFullScreenContent(
                                    fullScreenContentError: FullScreenContentError
                                ) {
                                    done()
                                }
                            }
                            ad.show(activity)
                        }
                    }

                    override fun onAdFailedToLoad(adError: LoadAdError) {
                        handler.post {
                            if (!isFallback && fallbackScreenKey != null &&
                                AdConfig.isEnabled(fallbackScreenKey)
                            ) {
                                Log.d(TAG, "primary failed, trying fallback: $fallbackScreenKey")
                                attempt(fallbackScreenKey, isFallback = true)
                            } else {
                                cleanup()
                                Log.d(TAG, "interstitial load failed: $adError")
                                onLoading(false)
                                done()
                            }
                        }
                    }
                }
            )
        }

        attempt(screenKey)
    }

    // ────────────────────────────────────────────────────────────
    //  Interstitial NOW
    // ────────────────────────────────────────────────────────────
    fun showInterstitialNow(
        activity: Activity,
        screenKey: String,
        onLoading: (Boolean) -> Unit = {},
        onProceed: () -> Unit
    ) {
        var finished = false
        val proceed = {
            if (!finished) {
                finished = true
                handler.post { onProceed() }
            }
        }

        if (!canShowAds || PremiumManager.isPremium || !AdConfig.isEnabled(screenKey)) {
            proceed(); return
        }

        if (!isOnline(activity)) { proceed(); return }

        onLoading(true)
        val timeout = Runnable {
            Log.d(TAG, "Slow internet timeout — giving up")
            onLoading(false)
            proceed()
        }
        handler.postDelayed(timeout, SLOW_NET_TIMEOUT_MS)

        fun cleanup() = handler.removeCallbacks(timeout)

        InterstitialAd.load(
            request(AdConfig.interstitialUnit(screenKey)),
            object : AdLoadCallback<InterstitialAd> {
                override fun onAdLoaded(ad: InterstitialAd) {
                    handler.post {
                        cleanup()
                        onLoading(false)
                        if (finished) return@post   // timed out already → no late ad
                        ad.adEventCallback = object : InterstitialAdEventCallback {
                            override fun onAdShowedFullScreenContent() {
                                AppOpenAdManager.suppressNextResume = true
                            }

                            override fun onAdDismissedFullScreenContent() {
                                proceed()
                            }

                            override fun onAdFailedToShowFullScreenContent(
                                fullScreenContentError: FullScreenContentError
                            ) {
                                proceed()
                            }
                        }
                        ad.show(activity)
                    }
                }

                override fun onAdFailedToLoad(adError: LoadAdError) {
                    handler.post {
                        cleanup()
                        Log.d(TAG, "print interstitial load failed: $adError")
                        onLoading(false)
                        proceed()
                    }
                }
            }
        )
    }

    // ────────────────────────────────────────────────────────────
    //  Rewarded  (with diagnostic logging)
    // ────────────────────────────────────────────────────────────
    fun showRewarded(
        activity: Activity,
        screenKey: String,
        onLoading: (Boolean) -> Unit = {},
        onEarned: () -> Unit,
        onDone: () -> Unit
    ) {
        var finished = false
        val done = {
            if (!finished) {
                finished = true
                handler.post { onDone() }
            }
        }

        if (PremiumManager.isPremium) {
            Log.d(TAG, "rewarded skipped: premium")
            onEarned(); done(); return
        }
        if (!canShowAds) {
            Log.d(TAG, "rewarded skipped: consent / SDK not ready")
            onEarned(); done(); return
        }
        if (!AdConfig.isEnabled(screenKey)) {
            Log.d(TAG, "rewarded skipped: RC disabled for $screenKey")
            onEarned(); done(); return
        }
        if (!isOnline(activity)) {
            Log.d(TAG, "rewarded skipped: offline")
            done(); return
        }

        Log.d(TAG, "rewarded: loading unit=${AdConfig.rewardedUnit()} for $screenKey")
        onLoading(true)
        val timeout = Runnable {
            Log.d(TAG, "rewarded: TIMEOUT (10s) — giving up")
            onLoading(false)
            done()
        }
        handler.postDelayed(timeout, SLOW_NET_TIMEOUT_MS)

        fun cleanup() = handler.removeCallbacks(timeout)

        RewardedAd.load(
            request(AdConfig.rewardedUnit()),
            object : AdLoadCallback<RewardedAd> {
                override fun onAdLoaded(ad: RewardedAd) {
                    handler.post {
                        Log.d(TAG, "rewarded: LOADED, showing…")
                        cleanup()
                        onLoading(false)
                        if (finished) return@post   // timed out already → no late ad
                        var earned = false
                        ad.adEventCallback = object : RewardedAdEventCallback {
                            override fun onAdShowedFullScreenContent() {
                                Log.d(TAG, "rewarded: SHOWED")
                                AppOpenAdManager.suppressNextResume = true
                            }

                            override fun onAdDismissedFullScreenContent() {
                                // Posted, so the reward (also posted) is always counted first.
                                handler.post {
                                    Log.d(TAG, "rewarded: DISMISSED (earned=$earned)")
                                    if (earned) onEarned()
                                    done()
                                }
                            }

                            override fun onAdFailedToShowFullScreenContent(
                                fullScreenContentError: FullScreenContentError
                            ) {
                                Log.d(TAG, "rewarded: FAILED TO SHOW — $fullScreenContentError")
                                done()
                            }
                        }
                        ad.show(activity, object : OnUserEarnedRewardListener {
                            override fun onUserEarnedReward(reward: RewardItem) {
                                handler.post {
                                    Log.d(TAG, "rewarded: REWARD EARNED")
                                    earned = true
                                }
                            }
                        })
                    }
                }

                override fun onAdFailedToLoad(adError: LoadAdError) {
                    handler.post {
                        Log.d(TAG, "rewarded: FAILED TO LOAD — $adError")
                        cleanup()
                        onLoading(false)
                        done()
                    }
                }
            }
        )
    }
}
