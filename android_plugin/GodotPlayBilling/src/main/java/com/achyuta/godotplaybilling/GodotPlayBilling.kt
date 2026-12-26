package com.achyuta.godotplaybilling

import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import org.godotengine.godot.Dictionary
import org.godotengine.godot.Godot
import org.godotengine.godot.plugin.GodotPlugin
import org.godotengine.godot.plugin.SignalInfo
import org.godotengine.godot.plugin.UsedByGodot

/**
 * A Godot plugin for integrating Google Play Billing functionality.
 *
 * This plugin allows querying products, making purchases, and handling in-app billing flows.
 *
 * @constructor Initializes the GodotPlayBilling plugin.
 * @param godot The Godot instance for which the plugin is created.
 */
@Suppress("unused")
class GodotPlayBilling(godot: Godot): GodotPlugin(godot) {

    override fun getPluginName(): String = "GodotPlayBilling"

    private val billing = BillingManager(::createClient) { signal, args ->
        emitSignal(signal.value, *args)
    }

    /**
     * Starts the connection to the Google Play Billing service.
     *
     * This function initializes the [BillingClient] and attempts to establish a connection
     * to the Google Play Billing service. The connection result is communicated to Godot
     * via signals.
     *
     * It is safe to call this again, only one client is ever open:
     * - Already connected: emits `Signal.Connected` again and keeps the connection.
     * - Still connecting: does nothing, the pending attempt emits its result.
     * - Disconnected: reconnects the same client.
     * - Closed by [endConnection], or called with a different [enableAutoServiceReconnection]:
     *   closes the old client and starts a new one.
     *
     * @param enableAutoServiceReconnection
     * If `true`, the billing client will automatically attempt to reconnect if the
     * billing service gets disconnected.
     * If `false`, the client will not attempt automatic reconnection and the developer
     * must call `startConnection()` again manually.
     *
     * Signals emitted:
     * - `Signal.Connected`:
     *   Emitted when the billing client is successfully connected.
     *
     * - `Signal.Disconnected`:
     *   Emitted when the billing service is disconnected after being connected.
     *
     * - `Signal.ConnectError`:
     *   Emitted if the billing client fails to connect.
     *   Parameters:
     *   - `responseCode` (Int): Billing response code.
     *   - `debugMessage` (String): Debug message describing the failure.
     *
     * @see BillingClient
     * @see BillingClient.Builder.enableAutoServiceReconnection
     */
    @UsedByGodot
    fun startConnection(enableAutoServiceReconnection: Boolean) {
        billing.startConnection(enableAutoServiceReconnection)
    }

    /**
     * Ends the connection to the Google Play Billing service.
     *
     * This method should be called when you are done with billing operations to ensure
     * that the connection is properly closed and resources are released.
     */
    @UsedByGodot
    fun endConnection() {
        billing.endConnection()
    }

    /**
     * Checks if the Google Play Billing client is ready for operations.
     *
     * This method returns `true` if the billing client is connected and ready to perform
     * billing operations, such as querying products or initiating purchases.
     *
     * @return `true` if the billing client is ready, `false` otherwise.
     */
    @UsedByGodot
    fun isReady(): Boolean {
        return billing.isReady()
    }

    /**
     * Retrieves the current connection state of the [BillingClient].
     *
     * This function returns an integer representing the connection state of the billing client, which
     * is used to check whether the billing client is currently connected, disconnected, or connecting.
     * The integer value returned corresponds to the constants defined by the [BillingClient.ConnectionState].
     *
     * @return An integer representing the billing client's connection state. Possible values include:
     *  - `BillingClient.ConnectionState.CONNECTED`: The billing client is connected.
     *  - `BillingClient.ConnectionState.DISCONNECTED`: The billing client is disconnected.
     *  - `BillingClient.ConnectionState.CONNECTING`: The billing client is in the process of connecting.
     */
    @UsedByGodot
    fun getConnectionState(): Int {
        return billing.getConnectionState()
    }

    /**
     * Queries the purchases for a specific product type and emits the result as a signal.
     *
     * This function initiates an asynchronous query to retrieve the list of purchases for a given
     * product type (e.g., "inapp" or "subs"). Upon completion, it emits a signal with the results:
     * - If successful, it emits `Signal.QueryPurchasesResponse` with the purchase list in JSON format.
     * - If an error occurs, it emits `Signal.QueryPurchasesError` with the error code and message.
     *
     * @param type The product type to query, as a string (e.g., "inapp" for in-app purchases or "subs" for subscriptions).
     *
     * Signals:
     *  - `Signal.QueryPurchasesResponse`: Emitted on a successful purchase query, with the following parameters:
     *    - `purchaseListJson`: JSON string containing the list of purchase details.
     *  - `Signal.QueryPurchasesError`: Emitted if an error occurs during the query, with the following parameters:
     *    - `responseCode`: Integer response code indicating the type of error.
     *    - `debugMessage`: String providing additional information about the error.
     *
     * @see convertPurchaseListToJson
     */
    @UsedByGodot
    fun queryPurchase(type: String) {
        billing.queryPurchase(type)
    }

    /**
     * Queries the product details for a list of product IDs and emits the result as a signal.
     *
     * This function initiates an asynchronous query to retrieve detailed information about the
     * specified products using Google Play Billing.
     *
     * ⚠️ Note (Billing Library 8.0.0+):
     * Even if the query succeeds (`BillingResponseCode.OK`), some products may fail to be fetched.
     * Such products are silently ignored by Google Play unless explicitly handled via
     * `unfetchedProductList`.
     *
     * Current behavior:
     * - Successfully fetched products are returned via `ProductDetailsQueryCompleted`.
     * - Unfetched products (if any) are ignored.
     *
     * Possible reasons a product may be unfetched:
     * - Invalid or unpublished product ID
     * - Product not available in the current region
     * - Incorrect product type (INAPP vs SUBS)
     * - Subscription offer misconfiguration
     *
     * @param productIdList An array of product IDs to query.
     * @param type The product type to query, as a string
     *             (e.g., "inapp" for one-time purchases or "subs" for subscriptions).
     *
     * Signals:
     * - `Signal.ProductDetailsQueryCompleted`:
     *   - `productDetailsListJson`: JSON string containing successfully fetched product details.
     *
     * - `Signal.ProductDetailsQueryError`:
     *   - `responseCode`: Integer response code.
     *   - `debugMessage`: Debug message.
     *   - `productIdList`: Original list of queried product IDs.
     *
     * @see QueryProductDetailsParams
     * @see ProductDetails
     */
    @UsedByGodot
    fun queryProductDetails(productIdList: Array<String>, type: String) {
        billing.queryProductDetails(productIdList, type)
    }

    /**
     * Initiates a purchase flow for a specified product ID and returns the result as a Dictionary.
     *
     * This function looks up the product details for the specified product ID and launches the
     * billing flow to allow the user to make a purchase. Upon completion, it returns a Dictionary
     * containing the status of the purchase attempt and any relevant error information.
     *
     * ⚠️ Important:
     * `queryProductDetails()` must be called successfully before invoking this method.
     * If the product details are not cached, this function may throw an exception.
     *
     * @param productId The ID of the product to purchase.
     *                  This must match an ID that has been previously queried.
     *
     * @return A Dictionary containing the result of the purchase attempt, with the following keys:
     * - **"status"**: An integer indicating the status of the purchase attempt.
     *    - `0`: Indicates that the purchase flow was successfully initiated.
     *    - `1`: Indicates that there was an error initiating the purchase flow. Additional error information will be provided.
     * - **"response_code"** (optional): The response code from the billing client, provided only if the status is `1`.
     * - **"debug_message"** (optional): A string providing additional information about the error, provided only if the status is `1`.
     */
    @UsedByGodot
    fun purchase(productId: String): Dictionary {
        return billing.purchase(activity, productId)
    }

    /**
     * Initiates a subscription purchase flow for a specified product ID and selected offer token,
     * returning the result as a Dictionary.
     *
     * This function looks up the product details for the specified product ID and launches the
     * billing flow for a subscription. The function allows the selection of a specific offer
     * for the subscription. Upon completion, it returns a Dictionary containing the status of the
     * subscription attempt and any relevant error information.
     *
     *  ⚠️ Important:
     *  `queryProductDetails()` must be called successfully before invoking this method.
     *  If the product details are not cached, this function may throw an exception.
     *
     * @param productId The ID of the subscription product to purchase.
     *                  This must match an ID that has been previously queried and exists in the product details list.
     * @param selectedOfferToken The token for the selected subscription offer.
     *                          If an empty string is provided, the default offer will be used.
     *
     * @return A Dictionary containing the result of the subscription attempt, with the following keys:
     * - **"status"**: An integer indicating the status of the subscription attempt.
     *    - `0`: Indicates that the subscription flow was successfully initiated.
     *    - `1`: Indicates that there was an error initiating the subscription flow. Additional error information will be provided.
     * - **"response_code"** (optional): The response code from the billing client, provided only if the status is `1`.
     * - **"debug_message"** (optional): A string providing additional information about the error, provided only if the status is `1`.
     */
    @UsedByGodot
    fun subscribe(productId: String, selectedOfferToken: String): Dictionary {
        return billing.subscribe(activity, productId, selectedOfferToken)
    }

    /**
     * Consumes a purchase using the provided purchase token.
     *
     * This function initiates an asynchronous operation to consume a purchase, which allows the user
     * to make the purchased item available for repurchase. Upon completion, it emits signals based
     * on the result of the consumption attempt:
     * - If successful, it emits `Signal.PurchaseConsumed` with the purchase token.
     * - If an error occurs, it emits `Signal.PurchaseConsumptionError` with the error code,
     *   debug message, and the purchase token.
     *
     * @param purchaseToken The token associated with the purchase that is to be consumed.
     *                      This token must correspond to a valid purchase that was made previously.
     *
     * Signals:
     *  - `Signal.PurchaseConsumed`: Emitted upon successful consumption of the purchase, with the following parameter:
     *    - `purchaseToken`: The token associated with the consumed purchase.
     *  - `Signal.PurchaseConsumptionError`: Emitted if an error occurs during the consumption process, with the following parameters:
     *    - `responseCode`: Integer response code indicating the type of error.
     *    - `debugMessage`: String providing additional information about the error.
     *    - `purchaseToken`: The token associated with the purchase that failed to be consumed.
     *
     * @see ConsumeParams
     */
    @UsedByGodot
    fun consumePurchase(purchaseToken: String) {
        billing.consumePurchase(purchaseToken)
    }

    /**
     * Acknowledges a purchase using the provided purchase token.
     *
     * This function initiates an asynchronous operation to acknowledge a purchase, which is
     * a necessary step to ensure that the user has received their item. Upon completion, it emits
     * signals based on the result of the acknowledgment attempt:
     * - If successful, it emits `Signal.PurchaseAcknowledged` with the purchase token.
     * - If an error occurs, it emits `Signal.PurchaseAcknowledgementError` with the error code,
     *   debug message, and the purchase token.
     *
     * @param purchaseToken The token associated with the purchase that is to be acknowledged.
     *                      This token must correspond to a valid purchase that was made previously.
     *
     * Signals:
     *  - `Signal.PurchaseAcknowledged`: Emitted upon successful acknowledgment of the purchase, with the following parameter:
     *    - `purchaseToken`: The token associated with the acknowledged purchase.
     *  - `Signal.PurchaseAcknowledgementError`: Emitted if an error occurs during the acknowledgment process, with the following parameters:
     *    - `responseCode`: Integer response code indicating the type of error.
     *    - `debugMessage`: String providing additional information about the error.
     *    - `purchaseToken`: The token associated with the purchase that failed to be acknowledged.
     *
     * @see AcknowledgePurchaseParams
     */
    @UsedByGodot
    fun acknowledgePurchase(purchaseToken: String) {
        billing.acknowledgePurchase(purchaseToken)
    }

    /**
     * Returns the names of all signals emitted by this plugin.
     *
     * @return A list of signal names as strings.
     */
    @UsedByGodot
    fun getSignalNames(): Array<String> {
        return Signal.entries.map { it.value }.toTypedArray()
    }

    override fun getPluginSignals(): Set<SignalInfo?> {
        val signals = mutableSetOf<SignalInfo>()

        signals.add(SignalInfo(Signal.Connected.value))
        signals.add(SignalInfo(Signal.Disconnected.value))
        signals.add(
            SignalInfo(
                Signal.ConnectError.value,
                Int::class.javaObjectType,
                String::class.java
            )
        )
        signals.add(SignalInfo(Signal.QueryPurchasesResponse.value, String::class.java))
        signals.add(
            SignalInfo(
                Signal.QueryPurchasesError.value,
                Int::class.javaObjectType,
                String::class.java
            )
        )
        signals.add(SignalInfo(Signal.ProductDetailsQueryCompleted.value, String::class.java))
        signals.add(
            SignalInfo(
                Signal.ProductDetailsQueryError.value,
                Int::class.javaObjectType,
                String::class.java,
                Array<String>::class.java
            )
        )
        signals.add(SignalInfo(Signal.PurchasesUpdated.value, String::class.java))
        signals.add(
            SignalInfo(
                Signal.PurchasesUpdatedError.value,
                Int::class.javaObjectType,
                String::class.java
            )
        )
        signals.add(SignalInfo(Signal.PurchaseConsumed.value, String::class.java))
        signals.add(
            SignalInfo(
                Signal.PurchaseConsumptionError.value,
                Int::class.javaObjectType,
                String::class.java,
                String::class.java
            )
        )
        signals.add(SignalInfo(Signal.PurchaseAcknowledged.value, String::class.java))
        signals.add(
            SignalInfo(
                Signal.PurchaseAcknowledgementError.value,
                Int::class.javaObjectType,
                String::class.java,
                String::class.java
            )
        )

        return signals
    }

    private fun createClient(
        listener: PurchasesUpdatedListener,
        enableAutoServiceReconnection: Boolean
    ): BillingClient {
        val pendingPurchasesParams = PendingPurchasesParams.newBuilder()
            .enableOneTimeProducts()
            .build()

        val billingBuilder = BillingClient.newBuilder(activity?.baseContext!!)
            .enablePendingPurchases(pendingPurchasesParams)
            .setListener(listener)

        if (enableAutoServiceReconnection) {
            billingBuilder.enableAutoServiceReconnection()
        }

        return billingBuilder.build()
    }
}
