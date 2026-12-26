# Tests

`fixtures/` holds the exact JSON the Android plugin sends to Godot. Both sides test against the same
files, so a renamed or missing field fails a test instead of reaching a game:

- The Kotlin tests in `android_plugin/` check that the plugin produces this JSON.
- The GDScript tests in `godot/` check that the models read it.

`fixtures/bridge.json` lists the methods and signals the Android plugin offers. The GDScript tests use
a fake plugin (`godot/fake_android_plugin.gd`), and both the fake and the real one are checked against
this list.

When something changes on purpose, update the fixture first, then both sides.

## Run the GDScript tests

In the Godot editor, right-click `tests/godot` in the FileSystem dock and choose `Run Testsuites`.

From a terminal in the project root, open the project once in the editor first (or run
`godot --headless --import`), then:

```sh
godot --headless -s -d --remote-debug tcp://127.0.0.1:0 res://addons/gdUnit4/bin/GdUnitCmdTool.gd --ignoreHeadlessMode -c -a res://tests/godot
```

The two "Remote Debugger" errors at the start are expected. That setting stops Godot from waiting
for input after a script error.

## Run the Kotlin tests

See [android_plugin/README.md](../android_plugin/README.md#test).
