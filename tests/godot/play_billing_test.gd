extends GdUnitTestSuite

const Fixtures := preload("res://tests/godot/fixtures.gd")
const FakeAndroidPlugin := preload("res://tests/godot/fake_android_plugin.gd")

const PRODUCTS := "products.json"
const PURCHASES := "purchases.json"

var _plugin: FakeAndroidPlugin
var _billing: PlayBilling


func before_test() -> void:
	_plugin = FakeAndroidPlugin.new()
	_billing = auto_free(PlayBilling.new())
	_billing._use_plugin(_plugin)


func after_test() -> void:
	# Shared by every PlayBilling node, so it would leak into the next test.
	PlayBilling._plugin = null


# Calls to the plugin

@warning_ignore("unused_parameter")
func test_forwards_calls(method: String, args: Array, expected: Array, test_parameters := [
	["start_connection", [], ["startConnection", true]],
	["start_connection", [false], ["startConnection", false]],
	["end_connection", [], ["endConnection"]],
	["query_purchase", [PlayBilling.ProductType.INAPP], ["queryPurchase", "inapp"]],
	["query_purchase", [PlayBilling.ProductType.SUBS], ["queryPurchase", "subs"]],
	["consume_purchase", ["token"], ["consumePurchase", "token"]],
	["acknowledge_purchase", ["token"], ["acknowledgePurchase", "token"]],
]) -> void:
	_billing.callv(method, args)

	assert_array(_plugin.calls).is_equal([expected])


func test_query_product_details_forwards_ids_and_type() -> void:
	_billing.query_product_details(["coins", "gems"], PlayBilling.ProductType.INAPP)

	assert_array(_plugin.calls).is_equal(
		[["queryProductDetails", PackedStringArray(["coins", "gems"]), "inapp"]])


func test_is_ready_returns_the_plugin_state() -> void:
	_plugin.result = true

	assert_bool(_billing.is_ready()).is_true()


func test_get_connection_state_returns_the_plugin_state() -> void:
	_plugin.result = PlayBilling.ConnectionState.CONNECTED

	assert_int(_billing.get_connection_state()).is_equal(PlayBilling.ConnectionState.CONNECTED)


func test_purchase_returns_the_plugin_result() -> void:
	_plugin.result = {"status": 0}

	assert_dict(_billing.purchase("coins")).is_equal({"status": 0})
	assert_array(_plugin.calls).is_equal([["purchase", "coins"]])


func test_subscribe_uses_the_default_offer_unless_one_is_given() -> void:
	_plugin.result = {"status": 0}

	assert_dict(_billing.subscribe("vip")).is_equal({"status": 0})
	_billing.subscribe("vip", "offer")

	assert_array(_plugin.calls).is_equal([["subscribe", "vip", ""], ["subscribe", "vip", "offer"]])


# Signals from the plugin

@warning_ignore("unused_parameter")
func test_forwards_signals(signal_name: String, args: Array, test_parameters := [
	["connected", []],
	["disconnected", []],
	["connect_error", [3, "message"]],
	["query_purchases_error", [6, "message"]],
	["purchases_updated_error", [1, "message"]],
	["purchase_consumed", ["token"]],
	["purchase_consumption_error", [8, "message", "token"]],
	["purchase_acknowledged", ["token"]],
	["purchase_acknowledgement_error", [-1, "message", "token"]],
]) -> void:
	var received := _record(signal_name)

	_emit(signal_name, args)

	assert_array(received).is_equal([args])


func test_product_query_error_passes_the_requested_ids() -> void:
	var received := _record("product_details_query_error")

	_emit("product_details_query_error", [12, "offline", PackedStringArray(["coins", "gems"])])

	assert_array(received).has_size(1)
	assert_int(received[0][0]).is_equal(PlayBilling.BillingResponseCode.NETWORK_ERROR)
	assert_str(received[0][1]).is_equal("offline")
	assert_array(received[0][2]).contains_exactly(["coins", "gems"])


@warning_ignore("unused_parameter")
func test_json_signals_pass_models(signal_name: String, fixture: String, test_parameters := [
	["product_details_query_completed", PRODUCTS],
	["query_purchases_response", PURCHASES],
	["purchases_updated", PURCHASES],
]) -> void:
	var received := _record(signal_name)

	_emit(signal_name, [Fixtures.text(fixture)])

	assert_array(received).has_size(1)
	assert_array(Fixtures.differences(Fixtures.json(fixture), received[0][0])).is_empty()


func test_every_plugin_signal_is_connected() -> void:
	var script: Script = FakeAndroidPlugin
	for info: Dictionary in script.get_script_signal_list():
		assert_array(_plugin.get_signal_connection_list(info.name)) \
			.override_failure_message("%s is not connected" % info.name) \
			.has_size(1)


# Without the plugin, such as in the editor or on another platform

func test_without_the_plugin_calls_are_safe() -> void:
	PlayBilling._plugin = null

	_billing.start_connection()
	_billing.end_connection()
	_billing.query_purchase(PlayBilling.ProductType.INAPP)
	_billing.query_product_details(["coins"], PlayBilling.ProductType.INAPP)
	_billing.consume_purchase("token")
	_billing.acknowledge_purchase("token")

	assert_bool(_billing.is_ready()).is_false()
	assert_int(_billing.get_connection_state()).is_equal(PlayBilling.ConnectionState.CLOSED)
	assert_dict(_billing.purchase("coins")).is_empty()
	assert_dict(_billing.subscribe("vip")).is_empty()
	assert_array(_plugin.calls).is_empty()


func _emit(signal_name: String, args: Array) -> void:
	_plugin.callv("emit_signal", [signal_name] + args)


## Returns an array that collects the arguments of each emission.
func _record(signal_name: String) -> Array:
	var received := []
	_billing.connect(signal_name, func(...args: Array) -> void: received.append(args))
	return received
