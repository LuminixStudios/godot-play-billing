extends GdUnitTestSuite

## Checks that the fake plugin has the same methods and signals as the real one.

const Fixtures := preload("res://tests/godot/fixtures.gd")
const FakeAndroidPlugin := preload("res://tests/godot/fake_android_plugin.gd")

var _bridge: Dictionary = JSON.parse_string(Fixtures.text("bridge.json"))


func test_methods_match_the_android_plugin() -> void:
	var script: Script = FakeAndroidPlugin
	for method: Dictionary in script.get_script_method_list():
		var types := _types(method.args)
		types.append("->")
		types.append(_type(method.return))

		assert_array(types) \
			.override_failure_message("%s%s is not on the Android plugin" % [method.name, types]) \
			.is_equal(_bridge.methods.get(method.name))


func test_signals_match_the_android_plugin() -> void:
	var script: Script = FakeAndroidPlugin
	var signals := {}
	for info: Dictionary in script.get_script_signal_list():
		signals[info.name] = _types(info.args)

	assert_dict(signals).is_equal(_bridge.signals)


func _types(args: Array) -> Array:
	return args.map(_type)


func _type(info: Dictionary) -> String:
	return "void" if info.type == TYPE_NIL else type_string(info.type)
