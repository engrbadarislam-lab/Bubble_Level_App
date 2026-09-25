package com.lw.bubble.level.billing

import android.app.Activity
import android.content.Context
import android.util.Log
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryProductDetailsResult
import com.android.billingclient.api.QueryPurchasesParams
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/** A purchasable offer surfaced to the paywall UI. */
data class Offer(
    val productId: String,
    val basePlanId: String?,          // null for the one-time lifetime product
    val offerToken: String?,          // subs: base-plan/offer token; one-time: offer token if any
    val formattedPrice: String,       // e.g. "Rs 2,550"
    val billingPeriod: String?,       // ISO-8601, e.g. "P1W"
    val hasFreeTrial: Boolean,
    val trialPeriod: String?,         // e.g. "P3D"
    val productDetails: ProductDetails,
)

/**
 * Play Billing Library 9.
 *
 * Changes vs the v7 version:
 *  - queryProductDetailsAsync now returns a [QueryProductDetailsResult]
 *    (productDetailsList + unfetchedProductList) instead of a plain list.
 *  - enableAutoServiceReconnection(): the client reconnects by itself if the
 *    Play service drops, so calls no longer fail with SERVICE_DISCONNECTED.
 *  - One-time products can have multiple offers; we read
 *    oneTimePurchaseOfferDetailsList and pass its offer token to the flow.
 *
 * Entitlement rule: the user is premium if they hold an ACTIVE subscription OR
 * the lifetime product. Purchases must be acknowledged within 3 days or Play
 * automatically refunds them — [handlePurchase] does that immediately.
 *
 * Premium state is written to [PremiumManager], which persists it to Prefs and
 * exposes it as a StateFlow for the UI. [PremiumManager.init] must be called
 * (in Application.onCreate) before this class is created.
 *
 * We re-query on every start ([restore]), which is what makes the purchase
 * survive a reinstall or a new device. Entitlement is derived from Play, never
 * from our local flag alone.
 */
class BillingManager(
    context: Context,
) {
    private companion object { const val TAG = "BubbleBilling" }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _offers = MutableStateFlow<List<Offer>>(emptyList())
    val offers: StateFlow<List<Offer>> = _offers.asStateFlow()

    private val _purchaseError = MutableStateFlow<String?>(null)
    val purchaseError: StateFlow<String?> = _purchaseError.asStateFlow()

    private val purchasesListener = PurchasesUpdatedListener { result, purchases ->
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                purchases?.forEach { scope.launch { handlePurchase(it) } }
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                // User already owns it (e.g. bought on another device) — re-sync.
                scope.launch { restore() }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                // Not an error; the user simply backed out.
            }
            else -> {
                Log.w(TAG, "Purchase failed: ${result.responseCode} ${result.debugMessage}")
                _purchaseError.value = result.debugMessage.ifBlank { "Purchase failed" }
            }
        }
    }

    private val client: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener(purchasesListener)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder().enableOneTimeProducts().build()
        )
        // PBL 8+: reconnect automatically when the Play service disconnects.
        .enableAutoServiceReconnection()
        .build()

    @Volatile
    private var connected = false

    fun connect(onReady: () -> Unit = {}) {
        if (connected) { onReady(); return }
        runCatching {
            client.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    connected = result.responseCode == BillingClient.BillingResponseCode.OK
                    if (connected) {
                        scope.launch {
                            queryOffers()
                            restore()
                        }
                    } else {
                        Log.w(TAG, "Billing setup failed: ${result.responseCode} ${result.debugMessage}")
                    }
                    onReady()
                }

                override fun onBillingServiceDisconnected() {
                    // Auto-reconnection handles the next call; just note it.
                    connected = false
                }
            })
        }.onFailure { onReady() }
    }

    /**
     * Force a fresh product query.
     *
     * [connect] early-returns once connected, so it will NOT re-query. That matters:
     * activate a new base plan in Play Console while the app is running and the old
     * cached list sticks around. The paywall calls this every time it opens.
     */
    fun refreshOffers() {
        if (!connected) { connect(); return }
        scope.launch { queryOffers() }
    }

    // ------------------------------------------------------------------ query

    /** PBL 8+/9 product query: returns BillingResult + QueryProductDetailsResult. */
    private suspend fun queryDetails(
        params: QueryProductDetailsParams,
    ): Pair<BillingResult, QueryProductDetailsResult> =
        suspendCancellableCoroutine { cont ->
            client.queryProductDetailsAsync(params) { billingResult, detailsResult ->
                if (cont.isActive) cont.resume(billingResult to detailsResult)
            }
        }

    /** Suspend wrapper for queryPurchasesAsync (no billing-ktx needed). */
    private suspend fun queryPurchases(
        productType: String,
    ): Pair<BillingResult, List<Purchase>> =
        suspendCancellableCoroutine { cont ->
            client.queryPurchasesAsync(
                QueryPurchasesParams.newBuilder().setProductType(productType).build()
            ) { billingResult, purchases ->
                if (cont.isActive) cont.resume(billingResult to purchases)
            }
        }

    /** Suspend wrapper for acknowledgePurchase (no billing-ktx needed). */
    private suspend fun acknowledge(purchaseToken: String): BillingResult =
        suspendCancellableCoroutine { cont ->
            client.acknowledgePurchase(
                AcknowledgePurchaseParams.newBuilder()
                    .setPurchaseToken(purchaseToken)
                    .build()
            ) { billingResult ->
                if (cont.isActive) cont.resume(billingResult)
            }
        }

    private fun productList(ids: List<String>, type: String) =
        QueryProductDetailsParams.newBuilder()
            .setProductList(
                ids.map {
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(it)
                        .setProductType(type)
                        .build()
                }
            ).build()

    private suspend fun queryOffers() {
        val result = mutableListOf<Offer>()

        runCatching {
            // ---- Subscriptions
            if (BillingIds.allSubs.isNotEmpty()) {
                val (subBilling, subDetails) =
                    queryDetails(productList(BillingIds.allSubs, BillingClient.ProductType.SUBS))
                val subs = subDetails.productDetailsList

                // If a base plan you activated in Play Console isn't in this log, Play is
                // not returning it -- the app is fine and the problem is Console-side
                // (inactive plan, no price for your country, or propagation delay).
                Log.d(TAG, "SUBS response=${subBilling.responseCode} products=${subs.size}")
                subDetails.unfetchedProductList.forEach {
                    Log.w(TAG, "  SUBS not fetched: ${it.productId} status=${it.statusCode}")
                }
                subs.forEach { pd ->
                    val plans = pd.subscriptionOfferDetails
                        ?.joinToString { "${it.basePlanId}${if (it.offerId != null) "/" + it.offerId else ""}" }
                    Log.d(TAG, "  ${pd.productId} -> basePlans: $plans")
                }

                subs.forEach { pd ->
                    pd.subscriptionOfferDetails?.forEach { offer ->
                        val phases = offer.pricingPhases.pricingPhaseList
                        // A free trial shows up as a phase with priceAmountMicros == 0.
                        val trial = phases.firstOrNull { it.priceAmountMicros == 0L }
                        val paid = phases.lastOrNull { it.priceAmountMicros > 0L }
                        result += Offer(
                            productId = pd.productId,
                            basePlanId = offer.basePlanId,
                            offerToken = offer.offerToken,
                            formattedPrice = paid?.formattedPrice.orEmpty(),
                            billingPeriod = paid?.billingPeriod,
                            hasFreeTrial = trial != null,
                            trialPeriod = trial?.billingPeriod,
                            productDetails = pd,
                        )
                    }
                }
            }

            // ---- One-time (lifetime) products
            if (BillingIds.allInApp.isNotEmpty()) {
                val (inappBilling, inappDetails) =
                    queryDetails(productList(BillingIds.allInApp, BillingClient.ProductType.INAPP))
                val inapps = inappDetails.productDetailsList

                Log.d(TAG, "INAPP response=${inappBilling.responseCode} products=${inapps.size}")
                inappDetails.unfetchedProductList.forEach {
                    Log.w(TAG, "  INAPP not fetched: ${it.productId} status=${it.statusCode}")
                }

                inapps.forEach { pd ->
                    // PBL 8+: one-time products can carry several offers. Use the first
                    // (default) one; fall back to the legacy single-offer getter.
                    val oneTime = pd.oneTimePurchaseOfferDetailsList?.firstOrNull()
                        ?: pd.oneTimePurchaseOfferDetails
                    result += Offer(
                        productId = pd.productId,
                        basePlanId = null,
                        offerToken = oneTime?.offerToken,
                        formattedPrice = oneTime?.formattedPrice.orEmpty(),
                        billingPeriod = null,
                        hasFreeTrial = false,
                        trialPeriod = null,
                        productDetails = pd,
                    )
                }
            }
        }.onFailure { Log.e(TAG, "queryOffers failed", it) }

        Log.d(TAG, "Offers surfaced to paywall: " +
                result.joinToString { "${it.basePlanId ?: it.productId}=${it.formattedPrice}" })
        _offers.value = result
    }

    // --------------------------------------------------------------- purchase
    fun launchPurchase(activity: Activity, offer: Offer) {
        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(offer.productDetails)
            .apply { offer.offerToken?.takeIf { it.isNotBlank() }?.let { setOfferToken(it) } }
            .build()

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParams))
            .build()

        runCatching {
            val result = client.launchBillingFlow(activity, flowParams)
            if (result.responseCode != BillingClient.BillingResponseCode.OK &&
                result.responseCode != BillingClient.BillingResponseCode.USER_CANCELED
            ) {
                Log.w(TAG, "launchBillingFlow: ${result.responseCode} ${result.debugMessage}")
            }
        }.onFailure { _purchaseError.value = "Could not open Google Play" }
    }

    private suspend fun handlePurchase(purchase: Purchase) {
        // PENDING purchases (e.g. cash payment) are not premium yet; they arrive
        // again through the listener / restore() once they complete.
        if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED) return

        // Acknowledge within 3 days or Play auto-refunds it.
        acknowledgeIfNeeded(purchase)

        Log.d(TAG, "Purchase complete: ${purchase.products} -> premium ON")
        PremiumManager.setPremium(true)
    }

    private suspend fun acknowledgeIfNeeded(purchase: Purchase) {
        if (purchase.isAcknowledged) return
        runCatching {
            val r = acknowledge(purchase.purchaseToken)
            if (r.responseCode != BillingClient.BillingResponseCode.OK) {
                Log.w(TAG, "acknowledge: ${r.responseCode} ${r.debugMessage}")
            }
        }.onFailure { Log.e(TAG, "acknowledge failed", it) }
    }

    /**
     * Re-derives entitlement from Play. Called on every connect.
     *
     * Only overwrites the premium flag when BOTH queries succeed, so a network
     * failure never strips premium from a paying user.
     */
    suspend fun restore() {
        runCatching {
            val (subsBilling, subs) = queryPurchases(BillingClient.ProductType.SUBS)
            val (inappBilling, inapps) = queryPurchases(BillingClient.ProductType.INAPP)

            val ok = BillingClient.BillingResponseCode.OK
            if (subsBilling.responseCode != ok || inappBilling.responseCode != ok) {
                Log.w(TAG, "restore skipped: Play query failed, keeping cached premium flag")
                return
            }

            var premium = false
            (subs + inapps).forEach { p ->
                if (p.purchaseState == Purchase.PurchaseState.PURCHASED) {
                    premium = true
                    acknowledgeIfNeeded(p)
                }
            }

            Log.d(TAG, "restore: premium=$premium")
            PremiumManager.setPremium(premium)
        }.onFailure { Log.e(TAG, "restore failed", it) }
    }

    fun clearError() { _purchaseError.value = null }
}