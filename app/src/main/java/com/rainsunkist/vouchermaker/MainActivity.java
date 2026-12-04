package com.rainsunkist.vouchermaker;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Picture;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.MediaStore;
import android.util.Base64;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import androidx.webkit.WebViewAssetLoader;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.json.JSONObject;

public class MainActivity extends Activity {
    private static final int FILE_CHOOSER_REQUEST = 4107;
    private static final int MAX_EXPORT_SIDE_PX = 10000;
    private static final long MAX_EXPORT_PIXELS = 20_000_000L;

    private WebView webView;
    private ValueCallback<Uri[]> fileChooserCallback;
    private WebViewAssetLoader assetLoader;
    private volatile boolean captureInProgress = false;
    private final ExecutorService exportExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private Runnable exportTimeoutRunnable;
        private volatile int exportGeneration = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(Color.rgb(232, 117, 36));
        getWindow().setNavigationBarColor(Color.WHITE);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);

        // Must be enabled before the first WebView is created; needed for whole-document draw.
        WebView.enableSlowWholeDocumentDraw();
        webView = new WebView(this);
        webView.setBackgroundColor(Color.rgb(245, 246, 244));
        webView.setOverScrollMode(View.OVER_SCROLL_NEVER);
        setContentView(webView);

        assetLoader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
                .build();

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(true);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setSupportMultipleWindows(false);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setTextZoom(100);
        settings.setLoadsImagesAutomatically(true);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            settings.setSafeBrowsingEnabled(true);
        }

        webView.addJavascriptInterface(new AndroidBridge(), "AndroidBridge");
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                return assetLoader.shouldInterceptRequest(request.getUrl());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                return !"https".equalsIgnoreCase(uri.getScheme())
                        || !"appassets.androidplatform.net".equalsIgnoreCase(uri.getHost());
            }
        });
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
                if (fileChooserCallback != null) fileChooserCallback.onReceiveValue(null);
                fileChooserCallback = callback;
                Intent intent = params.createIntent();
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                try {
                    startActivityForResult(intent, FILE_CHOOSER_REQUEST);
                } catch (Exception e) {
                    fileChooserCallback = null;
                    callback.onReceiveValue(null);
                    Toast.makeText(MainActivity.this, "ဖိုင်ရွေးချယ်မှု မရနိုင်ပါ", Toast.LENGTH_LONG).show();
                }
                return true;
            }
        });

        webView.loadUrl("https://appassets.androidplatform.net/assets/index.html");
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == FILE_CHOOSER_REQUEST && fileChooserCallback != null) {
            Uri[] results = null;
            if (resultCode == RESULT_OK && data != null && data.getData() != null) {
                results = new Uri[]{data.getData()};
            }
            fileChooserCallback.onReceiveValue(results);
            fileChooserCallback = null;
        }
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        if (fileChooserCallback != null) {
            fileChooserCallback.onReceiveValue(null);
            fileChooserCallback = null;
        }
        if (exportTimeoutRunnable != null) mainHandler.removeCallbacks(exportTimeoutRunnable);
        captureInProgress = false;
        exportGeneration++;
        exportExecutor.shutdown();
        if (webView != null) {
            webView.removeJavascriptInterface("AndroidBridge");
            webView.stopLoading();
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }

    private class AndroidBridge {
        @JavascriptInterface
        public void setThemeColor(String colorValue) {
            try {
                int color = Color.parseColor(colorValue);
                runOnUiThread(() -> getWindow().setStatusBarColor(color));
            } catch (Exception ignored) { }
        }

        // The web page sends the complete voucher's CSS dimensions. The app prints
        // that exact rectangle to a one-page PDF and rasterizes the PDF to JPEG.
        // This avoids WebView viewport screenshots, scrolling and Canvas.toBlob().
        @JavascriptInterface
        public void captureVoucher(String filename, double cssWidth, double cssHeight,
                                     double cssLeft, double cssTop) {
            runOnUiThread(() -> beginFullPageJpgExport(
                    filename, cssWidth, cssHeight, cssLeft, cssTop));
        }

        @JavascriptInterface
        public void saveDataUrl(String filename, String mimeType, String dataUrl) {
            try {
                if (dataUrl == null || !dataUrl.contains(",")) throw new IllegalArgumentException("Invalid file data");
                String safeName = safeFilename(filename);
                String mime = (mimeType == null || mimeType.trim().isEmpty())
                        ? "application/octet-stream" : mimeType;
                byte[] bytes = Base64.decode(dataUrl.substring(dataUrl.indexOf(',') + 1), Base64.DEFAULT);
                saveBytesToDownloads(safeName, mime, bytes);
                showToast("သိမ်းပြီးပါပြီ — Downloads/Voucher Maker/" + safeName);
            } catch (Exception e) {
                showToast("ဖိုင်သိမ်းမရပါ: " + readableError(e));
            }
        }
    }

    private void beginFullPageJpgExport(String filename, double cssWidth, double cssHeight,
                                        double cssLeft, double cssTop) {
        if (captureInProgress) {
            notifyVoucherCapture(false, "JPG Export လုပ်နေဆဲဖြစ်ပါတယ်။ ခဏစောင့်ပေးပါ");
            return;
        }
        if (webView == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) {
            notifyVoucherCapture(false, "ဒီ Android Version မှာ Native JPG Export မရနိုင်ပါ");
            return;
        }
        if (!Double.isFinite(cssWidth) || !Double.isFinite(cssHeight)
                || !Double.isFinite(cssLeft) || !Double.isFinite(cssTop)
                || cssWidth < 100 || cssHeight < 100 || cssWidth > 3000
                || cssHeight > 20000 || cssLeft < -3000 || cssTop < -3000
                || cssLeft > 3000 || cssTop > 20000) {
            notifyVoucherCapture(false, "Voucher အရွယ်အစား/နေရာ မမှန်ပါ: " +
                    cssWidth + " × " + cssHeight + " @ " + cssLeft + "," + cssTop);
            return;
        }

        captureInProgress = true;
        final int generation = ++exportGeneration;
        setExportBusy(true);

        if (exportTimeoutRunnable != null) mainHandler.removeCallbacks(exportTimeoutRunnable);
        exportTimeoutRunnable = () -> {
            if (isCaptureCurrent(generation)) {
                notifyVoucherCapture(false, "JPG Export အချိန်ကျော်သွားပါသည်။ စာမျက်နှာအရှည်/အတန်းအရေအတွက်ကို စစ်ပြီး ထပ်စမ်းပါ");
                finishCaptureState();
            }
        };
        mainHandler.postDelayed(exportTimeoutRunnable, 60_000L);

        final String outputName = ensureJpgFilename(filename);
        webView.post(() -> {
            if (!isCaptureCurrent(generation) || webView == null) return;
            try {
                webView.scrollTo(0, 0);
                webView.postVisualStateCallback(SystemClock.uptimeMillis(),
                        new WebView.VisualStateCallback() {
                            @Override
                            public void onComplete(long requestId) {
                                captureWholeDocumentPicture(
                                        generation, outputName, cssWidth, cssHeight, cssLeft, cssTop);
                            }
                        });
            } catch (Exception e) {
                String message = "Voucher Render မအောင်မြင်ပါ: " + readableError(e);
                showToast(message);
                notifyVoucherCapture(false, message);
                finishCaptureState();
            }
        });
    }

    private boolean isCaptureCurrent(int generation) {
        return captureInProgress && exportGeneration == generation;
    }

    @SuppressWarnings("deprecation")
    private void captureWholeDocumentPicture(int generation, String filename,
                                             double expectedCssWidth, double expectedCssHeight,
                                             double expectedCssLeft, double expectedCssTop) {
        if (!isCaptureCurrent(generation) || webView == null) return;

        final Picture picture;
        try {
            // Unlike WebView.draw(Canvas), capturePicture() is documented to snapshot
            // the entire displayed HTML document, not only the current viewport.
            picture = webView.capturePicture();
        } catch (Exception e) {
            String message = "Full-page Picture မဖမ်းနိုင်ပါ: " + readableError(e);
            showToast(message);
            notifyVoucherCapture(false, message);
            finishCaptureState();
            return;
        }

        if (picture == null || picture.getWidth() <= 0 || picture.getHeight() <= 0) {
            String message = "Full-page Picture အရွယ်အစား မရပါ";
            showToast(message);
            notifyVoucherCapture(false, message);
            finishCaptureState();
            return;
        }

        final int sourceWidth = picture.getWidth();
        final int sourceHeight = picture.getHeight();

        // capturePicture() snapshots the whole WebView document. Convert the
        // measured voucher rectangle (CSS pixels) into Picture pixels and crop
        // BOTH dimensions and origin. Never use the full Picture width as the
        // voucher width: it may include viewport/document space.
        final double sourceScale = (double) sourceWidth / expectedCssWidth;
        final int cropLeft = (int) Math.round(expectedCssLeft * sourceScale);
        final int cropTop = (int) Math.round(expectedCssTop * sourceScale);
        final int cropWidth = (int) Math.ceil(expectedCssWidth * sourceScale);
        final int cropHeight = (int) Math.ceil(expectedCssHeight * sourceScale);

        if (!Double.isFinite(sourceScale) || sourceScale <= 0 ||
                cropLeft < 0 || cropTop < 0 || cropWidth < 100 || cropHeight < 100 ||
                cropLeft + cropWidth > sourceWidth || cropTop + cropHeight > sourceHeight) {
            String message = "Voucher အမြင့်ကို Capture ထဲမှာ မတွေ့ပါ။ Capture " +
                    sourceWidth + "×" + sourceHeight + " / Voucher " +
                    Math.round(expectedCssWidth) + "×" + Math.round(expectedCssHeight) +
                    " / Crop " + cropLeft + "," + cropTop + " " + cropWidth + "×" + cropHeight +
                    "px ဖြစ်နေပါတယ်။ မပြည့်စုံတဲ့ JPG ကို မသိမ်းထားပါ";
            showToast(message);
            notifyVoucherCapture(false, message);
            finishCaptureState();
            return;
        }

        try {
            exportExecutor.execute(() -> renderPictureAndSaveJpg(
                    generation, picture, cropLeft, cropTop, cropWidth, cropHeight, filename));
        } catch (Exception e) {
            String message = "JPG worker မစနိုင်ပါ: " + readableError(e);
            showToast(message);
            notifyVoucherCapture(false, message);
            finishCaptureState();
        }
    }

    private void renderPictureAndSaveJpg(int generation, Picture picture,
                                         int cropLeft, int cropTop, int cropWidth,
                                         int cropHeight, String filename) {
        Bitmap output = null;
        try {
            if (!isCaptureCurrent(generation)) return;

            double scaleBySide = (double) MAX_EXPORT_SIDE_PX / Math.max(cropWidth, cropHeight);
            double scaleByPixels = Math.sqrt((double) MAX_EXPORT_PIXELS /
                    ((double) cropWidth * (double) cropHeight));
            double outputScale = Math.min(3.0, Math.min(scaleBySide, scaleByPixels));
            if (outputScale <= 0 || !Double.isFinite(outputScale)) {
                throw new IllegalStateException("JPG အရွယ်အစား တွက်ချက်မရပါ");
            }

            int outputWidth = Math.max(1, (int) Math.round(cropWidth * outputScale));
            int outputHeight = Math.max(1, (int) Math.round(cropHeight * outputScale));
            output = Bitmap.createBitmap(outputWidth, outputHeight, Bitmap.Config.RGB_565);
            Canvas canvas = new Canvas(output);
            canvas.drawColor(Color.WHITE);
            canvas.scale((float) outputScale, (float) outputScale);
            canvas.translate(-cropLeft, -cropTop);
            // Crop the exact measured voucher rectangle, excluding viewport margins
            // and unused document area while retaining every voucher row.
            picture.draw(canvas);

            if (!isCaptureCurrent(generation)) return;
            saveBitmapToDownloads(filename, output);
            if (isCaptureCurrent(generation)) {
                showToast("Voucher JPG အပြည့်အစုံ သိမ်းပြီးပါပြီ — Downloads/Voucher Maker/" + filename);
                notifyVoucherCapture(true, "JPG အပြည့်အစုံ သိမ်းပြီးပါပြီ — " + filename);
            }
        } catch (OutOfMemoryError error) {
            if (isCaptureCurrent(generation)) {
                notifyVoucherCapture(false, "Voucher ပုံအရွယ်အစား ကြီးလွန်းလို့ Memory မလုံလောက်ပါ။ အတန်းအရေအတွက် လျှော့ပြီး ထပ်စမ်းပါ");
            }
        } catch (Exception e) {
            if (isCaptureCurrent(generation)) {
                String message = "JPG မထုတ်နိုင်ပါ: " + readableError(e);
                showToast(message);
                notifyVoucherCapture(false, message);
            }
        } finally {
            if (output != null && !output.isRecycled()) output.recycle();
            finishCaptureState();
        }
    }

    private void saveBitmapToDownloads(String filename, Bitmap bitmap) throws Exception {
        String safeName = ensureJpgFilename(filename);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContentValues values = new ContentValues();
            values.put(MediaStore.MediaColumns.DISPLAY_NAME, safeName);
            values.put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg");
            values.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Voucher Maker");
            values.put(MediaStore.MediaColumns.IS_PENDING, 1);
            Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
            if (uri == null) throw new IllegalStateException("Downloads ဖိုင် မဖန်တီးနိုင်ပါ");
            try {
                try (OutputStream stream = getContentResolver().openOutputStream(uri, "w")) {
                    if (stream == null) throw new IllegalStateException("Downloads ဖိုင် ဖွင့်မရပါ");
                    if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 92, stream)) {
                        throw new IllegalStateException("JPG encode မအောင်မြင်ပါ");
                    }
                    stream.flush();
                }
                ContentValues complete = new ContentValues();
                complete.put(MediaStore.MediaColumns.IS_PENDING, 0);
                getContentResolver().update(uri, complete, null, null);
            } catch (Exception e) {
                getContentResolver().delete(uri, null, null);
                throw e;
            }
        } else {
            File folder = new File(getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "Voucher Maker");
            if (!folder.exists() && !folder.mkdirs()) throw new IllegalStateException("Download folder မဖန်တီးနိုင်ပါ");
            File file = new File(folder, safeName);
            try (FileOutputStream stream = new FileOutputStream(file)) {
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 92, stream)) throw new IllegalStateException("JPG encode မအောင်မြင်ပါ");
                stream.flush();
            }
        }
    }

    private void saveBytesToDownloads(String filename, String mimeType, byte[] bytes) throws Exception {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContentValues values = new ContentValues();
            values.put(MediaStore.MediaColumns.DISPLAY_NAME, filename);
            values.put(MediaStore.MediaColumns.MIME_TYPE, mimeType);
            values.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Voucher Maker");
            values.put(MediaStore.MediaColumns.IS_PENDING, 1);
            Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
            if (uri == null) throw new IllegalStateException("Download ဖိုင် မဖန်တီးနိုင်ပါ");
            try {
                try (OutputStream output = getContentResolver().openOutputStream(uri, "w")) {
                    if (output == null) throw new IllegalStateException("Download ဖိုင် ဖွင့်မရပါ");
                    output.write(bytes);
                    output.flush();
                }
                ContentValues complete = new ContentValues();
                complete.put(MediaStore.MediaColumns.IS_PENDING, 0);
                getContentResolver().update(uri, complete, null, null);
            } catch (Exception e) {
                getContentResolver().delete(uri, null, null);
                throw e;
            }
        } else {
            File folder = new File(getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "Voucher Maker");
            if (!folder.exists() && !folder.mkdirs()) throw new IllegalStateException("Download folder မဖန်တီးနိုင်ပါ");
            File file = new File(folder, filename);
            try (FileOutputStream output = new FileOutputStream(file)) {
                output.write(bytes);
                output.flush();
            }
        }
    }

    private String ensureJpgFilename(String filename) {
        String name = safeFilename(filename);
        if (name.toLowerCase(Locale.ROOT).endsWith(".jpg")) return name;
        int dot = name.lastIndexOf('.');
        if (dot > 0) name = name.substring(0, dot);
        return name + ".jpg";
    }

    private String safeFilename(String filename) {
        String name = filename == null ? "voucher" : filename.trim();
        name = name.replaceAll("[\\\\/:*?\"<>|]", "_");
        if (name.isEmpty()) name = "voucher";
        return name;
    }

    private String readableError(Exception e) {
        String message = e.getLocalizedMessage();
        return message == null || message.trim().isEmpty() ? e.getClass().getSimpleName() : message;
    }

    private void notifyVoucherCapture(boolean success, String message) {
        if (webView == null) return;
        String script = "if(window.__nativeVoucherCaptureResult){window.__nativeVoucherCaptureResult(" +
                (success ? "true" : "false") + "," + JSONObject.quote(message == null ? "" : message) + ");}";
        runOnUiThread(() -> { if (webView != null) webView.evaluateJavascript(script, null); });
    }

    private void setExportBusy(boolean busy) {
        if (webView == null) return;
        String script = "document.body.classList.toggle('native-export-busy'," + busy + ");";
        webView.evaluateJavascript(script, null);
    }

    private void finishCaptureState() {
        runOnUiThread(() -> {
            captureInProgress = false;
            exportGeneration++; // invalidate late callbacks and worker completions
            if (exportTimeoutRunnable != null) {
                mainHandler.removeCallbacks(exportTimeoutRunnable);
                exportTimeoutRunnable = null;
            }
            setExportBusy(false);
        });
    }

    private void showToast(String message) {
        runOnUiThread(() -> Toast.makeText(MainActivity.this, message, Toast.LENGTH_LONG).show());
    }
}
