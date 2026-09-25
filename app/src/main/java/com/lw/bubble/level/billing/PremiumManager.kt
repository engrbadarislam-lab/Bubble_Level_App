package com.lw.bubble.level.billing

import android.content.Context
import com.lw.bubble.level.data.Prefs.isPremium
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow


    object PremiumManager {

        private var appContext: Context? = null

        private val _isPremium = MutableStateFlow(false)
        val isPremiumFlow: StateFlow<Boolean> = _isPremium

        fun init(context: Context) {
            if (appContext != null) return
            appContext = context.applicationContext
            _isPremium.value = context.applicationContext.isPremium
        }

        val isPremium: Boolean
            get() = _isPremium.value

        fun setPremium(value: Boolean) {
            appContext?.isPremium = value
            _isPremium.value = value
        }
    }
