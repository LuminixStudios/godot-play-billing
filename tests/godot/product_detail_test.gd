extends GdUnitTestSuite

const Fixtures := preload("res://tests/godot/fixtures.gd")

var _products: Array[ProductDetail]


func before_test() -> void:
	_products = Utility.from_Json_to_ProductDetails_List(Fixtures.text("products.json"))


func test_reads_every_field_the_plugin_sends() -> void:
	assert_array(Fixtures.differences(Fixtures.json("products.json"), _products)).is_empty()


func test_product_type_uses_the_enum() -> void:
	assert_int(_products[0].product_type).is_equal(PlayBilling.ProductType.INAPP)
	assert_int(_products[1].product_type).is_equal(PlayBilling.ProductType.SUBS)


func test_one_time_product_has_no_subscription_offers() -> void:
	assert_array(_products[0].subscription_offer_detail_list).is_empty()


func test_subscription_has_no_one_time_offer() -> void:
	assert_object(_products[1].one_time_purchase_offer_details).is_null()


func test_optional_offer_fields_can_be_missing() -> void:
	var offers := _products[1].subscription_offer_detail_list

	assert_object(offers[0].installment_plan_details).is_null()
	assert_str(offers[1].offer_id).is_empty()


func test_empty_list() -> void:
	assert_array(Utility.from_Json_to_ProductDetails_List("[]")).is_empty()


func test_text_shows_one_time_details() -> void:
	assert_str(str(_products[0])).contains("coins_100").contains("$0.99")
	assert_str(_products[0].to_string()).is_equal(str(_products[0]))


@warning_ignore("unused_parameter")
func test_text_shows_offer_tags(tags: Array, expected: String, test_parameters := [
	[[], "Offer Tags: []"],
	[["trial"], "Offer Tags: [\"trial\"]"],
	[["trial", "new-players"], "Offer Tags: [\"trial\", \"new-players\"]"],
]) -> void:
	var offer := ProductDetail.SubscriptionOfferDetails.from_json({"offer_tags": tags})

	assert_str(str(offer)).contains(expected)


func test_is_freed_when_unused() -> void:
	var product: WeakRef = weakref(_products[1])
	var offer: WeakRef = weakref(_products[1].subscription_offer_detail_list[0])
	_products.clear()

	assert_object(product.get_ref()).is_null()
	assert_object(offer.get_ref()).is_null()
