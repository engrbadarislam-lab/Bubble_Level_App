package com.lw.bubble.level.ads

import android.app.Activity
import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.google.android.libraries.ads.mobile.sdk.appopen.AppOpenAd
import com.google.android.libraries.ads.mobile.sdk.appopen.AppOpenAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.lw.bubble.level.billing.PremiumManager
import java.lang.ref.WeakReference

object AppOpenAdManager : DefaultLifecycleObserver,
    Application.ActivityLifecycleCallbacks {

    private const val TAG = "AppOpenAd"
    private const val SCREEN_KEY = "ads_app_open"
    private const val SLOW_NET_TIMEOUT_MS = 10_000L   // ← 10 sec max wait

    private var activityRef: WeakReference<Activity>? = null
    private val currentActivity: Activity?
        get() = activityRef?.get()
    private var coldStartConsumed = false
    private var showingAd = false
    private val handler = Handler(Looper.getMainLooper())

    @Volatile var welcomeBackRequested: Boolean = false
        private set

    @Volatile var appOpenAllowedHere: Boolean = false

    @Volatile var suppressNextResume: Boolean = false

    fun register(app: Application) {
        app.registerActivityLifecycleCallbacks(this)
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)
    }

    // ── Network check ──
    private fun isOnline(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    // ── Foreground trigger ──
    override fun onStart(owner: LifecycleOwner) {
        if (!coldStartConsumed) { coldStartConsumed = true; return }
//        if (suppressNextResume) { suppressNextResume = false; return }
        if (PremiumManager.isPremium) return
        if (!AdConfig.isEnabled(SCREEN_KEY)) return
        if (showingAd) return
//        if (!appOpenAllowedHere) return
        welcomeBackRequested = true
    }

    fun consumeWelcomeBackRequest() { welcomeBackRequested = false }

    /**
     * Called by the Welcome Back overlay AFTER it's visible.
     * No internet → dismiss immediately.
     * Slow internet → 10s timeout then dismiss.
     */
    fun loadAndShow(onFinished: () -> Unit) {
        val activity = currentActivity
        // Next-Gen: no ad request before consent + SDK init.
        if (activity == null || PremiumManager.isPremium ||
            !AdConfig.isEnabled(SCREEN_KEY) || !AdManager.canShowAds
        ) { onFinished(); return }

        // onFinished must run once only (timeout vs. ad callbacks).
        var finished = false
        val finish = { if (!finished) { finished = true; onFinished() } }

        // 1) No internet at all → skip silently, dismiss welcome back
        if (!isOnline(activity)) { onFinished(); return }

        // 2) Online → start 10s safety timer for slow network
        val timeout = Runnable {
            Log.d(TAG, "Slow internet timeout — giving up on app open")
            finish()
        }
        handler.postDelayed(timeout, SLOW_NET_TIMEOUT_MS)

        fun cleanup() = handler.removeCallbacks(timeout)

        // Next-Gen callbacks arrive on a background thread → posted to main.
        AppOpenAd.load(
            AdManager.request(AdConfig.appOpenUnit()),
            object : AdLoadCallback<AppOpenAd> {
                override fun onAdLoaded(ad: AppOpenAd) {
                    handler.post {
                        cleanup()
                        if (finished) return@post   // timed out already → no late ad
                        ad.adEventCallback = object : AppOpenAdEventCallback {
                            override fun onAdDismissedFullScreenContent() {
                                handler.post { showingAd = false; finish() }
                            }
                            override fun onAdFailedToShowFullScreenContent(
                                fullScreenContentError: FullScreenContentError
                            ) {
                                handler.post { showingAd = false; finish() }
                            }
                            override fun onAdShowedFullScreenContent() {
                                showingAd = true
                            }
                        }
                        val act = currentActivity
                        if (act != null) ad.show(act) else finish()
                    }
                }

                override fun onAdFailedToLoad(adError: LoadAdError) {
                    handler.post {
                        cleanup()
                        Log.d(TAG, "app open load failed: $adError")
                        finish()
                    }
                }
            }
        )
    }

    // ── ActivityLifecycleCallbacks ──
    override fun onActivityStarted(activity: Activity) {
        if (!showingAd) activityRef = WeakReference(activity)
    }
    override fun onActivityResumed(activity: Activity) {
        if (!showingAd) activityRef = WeakReference(activity)
    }
    override fun onActivityCreated(a: Activity, b: Bundle?) {}
    override fun onActivityPaused(a: Activity) {}
    override fun onActivityStopped(a: Activity) {}
    override fun onActivitySaveInstanceState(a: Activity, b: Bundle) {}
    override fun onActivityDestroyed(a: Activity) {
        if (currentActivity == a) activityRef = null
    }
}