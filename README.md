# Voucher Maker Android — Stable Export Fix 1.0.5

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

## JPG Export 1.0.5 — crop to the measured voucher bounds

Version 1.0.4 incorrectly compared the captured WebView Picture's aspect ratio with the voucher element. On short vouchers, the Picture can include unused viewport area below the voucher, so its ratio differs even though the voucher itself was captured.

Version 1.0.5 removes that invalid aspect-ratio rejection. It calculates the captured-pixel scale from Picture width / voucher CSS width, calculates the crop height from the measured voucher CSS height, and draws the Picture into a bitmap whose bounds end at that measured voucher height. This removes unused viewport area below short vouchers while retaining all rows. It rejects the export if the measured voucher bounds extend beyond the captured Picture rather than saving a partial file.

The export remains a single JPEG with bounded dimensions, pixel count, timeout and export lock.

## Build via GitHub Actions

1. Extract this ZIP.
2. Upload the *contents* of the extracted folder to the root of your Private GitHub repository. Keep the `.github` folder.
3. Ensure Actions are enabled in Repository → Settings → Actions → General.
4. Push to `main` or run `Build Voucher Maker Android APK` manually.
5. Download the `VoucherMaker-Android-APK` artifact.

The workflow uses a GitHub-hosted Ubuntu runner, Java 17, Android SDK 35, Android Gradle Plugin 8.7.3 and Gradle 8.9.

## Install and update

- App ID remains `com.rainsunkist.vouchermaker`.
- `versionCode` is 3 and `versionName` is 1.0.5.
- Before updating/uninstalling, export the in-app JSON backup. LocalStorage is app-private and can be lost when uninstalling or clearing app data.
- If Android reports a signature conflict, the new APK was signed with a different key. Backup first, uninstall the previous app, then install the new APK and restore the JSON backup.

## Output location

On Android 10 and later:

`Downloads/Voucher Maker/`

Older Android versions save under the app-specific Downloads folder.

## Important test notes

This source package has been statically checked, but the PDF print-to-JPEG flow must still be exercised on a real Android device/WebView. Test with one short voucher, a voucher with many rows, both customer and dealer modes, a Myanmar Unicode name, a logo, and every theme. Confirm that the first JPG attempt contains the complete voucher and that the dimensions are sensible. If a device's WebView print implementation paginates unexpectedly, the app now stitches the returned PDF pages vertically into one JPEG and reports errors explicitly.
