# Voucher Maker Android — Stable Export Fix 1.0.3

Offline Android Voucher Maker built from the original HTML app, hosted in Android WebView.

## Main features retained

- Customer voucher and dealer list modes
- Customer, product and dealer management
- Invoice number and invoice history
- Quantity expressions and automatic amount/balance calculations
- JPG export
- CSV export
- JSON backup and restore
- Logo selection
- Eight theme presets and custom color picker
- Offline bundled HTML and JavaScript assets

## JPG Export 1.0.3 — full-document native WebView drawing

The previous 1.0.2 attempt used the Android print adapter callbacks directly. Those callbacks are created by Android's print framework and cannot be instantiated by an app; the resulting Java code failed compilation.

Version 1.0.3 uses the documented WebView whole-document drawing mode:
1. The page prepares the voucher capture layout and reports the exact CSS dimensions.
2. Before the first WebView is created, the app enables `WebView.enableSlowWholeDocumentDraw()`.
3. The native code temporarily measures and lays out the WebView to the complete voucher dimensions.
4. A WebView visual-state callback waits until that layout is drawn.
5. The native app renders the full WebView content into a bounded-size RGB bitmap, not just the visible screen viewport.
6. The bitmap is encoded and saved as JPEG in `Downloads/Voucher Maker/`.

The exporter has a single-flight lock, a 60-second timeout, bounded output dimensions/pixel count, a background JPEG save worker, stale-callback invalidation, and layout restoration after capture. It does not call HTML Canvas `toBlob()` or instantiate Android print callbacks.

`WebView.enableSlowWholeDocumentDraw()` has a performance cost and is enabled specifically because this app needs to draw content beyond the visible viewport. See Android's WebView API reference for details.

## Build via GitHub Actions

1. Extract this ZIP.
2. Upload the *contents* of the extracted folder to the root of your Private GitHub repository. Keep the `.github` folder.
3. Ensure Actions are enabled in Repository → Settings → Actions → General.
4. Push to `main` or run `Build Voucher Maker Android APK` manually.
5. Download the `VoucherMaker-Android-APK` artifact.

The workflow uses a GitHub-hosted Ubuntu runner, Java 17, Android SDK 35, Android Gradle Plugin 8.7.3 and Gradle 8.9.

## Install and update

- App ID remains `com.rainsunkist.vouchermaker`.
- `versionCode` is 3 and `versionName` is 1.0.3.
- Before updating/uninstalling, export the in-app JSON backup. LocalStorage is app-private and can be lost when uninstalling or clearing app data.
- If Android reports a signature conflict, the new APK was signed with a different key. Backup first, uninstall the previous app, then install the new APK and restore the JSON backup.

## Output location

On Android 10 and later:

`Downloads/Voucher Maker/`

Older Android versions save under the app-specific Downloads folder.

## Important test notes

This source package has been statically checked, but the PDF print-to-JPEG flow must still be exercised on a real Android device/WebView. Test with one short voucher, a voucher with many rows, both customer and dealer modes, a Myanmar Unicode name, a logo, and every theme. Confirm that the first JPG attempt contains the complete voucher and that the dimensions are sensible. If a device's WebView print implementation paginates unexpectedly, the app now stitches the returned PDF pages vertically into one JPEG and reports errors explicitly.
