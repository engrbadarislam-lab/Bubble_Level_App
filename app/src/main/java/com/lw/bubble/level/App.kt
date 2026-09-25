package com.lw.bubble.level

import android.app.Application
import com.lw.bubble.level.ads.AdManager
import com.lw.bubble.level.ads.AppOpenAdManager
import com.lw.bubble.level.billing.BillingManager
import com.lw.bubble.level.billing.PremiumManager
import com.lw.bubble.level.core.LevelEngine
import com.lw.bubble.level.data.Entitlements
import com.lw.bubble.level.data.SettingsRepository
import com.lw.bubble.level.data.records.RecordsRepository

/** Simple manual DI container. Access via (application as App).container. */
class App : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        PremiumManager.init(this)          // must run before BillingManager is created
        container = AppContainer(this)
        AdManager.init(this)
        AppOpenAdManager.register(this)

        container.billing.connect()
    }
}

class AppContainer(app: App) {
    val settings = SettingsRepository(app)
    val entitlements = Entitlements(app)   // still used for the 24h rewarded unlocks
    val levelEngine = LevelEngine(app)
    val records = RecordsRepository(app)
    val billing = BillingManager(app)
}