# Voucher Maker Android — Stable Export Fix 1.0.2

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

## JPG Export 1.0.2 — full-page native PDF pipeline

The earlier Android native exporter used `WebView.draw()` and cropped the current screen bitmap. That approach only sees the WebView viewport and depended on timing/visual scale, which could produce partial vouchers on the first attempt.

Version 1.0.2 replaces that capture path:

1. JavaScript removes the editor controls and measures the complete `#paper` element.
2. The WebView is asked to render that exact width/height as a custom, zero-margin, single-sheet print document.
3. Android's `WebView.createPrintDocumentAdapter()` writes the page to a temporary PDF in app cache.
4. `PdfRenderer` rasterizes the PDF page(s) to a bounded-resolution bitmap.
5. The bitmap is saved as JPEG to `Downloads/Voucher Maker/` using `MediaStore`.
6. The temporary PDF is deleted and the page styles are restored after the native callback.

This completely removes the Android JPG export dependency on HTML Canvas `toBlob()`, `SVG foreignObject`, viewport screenshot cropping and repeated screen capture attempts.

A guard prevents overlapping export jobs. The export waits for web fonts and image decode, waits for animation frames, uses WebView's visual-state callback before printing, and has a native timeout. Pixel dimensions are capped to reduce out-of-memory failures. A voucher that still exceeds print limits returns an explicit error instead of silently saving a partial screenshot.

## Build via GitHub Actions

1. Extract this ZIP.
2. Upload the *contents* of the extracted folder to the root of your Private GitHub repository. Keep the `.github` folder.
3. Ensure Actions are enabled in Repository → Settings → Actions → General.
4. Push to `main` or run `Build Voucher Maker Android APK` manually.
5. Download the `VoucherMaker-Android-APK` artifact.

The workflow uses a GitHub-hosted Ubuntu runner, Java 17, Android SDK 35, Android Gradle Plugin 8.7.3 and Gradle 8.9.

## Install and update

- App ID remains `com.rainsunkist.vouchermaker`.
- `versionCode` is 3 and `versionName` is 1.0.2.
- Before updating/uninstalling, export the in-app JSON backup. LocalStorage is app-private and can be lost when uninstalling or clearing app data.
- If Android reports a signature conflict, the new APK was signed with a different key. Backup first, uninstall the previous app, then install the new APK and restore the JSON backup.

## Output location

On Android 10 and later:

`Downloads/Voucher Maker/`

Older Android versions save under the app-specific Downloads folder.

## Important test notes

This source package has been statically checked, but the PDF print-to-JPEG flow must still be exercised on a real Android device/WebView. Test with one short voucher, a voucher with many rows, both customer and dealer modes, a Myanmar Unicode name, a logo, and every theme. Confirm that the first JPG attempt contains the complete voucher and that the dimensions are sensible. If a device's WebView print implementation paginates unexpectedly, the app now stitches the returned PDF pages vertically into one JPEG and reports errors explicitly.
