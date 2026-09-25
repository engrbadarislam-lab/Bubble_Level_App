package com.lw.bubble.level.ui.common

import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * All helpers swallow failures: a missing browser, email client, or Play Store
 * must never crash the app. Replace the placeholder URLs/e-mail with your real
 * ones before release.
 */
object AppLinks {

    private fun open(context: Context, intent: Intent) {
        runCatching {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun openUrl(context: Context, url: String) {
        open(context, Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }

    fun rateApp(context: Context) {
        val pkg = context.packageName
        // Prefer the Play Store app; fall back to the web listing.
        val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg"))
        val handled = runCatching {
            context.startActivity(market.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true
        }.getOrDefault(false)
        if (!handled) openUrl(context, "https://play.google.com/store/apps/details?id=$pkg")
    }

    fun shareApp(context: Context) {
        val pkg = context.packageName
        val text = "Check out this level app: https://play.google.com/store/apps/details?id=$pkg"
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        open(context, Intent.createChooser(send, "Share App"))
    }

    fun emailSupport(context: Context, email: String) {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:$email")
            putExtra(Intent.EXTRA_SUBJECT, "Bubble Level support")
        }
        open(context, intent)
    }
}
