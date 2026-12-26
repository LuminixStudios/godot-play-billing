package com.achyuta.godotplaybilling

import com.android.billingclient.api.ProductDetails
import org.json.JSONArray
import org.json.JSONObject

/**
 * Converts the `OneTimePurchaseOfferDetails` to a JSON object.
 *
 * This extension function converts the `OneTimePurchaseOfferDetails` instance into a
 * `JSONObject`, containing relevant information about the one-time purchase offer.
 * The resulting JSON object includes the following fields:
 *
 * - **price_amount_micros**: The price of the product in micros (1,000,000 micros = 1 unit of currency).
 * - **price_currency_code**: The currency code (ISO 4217) for the price.
 * - **formatted_price**: A user-friendly representation of the price formatted for display.
 *
 * @return A `JSONObject` representing the one-time purchase offer details.
 *
 * @see ProductDetails.OneTimePurchaseOfferDetails
 */
fun ProductDetails.OneTimePurchaseOfferDetails.toJson(): JSONObject {
    val json = JSONObject()
    json.put("price_amount_micros", priceAmountMicros)
    json.put("price_currency_code", priceCurrencyCode)
    json.put("formatted_price", formattedPrice)
    return json
}

/**
 * Converts the `SubscriptionOfferDetails` to a JSON object.
 *
 * This extension function converts the `SubscriptionOfferDetails` instance into a
 * `JSONObject`, containing relevant information about the subscription offer.
 * The resulting JSON object includes the following fields:
 *
 * - **offer_tags**: A list of tags associated with the offer, providing additional context or categorization.
 * - **offer_id**: The unique identifier for the subscription offer.
 * - **offer_token**: A token used to reference the specific offer.
 * - **base_plan_id**: The identifier for the base plan associated with the offer.
 * - **pricing_phase_list**: A JSON representation of the pricing phases associated with the subscription, obtained from
 *   `pricingPhases.pricingPhaseList.toPricingPhaseJson()`.
 * - **installment_plans_details** (optional): JSON representation of any installment plans associated with the offer,
 *   if available, obtained from `installmentPlanDetails.toJson()`.
 *
 * @return A `JSONObject` representing the subscription offer details.
 *
 * @see ProductDetails.SubscriptionOfferDetails
 */
fun ProductDetails.SubscriptionOfferDetails.toJson(): JSONObject {
    val json = JSONObject()
    json.put("offer_tags", JSONArray(offerTags))
    json.put("offer_id", offerId)
    json.put("offer_token", offerToken)
    json.put("base_plan_id", basePlanId)
    json.put("pricing_phase_list", pricingPhases.pricingPhaseList.toPricingPhaseJson())
    installmentPlanDetails?.let {
        json.put("installment_plans_details", it.toJson())
    }
    return json
}

/**
 * Converts the `InstallmentPlanDetails` to a JSON object.
 *
 * This extension function converts the `InstallmentPlanDetails` instance into a
 * `JSONObject`, containing relevant information about the installment plan associated with
 * a subscription offer. The resulting JSON object includes the following fields:
 *
 * - **installment_plan_commitment_payments_count**: The total number of commitment payments
 *   required for the installment plan.
 * - **subsequent_installment_plan_commitment_payments_count**: The number of commitment payments
 *   required after the initial commitment period.
 *
 * @return A `JSONObject` representing the installment plan details.
 *
 * @see ProductDetails.InstallmentPlanDetails
 */
fun ProductDetails.InstallmentPlanDetails.toJson(): JSONObject {
    val json = JSONObject()
    json.put("installment_plan_commitment_payments_count", installmentPlanCommitmentPaymentsCount)
    json.put("subsequent_installment_plan_commitment_payments_count", subsequentInstallmentPlanCommitmentPaymentsCount)
    return json
}

/**
 * Converts the `PricingPhase` to a JSON object.
 *
 * This extension function converts the `PricingPhase` instance into a
 * `JSONObject`, containing relevant information about the pricing phase associated
 * with a subscription offer. The resulting JSON object includes the following fields:
 *
 * - **billing_cycle_count**: The number of billing cycles for this phase.
 * - **billing_period**: The period of billing (e.g., day, week, month).
 * - **formatted_price**: A user-friendly representation of the price formatted for display.
 * - **price_amount_micros**: The price amount in micros (1,000,000 micros = 1 unit of currency).
 * - **price_currency_code**: The currency code (ISO 4217) for the price.
 * - **recurrence_mode**: The recurrence mode for the pricing phase (e.g., whether it is one-time, recurring, etc.).
 *
 * @return A `JSONObject` representing the pricing phase details.
 *
 * @see ProductDetails.PricingPhase
 */
fun ProductDetails.PricingPhase.toJson(): JSONObject {
    val json = JSONObject()
    json.put("billing_cycle_count", billingCycleCount)
    json.put("billing_period", billingPeriod)
    json.put("formatted_price", formattedPrice)
    json.put("price_amount_micros", priceAmountMicros)
    json.put("price_currency_code", priceCurrencyCode)
    json.put("recurrence_mode", recurrenceMode)
    return json
}

/**
 * Converts a list of `PricingPhase` instances to a JSON array.
 *
 * This extension function transforms a list of `PricingPhase` objects into a
 * `JSONArray`, where each `PricingPhase` is converted to its corresponding
 * JSON representation using the `toJson` function. The resulting JSON array
 * contains all the pricing phases associated with a subscription offer.
 *
 * @return A `JSONArray` representing the list of pricing phases.
 *
 * @see ProductDetails.PricingPhase
 * @see ProductDetails.PricingPhase.toJson
 */
fun List<ProductDetails.PricingPhase>.toPricingPhaseJson(): JSONArray {
    val json = JSONArray()
    this.forEach {
        json.put(it.toJson())
    }
    return json
}

/**
 * Converts a list of `SubscriptionOfferDetails` instances to a JSON array.
 *
 * This extension function transforms a list of `SubscriptionOfferDetails` objects into a
 * `JSONArray`, where each `SubscriptionOfferDetails` instance is converted to its
 * corresponding JSON representation using the `toJson` function. The resulting JSON
 * array contains all the subscription offers associated with a product.
 *
 * @return A `JSONArray` representing the list of subscription offer details.
 *
 * @see ProductDetails.SubscriptionOfferDetails
 * @see ProductDetails.SubscriptionOfferDetails.toJson
 */
fun List<ProductDetails.SubscriptionOfferDetails>.toSubscriptionOfferDetailsJson(): JSONArray {
    val json = JSONArray()
    this.forEach {
        json.put(it.toJson())
    }
    return json
}