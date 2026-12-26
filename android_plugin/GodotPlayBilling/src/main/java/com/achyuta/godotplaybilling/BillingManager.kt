package com.achyuta.godotplaybilling

import android.app.Activity
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import org.godotengine.godot.Dictionary
import java.util.concurrent.ConcurrentHashMap

/**
 * Creates a [BillingClient] that reports purchase updates to `listener`.
 */
fun interface BillingClientFactory {
    fun create(listener: PurchasesUpdatedListener, enableAutoServiceReconnection: Boolean): BillingClient
}

/**
 * Sends a signal to Godot.
 */
fun interface SignalEmitter {
    fun emit(signal: Signal, vararg args: Any)
}

/**
 * Billing logic behind [GodotPlayBilling].
 *
 * It has no dependency on a running Godot engine, so it can be unit tested. The methods are
 * documented on [GodotPlayBilling], which exposes them to Godot.
 */
class BillingManager(
    private val clientFactory: BillingClientFactory,
    private val signals: SignalEmitter
) {

    /**
     * Latest details of each queried product, by product ID. A new query replaces the old entry, so
     * purchases never use outdated prices or offers. Concurrent because billing callbacks and Godot
     * calls can run on different threads.
     */
    private val productDetailsById = ConcurrentHashMap<String, ProductDetails>()

    /**
     * Billing client for handling Google Play Billing operations. Null until [startConnection] is
     * called; until then, calls report [BillingResponseCode.SERVICE_DISCONNECTED].
     */
    private var billingClient: BillingClient? = null

    /**
     * Whether [billingClient] was built with automatic reconnection. It cannot be changed afterwards.
     */
    private var autoReconnectEnabled: Boolean = false

    fun startConnection(enableAutoServiceReconnection: Boolean) {
        val existing = billingClient

        if (existing != null && autoReconnectEnabled == enableAutoServiceReconnection) {
            when (existing.connectionState) {
                BillingClient.ConnectionState.CONNECTED -> {
                    signals.emit(Signal.Connected)
                    return
                }
                BillingClient.ConnectionState.CONNECTING -> return
                BillingClient.ConnectionState.DISCONNECTED -> {
                    connect(existing)
                    return
                }
            }
        }

        existing?.endConnection()

        val client = clientFactory.create(::onPurchasesUpdated, enableAutoServiceReconnection)
        billingClient = client
        autoReconnectEnabled = enableAutoServiceReconnection
        connect(client)
    }

    fun endConnection() {
        billingClient?.endConnection()
    }

    fun isReady(): Boolean {
        return billingClient?.isReady ?: false
    }

    fun getConnectionState(): Int {
        return billingClient?.connectionState ?: BillingClient.ConnectionState.DISCONNECTED
    }

    fun queryPurchase(type: String) {
        val client = clientOrEmit(Signal.QueryPurchasesError) ?: return

        val params = QueryPurchasesParams.newBuilder()
            .setProductType(type)
            .build()

        client.queryPurchasesAsync(params) { result, purchases ->
            if (result.responseCode == BillingResponseCode.OK) {
                signals.emit(
                    Signal.QueryPurchasesResponse,
                    convertPurchaseListToJson(purchases).toString()
                )
            } else {
                signals.emit(Signal.QueryPurchasesError, result.responseCode, result.debugMessage)
            }
        }
    }

    fun queryProductDetails(productIdList: Array<String>, type: String) {
        val client = clientOrEmit(Signal.ProductDetailsQueryError, productIdList) ?: return

        val products = productIdList.map { id ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id)
                .setProductType(type)
                .build()
        }

        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(products)
            .build()

        client.queryProductDetailsAsync(params) { result, detailsResult ->
            if (result.responseCode == BillingResponseCode.OK) {
                detailsResult.productDetailsList.forEach {
                    productDetailsById[it.productId] = it
                }
                signals.emit(
                    Signal.ProductDetailsQueryCompleted,
                    convertProductDetailsListToJson(detailsResult.productDetailsList).toString()
                )
            } else {
                signals.emit(
                    Signal.ProductDetailsQueryError,
                    result.responseCode, result.debugMessage, productIdList
                )
            }
        }
    }

    fun purchase(activity: Activity?, productId: String): Dictionary {
        return launchBillingFlow(activity, productId, offerToken = "")
    }

    fun subscribe(activity: Activity?, productId: String, selectedOfferToken: String): Dictionary {
        return launchBillingFlow(activity, productId, selectedOfferToken)
    }

    fun consumePurchase(purchaseToken: String) {
        val client = clientOrEmit(Signal.PurchaseConsumptionError, purchaseToken) ?: return

        val params = ConsumeParams.newBuilder()
            .setPurchaseToken(purchaseToken)
            .build()

        client.consumeAsync(params) { result, token ->
            if (result.responseCode == BillingResponseCode.OK) {
                signals.emit(Signal.PurchaseConsumed, token)
            } else {
                signals.emit(
                    Signal.PurchaseConsumptionError,
                    result.responseCode, result.debugMessage, token
                )
            }
        }
    }

    fun acknowledgePurchase(purchaseToken: String) {
        val client = clientOrEmit(Signal.PurchaseAcknowledgementError, purchaseToken) ?: return

        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchaseToken)
            .build()

        client.acknowledgePurchase(params) { result ->
            if (result.responseCode == BillingResponseCode.OK) {
                signals.emit(Signal.PurchaseAcknowledged, purchaseToken)
            } else {
                signals.emit(
                    Signal.PurchaseAcknowledgementError,
                    result.responseCode, result.debugMessage, purchaseToken
                )
            }
        }
    }

    private fun connect(client: BillingClient) {
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingServiceDisconnected() {
                signals.emit(Signal.Disconnected)
            }

            override fun onBillingSetupFinished(billingResult: BillingResult) {
                if (billingResult.responseCode == BillingResponseCode.OK) {
                    signals.emit(Signal.Connected)
                } else {
                    signals.emit(
                        Signal.ConnectError,
                        billingResult.responseCode, billingResult.debugMessage
                    )
                }
            }
        })
    }

    private fun onPurchasesUpdated(result: BillingResult, purchases: List<Purchase>?) {
        if (result.responseCode == BillingResponseCode.OK && purchases != null) {
            signals.emit(Signal.PurchasesUpdated, convertPurchaseListToJson(purchases).toString())
        } else {
            signals.emit(Signal.PurchasesUpdatedError, result.responseCode, result.debugMessage)
        }
    }

    /**
     * Returns the client. If [startConnection] has not been called, emits [errorSignal] with
     * [extraArgs] after the code and message, and returns null.
     */
    private fun clientOrEmit(errorSignal: Signal, vararg extraArgs: Any): BillingClient? {
        if (billingClient == null) {
            signals.emit(
                errorSignal,
                BillingResponseCode.SERVICE_DISCONNECTED, NOT_STARTED_MESSAGE, *extraArgs
            )
        }
        return billingClient
    }

    /**
     * Launches the purchase screen. An empty [offerToken] uses the product's default offer.
     */
    private fun launchBillingFlow(
        activity: Activity?,
        productId: String,
        offerToken: String
    ): Dictionary {
        val client = billingClient
            ?: return errorResult(BillingResponseCode.SERVICE_DISCONNECTED, NOT_STARTED_MESSAGE)

        try {
            val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
                .setProductDetails(productDetailsById[productId]!!)

            if (offerToken != "") {
                productParams.setOfferToken(offerToken)
            }

            val params = BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(listOf(productParams.build()))
                .build()

            val result = client.launchBillingFlow(activity!!, params)

            if (result.responseCode != BillingResponseCode.OK) {
                return errorResult(result.responseCode, result.debugMessage)
            }
            return Dictionary().apply { this["status"] = 0 }
        } catch (exception: Exception) {
            return Dictionary().apply {
                this["status"] = 1
                this["debug_message"] = exception.message
            }
        }
    }

    private fun errorResult(responseCode: Int, debugMessage: String): Dictionary {
        return Dictionary().apply {
            this["status"] = 1
            this["response_code"] = responseCode
            this["debug_message"] = debugMessage
        }
    }

    private companion object {
        const val NOT_STARTED_MESSAGE = "Billing client not started. Call start_connection() first."
    }
}
