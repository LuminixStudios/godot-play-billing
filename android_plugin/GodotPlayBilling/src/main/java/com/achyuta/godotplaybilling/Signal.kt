package com.achyuta.godotplaybilling

/**
 * Enum class representing various signals emitted during billing operations.
 *
 * This enum defines the different signals that can be emitted as part of the billing process
 * to communicate the state of connections, queries, and purchases. Each signal is associated
 * with a string value that can be used to identify the signal in signal handling mechanisms.
 */
enum class Signal(val value: String) {
    /**
     * Emitted when the billing client is connected.
     */
    Connected("connected"),

    /**
     * Emitted when the billing client is disconnected.
     */
    Disconnected("disconnected"),

    /**
     * Emitted when there is an error connecting to the billing client.
     */
    ConnectError("connect_error"),

    /**
     * Emitted when the response for queried purchases is received successfully.
     */
    QueryPurchasesResponse("query_purchases_response"),

    /**
     * Emitted when there is an error querying purchases.
     */
    QueryPurchasesError("query_purchases_error"),

    /**
     * Emitted when product details query is completed successfully.
     */
    ProductDetailsQueryCompleted("product_details_query_completed"),

    /**
     * Emitted when there is an error querying product details.
     */
    ProductDetailsQueryError("product_details_query_error"),

    /**
     * Emitted when purchase updates are received successfully.
     */
    PurchasesUpdated("purchases_updated"),

    /**
     * Emitted when there is an error receiving purchase updates.
     */
    PurchasesUpdatedError("purchases_updated_error"),

    /**
     * Emitted when a purchase has been successfully consumed.
     */
    PurchaseConsumed("purchase_consumed"),

    /**
     * Emitted when there is an error consuming a purchase.
     */
    PurchaseConsumptionError("purchase_consumption_error"),

    /**
     * Emitted when a purchase has been successfully acknowledged.
     */
    PurchaseAcknowledged("purchase_acknowledged"),

    /**
     * Emitted when there is an error acknowledging a purchase.
     */
    PurchaseAcknowledgementError("purchase_acknowledgement_error")
}
