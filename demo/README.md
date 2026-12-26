# Demo and device checklist

A small app with one button per addon method and a log of every signal. Use it to test against the
real Google Play before a release. It is not part of the addon download.

## Set up once

In Play Console:

1. Use an existing app, or create one, and add your test products to it.
2. Add your Google account as a license tester. License testers don't pay, and can use builds that
   were not downloaded from the Play Store.

On your phone, sign in to the Play Store with that account and turn on USB debugging.

In this project:

1. Copy `demo/products.example.json` to `demo/products.local.json` and fill in your product IDs.
   Leave a list empty (`[]`) if you don't have that kind. Git ignores this file.
2. Install the Android export templates and the Android build template from the Godot editor.
3. Add an Android export preset, turn on `Use Gradle Build`, and set `Unique Name` to the package
   name of your Play Console app. Git ignores the preset and the build template.
4. Connect the phone and run the project on it with Godot's remote deploy button.

## Checklist

Do every step with a debug build. Then export with a release keystore and repeat the steps marked
**R**, because release exports use a different AAR.

### Before connecting

- [ ] `Status` shows `DISCONNECTED, ready false`.
- [ ] `Query products` logs `product_details_query_error: SERVICE_DISCONNECTED (-1)`.
- [ ] A `Buy` button returns `status` 1 and `response_code` -1.

### Connection

- [ ] **R** `Start` logs `connected`.
- [ ] `Start` again logs `connected` again.
- [ ] `End`, then `Start` connects again.
- [ ] `Start, no auto reconnect` connects.

### Products

- [ ] **R** `Query products` lists every product with the right price.
- [ ] Press it again, then buy something: the purchase sheet still opens.

### Purchases

Pick the payment method on the purchase sheet. License testers get test cards there.

- [ ] **R** Buy the consumable with the card that always approves. `purchases_updated` appears once.
- [ ] **R** `Consume consumables` logs `purchase_consumed`, and it can be bought again.
- [ ] Buy with the card that always declines. `purchases_updated_error` appears.
- [ ] Close the purchase sheet. `purchases_updated_error: USER_CANCELED (1)` appears.
- [ ] Buy with the slow card that approves. The purchase is `PENDING`, then `PURCHASED` after a few
      minutes. Press `Query purchases` if nothing arrives.
- [ ] **R** Buy the non-consumable. `Acknowledge others` logs `purchase_acknowledged`, and
      `Query purchases` shows `acknowledged true`.
- [ ] Buy it again. The error is `ITEM_ALREADY_OWNED (7)`.
- [ ] `Reset non-consumables`, so the next test can buy it again.
- [ ] **R** Subscribe, then `Acknowledge others`.
- [ ] Close and reopen the app, `Start`, `Query purchases`: the subscription is still listed.

### Other errors (optional)

Google's Play Billing Lab app can make billing calls return any error code. It needs this inside
`<application>` in the `AndroidManifest.xml` of the installed build template (`android/build/`):

```xml
<meta-data android:name="com.google.android.play.billingclient.enableBillingOverridesTesting" android:value="true" />
```

Never ship a game with that line. See
[Test BillingResult response codes](https://developer.android.com/google/play/billing/test-response-codes).
