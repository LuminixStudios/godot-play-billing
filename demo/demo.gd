extends MarginContainer

## Manual test app for the addon: one button per action, and a log of every signal.
##
## See demo/README.md for the setup and the checklist.

const PRODUCTS_FILE := "res://demo/products.local.json"

## Product IDs by kind: consumable, non_consumable and subscription.
var products: Dictionary = {}

## Purchases seen so far, by purchase token.
var _purchases: Dictionary[String, Purchase] = {}

@onready var _billing: PlayBilling = $PlayBilling


func _ready() -> void:
	if products.is_empty():
		products = _load_products()
	_connect_signals()
	_add_buttons()


func _load_products() -> Dictionary:
	if not ResourceLoader.exists(PRODUCTS_FILE):
		_log("No product IDs. Copy products.example.json to products.local.json.")
		return {}
	return (load(PRODUCTS_FILE) as JSON).data


func _add_buttons() -> void:
	_add_button("Start", func() -> void: _billing.start_connection())
	_add_button("Start, no auto reconnect", func() -> void: _billing.start_connection(false))
	_add_button("End", func() -> void: _billing.end_connection())
	_add_button("Status", _show_status)
	_add_button("Query products", _query_products)
	_add_button("Query purchases", _query_purchases)

	for id: String in _ids("consumable") + _ids("non_consumable"):
		_add_button("Buy " + id, func() -> void: _log_result("purchase", _billing.purchase(id)))
	for id: String in _ids("subscription"):
		_add_button("Subscribe " + id,
			func() -> void: _log_result("subscribe", _billing.subscribe(id)))

	_add_button("Consume consumables", _consume.bind("consumable"))
	_add_button("Acknowledge others", _acknowledge)
	_add_button("Reset non-consumables", _consume.bind("non_consumable"))
	_add_button("Clear log", %Log.clear)


func _add_button(text: String, action: Callable) -> void:
	var button := Button.new()
	button.text = text
	button.custom_minimum_size.y = 80
	button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	button.clip_text = true
	button.add_theme_font_size_override("font_size", 22)
	button.pressed.connect(func() -> void:
		_log("> " + text)
		action.call())
	%Buttons.add_child(button)


func _show_status() -> void:
	var state: String = PlayBilling.ConnectionState.find_key(_billing.get_connection_state())
	%Status.text = state
	_log("state %s, ready %s" % [state, _billing.is_ready()])


func _query_products() -> void:
	# Google Play rejects an empty list, so skip a type without products.
	var one_time := _ids("consumable") + _ids("non_consumable")
	if not one_time.is_empty():
		_billing.query_product_details(one_time, PlayBilling.ProductType.INAPP)
	if not _ids("subscription").is_empty():
		_billing.query_product_details(_ids("subscription"), PlayBilling.ProductType.SUBS)


func _query_purchases() -> void:
	_billing.query_purchase(PlayBilling.ProductType.INAPP)
	_billing.query_purchase(PlayBilling.ProductType.SUBS)


func _consume(kind: String) -> void:
	for purchase: Purchase in _completed(kind):
		_billing.consume_purchase(purchase.purchase_token)


func _acknowledge() -> void:
	for purchase: Purchase in _completed("non_consumable") + _completed("subscription"):
		if not purchase.is_acknowledged:
			_billing.acknowledge_purchase(purchase.purchase_token)


## Returns the paid purchases of one kind. Pending ones must not be consumed or acknowledged.
func _completed(kind: String) -> Array[Purchase]:
	var ids := _ids(kind)
	var result: Array[Purchase] = []
	for purchase: Purchase in _purchases.values():
		if (purchase.purchase_state == Purchase.PurchaseState.PURCHASED
				and purchase.product_ids.any(ids.has)):
			result.append(purchase)
	if result.is_empty():
		_log("no completed %s purchase, try Query purchases" % kind)
	return result


func _ids(kind: String) -> Array[String]:
	var ids: Array[String] = []
	ids.assign(products.get(kind, []))
	return ids


func _connect_signals() -> void:
	_billing.connected.connect(func() -> void:
		_log("connected")
		_show_status())
	_billing.disconnected.connect(func() -> void:
		_log("disconnected")
		_show_status())
	_billing.product_details_query_completed.connect(_on_products)
	_billing.query_purchases_response.connect(_on_purchases.bind("query_purchases_response"))
	_billing.purchases_updated.connect(_on_purchases.bind("purchases_updated"))
	_billing.purchase_consumed.connect(func(token: String) -> void:
		_purchases.erase(token)
		_log("purchase_consumed %s" % _short(token)))
	_billing.purchase_acknowledged.connect(func(token: String) -> void:
		_log("purchase_acknowledged %s" % _short(token)))

	_billing.connect_error.connect(_on_error.bind("connect_error"))
	_billing.query_purchases_error.connect(_on_error.bind("query_purchases_error"))
	_billing.purchases_updated_error.connect(_on_error.bind("purchases_updated_error"))
	_billing.product_details_query_error.connect(
		func(code: int, message: String, _product_ids: Array[String]) -> void:
			_on_error(code, message, "product_details_query_error"))
	_billing.purchase_consumption_error.connect(
		func(code: int, message: String, _token: String) -> void:
			_on_error(code, message, "purchase_consumption_error"))
	_billing.purchase_acknowledgement_error.connect(
		func(code: int, message: String, _token: String) -> void:
			_on_error(code, message, "purchase_acknowledgement_error"))


func _on_products(product_list: Array[ProductDetail]) -> void:
	_log("product_details_query_completed: %d" % product_list.size())
	for product: ProductDetail in product_list:
		if product.one_time_purchase_offer_details:
			_log("  %s %s" % [product.product_id,
				product.one_time_purchase_offer_details.formatted_price])
		for offer: ProductDetail.SubscriptionOfferDetails in product.subscription_offer_detail_list:
			var prices := offer.pricing_phase_list.map(
				func(phase: ProductDetail.PricingPhase) -> String:
					return "%s/%s" % [phase.formatted_price, phase.billing_period])
			_log("  %s %s %s: %s" % [product.product_id, offer.base_plan_id, offer.offer_id,
				", ".join(prices)])


func _on_purchases(purchase_list: Array[Purchase], signal_name: String) -> void:
	_log("%s: %d" % [signal_name, purchase_list.size()])
	for purchase: Purchase in purchase_list:
		_purchases[purchase.purchase_token] = purchase
		_log("  %s %s, acknowledged %s, token %s" % [", ".join(purchase.product_ids),
			Purchase.PurchaseState.find_key(purchase.purchase_state), purchase.is_acknowledged,
			_short(purchase.purchase_token)])


func _on_error(code: int, message: String, signal_name: String) -> void:
	_log("%s: %s (%d) %s" % [signal_name, _code_name(code), code, message])


func _log_result(method: String, result: Dictionary) -> void:
	_log("%s returned %s" % [method, result])


func _code_name(code: int) -> String:
	var code_name: Variant = PlayBilling.BillingResponseCode.find_key(code)
	return code_name if code_name else "UNKNOWN"


## Shows only the end of a token, so screenshots and logs are safe to share.
func _short(token: String) -> String:
	return "..." + token.right(6)


func _log(text: String) -> void:
	print(text)
	%Log.add_text(text + "\n")
