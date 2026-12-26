extends GdUnitTestSuite

const Fixtures := preload("res://tests/godot/fixtures.gd")
const FakeAndroidPlugin := preload("res://tests/godot/fake_android_plugin.gd")
const DEMO := preload("res://demo/demo.tscn")

var _plugin: FakeAndroidPlugin
var _demo: Node


func before_test() -> void:
	_plugin = FakeAndroidPlugin.new()
	_plugin.result = {"status": 0}
	_demo = auto_free(DEMO.instantiate())
	_demo.products = {
		"consumable": ["coins_100"], "non_consumable": ["remove_ads"], "subscription": ["vip"]}
	_demo.get_node("PlayBilling")._use_plugin(_plugin)
	add_child(_demo)


func after_test() -> void:
	PlayBilling._plugin = null


func test_queries_each_product_type() -> void:
	_press("Query products")

	assert_array(_plugin.calls).is_equal([
		["queryProductDetails", PackedStringArray(["coins_100", "remove_ads"]), "inapp"],
		["queryProductDetails", PackedStringArray(["vip"]), "subs"],
	])


func test_buy_buttons_use_the_configured_products() -> void:
	_press("Buy coins_100")
	_press("Buy remove_ads")
	_press("Subscribe vip")

	assert_array(_plugin.calls).is_equal(
		[["purchase", "coins_100"], ["purchase", "remove_ads"], ["subscribe", "vip", ""]])


func test_finishes_only_the_matching_purchases() -> void:
	# Coins are paid, vip is already acknowledged and the gems are pending.
	_plugin.purchases_updated.emit(Fixtures.text("purchases.json"))

	_press("Consume consumables")
	_press("Acknowledge others")

	assert_array(_plugin.calls).is_equal([["consumePurchase", "token-coins"]])


func test_log_shows_products_and_errors_but_not_full_tokens() -> void:
	_plugin.product_details_query_completed.emit(Fixtures.text("products.json"))
	_plugin.purchases_updated.emit(Fixtures.text("purchases.json"))
	_plugin.purchases_updated_error.emit(1, "canceled")

	assert_str(_log()) \
		.contains("coins_100 $0.99") \
		.contains("vip monthly free-week: Free/P1W, €4.99/P1M") \
		.contains("purchases_updated_error: USER_CANCELED (1) canceled") \
		.not_contains("token-coins")


func _press(text: String) -> void:
	for button: Button in _demo.get_node("%Buttons").get_children():
		if button.text == text:
			button.pressed.emit()
			return
	fail("No button named " + text)


func _log() -> String:
	return _demo.get_node("%Log").get_parsed_text()
