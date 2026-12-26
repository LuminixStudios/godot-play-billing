# Android plugin

Kotlin source of the Godot Play Billing Android plugin. It builds the two `.aar` files
shipped in `addons/play_billing/aar/`.

## Build

You need JDK 17 or newer and the Android SDK. Open this folder in Android Studio, or set
`ANDROID_HOME`, then run from this folder:

```sh
./gradlew copyAars
```

This builds the debug and release AARs and copies them into the addon.

## Test

```sh
./gradlew testDebugUnitTest
```

These run on your computer, no device needed. The billing logic is in `BillingManager`, and
`GodotPlayBilling` only exposes it to Godot. The tests use a fake `BillingClient`.

## Updating Google Play Billing

Change the version in both places:

- `play-billing` in `gradle/libs.versions.toml`
- `_get_android_dependencies()` in `addons/play_billing/play_billing_plugin.gd`

The build fails if they differ. Then run `./gradlew copyAars` and commit the new AARs.
