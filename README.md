# Voucher Maker – Android (Offline)

ဒီ project က ပေးထားတဲ့ `voucher_jpg(1).html` ကို အခြေခံပြီး Android WebView app အဖြစ် ပြောင်းထားတာပါ။ Myanmar စာလုံးတွေကို Android ရဲ့ system Myanmar font fallback နဲ့ ပြသပါတယ်။ App ကို Android မှာ install လုပ်ပြီးနောက် invoice, customer/product list, dealer mode, history, backup/restore, logo ရွေးခြင်းနဲ့ JPG export ကို အင်တာနက်မလိုဘဲ အသုံးပြုနိုင်အောင် ပြင်ထားပါတယ်။

## အသစ်ထည့်ထားတဲ့ Feature

- `အရောင်ပြောင်း` ကိုနှိပ်ပြီး အရောင် preset ၈ မျိုးထဲက ရွေးနိုင်ပါတယ်။
- Color picker နဲ့ ကိုယ်ပိုင်အရောင် (custom color) ကို ရွေးနိုင်ပါတယ်။
- ရွေးထားတဲ့အရောင်ကို app ထဲမှာ အလိုအလျောက်မှတ်ထားပါတယ်။
- Backup ထဲမှာ theme color setting ပါဝင်ပြီး Restore လုပ်တဲ့အခါ ပြန်အသုံးပြုနိုင်ပါတယ်။
- Android status bar အရောင်လည်း ရွေးထားတဲ့ accent color နဲ့ လိုက်ပြောင်းပါတယ်။

## Android app မှာ ဖိုင်သိမ်းတဲ့နေရာ

JPG, CSV နဲ့ JSON backup ဖိုင်တွေကို Android 10 နှင့်အထက်မှာ `Downloads/Voucher Maker/` ထဲသိမ်းပါတယ်။ Android 8/9 မှာ app-specific Download folder ကို သုံးပါတယ်။ Logo နဲ့ Backup restore ဖိုင်ရွေးတဲ့အခါ Android file picker ပွင့်လာပါမယ်။

## Android Studio မှာ APK ထုတ်နည်း

1. Android Studio ကိုဖွင့်ပြီး ဒီ project folder (`VoucherMakerAndroid`) ကို **Open** လုပ်ပါ။
2. Android SDK Platform 35 နဲ့ Android Build Tools ကို install လုပ်ထားပါ။
3. Gradle Sync ပြီးအောင်လုပ်ပါ။ Project ထဲမှာ `gradlew` launcher ပါပါတယ်။ ပထမဆုံး build အတွက် Android Gradle Plugin/Gradle dependencies ကို download လုပ်ဖို့ internet လိုနိုင်ပါတယ်။
4. **Build → Build Bundle(s) / APK(s) → Build APK(s)** ကိုရွေးပါ။
5. APK ကို `app/build/outputs/apk/debug/app-debug.apk` မှာရပါမယ်။

> Runtime app ထဲမှာ `INTERNET` permission မထည့်ထားပါ။ HTML, JPG renderer script တို့ကို project ထဲမှာပဲ ထည့်ထားတဲ့အတွက် app ကို install ပြီးနောက် offline သုံးနိုင်ပါတယ်။

## Data သိမ်းဆည်းမှု

App data ကို Android WebView local storage ထဲမှာ သိမ်းပါတယ်။ App ကို uninstall လုပ်လိုက်ရင် local data ပျက်နိုင်တာကြောင့် `စာရင်းစီမံ → Backup သိမ်းမယ်` ကို ပုံမှန်လုပ်ထားပါ။ ဖုန်းအသစ်/အခြား device သို့ ပြောင်းတဲ့အခါ Backup JSON ကို Restore လုပ်နိုင်ပါတယ်။

## Standalone HTML

`VoucherMaker-Offline.html` နဲ့ အတူတူ folder ထဲမှာ `assets/html-to-image-lite.js` ကိုထားပြီး desktop browser မှာလည်း ဖွင့်နိုင်ပါတယ်။ ဒီ HTML ကို တစ်ဖိုင်တည်းရွှေ့လိုက်ရင် `assets` folder မပါလို့ JPG export မလုပ်နိုင်ပါ။

## Build status / limitation

ဒီ package ကို Android Studio project အဖြစ် ပြင်ဆင်ထားပါတယ်။ ဒီ build environment မှာ Android SDK, Gradle နဲ့ Android emulator မရှိတဲ့အတွက် APK ကို ဒီနေရာမှာ compile လုပ်ပြီး device ပေါ် runtime test လုပ်ထားတာ မဟုတ်ပါ။ APK ထုတ်ရန် Android Studio/Android SDK လိုအပ်ပါတယ်။ JPG rendering ကို offline SVG `foreignObject` renderer နဲ့ ပြောင်းထားပြီး မတူညီတဲ့ Android WebView version တွေမှာ final output ကို တစ်ကြိမ်စမ်းသပ်ကြည့်ဖို့ အကြံပြုပါတယ်။

---

## GitHub Actions မှ APK အလိုအလျောက် Build လုပ်ရန်

ဒီ ZIP ကို extract လုပ်ပြီး **အထဲက ဖိုင်/ဖိုလ်ဒါအားလုံးကို GitHub repository ရဲ့ root ထဲ တင်ပါ**။ `.github` ဆိုတဲ့ hidden folder ကိုလည်း မဖြစ်မနေ တင်ပေးပါ။ Project ကို `VoucherMakerAndroid/` ဆိုတဲ့ ထပ်ဆင့် folder တစ်ခုအောက်မှာ မထားပါနှင့်။

### Git command နဲ့ တင်ရန် (အကြံပြု)

```bash
# ZIP ကို extract လုပ်ပြီး အဲဒီ project folder ထဲဝင်ပါ
cd VoucherMakerAndroid-GitHub-Actions

git init
git add .
git commit -m "Add Voucher Maker Android app and GitHub Actions"
git branch -M main
git remote add origin https://github.com/USERNAME/REPOSITORY.git
git push -u origin main
```

ရှိပြီးသား repository ကို သုံးမယ်ဆိုရင် repository ကို clone လုပ်ပြီး ZIP ထဲက project အကြောင်းအရာတွေကို clone လုပ်ထားတဲ့ folder ထဲ copy ကူးကာ `git add`, `git commit`, `git push` လုပ်ပါ။ `git remote add` မလုပ်ပါနှင့်။

### APK ရယူရန်

1. GitHub repository ရဲ့ **Actions** tab ကိုဖွင့်ပါ။
2. `Build Voucher Maker Android APK` workflow က push ပြီးနောက် အလိုအလျောက် run ပါမယ်။ လိုအပ်ရင် **Run workflow** နဲ့ ကိုယ်တိုင်လည်း run နိုင်ပါတယ်။
3. Build အောင်မြင်တဲ့ workflow run ကိုဖွင့်ပါ။
4. အောက်ဘက် **Artifacts** မှာ `VoucherMaker-Android-APK` ကို download လုပ်ပါ။
5. ZIP ထဲမှာ `app-debug.apk` နဲ့ `app-debug.apk.sha256` ပါမယ်။

Workflow က Java 17၊ Android SDK Platform 35 / Build Tools 35.0.0 နဲ့ Gradle 8.9 ကို သုံးပါတယ်။ ပထမဆုံး run မှာ Android SDK နဲ့ Gradle/Android Gradle Plugin dependencies တွေ download လုပ်ဖို့ runner မှာ Internet လိုပါတယ်။ App ကို install လုပ်ပြီး အသုံးပြုတဲ့အချိန်မှာတော့ bundled HTML နဲ့ renderer သုံးတာကြောင့် Internet မလိုအောင် ပြင်ထားပါတယ်။

> ဒီ workflow က **debug APK** ကို build ပေးတာဖြစ်ပါတယ်။ ကိုယ်ပိုင် release key နဲ့ လက်မှတ်ထိုးထားတဲ့ production APK မဟုတ်သေးပါ။ APK build ကို ဒီ environment မှာ မ run နိုင်ခဲ့တဲ့အတွက် ပထမဆုံး GitHub Actions run ရဲ့ result ကို အတည်ပြုပြီး Android ဖုန်းပေါ်မှာ JPG export, backup/restore နဲ့ file saving ကို စမ်းသပ်ပါ။


## JPG export compatibility update

The Android WebView now serves the bundled app through `WebViewAssetLoader` at
`https://appassets.androidplatform.net/` instead of `file:///android_asset/`.
This gives the HTML renderer a stable local HTTPS origin and avoids the opaque
`file://` origin that can interfere with SVG/Canvas export. The image renderer
also sets `crossorigin="anonymous"` before assigning an image source.

After updating, build a new APK with GitHub Actions. Export a backup from the
old app before installing the new build.


## JPG export fix (v1.0.1)

Android APK builds now export the voucher using a native Android WebView-to-Bitmap capture and save the JPEG through Android MediaStore. Android no longer calls HTML Canvas `toBlob()` for voucher export, so the previous `Tainted canvases may not be exported` failure path is bypassed. The standalone browser HTML continues to use its browser-side renderer.

After pulling this update, build a new APK with GitHub Actions. Back up existing voucher data before uninstalling an older debug APK if Android reports a signature conflict.
