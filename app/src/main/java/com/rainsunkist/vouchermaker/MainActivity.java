package com.rainsunkist.vouchermaker;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import android.print.PageRange;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintDocumentInfo;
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
import java.util.concurrent.atomic.AtomicBoolean;

import org.json.JSONObject;

public class MainActivity extends Activity {
    private static final int FILE_CHOOSER_REQUEST = 4107;
    private static final int MAX_EXPORT_SIDE_PX = 12000;
    private static final long MAX_EXPORT_PIXELS = 32_000_000L;

    private WebView webView;
    private ValueCallback<Uri[]> fileChooserCallback;
    private WebViewAssetLoader assetLoader;
    private volatile boolean captureInProgress = false;
    private final ExecutorService exportExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private Runnable exportTimeoutRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(Color.rgb(139, 26, 26));
        getWindow().setNavigationBarColor(Color.WHITE);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);

        webView = new WebView(this);
        webView.setBackgroundColor(Color.rgb(238, 238, 238));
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
        public void captureVoucher(String filename, double cssWidth, double cssHeight) {
            runOnUiThread(() -> beginFullPageJpgExport(filename, cssWidth, cssHeight));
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

    private void beginFullPageJpgExport(String filename, double cssWidth, double cssHeight) {
        if (captureInProgress) {
            notifyVoucherCapture(false, "JPG Export လုပ်နေဆဲဖြစ်ပါတယ်။ ခဏစောင့်ပေးပါ");
            return;
        }
        if (webView == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) {
            notifyVoucherCapture(false, "ဒီ Android Version မှာ Native JPG Export မရနိုင်ပါ");
            return;
        }
        if (!Double.isFinite(cssWidth) || !Double.isFinite(cssHeight)
                || cssWidth < 100 || cssHeight < 100 || cssWidth > 3000 || cssHeight > 20000) {
            notifyVoucherCapture(false, "Voucher အရွယ်အစား မမှန်ပါ: " + cssWidth + " × " + cssHeight);
            return;
        }
        captureInProgress = true;
        setExportBusy(true);
        if (exportTimeoutRunnable != null) mainHandler.removeCallbacks(exportTimeoutRunnable);
        exportTimeoutRunnable = () -> {
            if (captureInProgress) {
                captureInProgress = false;
                notifyVoucherCapture(false, "Native PDF Export အချိန်ကျော်သွားပါသည်။ ထပ်မကြိုးစားမီ ခဏစောင့်ပါ");
                setExportBusy(false);
            }
        };
        mainHandler.postDelayed(exportTimeoutRunnable, 85_000L);

        final String outputName = ensureJpgFilename(filename);
        final File pdfFile = new File(getCacheDir(), "voucher-export-" + System.currentTimeMillis() + ".pdf");
        final int widthMils = cssPixelsToMils(cssWidth);
        final int heightMils = cssPixelsToMils(cssHeight);

        // PDF page size maps CSS px at 96 CSS px per inch. Margins are zero.
        PrintAttributes attributes = new PrintAttributes.Builder()
                .setMediaSize(new PrintAttributes.MediaSize("voucher", "Voucher", widthMils, heightMils))
                .setResolution(new PrintAttributes.Resolution("voucher300", "Voucher 300 DPI", 300, 300))
                .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
                .build();

        final PrintDocumentAdapter adapter = webView.createPrintDocumentAdapter("Voucher Maker");
        final CancellationSignal cancellation = new CancellationSignal();
        final AtomicBoolean adapterFinished = new AtomicBoolean(false);
        adapter.onStart();

        webView.postVisualStateCallback(SystemClock.uptimeMillis(), requestId -> {
            adapter.onLayout(null, attributes, cancellation, new PrintDocumentAdapter.LayoutResultCallback() {
                @Override
                public void onLayoutFinished(PrintDocumentInfo info, boolean changed) {
                    // PrintDocumentAdapter callbacks may arrive off the main thread.
                    runOnUiThread(() -> {
                        if (!captureInProgress) { finishAdapterOnce(adapter, adapterFinished); return; }
                        if (info == null || info.getPageCount() == 0) {
                            failExport(adapter, adapterFinished, pdfFile, "Voucher PDF စာမျက်နှာ မထွက်လာပါ");
                            return;
                        }
                        ParcelFileDescriptor descriptor = null;
                        try {
                            descriptor = ParcelFileDescriptor.open(pdfFile,
                                    ParcelFileDescriptor.MODE_CREATE |
                                    ParcelFileDescriptor.MODE_TRUNCATE |
                                    ParcelFileDescriptor.MODE_READ_WRITE);
                            ParcelFileDescriptor target = descriptor;
                            adapter.onWrite(new PageRange[]{PageRange.ALL_PAGES}, target, cancellation,
                                    new PrintDocumentAdapter.WriteResultCallback() {
                                        @Override
                                        public void onWriteFinished(PageRange[] pages) {
                                            closeQuietly(target);
                                            finishAdapterOnce(adapter, adapterFinished);
                                            if (captureInProgress) {
                                                try {
                                                    exportExecutor.execute(() -> renderPdfAndSaveJpg(pdfFile, outputName));
                                                } catch (Exception e) {
                                                    failExport(adapter, adapterFinished, pdfFile, "JPG worker မစနိုင်ပါ: " + readableError(e));
                                                }
                                            } else {
                                                try { pdfFile.delete(); } catch (Exception ignored) { }
                                            }
                                        }

                                        @Override
                                        public void onWriteFailed(CharSequence error) {
                                            closeQuietly(target);
                                            failExport(adapter, adapterFinished, pdfFile, "PDF ရေးမရပါ: " + error);
                                        }

                                        @Override
                                        public void onWriteCancelled() {
                                            closeQuietly(target);
                                            failExport(adapter, adapterFinished, pdfFile, "JPG Export ကို ပယ်ဖျက်လိုက်ပါတယ်");
                                        }
                                    });
                        } catch (Exception e) {
                            closeQuietly(descriptor);
                            failExport(adapter, adapterFinished, pdfFile, "PDF ဖိုင်မဖန်တီးနိုင်ပါ: " + readableError(e));
                        }
                    });
                }

                @Override
                public void onLayoutFailed(CharSequence error) {
                    failExport(adapter, adapterFinished, pdfFile, "Voucher Layout မအောင်မြင်ပါ: " + error);
                }

                @Override
                public void onLayoutCancelled() {
                    failExport(adapter, adapterFinished, pdfFile, "Voucher Layout ကို ပယ်ဖျက်လိုက်ပါတယ်");
                }
            }, null);
        });
    }

    private void renderPdfAndSaveJpg(File pdfFile, String filename) {
        Bitmap output = null;
        try (ParcelFileDescriptor descriptor = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY);
             PdfRenderer renderer = new PdfRenderer(descriptor)) {
            int pageCount = renderer.getPageCount();
            if (pageCount < 1) throw new IllegalStateException("PDF ထဲမှာ စာမျက်နှာမရှိပါ");
            if (pageCount > 24) throw new IllegalStateException("Voucher ကို စာမျက်နှာ " + pageCount + " မျက်နှာခွဲထွက်နေပါတယ်။ Print layout ကို စစ်ဆေးရပါမယ်");

            int[] widths = new int[pageCount];
            int[] heights = new int[pageCount];
            long rawHeight = 0;
            int rawWidth = 0;
            for (int i = 0; i < pageCount; i++) {
                try (PdfRenderer.Page page = renderer.openPage(i)) {
                    widths[i] = page.getWidth();
                    heights[i] = page.getHeight();
                    rawWidth = Math.max(rawWidth, widths[i]);
                    rawHeight += heights[i];
                }
            }
            if (rawWidth <= 0 || rawHeight <= 0) throw new IllegalStateException("PDF အရွယ်အစား မမှန်ပါ");

            double scale = Math.min(3.5, (double) MAX_EXPORT_SIDE_PX / Math.max(rawWidth, rawHeight));
            double pixelCount = rawWidth * rawHeight * scale * scale;
            if (pixelCount > MAX_EXPORT_PIXELS) scale *= Math.sqrt((double) MAX_EXPORT_PIXELS / pixelCount);
            int outWidth = Math.max(1, (int) Math.round(rawWidth * scale));
            int outHeight = Math.max(1, (int) Math.round(rawHeight * scale));
            output = Bitmap.createBitmap(outWidth, outHeight, Bitmap.Config.ARGB_8888);
            Canvas composite = new Canvas(output);
            composite.drawColor(Color.WHITE);
            Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
            int currentTop = 0;

            for (int i = 0; i < pageCount; i++) {
                try (PdfRenderer.Page page = renderer.openPage(i)) {
                    int pageWidth = Math.max(1, (int) Math.round(widths[i] * scale));
                    int pageHeight = Math.max(1, (int) Math.round(heights[i] * scale));
                    Bitmap pageBitmap = Bitmap.createBitmap(pageWidth, pageHeight, Bitmap.Config.ARGB_8888);
                    try {
                        pageBitmap.eraseColor(Color.WHITE);
                        page.render(pageBitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT);
                        composite.drawBitmap(pageBitmap, 0, currentTop, paint);
                    } finally {
                        pageBitmap.recycle();
                    }
                    currentTop += pageHeight;
                }
            }

            saveBitmapToDownloads(filename, output);
            showToast("Voucher JPG အပြည့်အစုံ သိမ်းပြီးပါပြီ — Downloads/Voucher Maker/" + filename);
            notifyVoucherCapture(true, "JPG အပြည့်အစုံ သိမ်းပြီးပါပြီ — " + filename);
        } catch (OutOfMemoryError error) {
            notifyVoucherCapture(false, "Voucher ပုံအရွယ်အစား ကြီးလွန်းလို့ Memory မလုံလောက်ပါ။ အတန်းအရေအတွက် လျှော့ပြီး ထပ်စမ်းပါ");
        } catch (Exception e) {
            String message = "JPG မထုတ်နိုင်ပါ: " + readableError(e);
            showToast(message);
            notifyVoucherCapture(false, message);
        } finally {
            if (output != null && !output.isRecycled()) output.recycle();
            // Never leave temporary PDF files behind, including after export failures.
            // Delete all stale voucher PDFs from this app's private cache.
            File[] files = getCacheDir().listFiles((dir, name) -> name.startsWith("voucher-export-") && name.endsWith(".pdf"));
            if (files != null) for (File file : files) { try { file.delete(); } catch (Exception ignored) { } }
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

    private int cssPixelsToMils(double cssPixels) {
        // 96 CSS px = 1 inch; Android PrintAttributes dimensions use mils (1/1000 inch).
        return Math.max(1000, Math.min(250000, (int) Math.round(cssPixels * 1000.0 / 96.0)));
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
            if (exportTimeoutRunnable != null) {
                mainHandler.removeCallbacks(exportTimeoutRunnable);
                exportTimeoutRunnable = null;
            }
            setExportBusy(false);
        });
    }

    private void finishAdapterOnce(PrintDocumentAdapter adapter, AtomicBoolean finished) {
        if (finished.compareAndSet(false, true)) mainHandler.post(adapter::onFinish);
    }

    private void failExport(PrintDocumentAdapter adapter, AtomicBoolean adapterFinished,
                            File pdfFile, String message) {
        mainHandler.post(() -> {
            finishAdapterOnce(adapter, adapterFinished);
            try { if (pdfFile.exists()) pdfFile.delete(); } catch (Exception ignored) { }
            if (!captureInProgress) return; // Ignore late duplicate callbacks after timeout.
            showToast(message);
            notifyVoucherCapture(false, message);
            finishCaptureState();
        });
    }

    private void closeQuietly(ParcelFileDescriptor descriptor) {
        if (descriptor != null) {
            try { descriptor.close(); } catch (Exception ignored) { }
        }
    }

    private void showToast(String message) {
        runOnUiThread(() -> Toast.makeText(MainActivity.this, message, Toast.LENGTH_LONG).show());
    }
}
