package com.achyuta.godotplaybilling

import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import org.json.JSONArray
import org.json.JSONObject

/** Builders for real Play Billing objects, from the same JSON format Google Play sends. */

/** Reads a file from the test resources, which include the shared `tests/fixtures`. */
fun textResource(name: String): String =
    checkNotNull(ClassLoader.getSystemResource(name)) { "Missing test resource $name" }.readText()

fun jsonResource(name: String): JSONArray = JSONArray(textResource(name))

fun JSONArray.objects(): List<JSONObject> = List(length()) { getJSONObject(it) }

fun billingResult(code: Int, message: String = ""): BillingResult =
    BillingResult.newBuilder().setResponseCode(code).setDebugMessage(message).build()

fun oneTimeProduct(id: String, price: String): ProductDetails = productDetails(
    """
    {
      "productId": "$id", "type": "inapp", "title": "Title", "name": "Name", "description": "",
      "oneTimePurchaseOfferDetails": {
        "priceAmountMicros": 1000000, "priceCurrencyCode": "USD", "formattedPrice": "$price"
      }
    }
    """
)

fun subscriptionProduct(id: String, offerToken: String): ProductDetails = productDetails(
    """
    {
      "productId": "$id", "type": "subs", "title": "Title", "name": "Name", "description": "",
      "subscriptionOfferDetails": [{
        "basePlanId": "monthly", "offerIdToken": "$offerToken", "offerTags": [],
        "pricingPhases": [{
          "billingPeriod": "P1M", "priceCurrencyCode": "USD", "formattedPrice": "$1.00",
          "priceAmountMicros": 1000000, "recurrenceMode": 1, "billingCycleCount": 0
        }]
      }]
    }
    """
)

fun purchase(productId: String, token: String): Purchase = Purchase(
    JSONObject()
        .put("productIds", listOf(productId))
        .put("purchaseToken", token)
        .put("purchaseState", 0)
        .toString(),
    "signature"
)

/** [ProductDetails] has no public constructor. */
fun productDetails(json: String): ProductDetails =
    ProductDetails::class.java.getDeclaredConstructor(String::class.java)
        .apply { isAccessible = true }
        .newInstance(json)

/**
 * Finds the products in a purchase request. [BillingFlowParams] has no public getters and its names
 * are obfuscated, so fields are matched by type.
 */
fun BillingFlowParams.requestedProducts(): List<BillingFlowParams.ProductDetailsParams> =
    fieldsOf(this).filterIsInstance<List<*>>().flatten()
        .filterIsInstance<BillingFlowParams.ProductDetailsParams>()

fun BillingFlowParams.ProductDetailsParams.product(): ProductDetails =
    fieldsOf(this).filterIsInstance<ProductDetails>().single()

fun BillingFlowParams.ProductDetailsParams.offerToken(): String? =
    fieldsOf(this).filterIsInstance<String>().singleOrNull()

private fun fieldsOf(target: Any): List<Any?> =
    target.javaClass.declaredFields.map { it.isAccessible = true; it.get(target) }
