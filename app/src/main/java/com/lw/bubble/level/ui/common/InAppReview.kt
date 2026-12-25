package com.lw.bubble.level.ui.common

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.play.core.review.ReviewManagerFactory

/**
 * Google Play in-app review dialog.
 *
 *  • Asked from Home, once per app run, from the 3rd app run on,
 *    and at most once every [ASK_EVERY_DAYS] days.
 *  • Google decides whether the dialog really appears (it has its own quota),
 *    so this never blocks or changes the flow — it just asks.
 *  • Any failure (no Play Store, offline, sideloaded) is swallowed.
 */
object InAppReview {

    private const val TAG = "InAppReview"
    private const val PREFS = "in_app_review"
    private const val KEY_RUNS = "runs"
    private const val KEY_LAST_ASK = "last_ask"
    private const val MIN_RUNS = 3
    private const val ASK_EVERY_DAYS = 4L

    private var checkedThisRun = false

    fun maybeAsk(activity: Activity) {
        if (checkedThisRun) return
        checkedThisRun = true

        val sp = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val runs = sp.getInt(KEY_RUNS, 0) + 1
        sp.edit().putInt(KEY_RUNS, runs).apply()

        val now = System.currentTimeMillis()
        val sinceLast = now - sp.getLong(KEY_LAST_ASK, 0L)
        if (runs < MIN_RUNS || sinceLast < ASK_EVERY_DAYS * 24 * 60 * 60 * 1000L) return

        val manager = ReviewManagerFactory.create(activity)
        manager.requestReviewFlow().addOnCompleteListener { request ->
            if (!request.isSuccessful) {
                Log.d(TAG, "review flow request failed: ${request.exception?.message}")
                return@addOnCompleteListener
            }
            if (activity.isFinishing || activity.isDestroyed) return@addOnCompleteListener
            sp.edit().putLong(KEY_LAST_ASK, now).apply()
            manager.launchReviewFlow(activity, request.result)
        }
    }
}
