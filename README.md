# Voucher Maker Android — မြန်မာအသုံးပြုနည်း + English Guide

**လက်ရှိ Version:** 1.1.7  
**Version Code:** 18  
**Application ID:** \`com.rainsunkist.vouchermaker\`  
**အသုံးပြုရန်:** Android 8.0 (API 26) နှင့်အထက်

Voucher Maker သည် ဝယ်သူဘောက်ချာနှင့် ဒိုင်စာရင်းများ ပြုလုပ်ရန် အသုံးပြုနိုင်သော Offline Android App ဖြစ်သည်။ Customer / Product / Dealer စာရင်းများ၊ Invoice မှတ်တမ်း၊ လချုပ်စာရင်း၊ Modern Orange Invoice Border၊ JPG / CSV ထုတ်ခြင်း၊ JSON Backup / Restore နှင့် Interface အရောင်ပြောင်းခြင်းတို့ ပါဝင်သည်။

> **အရေးကြီး:** App ကို ဖယ်ရှားခြင်း (Uninstall) သို့မဟုတ် App Data ရှင်းခြင်းမလုပ်မီ \`စာရင်းစီမံ → Backup သိမ်းမယ်\` ကို အရင်လုပ်ပါ။ Backup မရှိပါက ဖုန်းထဲတွင် သိမ်းထားသောစာရင်းများ ပျောက်ဆုံးနိုင်သည်။

## License / လိုင်စင်

ဒီ Project ကို [MIT License](LICENSE) အောက်မှာ ထုတ်ပြန်ထားပါတယ်။
Copyright (c) 2026 c0ff33py

သုံးစွဲခြင်း၊ ပြင်ဆင်ခြင်း၊ မျှဝေခြင်းနှင့် လုပ်ငန်းရည်ရွယ်ချက်အတွက် အသုံးပြုခြင်းတို့ လွတ်လပ်စွာ လုပ်ဆောင်နိုင်ပါတယ်။ သို့သော် ပြန်လည်မျှဝေသည့်အခါ မူရင်း Copyright နှင့် License စာသားကို ထည့်သွင်းပေးရမည်။ Software ကို အာမခံချက်မပါဘဲ "AS IS" အဖြစ် ပေးထားပါသည်။

This project is released under the [MIT License](LICENSE). Free for personal and commercial use, modification and redistribution, provided the original copyright and license notice are retained. Provided "AS IS", without warranty.

## Version 1.1.7 — Burmese IME Composition Fix

- Prevents dropdown refresh and contenteditable cleanup from running while Android IME composition is active.
- Defers editable-field normalization until composition ends, preserving Burmese pre-base vowel input such as ေ (U+1031) while typing.

## Version 1.1.6 — Custom Watermark Text Color

- Added a native color picker for text watermarks in More → Watermark Settings.
- Selected text color is shown in the preview, saved locally with watermark settings, and applied to the invoice JPG export.
- The color picker is hidden when Logo watermark mode is selected; existing settings without a saved color fall back to the orange default.

## Version 1.1.2 — Exact JPG Export Dimensions

- Fixed native Android JPG export to crop both width and height from the measured invoice rectangle, rather than using the entire WebView Picture width.
- The Android bridge now receives the voucher's measured CSS left/top/width/height and converts all four bounds to Picture pixels.
- The resulting bitmap dimensions are calculated from the cropped voucher rectangle and scaled within the export side/pixel limits.
- This prevents extra viewport/document space from being included in the JPG and avoids incorrect image proportions when the WebView viewport differs from the voucher width.

## Version 1.1.1 — Editable Watermark Settings

### မြန်မာလို

1. **More → Watermark Settings** မှ Invoice Watermark ကို App ထဲကနေ စိတ်ကြိုက်ပြင်နိုင်သည်။
2. Watermark ကို Text သို့မဟုတ် Logo အဖြစ် ရွေးချယ်နိုင်သည်။ Logo Mode သည် More ထဲရှိ လုပ်ငန်း Logo ကို အသုံးပြုသည်။
3. Watermark စာသားကို ကိုယ်တိုင်ပြင်နိုင်ပြီး Opacity ကို 1% မှ 20%၊ Size ကို 18px မှ 80px အတွင်း ချိန်နိုင်သည်။
4. Position ကို Center သို့မဟုတ် Diagonal ရွေးနိုင်ပြီး Show/Hide လုပ်နိုင်သည်။
5. Save နှိပ်သည့်အခါ Setting များကို ဖုန်း၏ Local Storage ထဲတွင် သိမ်းထားပြီး နောက်တစ်ကြိမ် App ဖွင့်သည့်အခါ ပြန်အသုံးပြုသည်။
6. Watermark သည် Invoice Preview နှင့် JPG Export နှစ်ခုလုံးတွင် အသုံးပြုသည်။ Reset လုပ်လျှင် မူလ VOUCHER MAKER Text၊ 7.5% Opacity၊ 30px၊ Center Position သို့ ပြန်ရောက်မည်။

### English

- Added More → Watermark Settings for editable invoice watermarks.
- Supports Text and Logo modes, custom text, 1–20% opacity, 18–80px size, Center/Diagonal position, and Show/Hide.
- Preferences persist in local storage and apply to both invoice preview and JPG export.
- Reset restores the default VOUCHER MAKER watermark at 7.5% opacity, 30px, centered.

## Version 1.1.0 — Modern Orange UI/UX နှင့် Invoice Watermark

### မြန်မာလို

1. App ပင်မမျက်နှာပြင်ကို **Modern Orange** UI အသစ်ဖြင့် ပြင်ဆင်ထားသည်။ Dashboard, Voucher Entry, History နှင့် More ဟူသော Bottom Navigation ၄ ခု ပါဝင်သည်။
2. Dashboard တွင် လက်ရှိလအလိုက် သိမ်းထားသော Customer Sales၊ Dealer Purchases၊ အရောင်းအဝယ်ကွာခြားချက်နှင့် နောက်ဆုံး Invoice များကို ပြသည်။
3. Customer Voucher နှင့် Dealer List ကို Voucher စာမျက်နှာတစ်ခုတည်းမှ Mode ပြောင်း၍ ဆက်လက်အသုံးပြုနိုင်သည်။ ရှိပြီးသား row handling၊ Dealer Draft Preservation နှင့် Customer Shared List Logic များကို ဆက်လက်ထိန်းသိမ်းထားသည်။
4. History နှင့် Monthly Summary ကို သီးခြား Tab များဖြင့် ကြည့်နိုင်သည်။ CSV Export နှင့် အခြားစာရင်းစီမံလုပ်ဆောင်ချက်များကို မဖယ်ရှားထားပါ။
5. More စာမျက်နှာတွင် Customer/Product/Dealer စာရင်းစီမံမှု၊ Backup/Restore၊ Theme Color နှင့် Logo ရွေးချယ်မှုများကို စုစည်းထားသည်။
6. Invoice တွင် **VOUCHER MAKER** Faded Watermark ကို အလယ်ဗဟိုနောက်ခံအဖြစ် ထည့်ထားပြီး JPG Export တွင်လည်း ပါဝင်စေရန် ပြင်ဆင်ထားသည်။ Orange Full Border ကို ဆက်လက်အသုံးပြုသည်။
7. Android Status Bar နှင့် App Background ကို Orange UI အရောင်နှင့် ကိုက်ညီအောင် ပြင်ထားသည်။
8. UI/UX ကိုသာ ပြောင်းထားပြီး Offline Data Storage၊ JPG Native Export၊ CSV၊ Monthly Summary၊ Auto Generate၊ JSON Backup/Restore နှင့် Customer/Dealer စာရင်း Logic များကို ဆက်လက်အသုံးပြုသည်။

### English

- Reworked the mobile interface with a Modern Orange dashboard and four bottom-navigation destinations: Home, Voucher, History, and More.
- The dashboard shows current-month sales, purchases, sales-minus-purchases difference, invoice count, and recent saved invoices.
- Customer Voucher and Dealer List remain available from a shared voucher-entry screen with a mode switch.
- History and Monthly Summary have separate tabs; existing CSV export and list-management workflows remain available.
- Centralized list management, backup/restore, theme color, and logo selection under More.
- Added a subtle centered “VOUCHER MAKER” watermark behind invoice content; it is part of the invoice DOM and included in JPG export.
- Updated Android system-bar and WebView background colors to match the orange interface.
- Preserved offline storage, native JPG export, CSV, monthly summaries, dealer-to-customer auto generation, and existing customer/dealer data logic.

## Version 1.0.9 — လချုပ်စာရင်း၊ Orange Invoice Border နှင့် Shared Customer List

### မြန်မာလို

1. **လချုပ်စာရင်း (Monthly Summary)** ခလုတ်အသစ် ထည့်ထားသည်။ လရွေးချယ်ပြီး ထိုလအတွင်း မှတ်တမ်းသိမ်းပြီးသော Customer Sales နှင့် Dealer Purchases များကို သီးခြားတွက်ချက်ပြသည်။
2. လချုပ် Overview တွင် **ဒိုင်ဆီမှ ဝယ်ယူမှုစုစုပေါင်း၊ Customer သို့ ရောင်းချမှုစုစုပေါင်း၊ အရောင်းအဝယ်ကွာခြားချက်** နှင့် Voucher အရေအတွက်ကို ပြသည်။
3. **ဒိုင်အလိုက် ဝယ်ယူမှု** နှင့် **Customer အလိုက် ရောင်းချမှု** ကို စုစည်းပြပြီး အုပ်စုတစ်ခုချင်းစီကို ဖွင့်ကာ Invoice နံပါတ်၊ ရက်စွဲနှင့် စုစုပေါင်းပမာဏကို ကြည့်နိုင်သည်။
4. လချုပ်ကို CSV ဖိုင်အဖြစ် ထုတ်နိုင်သည်။ CSV ထဲတွင် လချုပ် Summary နှင့် Invoice တစ်စောင်ချင်းစီ၏ အချက်အလက်များ ပါဝင်သည်။
5. **သတိပြုရန်:** အရောင်းအဝယ်ကွာခြားချက် = Customer Sales − Dealer Purchases ဖြစ်သည်။ အသားတင်အမြတ် မဟုတ်ပါ။ လုပ်အားခ၊ ပို့ဆောင်ခ၊ အခြားအသုံးစရိတ်နှင့် လက်ကျန်ကုန်ပစ္စည်းတန်ဖိုးများ မပါဝင်ပါ။ JPG ထုတ်ပြီး History ထဲသိမ်းထားသော Voucher များကိုသာ လချုပ်တွင် တွက်ချက်သည်။
6. Invoice စာရွက်တစ်ခုလုံးကို **Modern Orange Full Border** ဖြင့် ပြင်ထားသည်။ Border သည် `#E87524` အရောင်၊ 2px အထူနှင့် Rounded Corner ဖြစ်ပြီး JPG Export တွင်လည်း ပါဝင်စေရန် သတ်မှတ်ထားသည်။
7. **Customer စာရင်းကို Mode နှစ်ခုလုံးတွင် Shared List တစ်ခုတည်း** အသုံးပြုသည်။ Customer Voucher ထဲရှိ Name / Phone သို့မဟုတ် Dealer List ထဲရှိ Customer ကော်လံကို ဖြည့်ပြီး ထိုနေရာမှ ထွက်သည့်အခါ Shared Customer List ထဲ အလိုအလျောက်သိမ်းသည်။
8. နာမည်တူ Customer ကို ထပ်မပွားစေဘဲ ရှိပြီးသားအမည်ကို ပြန်အသုံးပြုသည်။ ဖုန်းနံပါတ်အသစ် ဖြည့်ထားပါက Update လုပ်ပြီး ဖုန်းကွက်လပ်ဖြစ်ပါက ရှိပြီးသားဖုန်းနံပါတ်ကို မဖျက်ပါ။
9. ယခင် Version များတွင် သီးခြားသိမ်းထားခဲ့သော Dealer-side Customer List `vcd` ရှိပါက Shared List `vc` ထဲသို့ တစ်ကြိမ်တည်း ပေါင်းရွှေ့ရန် Migration ထည့်ထားသည်။

### English

- Added a month-filtered Monthly Summary for saved customer sales and dealer purchase invoices.
- Shows purchase total, sales total, sales-minus-purchases difference, and invoice counts.
- Groups purchases by dealer and sales by customer. Expand a group to view invoice number, date and total.
- Exports the monthly summary and invoice-level rows to CSV.
- The difference is **not net profit**; operating expenses and inventory valuation are not included. Only invoices saved to history after successful export are counted.
- Added a 2px rounded full invoice border in Modern Orange (`#E87524`), included in the voucher layout used for JPG export.
- Customer names are shared across Customer Voucher and Dealer List modes. Leaving the customer name/phone field or Dealer List Customer cell saves the entry to the shared list.
- Duplicate names are matched without creating another entry; a supplied phone number updates the existing entry while a blank phone preserves the stored number.
- Migrates any legacy dealer-side customer list into the shared customer list.

## Version 1.0.8 — Dealer Draft Preservation

### မြန်မာလို

1. ဒိုင်စာရင်း Mode မှ Customer Voucher Mode သို့ ကိုယ်တိုင်ပြောင်းလျှင် Customer Voucher ကို အလွတ်အတန်း ၃ တန်းဖြင့် စတင်နိုင်သည်။
2. အရင်ဖြည့်ထားသော Dealer rows များကို မပျောက်စေဘဲ ယာယီ Dealer Draft အဖြစ် ထိန်းထားသည်။
3. Customer Voucher မှ Dealer List သို့ ပြန်ပြောင်းလျှင် ယခင် Dealer Draft ကို ပြန်ဖော်ပြသည်။
4. Auto Generate နှင့် Voucher Form Snapshot ပြန်ယူသည့်အခါ ယာယီအတန်းများကို မပျောက်စေရန် Mode Switching ကို သီးခြားကိုင်တွယ်ထားသည်။

### English

- Manual switch from Dealer List to Customer Voucher starts a clean customer voucher with the required blank rows.
- The previous dealer rows are retained as an in-memory dealer draft and restored when switching back to Dealer List.
- Auto Generate and voucher snapshot/restore flows preserve their temporary rows while changing modes.

## Version 1.0.7 — ဝယ်သူဘောက်ချာ Auto Generate / Latest Changes

### မြန်မာလို

1. ဒိုင်စာရင်း Mode တွင် **ဝယ်သူစာရင်း Auto Generate** ခလုတ်အသစ် ထည့်ထားသည်။
2. Customer အမည်ရေးပြီး နောက်တန်းများ၌ Customer ကွက်လပ်ထားပါက နောက်ဆုံးရေးထားသော အမည်ကို ဆက်ခံသတ်မှတ်သည်။ ပထမဆုံးပစ္စည်းအတန်းတွင် Customer အမည်မရှိပါက သတိပေးပြီး မခွဲထုတ်ပါ။
3. Customer တစ်ယောက်ချင်းစီ၏ Product နှင့် Qty များကို Preview တွင် အုပ်စုခွဲပြသည်။
4. Customer တစ်ယောက်တည်းအတွက် ပစ္စည်းအမည်တူအတန်းများကို မပေါင်းဘဲထားမလား၊ Qty ပေါင်းမလား ကိုယ်တိုင်ရွေးနိုင်သည်။ Default သည် မပေါင်းဘဲထားခြင်းဖြစ်သည်။
5. Customer ရောင်းစျေးကို Product ရောင်းစျေးစာရင်းမှ အကြံပြုနိုင်သော်လည်း တစ်ယောက်ချင်းစီ စစ်ဆေးအတည်ပြုပြီးမှ ထုတ်မည်။
6. ရောင်းစျေးမရှိခြင်း၊ Qty မမှန်ခြင်း သို့မဟုတ် အတည်ပြုချက်မရှိခြင်းရှိပါက သက်ဆိုင်ရာဘောက်ချာကို မထုတ်ပါ။
7. အတည်ပြုထားသော Customer တစ်ယောက်ကို Invoice တစ်စောင်နှင့် JPG တစ်ပုံစီ ထုတ်မည်။ မပြီးသေးသော Batch ကို ပြန်ဖွင့်၍ ဆက်လုပ်နိုင်သည်။
8. အောင်မြင်ပြီးသော Customer ကို ထပ်မထုတ်ပါ။ Customer အမည်နှင့် ဖုန်းကို Customer စာရင်းတွင် မရှိပါက ထည့်သိမ်းမည်။

### English

- Added offline customer voucher batch generation in Dealer mode.
- Blank customer cells inherit the latest explicit customer name above.
- Duplicate product lines can be merged or kept separate per customer.
- Customer selling prices require explicit per-customer approval.
- One invoice and one JPG are generated per approved customer.
- Batch progress is persisted locally so incomplete batches can be resumed.

## Version 1.0.6 — အသစ်ပြင်ဆင်ချက်များ / Latest Changes

### မြန်မာလို

1. **ဝယ်သူ ဘောက်ချာ** ကို ရွေးလိုက်သည့်အခါ အနည်းဆုံး ပစ္စည်းအတန်း ၃ တန်း အလိုအလျောက် ထည့်ပေးသည်။
2. **ဒိုင်စာရင်း** ကို ရွေးလိုက်သည့်အခါ အနည်းဆုံး ပစ္စည်းအတန်း ၁၀ တန်း အလိုအလျောက် ထည့်ပေးသည်။
3. ဒိုင်စာရင်း၏ **Customer ကော်လံ** ကို 96px မှ 132px သို့ ချဲ့ထားသည်။ Customer အမည်ရှည်များ ပိုဆံ့စေရန် ဖြစ်သည်။
4. Mode ပြောင်းသည့်အခါ ရှိပြီးသားအတန်းများနှင့် ဖြည့်ထားသောအချက်အလက်များကို မဖျက်ပါ။ လိုအပ်သော အနည်းဆုံးအရေအတွက်အထိသာ အလွတ်အတန်း ထပ်ထည့်ပေးသည်။
5. **အသစ်ပြန်စ** လုပ်သည့်အခါလည်း လက်ရှိ Mode အလိုက် အနည်းဆုံးအတန်းများကို ပြန်ထည့်ပေးသည်။

### English

1. Customer Voucher mode automatically ensures at least 3 item rows.
2. Dealer List mode automatically ensures at least 10 item rows.
3. The Dealer List Customer column is widened from 96px to 132px to fit longer names better.
4. Switching modes does not delete existing rows or entered data; it only adds blank rows when needed.
5. Starting a new voucher restores the minimum row count for the currently selected mode.

---

# အပိုင်း (၁) — မြန်မာလို အသုံးပြုနည်း

## 1. App ကို Install လုပ်နည်း

GitHub Private Repository မှ APK ရယူရန် -

1. Repository ထဲက **Actions** ကို ဖွင့်ပါ။
2. အောင်မြင်ပြီးသော **Build Voucher Maker Android APK** run တစ်ခုကို ရွေးပါ။
3. စာမျက်နှာအောက်ပိုင်းရှိ **Artifacts** ကိုရှာပါ။
4. \`VoucherMaker-Android-APK\` ကို Download လုပ်ပါ။
5. Download ရလာသော ZIP ဖိုင်ကို Extract လုပ်ပါ။
6. အထဲက \`app-debug.apk\` ကို နှိပ်ပြီး Android ဖုန်းမှာ Install လုပ်ပါ။
7. Android က ခွင့်ပြုချက်တောင်းလျှင် ယခုအသုံးပြုနေသော Browser သို့မဟုတ် File Manager မှ App Install လုပ်ခွင့်ပေးပါ။

APK ကို GitHub Actions မှ 14 ရက်ကြာ သိမ်းထားသည်။ ရက်ကျော်သွားပါက Artifact အဟောင်းကို Download မရတော့နိုင်ပါ။

## 2. ပင်မမျက်နှာပြင်ရှိ ခလုတ်များ

| ခလုတ် | အသုံးပြုပုံ |
|---|---|
| **ဝယ်သူ ဘောက်ချာ** | ပစ္စည်းရောင်းချသည့်အခါ ဝယ်သူအတွက် ဘောက်ချာပြုလုပ်ရန် |
| **ဒိုင်စာရင်း** | ဒိုင်/ကုန်ပေးသူနှင့် သက်ဆိုင်သော စာရင်းပြုလုပ်ရန် |
| **+ အတန်းထည့်** | ဘောက်ချာထဲတွင် ပစ္စည်းတစ်ကြောင်း ထပ်ထည့်ရန် |
| **JPG ထုတ်မယ်** | လက်ရှိဘောက်ချာကို JPG ပုံဖိုင်အဖြစ် သိမ်းရန် |
| **အသစ်ပြန်စ** | လက်ရှိဖြည့်ထားသော ဘောက်ချာကို ရှင်းပြီး အသစ်စရန် |
| **စာရင်းစီမံ** | Customer၊ Product၊ Dealer စာရင်းများ ထည့်/ပြင်ရန်၊ Backup / Restore လုပ်ရန် |
| **မှတ်တမ်း** | ထုတ်ပြီးသော Invoice မှတ်တမ်းများ ကြည့်ရန်၊ လက်ရှိ Mode ၏ CSV ထုတ်ရန် |
| **လချုပ်စာရင်း** | လအလိုက် ဝယ်ယူမှု၊ ရောင်းချမှု၊ ကွာခြားချက်နှင့် ဒိုင်/Customer အသေးစိတ်စာရင်း ကြည့်ရန်၊ CSV ထုတ်ရန် |
| **အရောင်ပြောင်း** | App Interface အရောင် ရွေးချယ်ရန် |
| **Logo ရွေးမယ်** | ကိုယ့်လုပ်ငန်း Logo ပုံ ထည့်ရန် |

## 3. ဘောက်ချာအသစ် ပြုလုပ်နည်း

1. အပေါ်ဘက်ရှိ **ဝယ်သူ ဘောက်ချာ** ကို ရွေးပါ။
2. ဘောက်ချာထဲက လုပ်ငန်းအမည်၊ လိပ်စာ/ဖော်ပြချက်၊ ဖုန်းနံပါတ်နှင့် ငွေလက်ခံအကောင့်အချက်အလက်များကို နှိပ်ပြီး ပြင်နိုင်သည်။
3. **Name** နေရာတွင် ဝယ်သူအမည် ရိုက်ထည့်ပါ။ Customer စာရင်းထဲတွင် ရှိပြီးသားဆိုလျှင် အကြံပြုစာရင်းမှ ရွေးနိုင်သည်။
4. Date ကို ကိုယ်တိုင်ပြင်နိုင်သလို ပြက္ခဒိန်ခလုတ်ကို နှိပ်ပြီးလည်း ရွေးနိုင်သည်။
5. ဖုန်းနံပါတ်ကို ဖြည့်ပါ။ Customer စာရင်းထဲက အမည်ရွေးလျှင် သိမ်းထားသော ဖုန်းနံပါတ်ရှိပါက အလိုအလျောက် ဖြည့်ပေးသည်။
6. ပစ္စည်းအတန်းထဲတွင် အောက်ပါအချက်အလက်များ ဖြည့်ပါ။

| ကော်လံ | ဖြည့်ရမည့်အချက် |
|---|---|
| **Customer** | ဒိုင်စာရင်း Mode တွင် သုံးသော အမျိုးအစား/Customer အမည် |
| **Description** | ပစ္စည်းအမည် သို့မဟုတ် ဖော်ပြချက် |
| **Qty** | အရေအတွက်၊ အလေးချိန် သို့မဟုတ် ပမာဏ |
| **Price** | တစ်ယူနစ်စျေးနှုန်း |
| **Amount** | Qty × Price ကို အလိုအလျောက်တွက်ပေးသည် |

ဝယ်သူဘောက်ချာ Mode တွင် Customer ကော်လံကို မပြပါ။ ဒိုင်စာရင်း Mode တွင် Customer ကော်လံကို ပြထားသည်။

### ပစ္စည်းအတန်းများ ထည့်ခြင်း / ဖျက်ခြင်း

- **+ အတန်းထည့်** ကို နှိပ်လျှင် အတန်းအသစ်တစ်ကြောင်း ထည့်ပေးသည်။
- မလိုသောအတန်း၏ ညာဘက်ရှိ **×** ကို နှိပ်လျှင် ထိုအတန်းကို ဖျက်နိုင်သည်။
- လိုအပ်သလောက် အတန်းများ ထည့်နိုင်သည်။
- Qty နှင့် Price ပြောင်းလဲသည့်အခါ Amount နှင့် စုစုပေါင်းကို အလိုအလျောက် ပြန်တွက်ပေးသည်။
- Qty နေရာတွင် \`40+50\` သို့မဟုတ် \`30x2\` ကဲ့သို့ ရိုးရိုးတွက်ချက်မှုများလည်း ထည့်နိုင်သည်။

### စုစုပေါင်းနှင့် ကျန်ငွေ

- **စုစုပေါင်း** — ပစ္စည်းအားလုံး၏ Amount များ ပေါင်းလဒ်။
- **ယခင်ကျန်ငွေ** — ယခင်က ကျန်ရှိနေသော ငွေကို ဖြည့်ရန်။
- **NSTမှ ပေးရန်ကျန်ငွေ** — NST ဘက်မှ ပေးရန်ကျန်သည့် ငွေကို ဖြည့်ရန်။
- **ပေးရန်ကျန်ငွေ** — App က အလိုအလျောက်တွက်ပေးသည်။

တွက်ချက်ပုံမှာ -

\`ပေးရန်ကျန်ငွေ = စုစုပေါင်း + ယခင်ကျန်ငွေ − NST မှ ပေးရန်ကျန်ငွေ\`

## 4. Customer / Product / Dealer စာရင်းများ ထည့်နည်း

1. **စာရင်းစီမံ** ကို နှိပ်ပါ။
2. လက်ရှိရွေးထားသော Mode ပေါ်မူတည်ပြီး စာရင်းထည့်ရန်နေရာများ ပြောင်းလဲမည်။
3. စာရင်းတစ်ခုစီကို တစ်ကြောင်းစီ ရေးပါ။
4. အချက်အလက်ထည့်ပြီး **သိမ်းမယ်** ကို နှိပ်ပါ။

### ဝယ်သူ ဘောက်ချာ Mode မှာ

- **Customer စာရင်း:** ဝယ်သူအမည်၊ ဖုန်းနံပါတ်
- **ပစ္စည်းစာရင်း:** ပစ္စည်းအမည်၊ ရောင်းစျေး

ဥပမာ -

\`\`\`text
ဦးမောင်မောင်, 09123456789
ဒေါ်အေးအေး, 09987654321
\`\`\`

ပစ္စည်းစာရင်း ဥပမာ -

\`\`\`text
ဆန်းကစ်သီး, 7000
ထောပတ်သီး, 3000
\`\`\`

### ဒိုင်စာရင်း Mode မှာ

- **Customer စာရင်း:** ဝယ်သူဘောက်ချာ Mode နဲ့ မျှဝေသုံးသည်။
- **ဒိုင်စာရင်း:** ဒိုင်အမည်၊ ဖုန်းနံပါတ်
- **ပစ္စည်းစာရင်း:** ဒိုင်ဆီမှ ယူစျေး/ဝယ်စျေး

ဒိုင်စာရင်း ဥပမာ -

\`\`\`text
ဒိုင်မောင်မောင်, 09123456789
ဒိုင်အေးအေး, 09987654321
\`\`\`

ဒိုင်ဘက် ပစ္စည်းစျေး ဥပမာ -

\`\`\`text
ဆန်းကစ်သီး, 6500
ထောပတ်သီး, 2800
\`\`\`

**သတိပြုရန်:** Customer စာရင်းကို ဝယ်သူဘောက်ချာနှင့် ဒိုင်စာရင်း Mode နှစ်ခုလုံးမှာ မျှဝေသုံးသည်။ Customer Voucher ထဲရှိ Name / Phone ကွက်လပ်မှ ထွက်သည့်အခါ သို့မဟုတ် Dealer List ထဲရှိ Customer ကော်လံမှ ထွက်သည့်အခါ အမည်နှင့် ရရှိနိုင်သော ဖုန်းနံပါတ်ကို Shared List ထဲ အလိုအလျောက်သိမ်းသည်။ နာမည်တူပါက ထပ်မပွားပါ။ ဝယ်သူဘောက်ချာ၏ Product ရောင်းစျေးနှင့် ဒိုင်စာရင်း၏ Product ယူစျေးကို သီးခြားသိမ်းထားသည်။

စာရင်းသိမ်းပြီးနောက် ဘောက်ချာထဲရှိ Name သို့မဟုတ် Description နေရာတွင် စာရိုက်ပါက ကိုက်ညီသည့် စာရင်းများကို အကြံပြုပေးမည်။ အကြံပြုချက်ကို နှိပ်၍ ရွေးနိုင်သည်။

## 5. JPG ဘောက်ချာပုံ ထုတ်နည်း

1. ဘောက်ချာအချက်အလက်များ ပြည့်စုံအောင် ဖြည့်ပါ။
2. မလိုအပ်သော အတန်းများကို ဖျက်ပါ သို့မဟုတ် အချက်အလက်မဖြည့်ထားပါနှင့်။
3. **JPG ထုတ်မယ်** ကို တစ်ကြိမ်နှိပ်ပါ။
4. ထုတ်ယူနေစဉ် ခဏစောင့်ပါ။ လုပ်ဆောင်နေချိန်တွင် ထပ်မနှိပ်ပါနှင့်။
5. အောင်မြင်လျှင် သိမ်းပြီးကြောင်း Message ပေါ်လာမည်။

JPG ကို Android 10 နှင့်အထက်တွင် -

\`Downloads/Voucher Maker/\`

ထဲသို့ သိမ်းပေးသည်။ Android အဟောင်းများတွင် App သီးသန့် Download Folder ထဲသို့ သိမ်းနိုင်သည်။

### JPG ထုတ်ရာတွင် သိထားရန်

- လက်ရှိ Android Native JPG Export သည် `WebView.capturePicture()` ဖြင့် ပုံဖမ်းပြီး Voucher ၏ တိုင်းတာထားသော အမြင့်အတိုင်း JPG ကို ဖြတ်တောက်သိမ်းဆည်းရန် ကြိုးစားသည်။
- အရင် Version များတွင် တွေ့ခဲ့သော Canvas \`toBlob()\` CORS ပြဿနာကို Android Native Export လမ်းကြောင်းတွင် မသုံးတော့ပါ။
- GitHub Actions Build အောင်မြင်ခြင်းသည် ဖုန်းတိုင်းတွင် JPG အပြည့်ထွက်ကြောင်း အတည်ပြုခြင်း မဟုတ်ပါ။ ဖုန်း၏ Android System WebView နှင့် စက်စွမ်းဆောင်ရည်ပေါ်မူတည်၍ စမ်းသပ်ရန် လိုအပ်သည်။
- အထူးသဖြင့် ပစ္စည်း 1 မျိုး၊ 3 မျိုး၊ 5 မျိုး၊ 10 မျိုးနှင့် 20 မျိုးဖြင့် စမ်းသပ်ပါ။ JPG ထဲတွင် အပေါ်ပိုင်း၊ အောက်ပိုင်းနှင့် စုစုပေါင်းအပိုင်း အပြည့်ပါမပါ စစ်ဆေးပါ။
- မပြည့်စုံသောပုံကို အောင်မြင်သည်ဟု မယူဆပါနှင့်။ Error ပေါ်လာလျှင် Error စာသားနှင့် Screenshot ကို သိမ်းထားပါ။

## 6. Invoice မှတ်တမ်း ကြည့်နည်း

1. **မှတ်တမ်း** ကို နှိပ်ပါ။
2. လက်ရှိ Mode နှင့် သက်ဆိုင်သော Invoice မှတ်တမ်းကို ပြမည်။
3. ဘောက်ချာ JPG ထုတ်ယူမှု အောင်မြင်ပြီးမှ သက်ဆိုင်ရာ Invoice ကို မှတ်တမ်းထဲ ထည့်သည်။
4. မှတ်တမ်းထဲမှ CSV ဖိုင်ထုတ်ရန် **CSV သိမ်းမယ်** ကို နှိပ်ပါ။
5. မှတ်တမ်းတစ်ခုကို ဖျက်လိုပါက ထိုအတန်းရှိ **×** ကို နှိပ်ပြီး အတည်ပြုပါ။

ဖျက်လိုက်သော Invoice နံပါတ်ကို App က အလိုအလျောက် ပြန်မသုံးပါ။

## 7. Interface အရောင်ပြောင်းနည်း

1. **အရောင်ပြောင်း** ကို နှိပ်ပါ။
2. အရောင်အဝိုင်း ၈ မျိုးထဲမှ ကြိုက်နှစ်သက်ရာကို ရွေးပါ။
3. ကိုယ်ပိုင်အရောင် သတ်မှတ်လိုပါက **ကိုယ်တိုင်အရောင်ရွေးမယ်** ကို နှိပ်ပါ။
4. ရွေးထားသောအရောင်ကို App က အလိုအလျောက် သိမ်းထားသည်။
5. နောက်တစ်ကြိမ် App ဖွင့်သည့်အခါလည်း နောက်ဆုံးရွေးထားသောအရောင်ကို အသုံးပြုမည်။

## 8. Logo ထည့်နည်း

1. **Logo ရွေးမယ်** ကို နှိပ်ပါ။
2. ဖုန်းထဲမှ Logo ပုံကို ရွေးပါ။
3. Logo ကို ဘောက်ချာပေါ်တွင် ပြမည်။
4. App ထဲတွင် Logo ကို သိမ်းထားပြီး နောက်တစ်ကြိမ် အသုံးပြုနိုင်သည်။

Logo ပုံကို ရွေးပြီးနောက် ဘောက်ချာပေါ်တွင် ပုံအပြည့်ပေါ်မပေါ် စစ်ဆေးပါ။

## 9. Backup သိမ်းနည်း

စာရင်းများ မပျောက်စေရန် အချိန်မှန် Backup ယူထားပါ။

1. **စာရင်းစီမံ** ကို နှိပ်ပါ။
2. **Backup သိမ်းမယ်** ကို နှိပ်ပါ။
3. JSON ဖိုင်ကို ဖုန်းထဲသိမ်းပါ။
4. ဖိုင်ကို သီးခြားနေရာတစ်ခု၊ ဥပမာ Google Drive သို့မဟုတ် အခြားဖုန်းတစ်လုံးတွင် မိတ္တူထားရန် အကြံပြုသည်။

Backup ထဲတွင် အောက်ပါအချက်အလက်များ ပါဝင်သည် -

- Customer စာရင်း
- Product ရောင်းစျေးနှင့် ယူစျေးစာရင်း
- Dealer စာရင်း
- ဝယ်သူဘောက်ချာနှင့် ဒိုင်စာရင်း Invoice မှတ်တမ်း
- Invoice နံပါတ်ဆိုင်ရာ အချက်အလက်
- Logo
- Interface အရောင်

## 10. Backup ပြန်ထည့်နည်း

1. **စာရင်းစီမံ** ကို နှိပ်ပါ။
2. **Backup ပြန်ထည့်** ကို နှိပ်ပါ။
3. ယခင်သိမ်းထားသော \`.json\` Backup ဖိုင်ကို ရွေးပါ။
4. App က အတည်ပြုရန် မေးလာလျှင် အချက်အလက်ကို စစ်ဆေးပြီးမှ ဆက်လုပ်ပါ။

**Restore လုပ်သည့်အခါ သတိပြုရန်:**

- Backup ထဲတွင် ပါသော Customer / Product / Dealer စာရင်း၊ Logo နှင့် Theme Color တို့သည် Backup မှ အချက်အလက်များဖြင့် အစားထိုးမည်။
- ရှိပြီးသား Invoice History ကို Backup History နှင့် ပေါင်းထည့်မည်။ တူညီသော Invoice နံပါတ်ရှိလျှင် ထပ်မထည့်ပါ။
- Restore မလုပ်မီ လက်ရှိစာရင်းကို Backup အသစ်တစ်ခု ထပ်သိမ်းထားခြင်းက ပိုလုံခြုံသည်။

## 11. အသစ်ပြန်စ ခလုတ်ကို သုံးနည်း

**အသစ်ပြန်စ** ကို နှိပ်ပါက အတည်ပြုချက် မေးမည်။ အတည်ပြုလျှင် လက်ရှိဘောက်ချာအတွင်းရှိ အတန်းများ၊ Name၊ Phone၊ ယခင်ကျန်ငွေ၊ NST မှ ပေးရန်ကျန်ငွေတို့ကို ရှင်းပြီး ဘောက်ချာအသစ် စတင်မည်။

ဤခလုတ်သည် သိမ်းထားသော Customer / Product / Dealer စာရင်းများနှင့် Invoice History ကို ဖျက်ရန် မဟုတ်ပါ။

## 12. Data သိမ်းဆည်းမှုနှင့် Offline အသုံးပြုမှု

- Customer၊ Product၊ Dealer၊ Invoice History၊ Logo နှင့် Theme အချက်အလက်များကို ဖုန်းထဲရှိ App Storage တွင် သိမ်းထားသည်။
- App ကို ပုံမှန်သုံးရန် အင်တာနက် မလိုအပ်ပါ။
- App ကို Uninstall လုပ်ခြင်း သို့မဟုတ် Android Settings ထဲမှ App Data ရှင်းခြင်းကြောင့် Local Data ပျောက်နိုင်သည်။
- ဖုန်းအသစ်သို့ ပြောင်းသုံးမည်ဆိုပါက ဖုန်းဟောင်းတွင် JSON Backup ယူပြီး ဖုန်းအသစ်တွင် Restore လုပ်ပါ။
- App ထဲတွင် အလိုအလျောက် Cloud Sync မပါဝင်ပါ။ Backup ဖိုင်ကို ကိုယ်တိုင် သိမ်းဆည်းရန် လိုအပ်သည်။

## 13. အဖြစ်များသော ပြဿနာများ

| ပြဿနာ | စစ်ဆေးရန် / ဖြေရှင်းရန် |
|---|---|
| APK Install မရ | APK Download ပြည့်စုံမပြည့်စုံ စစ်ပါ။ Android Settings တွင် Browser/File Manager မှ Install လုပ်ခွင့်ကို စစ်ပါ။ |
| Update လုပ်ရာတွင် Signature Conflict | JSON Backup ယူပါ။ App အဟောင်းကို Uninstall လုပ်ပြီး APK အသစ် Install လုပ်ပါ။ ထို့နောက် Backup Restore လုပ်ပါ။ |
| JPG မထွက် | Error စာသားကို မှတ်ထားပါ။ Storage နေရာလွတ်ရှိမရှိ စစ်ပါ။ App နှင့် Android System WebView ကို Update ရနိုင်ပါက Update လုပ်ပြီး ပြန်စမ်းပါ။ |
| JPG အပေါ်ပိုင်း/အောက်ပိုင်း မပြည့် | App Version၊ ပစ္စည်းအရေအတွက်နှင့် Export Error ကို Screenshot ရိုက်ထားပါ။ |
| Backup ဖိုင် မဖွင့်နိုင် | Voucher Maker မှ ထုတ်ထားသော \`.json\` ဖိုင်မှန်မမှန် စစ်ပါ။ |
| စာရင်းများ ပျောက် | App Data မရှင်းမီ Backup ယူထားခြင်း ရှိမရှိ စစ်ပါ။ Backup ရှိမှ Restore လုပ်နိုင်မည်။ |

ပြဿနာတစ်ခုခု မဖြေရှင်းနိုင်ပါက App Version၊ ဖုန်း Model၊ Android Version နှင့် Error Screenshot ကို တွဲပို့ပါ။

---

## 14. ဒိုင်စာရင်းမှ ဝယ်သူဘောက်ချာများ အလိုအလျောက်ထုတ်နည်း (Version 1.0.7)

ဒီလုပ်ဆောင်ချက်သည် Internet မလိုသော Offline Smart Agent ဖြစ်သည်။

### အဆင့် ၁ — ဒိုင်စာရင်း ရေးပါ

1. **ဒိုင်စာရင်း** Mode ကို ရွေးပါ။
2. Customer ကော်လံတွင် Customer အမည်ကို ပထမဆုံးအတန်းတွင် ရေးပါ။
3. အဲဒီ Customer ၏ နောက်အတန်းများတွင် Customer အမည်ကို ထပ်မရေးလည်းရသည်။ App သည် နောက်ဆုံးရေးထားသော Customer အမည်ကို အောက်အတန်းများသို့ ဆက်ခံသတ်မှတ်မည်။
4. Customer အသစ်တစ်ယောက် စတင်သည့်အခါ အမည်အသစ်ရေးပါ။ အဲဒီအမည်ကို နောက်အတန်းများက ဆက်ခံမည်။
5. ပစ္စည်းအမည်၊ Qty နှင့် ဒိုင်စျေးကို ဖြည့်ပါ။

ဥပမာ -

Customer: ဦးမောင် | ပစ္စည်း: ဆန်းကစ်သီး | Qty: 30
Customer: (ကွက်လပ်) | ပစ္စည်း: ယာကွန်ဥ | Qty: 30
Customer: (ကွက်လပ်) | ပစ္စည်း: ထောပတ်သီး | Qty: 10
Customer: ဒေါ်အေး | ပစ္စည်း: ဆန်းကစ်သီး | Qty: 20

ပထမသုံးကြောင်းကို ဦးမောင်၏စာရင်းအဖြစ်၊ နောက်တစ်ကြောင်းကို ဒေါ်အေး၏စာရင်းအဖြစ် ခွဲပေးမည်။ ပထမဆုံးပစ္စည်းအတန်းတွင် Customer အမည်မရှိပါက ဘယ်သူ့စာရင်းလဲ မသိနိုင်သောကြောင့် အမှားပြမည်။

### အဆင့် ၂ — Auto Generate Preview ဖွင့်ပါ

1. **ဝယ်သူစာရင်း Auto Generate** ကို နှိပ်ပါ။
2. App က Customer အလိုက် အုပ်စုခွဲပြီး ပစ္စည်းအတန်းများကို ပြမည်။
3. Customer အမည်၊ ဖုန်းနံပါတ်၊ ပစ္စည်းနှင့် Qty များကို စစ်ပါ။

### အဆင့် ၃ — တူညီပစ္စည်းများကို ပေါင်း/မပေါင်း ရွေးပါ

Customer တစ်ယောက်တည်းအတွက် ပစ္စည်းအမည်တူ အတန်းများရှိလျှင် အုပ်စုတစ်ခုချင်းစီအလိုက် ရွေးနိုင်သည်။

- **မပေါင်းဘဲ အတန်းခွဲထားမယ်** — ဒိုင်စာရင်းထဲက မူရင်းအတန်းများကို သီးခြားထားမည်။ Default ဖြစ်သည်။
- **Qty ပေါင်းပြီး တစ်ကြောင်းတည်းထားမယ်** — ပစ္စည်းအမည်နှင့် Qty ယူနစ်တူသော အတန်းများကို ပေါင်းမည်။
- Qty ယူနစ်မတူခြင်း သို့မဟုတ် Qty မမှန်ခြင်းရှိပါက ပေါင်းခွင့်မပေးပါ။

### အဆင့် ၄ — ရောင်းစျေး အတည်ပြုပါ

- Customer Product ရောင်းစျေးစာရင်းထဲတွင် ရှိသောစျေးကို အကြံပြုတန်ဖိုးအဖြစ် ပြမည်။
- မရှိပါက ရောင်းစျေးကွက်လပ်ဖြစ်မည်။ ကိုယ်တိုင်ဖြည့်ပါ။
- ဒိုင်ဝယ်စျေးကို Customer ရောင်းစျေးအဖြစ် အလိုအလျောက် မကူးပါ။
- Customer တစ်ယောက်ချင်းစီ၏ စျေးနှုန်းအားလုံးကို စစ်ပြီး အတည်ပြု Checkbox ကို နှိပ်ပါ။
- စျေးပြင်လိုက်ပါက အတည်ပြုချက်ကို ပြန်ဖြုတ်မည်။ ပြန်စစ်ပြီးမှ ထပ်အတည်ပြုပါ။

### အဆင့် ၅ — ဘောက်ချာအားလုံး ထုတ်ပါ

1. Customer အားလုံး၏ အချက်အလက်နှင့် ရောင်းစျေးကို စစ်ဆေးအတည်ပြုပါ။
2. **အတည်ပြုပြီး ဘောက်ချာအားလုံးထုတ်မယ်** ကို နှိပ်ပါ။
3. အတည်ပြုချက် မေးလာလျှင် ဆက်လုပ်ပါ။
4. Customer တစ်ယောက်ချင်းစီအတွက် Invoice အသစ်နှင့် JPG တစ်ပုံစီ ထုတ်မည်။
5. Batch လုပ်ဆောင်နေစဉ် App ကို မပိတ်ပါနှင့်။
6. မပြီးမီ App ပိတ်သွားပါက ပြန်ဖွင့်ပြီး ဒိုင်စာရင်း Mode → Auto Generate ကို နှိပ်ကာ မပြီးသေးသော Batch ကို ပြန်ဆက်နိုင်သည်။ အောင်မြင်ပြီးသား Customer များကို ကျော်သွားမည်။

# အပိုင်း (၂) — Developer / GitHub Actions အသုံးပြုနည်း

## Repository

Private Repository: \`c0ff33py/VoucherMarker-Android\`

## GitHub Actions မှ APK Build လုပ်နည်း

1. Repository ထဲသို့ Source Code Push လုပ်ပါ။
2. GitHub ရှိ **Actions** Tab ကို ဖွင့်ပါ။
3. **Build Voucher Maker Android APK** Workflow ကို ရွေးပါ။
4. \`main\` Branch သို့ Push လုပ်လျှင် အလိုအလျောက် Build လုပ်မည်။ သို့မဟုတ် **Run workflow** ကို အသုံးပြုနိုင်သည်။
5. Build အောင်မြင်လျှင် \`VoucherMaker-Android-APK\` Artifact ကို Download လုပ်ပါ။
6. ZIP ကို Extract လုပ်ပြီး \`app-debug.apk\` ကို ရယူပါ။

### Build Environment

| Component | Version |
|---|---|
| GitHub Runner | Ubuntu |
| Java | 17 |
| Android SDK | API 35 |
| Android Build Tools | 35.0.0 |
| Android Gradle Plugin | 8.7.3 |
| Gradle | 8.9 |
| Minimum Android | API 26 (Android 8.0) |
| Application ID | \`com.rainsunkist.vouchermaker\` |
| Version Name | `1.1.2` |
| Version Code | `13` |

## Project Structure

\`\`\`text
.
├── .github/
│   └── workflows/
│       └── android.yml
├── app/
│   ├── build.gradle
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── assets/
│       │   ├── index.html
│       │   └── assets/
│       │       └── html-to-image-lite.js
│       ├── java/com/rainsunkist/vouchermaker/
│       │   └── MainActivity.java
│       └── res/
├── assets/
├── VoucherMaker-Offline.html
├── build.gradle
├── settings.gradle
└── README.md
\`\`\`

## Source of Truth

Android App တွင် အသုံးပြုသော HTML သည် \`app/src/main/assets/index.html\` ဖြစ်သည်။ Root ရှိ \`VoucherMaker-Offline.html\` နှင့် တူညီစေရန် GitHub Actions က စစ်ဆေးပေးသည်။ HTML ပြင်ဆင်သည့်အခါ နှစ်ဖိုင်ကို တူညီအောင် Update လုပ်ပါ။

JPG Native Export ကို \`app/src/main/java/com/rainsunkist/vouchermaker/MainActivity.java\` နှင့် HTML ထဲရှိ Android Bridge function များက ချိတ်ဆက်ထားသည်။ Export logic ပြင်ဆင်လျှင် Java နှင့် HTML နှစ်ဖက်စလုံးကို စမ်းသပ်ပါ။

---

### Auto-generate customer vouchers from a dealer list (v1.0.7)

1. Switch to **Dealer List** mode and enter customer names, products, quantities and dealer costs.
2. A blank Customer cell inherits the latest explicit Customer name above it. Enter a new name to start the next customer's block.
3. Press **Auto Generate Customer Vouchers** to group rows by customer.
4. For duplicate product names, choose **keep separate** or **merge quantities** per customer/product group. The default is keep separate.
5. Review each customer's phone number and selling price. A selling-price suggestion can come from the customer product price list; dealer cost is never copied as the customer selling price.
6. Explicitly approve each customer's prices using that customer's approval checkbox.
7. Generate all customer vouchers. Each approved customer receives one invoice and one JPG.
8. Batch progress is saved locally. Completed customers are skipped when resuming an unfinished batch.

# Part (3) — English Guide

## Overview

Voucher Maker is an offline Android app for customer vouchers and dealer records. It includes customer, product and dealer lists, invoice history, monthly summaries, a modern orange full invoice border, JPG export, CSV export, JSON backup/restore, logo selection and customizable interface colors.

## Main actions

- **Customer Voucher:** Create a sales voucher for a customer.
- **Dealer List:** Create records for dealer/supplier transactions.
- **+ Add Row:** Add a product row.
- **Export JPG:** Save the current voucher as a JPEG image.
- **Start New:** Clear the current voucher fields and rows. Saved lists and history remain.
- **Manage Lists:** Add or edit customers, products and dealers; backup or restore data.
- **History:** View saved invoice records and export the current mode's history as CSV.
- **Monthly Summary:** Review monthly purchases, sales, difference, dealer/customer breakdowns and export CSV.
- **Change Color:** Select one of eight presets or choose a custom color.
- **Choose Logo:** Select a logo image from the device.

## Voucher workflow

1. Select Customer Voucher or Dealer List mode.
2. Enter the customer/dealer name, date and phone number.
3. Add rows and fill in Description, Qty and Price.
4. Amount and totals are calculated automatically.
5. Fill in previous balance or NST payable amount when applicable.
6. Press **Export JPG** once and wait for the success message.
7. On Android 10 and later, JPG files are saved to \`Downloads/Voucher Maker/\`.

## Manage lists

In Customer Voucher mode, manage customer names/phone numbers and products/selling prices. In Dealer List mode, manage dealer names/phone numbers and products/purchase prices. Customer names are shared by both modes. Leaving the customer name/phone field or the Dealer List Customer cell saves the name to the shared list; duplicate names are reused and a supplied phone number updates the existing entry. Selling-price and purchase-price product lists are separate.

Use one item per line. For people, use \`Name, Phone\`. For products, use \`Product Name, Price\`.

## Monthly Summary

- Select a month to review saved customer sales and dealer purchase invoices for that month.
- The overview shows purchase total, sales total, sales-minus-purchases difference and invoice counts.
- Expand dealer and customer groups to view invoice numbers, dates and totals.
- Export the selected month's summary and invoice rows as CSV.
- The difference is not net profit because operating expenses and inventory valuation are not included. Only invoices present in saved history are counted.

## Backup and restore

Use **Manage Lists → Backup** to export a JSON file. It includes lists, invoice history, invoice counters, logo and theme color. Use **Restore** to load a previous JSON backup. Lists are replaced by backup values; invoice histories are merged without duplicate invoice numbers.

## Data and privacy

App data is stored locally on the Android device. There is no automatic cloud synchronization. Back up regularly, especially before uninstalling, clearing app data or moving to another phone.

## Version 1.1.5 — Watermark center position fix

- Keeps `#paper` positioned as the containing block during native JPG capture so centered text and logo watermarks remain centered on the voucher.
- Preserves the diagonal watermark transform while the voucher is rendered for export.

## Version 1.1.4 — JPG export horizontal inset fix

- Removes the 16px app content padding during native voucher capture so the measured voucher starts at the same horizontal origin as the captured WebView Picture.
- Prevents the crop rectangle from extending beyond the right edge of the captured viewport when the voucher width already fills the viewport.

## Version 1.1.3 — JPG export hidden-view fix

- Fixes JPG export measuring the voucher while its parent Voucher tab is hidden (width was reported as 0).
- Temporarily reveals the Voucher view for measurement and capture, then restores the previous tab state.
- Removes the overly broad capture CSS rule that hid the entire app shell instead of only non-voucher content.

## JPG export testing

Version 1.0.9 uses Android's native `WebView.capturePicture()` path and crops the captured Picture to the measured voucher height. A successful GitHub Actions build does not prove that every Android device/WebView produces a complete image. Test short and long vouchers on the target device, including both modes, Myanmar text, a logo and different themes.

