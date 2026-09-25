package com.lw.bubble.level.data

import android.content.Context

object Prefs {

    private const val NAME = "bubble_level"

    private fun sp(context: Context) =
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    var Context.isPremium: Boolean
        get() = sp(this).getBoolean("premium", false)
        set(v) { sp(this).edit().putBoolean("premium", v).apply() }
}