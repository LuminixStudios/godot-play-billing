extends GdUnitTestSuite

const Fixtures := preload("res://tests/godot/fixtures.gd")

var _purchases: Array[Purchase]


func before_test() -> void:
	_purchases = Utility.from_Json_to_Purchase_List(Fixtures.text("purchases.json"))


func test_reads_every_field_the_plugin_sends() -> void:
	assert_array(Fixtures.differences(Fixtures.json("purchases.json"), _purchases)).is_empty()


func test_purchase_state_uses_the_enum() -> void:
	assert_int(_purchases[0].purchase_state).is_equal(Purchase.PurchaseState.PURCHASED)
	assert_int(_purchases[2].purchase_state).is_equal(Purchase.PurchaseState.PENDING)


func test_missing_order_id_is_empty() -> void:
	assert_str(_purchases[2].order_id).is_empty()


func test_missing_fields_use_defaults() -> void:
	var purchase := Purchase.from_json({})

	assert_str(purchase.purchase_token).is_empty()
	assert_array(purchase.product_ids).is_empty()
	assert_bool(purchase.is_acknowledged).is_false()
	assert_int(purchase.purchase_state).is_equal(Purchase.PurchaseState.UNSPECIFIED_STATE)


func test_empty_list() -> void:
	assert_array(Utility.from_Json_to_Purchase_List("[]")).is_empty()


func test_text_shows_the_details() -> void:
	assert_str(str(_purchases[0])).contains("GPA.1111-2222-3333-44444").contains("token-coins")
	assert_str(_purchases[0].to_string()).is_equal(str(_purchases[0]))


func test_is_freed_when_unused() -> void:
	var purchase: WeakRef = weakref(_purchases[0])
	_purchases.clear()

	assert_object(purchase.get_ref()).is_null()
