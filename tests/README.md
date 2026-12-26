# Tests

`fixtures/` holds the exact JSON the Android plugin sends to Godot. Both sides test against the same
files, so a renamed or missing field fails a test instead of reaching a game:

- The Kotlin tests in `android_plugin/` check that the plugin produces this JSON.
- The GDScript tests check that the models read it.

When the JSON changes on purpose, update the fixture first, then both sides.
