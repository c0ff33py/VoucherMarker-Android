package com.rainsunkist.vouchermaker;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Base64;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import androidx.webkit.WebViewAssetLoader;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.Locale;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private static final int FILE_CHOOSER_REQUEST = 4107;
    private WebView webView;
    private ValueCallback<Uri[]> fileChooserCallback;
    private WebViewAssetLoader assetLoader;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(Color.rgb(139, 26, 26));
        getWindow().setNavigationBarColor(Color.WHITE);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);

        webView = new WebView(this);
        webView.setBackgroundColor(Color.rgb(238, 238, 238));
        setContentView(webView);

        // Serve bundled HTML from a secure HTTPS-like origin instead of file://.
        // This avoids opaque file origins interfering with SVG/Canvas export in WebView.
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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            settings.setSafeBrowsingEnabled(true);
        }
        // Bundled assets are served through WebViewAssetLoader; file URL access is disabled.

        webView.addJavascriptInterface(new AndroidBridge(), "AndroidBridge");
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                return assetLoader.shouldInterceptRequest(request.getUrl());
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
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (webView != null) webView.saveState(outState);
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        if (fileChooserCallback != null) {
            fileChooserCallback.onReceiveValue(null);
            fileChooserCallback = null;
        }
        if (webView != null) {
            webView.removeJavascriptInterface("AndroidBridge");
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
            } catch (Exception ignored) {
                // Ignore invalid color strings from the page.
            }
        }

        @JavascriptInterface
        public void captureVoucher(String filename, double left, double top,
                                  double width, double height, double viewportWidth) {
            runOnUiThread(() -> captureVoucherBitmap(filename, left, top, width, height, viewportWidth));
        }

        @JavascriptInterface
        public void saveDataUrl(String filename, String mimeType, String dataUrl) {
            try {
                if (dataUrl == null || !dataUrl.contains(",")) {
                    throw new IllegalArgumentException("Invalid file data");
                }
                String safeName = safeFilename(filename);
                String mime = (mimeType == null || mimeType.trim().isEmpty())
                        ? "application/octet-stream" : mimeType;
                byte[] bytes = Base64.decode(dataUrl.substring(dataUrl.indexOf(',') + 1), Base64.DEFAULT);
                Uri savedUri = null;

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ContentValues values = new ContentValues();
                    values.put(MediaStore.MediaColumns.DISPLAY_NAME, safeName);
                    values.put(MediaStore.MediaColumns.MIME_TYPE, mime);
                    values.put(MediaStore.MediaColumns.RELATIVE_PATH,
                            Environment.DIRECTORY_DOWNLOADS + "/Voucher Maker");
                    values.put(MediaStore.MediaColumns.IS_PENDING, 1);
                    savedUri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                    if (savedUri == null) throw new IllegalStateException("Cannot create download file");
                    try (OutputStream output = getContentResolver().openOutputStream(savedUri)) {
                        if (output == null) throw new IllegalStateException("Cannot open download file");
                        output.write(bytes);
                        output.flush();
                    }
                    ContentValues completed = new ContentValues();
                    completed.put(MediaStore.MediaColumns.IS_PENDING, 0);
                    getContentResolver().update(savedUri, completed, null, null);
                } else {
                    File folder = new File(getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "Voucher Maker");
                    if (!folder.exists() && !folder.mkdirs()) throw new IllegalStateException("Cannot create folder");
                    File file = new File(folder, safeName);
                    try (FileOutputStream output = new FileOutputStream(file)) {
                        output.write(bytes);
                        output.flush();
                    }
                }
                final String message = "သိမ်းပြီးပါပြီ — Downloads/Voucher Maker/" + safeName;
                runOnUiThread(() -> Toast.makeText(MainActivity.this, message, Toast.LENGTH_LONG).show());
            } catch (Exception e) {
                final String message = "ဖိုင်သိမ်းမရပါ: " + e.getMessage();
                runOnUiThread(() -> Toast.makeText(MainActivity.this, message, Toast.LENGTH_LONG).show());
            }
        }
    }

    private void captureVoucherBitmap(String filename, double cssLeft, double cssTop,
                                      double cssWidth, double cssHeight, double viewportWidth) {
        Bitmap full = null;
        Bitmap voucher = null;
        try {
            if (webView == null || webView.getWidth() <= 0 || webView.getHeight() <= 0 || viewportWidth <= 0) {
                throw new IllegalStateException("WebView အရွယ်အစား မရနိုင်ပါ");
            }

            // The JS viewport width is in CSS pixels; WebView view dimensions are physical pixels.
            float pxPerCss = webView.getWidth() / (float) viewportWidth;
            full = Bitmap.createBitmap(webView.getWidth(), webView.getHeight(), Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(full);
            canvas.drawColor(Color.WHITE);
            webView.draw(canvas);

            int left = Math.max(0, Math.min(full.getWidth() - 1, Math.round((float) cssLeft * pxPerCss)));
            int top = Math.max(0, Math.min(full.getHeight() - 1, Math.round((float) cssTop * pxPerCss)));
            int right = Math.max(left + 1, Math.min(full.getWidth(), Math.round((float) (cssLeft + cssWidth) * pxPerCss)));
            int bottom = Math.max(top + 1, Math.min(full.getHeight(), Math.round((float) (cssTop + cssHeight) * pxPerCss)));
            voucher = Bitmap.createBitmap(full, left, top, right - left, bottom - top);

            saveBitmapToDownloads(filename, voucher);
            final String savedName = safeFilename(filename);
            Toast.makeText(MainActivity.this,
                    "JPG သိမ်းပြီးပါပြီ — Downloads/Voucher Maker/" + savedName,
                    Toast.LENGTH_LONG).show();
            notifyVoucherCapture(true, "JPG သိမ်းပြီးပါပြီ — " + savedName);
        } catch (Exception e) {
            String message = e.getMessage() == null ? "JPG သိမ်းမရပါ" : e.getMessage();
            Toast.makeText(MainActivity.this, "JPG မထုတ်နိုင်ပါ: " + message, Toast.LENGTH_LONG).show();
            notifyVoucherCapture(false, message);
        } finally {
            if (voucher != null && voucher != full && !voucher.isRecycled()) voucher.recycle();
            if (full != null && !full.isRecycled()) full.recycle();
        }
    }

    private void saveBitmapToDownloads(String filename, Bitmap bitmap) throws Exception {
        String safeName = safeFilename(filename);
        if (!safeName.toLowerCase(Locale.ROOT).endsWith(".jpg")) {
            safeName = safeName.replaceAll("\\.[^.]+$", "") + ".jpg";
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContentValues values = new ContentValues();
            values.put(MediaStore.MediaColumns.DISPLAY_NAME, safeName);
            values.put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg");
            values.put(MediaStore.MediaColumns.RELATIVE_PATH,
                    Environment.DIRECTORY_DOWNLOADS + "/Voucher Maker");
            values.put(MediaStore.MediaColumns.IS_PENDING, 1);
            Uri savedUri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
            if (savedUri == null) throw new IllegalStateException("Downloads ဖိုင် မဖန်တီးနိုင်ပါ");
            try (OutputStream output = getContentResolver().openOutputStream(savedUri)) {
                if (output == null) throw new IllegalStateException("Downloads ဖိုင် ဖွင့်မရပါ");
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 92, output)) {
                    throw new IllegalStateException("JPG ဖိုင် encode မလုပ်နိုင်ပါ");
                }
                output.flush();
            }
            ContentValues completed = new ContentValues();
            completed.put(MediaStore.MediaColumns.IS_PENDING, 0);
            getContentResolver().update(savedUri, completed, null, null);
        } else {
            File folder = new File(getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "Voucher Maker");
            if (!folder.exists() && !folder.mkdirs()) throw new IllegalStateException("Download folder မဖန်တီးနိုင်ပါ");
            File file = new File(folder, safeName);
            try (FileOutputStream output = new FileOutputStream(file)) {
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 92, output)) {
                    throw new IllegalStateException("JPG ဖိုင် encode မလုပ်နိုင်ပါ");
                }
                output.flush();
            }
        }
    }

    private void notifyVoucherCapture(boolean success, String message) {
        if (webView == null) return;
        String script = "if(window.__nativeVoucherCaptureResult){window.__nativeVoucherCaptureResult(" +
                (success ? "true" : "false") + "," + JSONObject.quote(message == null ? "" : message) + ");}";
        webView.evaluateJavascript(script, null);
    }

    private String safeFilename(String filename) {
        String name = filename == null ? "voucher-file" : filename.trim();
        name = name.replaceAll("[\\\\/:*?\"<>|]", "_");
        if (name.isEmpty()) name = "voucher-file";
        return name.toLowerCase(Locale.ROOT).endsWith(".jpg") || name.toLowerCase(Locale.ROOT).endsWith(".json")
                || name.toLowerCase(Locale.ROOT).endsWith(".csv") ? name : name + ".dat";
    }
}
