extends RefCounted

## Stands in for the Android plugin, which only exists on a device.
##
## Records the calls it receives and returns [member result]. Its methods and signals are checked
## against [code]tests/fixtures/bridge.json[/code], which the Kotlin tests check too.

signal connected
signal disconnected
signal connect_error(error_code: int, debug_message: String)
signal query_purchases_response(purchase_list: String)
signal query_purchases_error(error_code: int, debug_message: String)
signal product_details_query_completed(product_detail_list: String)
signal product_details_query_error(
	error_code: int, debug_message: String, product_id_list: PackedStringArray)
signal purchases_updated(purchases: String)
signal purchases_updated_error(error_code: int, debug_message: String)
signal purchase_consumed(purchase_token: String)
signal purchase_consumption_error(error_code: int, debug_message: String, purchase_token: String)
signal purchase_acknowledged(purchase_token: String)
signal purchase_acknowledgement_error(
	error_code: int, debug_message: String, purchase_token: String)

## Every call received, as [code][method, arguments...][/code].
var calls: Array[Array] = []

## Returned by the methods that return a value.
var result: Variant


func startConnection(enable_auto_service_reconnection: bool) -> void:
	calls.append(["startConnection", enable_auto_service_reconnection])


func endConnection() -> void:
	calls.append(["endConnection"])


func isReady() -> bool:
	calls.append(["isReady"])
	return result


func getConnectionState() -> int:
	calls.append(["getConnectionState"])
	return result


func queryPurchase(type: String) -> void:
	calls.append(["queryPurchase", type])


func queryProductDetails(product_id_list: PackedStringArray, type: String) -> void:
	calls.append(["queryProductDetails", product_id_list, type])


func purchase(product_id: String) -> Dictionary:
	calls.append(["purchase", product_id])
	return result


func subscribe(product_id: String, selected_offer_token: String) -> Dictionary:
	calls.append(["subscribe", product_id, selected_offer_token])
	return result


func consumePurchase(purchase_token: String) -> void:
	calls.append(["consumePurchase", purchase_token])


func acknowledgePurchase(purchase_token: String) -> void:
	calls.append(["acknowledgePurchase", purchase_token])
