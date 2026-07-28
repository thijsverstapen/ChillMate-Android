package com.bijthijs.chillmate.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.consumePurchase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Play Billing counterpart of the iOS TipStore (StoreKit). Tips are consumable
 * products; they unlock nothing — everything in ChillMate stays free.
 *
 * Product ids to create in Play Console (in-app products, consumable):
 * tip_coffee, tip_pizza, tip_generous.
 */
class TipStore(context: Context) : PurchasesUpdatedListener {

    data class TipProduct(
        val id: String,
        val title: String,
        val detail: String,
        val fallbackPrice: String,
        val details: ProductDetails? = null
    ) {
        val price: String get() = details?.oneTimePurchaseOfferDetails?.formattedPrice ?: fallbackPrice
    }

    enum class LoadState { IDLE, LOADING, LOADED, FAILED }
    sealed class Outcome {
        data object Success : Outcome()
        data object Cancelled : Outcome()
        data class Failed(val message: String?) : Outcome()
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val baseOptions = listOf(
        TipProduct("tip_coffee", "Buy me a coffee", "A little caffeine for late-night coding", "€3"),
        TipProduct("tip_pizza", "Treat me to a pizza", "Fuel for a whole new feature", "€10"),
        TipProduct("tip_generous", "Sponsor a feature", "Wow, thank you so much", "€25")
    )

    val products = MutableStateFlow(baseOptions)
    val loadState = MutableStateFlow(LoadState.IDLE)
    val lastOutcome = MutableStateFlow<Outcome?>(null)

    private val client: BillingClient = BillingClient.newBuilder(context)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder().enableOneTimeProducts().build()
        )
        .build()

    fun connectAndLoad() {
        if (loadState.value == LoadState.LOADING || loadState.value == LoadState.LOADED) return
        loadState.value = LoadState.LOADING
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    queryProducts()
                } else {
                    loadState.value = LoadState.FAILED
                }
            }

            override fun onBillingServiceDisconnected() {
                loadState.value = LoadState.FAILED
            }
        })
    }

    private fun queryProducts() {
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(
                baseOptions.map {
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(it.id)
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build()
                }
            )
            .build()

        client.queryProductDetailsAsync(params) { result, detailsList ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK && detailsList.isNotEmpty()) {
                products.value = baseOptions.map { option ->
                    option.copy(details = detailsList.firstOrNull { it.productId == option.id })
                }
                loadState.value = LoadState.LOADED
            } else {
                loadState.value = LoadState.FAILED
            }
        }
    }

    fun purchase(activity: Activity, productId: String) {
        val details = products.value.firstOrNull { it.id == productId }?.details
        if (details == null) {
            lastOutcome.value = Outcome.Failed(
                "Tipping isn't available right now. Make sure you're signed in to the Play Store, then try again."
            )
            return
        }
        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(
                    BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(details)
                        .build()
                )
            )
            .build()
        client.launchBillingFlow(activity, params)
    }

    override fun onPurchasesUpdated(
        result: BillingResult,
        purchases: MutableList<com.android.billingclient.api.Purchase>?
    ) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                purchases?.forEach { purchase ->
                    scope.launch {
                        // Tips are consumable so they can be given again.
                        client.consumePurchase(
                            ConsumeParams.newBuilder()
                                .setPurchaseToken(purchase.purchaseToken)
                                .build()
                        )
                        lastOutcome.value = Outcome.Success
                    }
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED ->
                lastOutcome.value = Outcome.Cancelled
            else ->
                lastOutcome.value = Outcome.Failed(result.debugMessage.ifBlank { null })
        }
    }
}
