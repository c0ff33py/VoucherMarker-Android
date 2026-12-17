# Voucher Maker Android (Kotlin + Jetpack Compose)

Offline Voucher Maker Android app.

## Features
- Customer/Dealer voucher modes
- Item rows, qty expression (`40+50`, `30x2`), totals/balance
- Auto-generate customer vouchers from dealer rows
- History (save/open/delete), monthly summary, CSV export
- Legacy CSV restore (`invoice_history.csv`, `dealer_history.csv`)
- Live voucher preview while entering items
- Master data: customers/products/dealers/prices
- Logo + watermark settings
- Theme color
- JSON backup/restore (SAF)
- JPG export

## Build
1. Open `VoucherMakerCompose` in Android Studio (JDK 17, Android SDK 35).
2. Sync Gradle.
3. Run on Android 8.0+ device.

## Notes
- Data is stored locally in app private storage.
- Backup/restore uses Storage Access Framework (no storage permission needed).
