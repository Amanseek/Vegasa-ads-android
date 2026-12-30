package com.vegasatech.ads.data

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
import com.android.billingclient.api.QueryPurchasesParams
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Google Play subscriptions. Two products, each with three base plans:
 *   vegasa_pro, vegasa_business  ×  monthly, quarterly, yearly
 * These ids must match Play Console exactly. Prices come from Google Play (what the person really pays);
 * the numbers in [FALLBACK] are only shown until Play answers, or on phones without Play.
 */
object Billing : PurchasesUpdatedListener {
    const val PRO = "vegasa_pro"
    const val BIZ = "vegasa_business"
    val PERIODS = listOf("monthly", "quarterly", "yearly")
    private val MONTHS = mapOf("monthly" to 1, "quarterly" to 3, "yearly" to 12)

    /** Rupees, same as Play Console. */
    val FALLBACK = mapOf(
        PRO to mapOf("monthly" to 499L, "quarterly" to 1299L, "yearly" to 3999L),
        BIZ to mapOf("monthly" to 999L, "quarterly" to 2599L, "yearly" to 7999L),
    )

    data class Price(val total: String, val perMonth: String, val save: String?)

    /** True once Play has answered with our products. */
    var ready by mutableStateOf(false); private set
    var busy by mutableStateOf(false); private set
    /** Which product and period the person pays for now, from Play. */
    var current by mutableStateOf<Pair<String, String>?>(null); private set
    /** Message for the Plans screen (shown once). */
    var note by mutableStateOf<String?>(null)

    private var client: BillingClient? = null
    private var details: Map<String, ProductDetails> = emptyMap()
    private val io = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun init(ctx: Context) {
        if (client != null) return
        client = BillingClient.newBuilder(ctx.applicationContext)
            .setListener(this)
            .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
            .enableAutoServiceReconnection()
            .build()
        connect()
    }

    private fun connect() {
        client?.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(r: BillingResult) {
                if (r.responseCode == BillingClient.BillingResponseCode.OK) { loadProducts(); refresh() }
                else Log.w("VegasaAds", "Billing not available: ${r.responseCode} ${r.debugMessage}")
            }
            override fun onBillingServiceDisconnected() {}
        })
    }

    private fun loadProducts() {
        val c = client ?: return
        val q = QueryProductDetailsParams.newBuilder().setProductList(listOf(PRO, BIZ).map {
            QueryProductDetailsParams.Product.newBuilder().setProductId(it).setProductType(BillingClient.ProductType.SUBS).build()
        }).build()
        c.queryProductDetailsAsync(q) { r, res ->
            if (r.responseCode == BillingClient.BillingResponseCode.OK) {
                details = res.productDetailsList.associateBy { it.productId }
                ready = details.isNotEmpty()
            }
        }
    }

    /** Ask Play which subscriptions this Google account has, and bring the app's plan in line. */
    fun refresh() {
        val c = client ?: return
        c.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build()) { r, list ->
            if (r.responseCode != BillingClient.BillingResponseCode.OK) return@queryPurchasesAsync
            val paid = list.filter { it.purchaseState == Purchase.PurchaseState.PURCHASED }
            if (paid.isEmpty()) {
                current = null
                oldToken = null   // an ended plan can't be "switched" from: a new purchase starts fresh
                if (Store.state.plan != "free") Store.update { it.copy(plan = "free") }
            } else paid.forEach { handle(it, quiet = true) }
        }
    }

    private fun offer(product: String, period: String) =
        details[product]?.subscriptionOfferDetails?.firstOrNull { it.basePlanId == period && it.offerId == null }

    fun price(product: String, period: String): Price {
        val months = MONTHS[period] ?: 1
        val o = offer(product, period)?.pricingPhases?.pricingPhaseList?.lastOrNull()
        val rupees = o?.priceAmountMicros?.div(1_000_000) ?: FALLBACK[product]!![period]!!
        val monthly = (offer(product, "monthly")?.pricingPhases?.pricingPhaseList?.lastOrNull()?.priceAmountMicros?.div(1_000_000))
            ?: FALLBACK[product]!!["monthly"]!!
        val saved = monthly * months - rupees
        return Price(
            total = o?.formattedPrice ?: rs(rupees),
            perMonth = rs((rupees + months / 2) / months),
            save = if (months > 1 && saved > 0) rs(saved) else null,
        )
    }

    fun rs(n: Long): String = "₹" + java.text.NumberFormat.getIntegerInstance(java.util.Locale("en", "IN")).format(n)

    /** Opens Google Play's payment sheet. Returns false if Play isn't ready on this phone. */
    fun buy(activity: Activity, product: String, period: String): Boolean {
        val c = client ?: return false
        val d = details[product] ?: return false
        val o = offer(product, period) ?: return false
        val p = BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(d).setOfferToken(o.offerToken).build()
        val b = BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(p))
        // Already paying for another plan: switch it, and Google gives credit for the unused time.
        oldToken?.let { t ->
            b.setSubscriptionUpdateParams(BillingFlowParams.SubscriptionUpdateParams.newBuilder()
                .setOldPurchaseToken(t)
                .setSubscriptionReplacementMode(BillingFlowParams.SubscriptionUpdateParams.ReplacementMode.WITH_TIME_PRORATION)
                .build())
        }
        return c.launchBillingFlow(activity, b.build()).responseCode == BillingClient.BillingResponseCode.OK
    }

    private var oldToken: String? = null

    override fun onPurchasesUpdated(r: BillingResult, purchases: MutableList<Purchase>?) {
        when (r.responseCode) {
            BillingClient.BillingResponseCode.OK -> purchases?.forEach { handle(it, quiet = false) }
            BillingClient.BillingResponseCode.USER_CANCELED -> {}
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> { note = "You already have this plan."; refresh() }
            else -> note = "Payment didn't go through. Nothing was charged. Please try again."
        }
    }

    private fun handle(p: Purchase, quiet: Boolean) {
        val product = p.products.firstOrNull { it == PRO || it == BIZ } ?: return
        when (p.purchaseState) {
            Purchase.PurchaseState.PENDING -> if (!quiet) note = "Waiting for your payment to finish. Your plan starts as soon as it does."
            Purchase.PurchaseState.PURCHASED -> {
                val plan = if (product == BIZ) "business" else "pro"
                oldToken = p.purchaseToken
                current = product to (current?.takeIf { it.first == product }?.second ?: "")   // period: filled in by our server below
                if (Store.state.plan != plan) Store.update { it.copy(plan = plan) }
                if (!quiet) { busy = false; note = "Welcome to ${if (plan == "pro") "Pro" else "Business"}! Your plan is on." }
                if (!p.isAcknowledged) client?.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(p.purchaseToken).build()) {}
                // Tell our server, so the bigger daily AI limits apply to this phone.
                io.launch {
                    val base = runCatching { Backend.verify(p.purchaseToken, product) }.onFailure { Log.w("VegasaAds", "verify: ${it.message}") }.getOrNull()
                    if (base != null) withContext(Dispatchers.Main) { current = product to base }
                }
            }
            else -> {}
        }
    }

    /** Google Play's own page where people cancel or change a subscription. */
    fun manageUrl(ctx: Context): String {
        val c = current
        return if (c == null) "https://play.google.com/store/account/subscriptions"
        else "https://play.google.com/store/account/subscriptions?sku=${c.first}&package=${ctx.packageName}"
    }
}
