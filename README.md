# Voucher Maker Android — Stable Export Fix 1.0.4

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

## JPG Export 1.0.4 — full-document Picture capture

The previous 1.0.3 implementation resized the WebView view and called `WebView.draw(Canvas)`. On some WebView/device combinations that still rendered only the visible viewport. It is removed.

Version 1.0.4 uses Android's `WebView.capturePicture()`. Android's API documentation describes this Picture as containing the **entire HTML document**, not only the currently visible area. The app:
1. Waits until the JavaScript capture layout has applied and WebView visual state is ready.
2. Captures the full-document `Picture` on the WebView UI thread.
3. Checks the captured Picture aspect ratio against the complete voucher dimensions reported by JavaScript. If it looks like a viewport/truncated capture, it rejects the output instead of silently saving a partial JPG.
4. Draws the immutable Picture to a bounded-size bitmap on a worker thread and saves one JPEG file.
5. Uses a single-export lock, timeout, generation token, bounded pixel count, and temporary memory cleanup.

`capturePicture()` is deprecated by Android since API 19, but its API documentation explicitly guarantees a snapshot of the whole displayed document. It is used here because full-document export is the app's required feature. It must be drawn to a bitmap-backed Canvas. The HTML Canvas `toBlob()` and viewport-only `WebView.draw(canvas)` paths are not used for native Android export.


## Build via GitHub Actions

1. Extract this ZIP.
2. Upload the *contents* of the extracted folder to the root of your Private GitHub repository. Keep the `.github` folder.
3. Ensure Actions are enabled in Repository → Settings → Actions → General.
4. Push to `main` or run `Build Voucher Maker Android APK` manually.
5. Download the `VoucherMaker-Android-APK` artifact.

The workflow uses a GitHub-hosted Ubuntu runner, Java 17, Android SDK 35, Android Gradle Plugin 8.7.3 and Gradle 8.9.

## Install and update

- App ID remains `com.rainsunkist.vouchermaker`.
- `versionCode` is 3 and `versionName` is 1.0.4.
- Before updating/uninstalling, export the in-app JSON backup. LocalStorage is app-private and can be lost when uninstalling or clearing app data.
- If Android reports a signature conflict, the new APK was signed with a different key. Backup first, uninstall the previous app, then install the new APK and restore the JSON backup.

## Output location

On Android 10 and later:

`Downloads/Voucher Maker/`

Older Android versions save under the app-specific Downloads folder.

## Important test notes

This source package has been statically checked, but the PDF print-to-JPEG flow must still be exercised on a real Android device/WebView. Test with one short voucher, a voucher with many rows, both customer and dealer modes, a Myanmar Unicode name, a logo, and every theme. Confirm that the first JPG attempt contains the complete voucher and that the dimensions are sensible. If a device's WebView print implementation paginates unexpectedly, the app now stitches the returned PDF pages vertically into one JPEG and reports errors explicitly.
