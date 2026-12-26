# Installation


## Enable Plugin

After downloading the plugin from AssetLib, it needs to be enabled manually in the Godot editor. Follow these steps to enable the plugin:

1. In the Godot editor, go to `Project > Project Settings`.
2. Navigate to the `Plugins` section.
3. Locate `GodotPlayBilling` and enable it.

![Enable Plugin](../assets/enable_plugin.png)

> Note: The plugin includes all necessary `.aar` files for setup. Developers do not need to separately activate the plugin in the Android export settings.


## Install Android Build Template

If the Android Build Template is already set up, you can skip this step. Otherwise, follow these steps:

1. In Godot Editor, go to `Projects > Install Android Build `Template`.

![Install Android Build Template](../assets/install_build_template.png)

2. Click `Install` to confirm and set up the Build Template.

![Install Android Build Template](../assets/confirm_android_build_template.png)


## Enable Gradle Build

The plugin only works when the game is exported with Gradle:

1. In the Godot editor, go to `Project > Export`.
2. Select your Android preset, or click `Add` and choose `Android`.
3. In the `Options` tab, under `Gradle Build`, turn on `Use Gradle Build`.

> Note: You don't need to edit `AndroidManifest.xml`. The Google Play Billing Library adds the `com.android.vending.BILLING` permission automatically.
