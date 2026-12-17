package com.rainsunkist.vouchermaker.export

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.view.View
import com.rainsunkist.vouchermaker.util.ensureJpgName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

// Compose/View ကို Bitmap ပြောင်းပြီး JPG အဖြစ် သိမ်းပေးသော helper
object ExportUtils {

    // View ကို bitmap အဖြစ် capture လုပ်သည် (UI thread မှ ခေါ်ရမည်)
    fun captureView(view: View): Bitmap {
        val width = view.width.coerceAtLeast(1)
        val height = view.height.coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(android.graphics.Color.WHITE)
        view.draw(canvas)
        return bitmap
    }

    // JPG ကို Downloads/Voucher Maker ထဲ သိမ်းသည် (API 29+ MediaStore, API 26-28 app-specific)
    suspend fun saveJpg(context: Context, bitmap: Bitmap, filename: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val safeName = ensureJpgName(filename)
                // memory/size ကန့်သတ်ရန် အလွန်ကြီးလျှင် scale လျှော့မည်
                val scaled = scaleToLimit(bitmap, 3000, 12000)
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        val values = ContentValues().apply {
                            put(MediaStore.MediaColumns.DISPLAY_NAME, safeName)
                            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
                            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Voucher Maker")
                            put(MediaStore.MediaColumns.IS_PENDING, 1)
                        }
                        val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                            ?: error("Downloads ဖိုင် မဖန်တီးနိုင်ပါ")
                        try {
                            context.contentResolver.openOutputStream(uri, "w")?.use { out ->
                                if (!scaled.compress(Bitmap.CompressFormat.JPEG, 92, out)) error("JPG encode မအောင်မြင်ပါ")
                                out.flush()
                            } ?: error("Downloads ဖိုင် ဖွင့်မရပါ")
                            val done = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
                            context.contentResolver.update(uri, done, null, null)
                        } catch (e: Exception) {
                            context.contentResolver.delete(uri, null, null)
                            throw e
                        }
                        "Downloads/Voucher Maker/$safeName"
                    } else {
                        // API 26-28: WRITE_EXTERNAL_STORAGE permission ဖြင့် public Downloads ထဲ သိမ်းသည်
                        // (app-specific ဖိုဒါမဟုတ်သဖြင့် Files/Gallery ထဲမှာ ရှာတွေ့နိုင်သည်)
                        val dir = File(
                            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                            "Voucher Maker"
                        )
                        if (!dir.exists() && !dir.mkdirs()) error("ဖိုလ်ဒါ မဖန်တီးနိုင်ပါ (Storage permission စစ်ပါ)")
                        val file = File(dir, safeName)
                        FileOutputStream(file).use { out ->
                            if (!scaled.compress(Bitmap.CompressFormat.JPEG, 92, out)) error("JPG encode မအောင်မြင်ပါ")
                            out.flush()
                        }
                        // MediaStore ထဲ ထည့်ပြီး Gallery/Files မှာ ချက်ချင်းမြင်နိုင်အောင် scan လုပ်သည်
                        runCatching {
                            android.media.MediaScannerConnection.scanFile(
                                context.applicationContext, arrayOf(file.absolutePath), arrayOf("image/jpeg"), null
                            )
                        }
                        "Downloads/Voucher Maker/$safeName"
                    }
                } finally {
                    if (scaled !== bitmap) scaled.recycle()
                }
            }
        }

    // ပုံအရွယ်အစား အလွန်ကြီးပါက memory ပြဿနာ မဖြစ်အောင် လျှော့ချသည်
    private fun scaleToLimit(src: Bitmap, maxSide: Int, maxHeight: Int): Bitmap {
        val w = src.width
        val h = src.height
        if (w <= maxSide && h <= maxHeight) return src
        val ratio = minOf(maxSide.toFloat() / w.toFloat(), maxHeight.toFloat() / h.toFloat())
        val nw = (w * ratio).toInt().coerceAtLeast(1)
        val nh = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, nw, nh, true)
    }
}
