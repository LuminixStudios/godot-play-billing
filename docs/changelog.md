# Changelog
All notable changes to this project will be documented in this file.

## [1.5.0] - 2026-12-26
### Changed
- Migrated to Godot 4.8.
- Updated Google Play Billing Library to v9.2.1. Version 1.4.0 listed v9.1.0, but its export script still requested v8.3.0.
- **Breaking:** `Purchase` and `ProductDetail` now extend `RefCounted` and are freed automatically. Remove any `.free()` calls on them.
- `print()` and `str()` now show the details of `Purchase` and `ProductDetail`. For purchases this includes the purchase token and signature, so avoid printing them in release builds.
- The Android plugin source is now in this repository, in `android_plugin/`.

### Fixed
- `purchase()` and `subscribe()` now use the latest queried product details instead of the first ones.
- Methods called before `start_connection()` now report `SERVICE_DISCONNECTED` or a safe default instead of throwing an exception.
- Calling `start_connection()` again no longer leaves the previous billing client open.
- `installment_plan_details` was always null.
- `Purchase` and `ProductDetail` objects were never freed.
- Converting a subscription offer with no tags or several tags to text caused an error.

## [1.4.0] - 2026-06-20
### Changed
- Migrated to Godot 4.7.0.
- Updated Google Play Billing Library to v9.1.0.

## [1.3.2] - 2026-05-26
### Fixed
- Resolved an integer type casting issue between Kotlin and GDScript, improving type compatibility and data handling across the Android plugin bridge.

## [1.3.1] - 2026-01-28
### Changed
- Migrated plugin to Godot 4.6.

## [1.3.0] - 2026-01-22
### Changed
- Updated Google Play Billing Library to 8.3.0
- Added `enable_auto_service_connection` parameter to `start_connection()` (default: `true`)

### Fixed
- Improved billing service reconnect handling