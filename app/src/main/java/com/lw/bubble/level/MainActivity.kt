package com.lw.bubble.level

import android.content.Context
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lw.bubble.level.ads.WelcomeBackHost
import com.lw.bubble.level.data.Access
import com.lw.bubble.level.data.PremiumFeature
import com.lw.bubble.level.data.Settings
import com.lw.bubble.level.i18n.LocaleStore
import com.lw.bubble.level.ui.nav.AppNav
import com.lw.bubble.level.ui.theme.BubbleLevelTheme
import com.lw.bubble.level.ui.theme.LevelTheme

class MainActivity : ComponentActivity() {

    /**
     * Applies the user's chosen language. This has to happen here — before any
     * resource is resolved — which is why the language lives in SharedPreferences
     * rather than DataStore (see i18n/LocaleStore).
     */
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleStore.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Draw behind the system bars, but transparent with LIGHT icons
        // (SystemBarStyle.dark == light icons). Screens consume the insets
        // themselves via Modifier.safeDrawingPadding().
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )

        val container = (application as App).container

        // App-open ad on return to foreground. It stays disarmed until the splash
        // has finished, so a cold start never shows two full-screen ads in a row.
        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) {
            }
        })

        setContent {
            val settings by container.settings.settings
                .collectAsStateWithLifecycle(initialValue = Settings())
            val access by container.entitlements.access
                .collectAsStateWithLifecycle(initialValue = Access())

            // Keep-screen-on is a premium feature. Enforce it here as well as in the
            // menu, so an expired subscription can't leave the flag stuck on.
            val keepOn = settings.keepScreenOn &&
                access.isUnlocked(PremiumFeature.KEEP_SCREEN_ON)

            LaunchedEffect(keepOn) {
                if (keepOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            BubbleLevelTheme(appTheme = settings.theme) {
                Surface(Modifier.fillMaxSize(), color = LevelTheme.colors.background) {
                    WelcomeBackHost {
                        AppNav(container)

                    }
                }
            }
        }
    }
}
