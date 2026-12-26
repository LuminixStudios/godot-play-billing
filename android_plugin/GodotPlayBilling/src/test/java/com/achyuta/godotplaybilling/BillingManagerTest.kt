package com.achyuta.godotplaybilling

import android.app.Activity
import android.text.TextUtils
import com.android.billingclient.api.AcknowledgePurchaseResponseListener
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClient.ConnectionState
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.ConsumeResponseListener
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.ProductDetailsResponseListener
import com.android.billingclient.api.PurchasesResponseListener
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsResult
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkStatic
import io.mockk.verify
import org.json.JSONArray
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class BillingManagerTest {

    private class FakeClient(val autoReconnect: Boolean, val purchasesListener: PurchasesUpdatedListener) {
        val api = mockk<BillingClient>(relaxed = true)
        val stateListener = slot<BillingClientStateListener>()

        init {
            every { api.startConnection(capture(stateListener)) } returns Unit
            state(ConnectionState.DISCONNECTED)
        }

        fun state(@ConnectionState state: Int) {
            every { api.connectionState } returns state
        }

        fun finishSetup(code: Int, message: String = "") {
            if (code == BillingResponseCode.OK) state(ConnectionState.CONNECTED)
            stateListener.captured.onBillingSetupFinished(billingResult(code, message))
        }
    }

    private val clients = mutableListOf<FakeClient>()
    private val emitted = mutableListOf<Pair<Signal, List<Any>>>()
    private val activity = mockk<Activity>(relaxed = true)

    private val manager = BillingManager(
        { listener, autoReconnect -> FakeClient(autoReconnect, listener).also { clients += it }.api },
        { signal, args -> emitted += signal to args.toList() }
    )

    private val client get() = clients.last()

    private fun connect(autoReconnect: Boolean = true) {
        manager.startConnection(autoReconnect)
        client.finishSetup(BillingResponseCode.OK)
        emitted.clear()
    }

    private fun assertEmitted(signal: Signal, vararg args: Any) {
        assertEquals(listOf(signal to args.toList()), emitted)
    }

    private fun answerProductQuery(code: Int, vararg products: ProductDetails, message: String = "") {
        val listener = slot<ProductDetailsResponseListener>()
        every { client.api.queryProductDetailsAsync(any(), capture(listener)) } answers {
            listener.captured.onProductDetailsResponse(
                billingResult(code, message),
                QueryProductDetailsResult.create(products.toList(), emptyList())
            )
        }
    }

    private fun answerLaunch(code: Int, message: String = "") = slot<BillingFlowParams>().also {
        every { client.api.launchBillingFlow(activity, capture(it)) } returns billingResult(code, message)
    }

    /** Play Billing validates purchases with TextUtils, which is an empty stub in unit tests. */
    @Before
    fun setUp() {
        mockkStatic(TextUtils::class)
        every { TextUtils.isEmpty(any()) } answers { firstArg<CharSequence?>().isNullOrEmpty() }
    }

    @After
    fun tearDown() = unmockkStatic(TextUtils::class)

    // Before startConnection()

    @Test
    fun `state calls return defaults before start`() {
        manager.endConnection()

        assertFalse(manager.isReady())
        assertEquals(ConnectionState.DISCONNECTED, manager.getConnectionState())
        assertTrue(emitted.isEmpty())
    }

    @Test
    fun `async calls emit their error signal before start`() {
        val ids = arrayOf("coins")
        manager.queryPurchase("inapp")
        manager.queryProductDetails(ids, "inapp")
        manager.consumePurchase("token")
        manager.acknowledgePurchase("token")

        val code = BillingResponseCode.SERVICE_DISCONNECTED
        assertEquals(
            listOf(
                Signal.QueryPurchasesError to listOf(code, NOT_STARTED),
                Signal.ProductDetailsQueryError to listOf(code, NOT_STARTED, ids),
                Signal.PurchaseConsumptionError to listOf(code, NOT_STARTED, "token"),
                Signal.PurchaseAcknowledgementError to listOf(code, NOT_STARTED, "token")
            ),
            emitted
        )
    }

    @Test
    fun `purchase and subscribe return an error before start`() {
        val expected = mapOf(
            "status" to 1,
            "response_code" to BillingResponseCode.SERVICE_DISCONNECTED,
            "debug_message" to NOT_STARTED
        )

        assertEquals(expected, manager.purchase(activity, "coins"))
        assertEquals(expected, manager.subscribe(activity, "vip", ""))
    }

    // Connection

    @Test
    fun `successful setup emits connected`() {
        manager.startConnection(true)
        client.finishSetup(BillingResponseCode.OK)

        assertTrue(client.autoReconnect)
        assertEmitted(Signal.Connected)
    }

    @Test
    fun `failed setup emits connect error`() {
        manager.startConnection(true)
        client.finishSetup(BillingResponseCode.BILLING_UNAVAILABLE, "no billing")

        assertEmitted(Signal.ConnectError, BillingResponseCode.BILLING_UNAVAILABLE, "no billing")
    }

    @Test
    fun `lost service emits disconnected`() {
        connect()
        client.stateListener.captured.onBillingServiceDisconnected()

        assertEmitted(Signal.Disconnected)
    }

    @Test
    fun `starting again while connected keeps the client and emits connected`() {
        connect()
        manager.startConnection(true)

        assertEquals(1, clients.size)
        verify(exactly = 1) { client.api.startConnection(any()) }
        assertEmitted(Signal.Connected)
    }

    @Test
    fun `starting again while connecting does nothing`() {
        manager.startConnection(true)
        client.state(ConnectionState.CONNECTING)
        manager.startConnection(true)

        assertEquals(1, clients.size)
        verify(exactly = 1) { client.api.startConnection(any()) }
        assertTrue(emitted.isEmpty())
    }

    @Test
    fun `starting again after a disconnect reconnects the same client`() {
        connect()
        client.state(ConnectionState.DISCONNECTED)
        manager.startConnection(true)

        assertEquals(1, clients.size)
        verify(exactly = 2) { client.api.startConnection(any()) }
    }

    @Test
    fun `starting again after closing creates a new client`() {
        connect()
        manager.endConnection()
        client.state(ConnectionState.CLOSED)
        manager.startConnection(true)

        assertEquals(2, clients.size)
        verify { clients[0].api.endConnection() }
        verify(exactly = 1) { clients[1].api.startConnection(any()) }
    }

    @Test
    fun `changing auto reconnect closes the old client and creates a new one`() {
        connect(autoReconnect = true)
        manager.startConnection(false)

        assertEquals(listOf(true, false), clients.map { it.autoReconnect })
        verify(exactly = 1) { clients[0].api.endConnection() }
    }

    // Queries

    @Test
    fun `product query emits the products as json`() {
        connect()
        answerProductQuery(BillingResponseCode.OK, oneTimeProduct("coins", "$1.00"))
        manager.queryProductDetails(arrayOf("coins"), "inapp")

        val (signal, args) = emitted.single()
        assertEquals(Signal.ProductDetailsQueryCompleted, signal)
        assertEquals("coins", JSONArray(args.single() as String).getJSONObject(0).getString("product_id"))
    }

    @Test
    fun `failed product query emits the error and the requested ids`() {
        connect()
        answerProductQuery(BillingResponseCode.NETWORK_ERROR, message = "offline")
        manager.queryProductDetails(arrayOf("coins", "gems"), "inapp")

        val (signal, args) = emitted.single()
        assertEquals(Signal.ProductDetailsQueryError, signal)
        assertEquals(listOf(BillingResponseCode.NETWORK_ERROR, "offline"), args.take(2))
        assertArrayEquals(arrayOf("coins", "gems"), args[2] as Array<*>)
    }

    @Test
    fun `purchase query emits purchases or the error`() {
        connect()
        val listener = slot<PurchasesResponseListener>()
        every { client.api.queryPurchasesAsync(any(), capture(listener)) } returns Unit
        manager.queryPurchase("inapp")

        listener.captured.onQueryPurchasesResponse(
            billingResult(BillingResponseCode.OK), listOf(purchase("coins", "token"))
        )
        assertPurchaseEmitted(Signal.QueryPurchasesResponse, "token")

        emitted.clear()
        listener.captured.onQueryPurchasesResponse(
            billingResult(BillingResponseCode.ERROR, "failed"), emptyList()
        )
        assertEmitted(Signal.QueryPurchasesError, BillingResponseCode.ERROR, "failed")
    }

    // Buying

    @Test
    fun `purchase uses the latest queried details`() {
        connect()
        val latest = oneTimeProduct("coins", "$2.00")
        answerProductQuery(BillingResponseCode.OK, oneTimeProduct("coins", "$1.00"))
        manager.queryProductDetails(arrayOf("coins"), "inapp")
        answerProductQuery(BillingResponseCode.OK, latest)
        manager.queryProductDetails(arrayOf("coins"), "inapp")
        val request = answerLaunch(BillingResponseCode.OK)

        assertEquals(mapOf("status" to 0), manager.purchase(activity, "coins"))
        assertSame(latest, request.captured.requestedProducts().single().product())
    }

    @Test
    fun `subscribe uses the selected offer`() {
        connect()
        answerProductQuery(BillingResponseCode.OK, subscriptionProduct("vip", "offer-a"))
        manager.queryProductDetails(arrayOf("vip"), "subs")
        val request = answerLaunch(BillingResponseCode.OK)

        assertEquals(mapOf("status" to 0), manager.subscribe(activity, "vip", "offer-b"))
        assertEquals("offer-b", request.captured.requestedProducts().single().offerToken())
    }

    @Test
    fun `purchase returns the launch error`() {
        connect()
        answerProductQuery(BillingResponseCode.OK, oneTimeProduct("coins", "$1.00"))
        manager.queryProductDetails(arrayOf("coins"), "inapp")
        answerLaunch(BillingResponseCode.ITEM_ALREADY_OWNED, "owned")

        assertEquals(
            mapOf(
                "status" to 1,
                "response_code" to BillingResponseCode.ITEM_ALREADY_OWNED,
                "debug_message" to "owned"
            ),
            manager.purchase(activity, "coins")
        )
    }

    @Test
    fun `purchase of a product that was not queried fails without launching`() {
        connect()

        assertEquals(1, manager.purchase(activity, "unknown")["status"])
        verify(exactly = 0) { client.api.launchBillingFlow(any(), any()) }
    }

    @Test
    fun `purchase updates emit purchases or the error`() {
        connect()
        client.purchasesListener.onPurchasesUpdated(
            billingResult(BillingResponseCode.OK), listOf(purchase("coins", "token"))
        )
        assertPurchaseEmitted(Signal.PurchasesUpdated, "token")

        emitted.clear()
        client.purchasesListener.onPurchasesUpdated(
            billingResult(BillingResponseCode.USER_CANCELED, "canceled"), null
        )
        assertEmitted(Signal.PurchasesUpdatedError, BillingResponseCode.USER_CANCELED, "canceled")
    }

    // Finishing a purchase

    @Test
    fun `consume emits success or the error`() {
        connect()
        val listener = slot<ConsumeResponseListener>()
        every { client.api.consumeAsync(any(), capture(listener)) } returns Unit
        manager.consumePurchase("token")

        listener.captured.onConsumeResponse(billingResult(BillingResponseCode.OK), "token")
        assertEmitted(Signal.PurchaseConsumed, "token")

        emitted.clear()
        listener.captured.onConsumeResponse(
            billingResult(BillingResponseCode.ITEM_NOT_OWNED, "not owned"), "token"
        )
        assertEmitted(
            Signal.PurchaseConsumptionError, BillingResponseCode.ITEM_NOT_OWNED, "not owned", "token"
        )
    }

    @Test
    fun `acknowledge emits success or the error`() {
        connect()
        val listener = slot<AcknowledgePurchaseResponseListener>()
        every { client.api.acknowledgePurchase(any(), capture(listener)) } returns Unit
        manager.acknowledgePurchase("token")

        listener.captured.onAcknowledgePurchaseResponse(billingResult(BillingResponseCode.OK))
        assertEmitted(Signal.PurchaseAcknowledged, "token")

        emitted.clear()
        listener.captured.onAcknowledgePurchaseResponse(
            billingResult(BillingResponseCode.ERROR, "failed")
        )
        assertEmitted(
            Signal.PurchaseAcknowledgementError, BillingResponseCode.ERROR, "failed", "token"
        )
    }

    private fun assertPurchaseEmitted(signal: Signal, token: String) {
        val (emittedSignal, args) = emitted.single()
        assertEquals(signal, emittedSignal)
        assertEquals(token, JSONArray(args.single() as String).getJSONObject(0).getString("purchase_token"))
    }

    private companion object {
        const val NOT_STARTED = "Billing client not started. Call start_connection() first."
    }
}
