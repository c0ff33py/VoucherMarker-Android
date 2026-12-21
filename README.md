# Voucher Maker (Android)

Offline Android app for creating customer vouchers and dealer records (ဘောက်ချာ/ဒိုင်စာရင်း) — JPG export, history, monthly summary, CSV, and JSON backup/restore.

## Download APK (APK ဒေါင်းလုဒ်)

[![Download APK](https://img.shields.io/github/v/release/c0ff33py/VoucherMarker-Android?label=Download%20APK&color=orange)](https://github.com/c0ff33py/VoucherMarker-Android/releases/latest)

- **Latest APK:** https://github.com/c0ff33py/VoucherMarker-Android/releases/latest
- Releases page မှာ `VoucherMaker-x.x.x.apk` ကို နှိပ်ပြီး ဒေါင်းလုဒ်လုပ်ပါ။

## Features (အဓိက လုပ်ဆောင်ချက်များ)

- Customer Voucher / Dealer List ပြုလုပ်ခြင်း
- Auto-generate customer vouchers from dealer rows
- JPG voucher export, Invoice history, Monthly summary
- CSV export, JSON backup/restore
- Customer/Product/Dealer list management
- Logo/watermark, theme color (offline, local storage)

## အသုံးပြုနည်း (အခြေခံ)

1. **APK ထည့်သွင်းခြင်း:** အပေါ်က [Latest APK](https://github.com/c0ff33py/VoucherMarker-Android/releases/latest) link မှာ `VoucherMaker-x.x.x.apk` ကို ဒေါင်းလုဒ်လုပ်ပြီး ဖုန်းမှာ install လုပ်ပါ။ (Android 8.0+)
2. **ဘောက်ချာရေးခြင်း:** `ဝယ်သူ ဘောက်ချာ` သို့မဟုတ် `ဒိုင်စာရင်း` ကို ရွေးပါ → Name/Phone/Date ဖြည့်ပါ → ပစ္စည်းအတန်းတွေ (Description, Qty, Price) ဖြည့်ပါ (Qty မှာ `40+50`, `30x2` လို့ ရိုက်လို့ရပါတယ်)။
3. **JPG ထုတ်ခြင်း:** `JPG ထုတ်မယ်` နှိပ်ပါ။ ဖိုင်ကို `Downloads/Voucher Maker/` ထဲ သိမ်းပေးပါမယ်။
4. **စာရင်းစီမံခြင်း:** `စာရင်းစီမံ` မှာ Customer/Product/Dealer စာရင်းတွေ ကြိုထည့်ထားနိုင်ပြီး ဘောက်ချာရေးတဲ့အခါ အကြံပြုရွေးလို့ရပါတယ်။
5. **မှတ်တမ်း/လချုပ်:** `မှတ်တမ်း` မှာ သိမ်းထားတဲ့ invoice များကို ကြည့်/CSV ထုတ်နိုင်ပြီး `လချုပ်စာရင်း` မှာ လအလိုက် အရောင်း/အဝယ် စုစုပေါင်း ကြည့်နိုင်ပါတယ်။
6. **Backup/Restore (အရေးကြီး):** `စာရင်းစီမံ → Backup သိမ်းမယ်` နဲ့ JSON backup ယူထားပါ။ App ဖျက်/ဒေတာရှင်းမီ backup လုပ်ပါ (မလုပ်ရင် ဒေတာ ပျောက်နိုင်ပါတယ်)။ ပြန်ထည့်ရန် `Backup ပြန်ထည့်` ကို သုံးပါ။

## Tech Stack (အသုံးပြုထားသော ဘာသာရပ်များ)

- **Android:** Java (WebView-based app)
- **UI:** HTML, CSS, JavaScript (bundled in `app/src/main/assets/`)
- **Build:** Gradle, Android SDK 35 (minSdk 26, targetSdk 35)
- **CI:** GitHub Actions (APK build & signed release)

## Build (Developer)

```bash
# requires JDK 17 + Android SDK
gradle :app:assembleDebug
```

Source of truth for the app UI is `app/src/main/assets/index.html` (keep in sync with `VoucherMaker-Offline.html`).

## License

[MIT License](LICENSE) © 2026 c0ff33py
