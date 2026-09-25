package com.lw.bubble.level.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.entStore: DataStore<Preferences> by preferencesDataStore(name = "entitlements")

/** Features that can be gated behind premium. */
enum class PremiumFeature { LASER_LEVEL, KEEP_SCREEN_ON, VIBRANT_YELLOW }

/**
 * Access model mirroring the competitor:
 *  - [isPremium]  : permanent unlock (from a Play Billing purchase in phase 4).
 *  - timed unlock : "watch an ad, unlock this feature for 24h" (rewarded ad).
 *
 * A feature is unlocked if the user is premium OR the feature's timed unlock is
 * still in the future.
 */
data class Access(
    val isPremium: Boolean = false,
    val timedUnlockExpiry: Map<PremiumFeature, Long> = emptyMap(),
) {
    fun isUnlocked(feature: PremiumFeature, now: Long = System.currentTimeMillis()): Boolean =
        isPremium || (timedUnlockExpiry[feature] ?: 0L) > now
}

class Entitlements(private val context: Context) {

    private object Keys {
        val PREMIUM = booleanPreferencesKey("is_premium")
        fun expiry(f: PremiumFeature) = longPreferencesKey("expiry_${f.name}")
    }

    val access: Flow<Access> = context.entStore.data.map { p ->
        Access(
            isPremium = p[Keys.PREMIUM] ?: false,
            timedUnlockExpiry = PremiumFeature.entries.associateWith { f ->
                p[Keys.expiry(f)] ?: 0L
            },
        )
    }

    /** Called after a successful purchase (phase 4). */
    suspend fun setPremium(value: Boolean) =
        context.entStore.edit { it[Keys.PREMIUM] = value }

    /** Called after a rewarded ad completes (phase 3). Default 24h window. */
    suspend fun grantTimedUnlock(
        feature: PremiumFeature,
        durationMs: Long = 24L * 60 * 60 * 1000,
    ) = context.entStore.edit {
        it[Keys.expiry(feature)] = System.currentTimeMillis() + durationMs
    }

    /**
     * Wipes premium AND every timed unlock.
     *
     * This exists because of a very easy trap while testing: watching a *test*
     * rewarded ad grants a real 24h unlock, so the laser gate then legitimately
     * stops appearing and it looks like gating is broken. Call this to get back
     * to a clean locked state. Debug-only in the UI.
     *
     * Note it does NOT revoke a real purchase — BillingManager.restore() will set
     * premium back to true on the next connect if Play says the user owns it.
     */
    suspend fun clearAll() = context.entStore.edit { prefs ->
        prefs[Keys.PREMIUM] = false
        PremiumFeature.entries.forEach { prefs[Keys.expiry(it)] = 0L }
    }
}
