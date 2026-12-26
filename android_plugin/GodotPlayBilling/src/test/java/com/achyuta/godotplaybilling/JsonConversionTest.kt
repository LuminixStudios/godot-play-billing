package com.achyuta.godotplaybilling

import com.android.billingclient.api.Purchase
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * Checks the JSON sent to Godot against the fixtures in `tests/fixtures`, which the GDScript tests
 * read too.
 */
class JsonConversionTest {

    @get:Rule
    val textUtils = TextUtilsRule()

    @Test
    fun `products match the shared fixture`() {
        val products = jsonResource("google_products.json").objects()
            .map { productDetails(it.toString()) }

        assertJson(jsonResource("products.json"), convertProductDetailsListToJson(products))
    }

    @Test
    fun `purchases match the shared fixture`() {
        val expected = jsonResource("purchases.json")
        val purchases = expected.objects()
            .map { Purchase(it.getString("original_json"), it.getString("signature")) }

        assertJson(expected, convertPurchaseListToJson(purchases))
    }

    @Test
    fun `empty lists become empty arrays`() {
        assertJson(JSONArray(), convertProductDetailsListToJson(emptyList()))
        assertJson(JSONArray(), convertPurchaseListToJson(emptyList()))
    }

    /** Compares after a round trip through text, which is how Godot receives it. */
    private fun assertJson(expected: JSONArray, actual: JSONArray) {
        assertEquals(expected.toPlain(), JSONArray(actual.toString()).toPlain())
    }

    /** Converts JSON to lists and maps, which compare by content. */
    private fun Any.toPlain(): Any = when (this) {
        is JSONArray -> List(length()) { get(it).toPlain() }
        is JSONObject -> keys().asSequence().associateWith { get(it).toPlain() }
        is Number -> toLong()
        else -> this
    }
}
