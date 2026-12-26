package com.achyuta.godotplaybilling

import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import org.json.JSONArray
import org.json.JSONObject

/**
 * Converts a [ProductDetails] object to a [JSONObject].
 *
 * This function takes a [ProductDetails] instance and converts its properties into a [JSONObject]
 * for easy JSON serialization. This is useful for representing product information in a structured
 * JSON format, which can be used for displaying product details in the app or sending them to a server.
 *
 * The resulting JSON object contains the following fields:
 *  - `"name"`: The name of the product.
 *  - `"description"`: A description of the product.
 *  - `"product_id"`: The unique identifier for the product.
 *  - `"product_type"`: The type of the product (e.g., in-app product or subscription).
 *  - `"title"`: The title of the product.
 *  - `"one_time_purchase_offer_details"`: JSON representation of details for one-time purchase offers (if available).
 *  - `"subscription_offer_detail_list"`: JSON array of subscription offer details (if available).
 *
 * @param details The [ProductDetails] object containing product information.
 * @return A [JSONObject] containing the product data with the specified fields.
 */
fun convertProductDetailsToJson(details: ProductDetails): JSONObject {
    val json = JSONObject()
    json.put("name", details.name)
    json.put("description", details.description)
    json.put("product_id", details.productId)
    json.put("product_type", details.productType)
    json.put("title", details.title)
    details.oneTimePurchaseOfferDetails?.let {
        json.put("one_time_purchase_offer_details", it.toJson())
    }
    details.subscriptionOfferDetails?.let {
        json.put("subscription_offer_detail_list", it.toSubscriptionOfferDetailsJson())
    }
    return json
}

/**
 * Converts a list of [ProductDetails] objects to a [JSONArray].
 *
 * This function iterates over a list of [ProductDetails] instances and converts each one to a JSON
 * object using [convertProductDetailsToJson]. The resulting JSON objects are then added to a [JSONArray],
 * creating a JSON array of product details.
 *
 * Each JSON object in the resulting array contains the following fields:
 *  - `"name"`: The name of the product.
 *  - `"description"`: A description of the product.
 *  - `"product_id"`: The unique identifier for the product.
 *  - `"product_type"`: The type of the product (e.g., in-app product or subscription).
 *  - `"title"`: The title of the product.
 *  - `"one_time_purchase_offer_details"`: JSON representation of details for one-time purchase offers (if available).
 *  - `"subscription_offer_detail_list"`: JSON array of subscription offer details (if available).
 *
 * @param detailsList The list of [ProductDetails] objects to convert.
 * @return A [JSONArray] where each element is a JSON representation of a [ProductDetails] object.
 *
 * @see convertProductDetailsToJson
 */
fun convertProductDetailsListToJson(detailsList: List<ProductDetails>): JSONArray {
    val json = JSONArray()
    detailsList.forEach {
        json.put(convertProductDetailsToJson(it))
    }
    return json
}

/**
 * Converts a [Purchase] object to a [JSONObject].
 *
 * This function takes a [Purchase] instance and converts its properties into a [JSONObject]
 * for easy JSON serialization. This is especially useful for passing purchase data
 * between components or sending it to a server.
 *
 * @param purchase The [Purchase] object containing purchase information.
 * @return A [JSONObject] containing the purchase data with the following fields:
 *  - `"developer_payload"`: The developer payload associated with the purchase.
 *  - `"order_id"`: The unique order ID for the purchase.
 *  - `"original_json"`: The original JSON string returned from the billing API.
 *  - `"package_name"`: The package name of the application making the purchase.
 *  - `"product_ids"`: A JSON array of product IDs associated with this purchase.
 *  - `"purchase_token"`: A unique token representing the purchase.
 *  - `"quantity"`: The quantity of items purchased in a single transaction.
 *  - `"signature"`: A digital signature verifying the purchase.
 *  - `"is_acknowledged"`: Whether the purchase has been acknowledged by the app.
 *  - `"is_auto_renewing"`: Whether the purchase is set to auto-renew (applicable for subscriptions).
 *  - `"purchase_time"`: The time (in milliseconds) when the purchase was made.
 *  - `"purchase_state"`: The current state of the purchase, such as pending or completed.
 */
fun convertPurchaseToJson(purchase: Purchase): JSONObject {
    val json = JSONObject()
    // Quantity and auto-renewal are listed per product; Godot gets those of the first one.
    val firstProduct = purchase.productsList.firstOrNull()

    json.put("developer_payload", purchase.developerPayload)
    json.put("order_id", purchase.orderId)
    json.put("original_json", purchase.originalJson)
    json.put("package_name", purchase.packageName)

    val productIdsJsonArray = JSONArray()
    for (product in purchase.productsList) {
        productIdsJsonArray.put(product.productId)
    }
    json.put("product_ids", productIdsJsonArray)

    json.put("purchase_token", purchase.purchaseToken)
    json.put("quantity", firstProduct?.quantity ?: 1)
    json.put("signature", purchase.signature)
    json.put("is_acknowledged", purchase.isAcknowledged)
    json.put("is_auto_renewing", firstProduct?.isAutoRenewing ?: false)
    json.put("purchase_time", purchase.purchaseTime)
    json.put("purchase_state", purchase.purchaseState)

    return json
}

/**
 * Converts a list of [Purchase] objects to a [JSONArray].
 *
 * This function iterates over a list of [Purchase] instances and converts each one to a JSON
 * object using [convertPurchaseToJson]. The JSON objects are then added to a [JSONArray],
 * creating a JSON array of purchase data.
 *
 * Each JSON object in the resulting array contains the following fields:
 *  - `"developer_payload"`: The developer payload associated with the purchase.
 *  - `"order_id"`: The unique order ID for the purchase.
 *  - `"original_json"`: The original JSON string returned from the billing API.
 *  - `"package_name"`: The package name of the application making the purchase.
 *  - `"product_ids"`: A JSON array of product IDs associated with this purchase.
 *  - `"purchase_token"`: A unique token representing the purchase.
 *  - `"quantity"`: The quantity of items purchased in a single transaction.
 *  - `"signature"`: A digital signature verifying the purchase.
 *  - `"is_acknowledged"`: Whether the purchase has been acknowledged by the app.
 *  - `"is_auto_renewing"`: Whether the purchase is set to auto-renew (applicable for subscriptions).
 *  - `"purchase_time"`: The time (in milliseconds) when the purchase was made.
 *  - `"purchase_state"`: The current state of the purchase, such as pending or completed.
 *
 * @param purchaseList The list of [Purchase] objects to convert.
 * @return A [JSONArray] where each element is a JSON representation of a [Purchase] object.
 *
 * @see convertPurchaseToJson
 */
fun convertPurchaseListToJson(purchaseList: List<Purchase>): JSONArray {
    val jsonArray = JSONArray()

    purchaseList.forEach {
        jsonArray.put(convertPurchaseToJson(it))
    }

    return jsonArray
}