extends RefCounted

## Reads the shared JSON fixtures and compares them with the models built from them.


## Returns the raw text of a fixture, as the Android plugin would send it.
static func text(file_name: String) -> String:
	return FileAccess.get_file_as_string("res://tests/fixtures/" + file_name)


## Returns a fixture parsed as plain dictionaries and arrays.
static func json(file_name: String) -> Array:
	return JSON.parse_string(text(file_name))


## Compares every field in [param expected] with the property of the same name on
## [param actual], and returns the differences. Empty means the model read everything.
static func differences(expected: Variant, actual: Variant, path: String = "") -> Array[String]:
	var result: Array[String] = []

	if expected is Dictionary:
		if not actual is Object:
			return ["%s: expected an object but was %s" % [path, actual]]
		for key: String in expected:
			if not key in actual:
				result.append("%s.%s: not on the model" % [path, key])
			else:
				result.append_array(differences(expected[key], actual.get(key), path + "." + key))
	elif expected is Array:
		if not actual is Array or expected.size() != actual.size():
			return ["%s: expected %s but was %s" % [path, expected, actual]]
		for i: int in expected.size():
			result.append_array(differences(expected[i], actual[i], "%s[%d]" % [path, i]))
	else:
		# The model stores the product type as an enum.
		if path.ends_with(".product_type"):
			actual = PlayBilling.product_type_to_string(actual)
		if expected != actual:
			result.append("%s: expected %s but was %s" % [path, expected, actual])

	return result
