package com.rainsunkist.vouchermaker.data

import android.content.Context
import android.net.Uri
import com.rainsunkist.vouchermaker.model.AppState
import com.rainsunkist.vouchermaker.model.AutoBatch
import com.rainsunkist.vouchermaker.model.Customer
import com.rainsunkist.vouchermaker.model.Dealer
import com.rainsunkist.vouchermaker.model.Product
import com.rainsunkist.vouchermaker.model.VoucherRecord
import com.rainsunkist.vouchermaker.model.WatermarkSettings
import com.rainsunkist.vouchermaker.util.CsvUtils
import com.rainsunkist.vouchermaker.util.normalizeNo
import com.rainsunkist.vouchermaker.util.parseMoney
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.time.Instant

// ဖိုင်အမည်များ (app private storage ထဲတွင်သာ သိမ်းသည်)
private const val STATE_FILE = "voucher_state.json"
private const val AUTO_BATCH_FILE = "auto_batch.json"
private const val MAX_IMPORT_BYTES = 2_000_000L // backup ဖိုင်အရွယ်အစား ကန့်သတ်ချက် (security/perf)

class AppRepository(private val context: Context) {
    // JSON ကို tolerant mode ဖြင့် သတ်မှတ်သည် (unknown field ရှိလည်း crash မဖြစ်)
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
        coerceInputValues = true
    }
    // concurrent write မဖြစ်အောင် mutex ဖြင့် ကာကွယ်သည်
    private val mutex = Mutex()

    private fun stateFile(): File = File(context.filesDir, STATE_FILE)
    private fun autoBatchFile(): File = File(context.filesDir, AUTO_BATCH_FILE)

    // -------------------- State Load/Save --------------------
    suspend fun loadState(): AppState = withContext(Dispatchers.IO) {
        mutex.withLock {
            val f = stateFile()
            if (!f.exists()) return@withLock AppState()
            runCatching { json.decodeFromString<AppState>(f.readText()) }.getOrElse { AppState() }
        }
    }

    suspend fun saveState(state: AppState) = withContext(Dispatchers.IO) {
        mutex.withLock { writeAtomically(stateFile(), json.encodeToString(state)) }
    }

    suspend fun loadAutoBatch(): AutoBatch? = withContext(Dispatchers.IO) {
        mutex.withLock {
            val f = autoBatchFile()
            if (!f.exists()) return@withLock null
            runCatching { json.decodeFromString<AutoBatch>(f.readText()) }.getOrNull()
        }
    }

    suspend fun saveAutoBatch(batch: AutoBatch?) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val f = autoBatchFile()
            if (batch == null) { if (f.exists()) f.delete(); return@withLock }
            writeAtomically(f, json.encodeToString(batch))
        }
    }

    // atomic write: crash ဖြစ်လည်း ဖိုင်ပျက်မသွားစေရန် temp file -> rename
    private fun writeAtomically(file: File, text: String) {
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(text)
        if (!tmp.renameTo(file)) {
            // rename မရပါက fallback copy
            file.writeText(text)
            tmp.delete()
        }
    }

    // -------------------- Backup / Restore (SAF Uri) --------------------
    suspend fun exportBackupJson(state: AppState): String = withContext(Dispatchers.Default) {
        json.encodeToString(state)
    }

    suspend fun writeTextToUri(uri: Uri, content: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
                out.write(content.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("ဖိုင်ဖွင့်မရပါ")
        }
    }

    // backup import ကို validation နဲ့ လုပ်သည် (security + data integrity)
    // AppState JSON နှင့် HTML app ရဲ့ legacy backup JSON (app:"voucher") နှစ်မျိုးလုံးကို ပံ့ပိုးသည်
    suspend fun readBackupFromUri(uri: Uri): Result<AppState> = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("ဖိုင်ဖတ်မရပါ")
            if (bytes.size.toLong() > MAX_IMPORT_BYTES) error("Backup ဖိုင် အရွယ်အစား ကြီးလွန်းပါသည်")
            val text = bytes.toString(Charsets.UTF_8).trim().removePrefix("\uFEFF")
            val rootObj = runCatching { org.json.JSONObject(text) }.getOrNull()
            val imported = if (rootObj != null && rootObj.optString("app") == "voucher" && rootObj.optJSONObject("data") != null) {
                parseLegacyBackup(rootObj) ?: error("legacy backup ဖတ်မရပါ")
            } else {
                json.decodeFromString<AppState>(text)
            }
            sanitizeState(imported)
        }
    }

    // HTML app (localStorage) က ထုတ်ထားသော backup JSON ကို AppState သို့ ပြောင်းသည်
    private fun parseLegacyBackup(root: org.json.JSONObject): AppState? {
        val data = root.optJSONObject("data") ?: return null

        fun pairs(name: String): List<Pair<String, String>> {
            val arr = data.optJSONArray(name) ?: return emptyList()
            val out = mutableListOf<Pair<String, String>>()
            for (i in 0 until arr.length()) {
                val item = arr.optJSONArray(i) ?: continue
                val first = item.optString(0, "").trim()
                val second = item.optString(1, "").trim()
                if (first.isNotBlank()) out.add(first to second)
            }
            return out
        }

        fun products(name: String): List<Product> =
            pairs(name).map { (n, p) -> Product(n, parseMoney(p)) }

        fun records(name: String, mode: String): List<VoucherRecord> {
            val arr = data.optJSONArray(name) ?: return emptyList()
            val out = mutableListOf<VoucherRecord>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val no = normalizeNo(o.optString("no", "")).take(20)
                val recName = o.optString("name", "").trim().take(80)
                val itemsText = o.optString("items", "").take(500)
                val rawTotal = o.optLong("total", 0L)
                if (no.isBlank() && recName.isBlank() && rawTotal == 0L) continue
                val items = CsvUtils.parseItems(itemsText, mode)
                val total = if (rawTotal != 0L) rawTotal else items.sumOf { it.amount }
                val prev = o.optLong("prev", 0L)
                val nst = o.optLong("nst", 0L)
                val bal = if (o.has("bal")) o.optLong("bal", 0L) else total + prev - nst
                out.add(
                    VoucherRecord(
                        no = no,
                        name = recName,
                        phone = o.optString("phone", "").take(30),
                        date = o.optString("date", "").take(20),
                        total = total.coerceAtLeast(0),
                        prev = prev,
                        nst = nst,
                        bal = bal,
                        itemsSummary = itemsText,
                        items = items,
                        mode = mode
                    )
                )
                if (out.size >= 5000) break
            }
            return out
        }

        val wmObj = data.optJSONObject("watermarkSettings")
        val watermark = WatermarkSettings(
            enabled = wmObj?.optBoolean("enabled", true) ?: true,
            type = if (wmObj?.optString("type") == "logo") "logo" else "text",
            text = (wmObj?.optString("text", "VOUCHER MAKER") ?: "VOUCHER MAKER").take(40).ifBlank { "VOUCHER MAKER" },
            textColor = wmObj?.optString("textColor", "#E87524") ?: "#E87524",
            opacity = (wmObj?.optDouble("opacity", 7.5) ?: 7.5).toFloat(),
            size = wmObj?.optInt("size", 30) ?: 30,
            position = if (wmObj?.optString("position") == "diagonal") "diagonal" else "center"
        )

        val logoRaw = data.optString("logo", "")
        val logoBase64 = if (logoRaw.startsWith("data:")) logoRaw.substringAfter("base64,", "") else logoRaw
        val themeRaw = data.optString("themeColor", "#E87524").ifBlank { "#E87524" }
        val theme = if (themeRaw.equals("#8b1a1a", ignoreCase = true)) "#E87524" else themeRaw

        val state = AppState(
            customers = pairs("vc").map { Customer(it.first.take(80), it.second.take(30)) },
            products = products("vp"),
            dealerProducts = products("vpd"),
            dealers = pairs("vd").map { Dealer(it.first.take(80), it.second.take(30)) },
            history = records("vh", "c"),
            dealerHistory = records("vhd", "d"),
            lastNo = data.optLong("lastNo", 1013L).coerceAtLeast(0),
            lastNoDealer = data.optLong("lastNod", 0L).coerceAtLeast(0),
            themeColor = theme,
            mode = if (data.optString("mode") == "d") "d" else "c",
            logoBase64 = logoBase64.take(500_000),
            watermark = watermark,
            lastBackupMs = data.optLong("lastBackup", 0L).coerceAtLeast(0)
        )
        return sanitizeState(state)
    }

    // CSV (invoice_history.csv / dealer_history.csv) ကို မှတ်တမ်းအဖြစ် ပြန်ဖတ်သည်
    suspend fun readHistoryCsvFromUri(uri: Uri, mode: String): Result<List<VoucherRecord>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: error("ဖိုင်ဖတ်မရပါ")
                if (bytes.size.toLong() > MAX_IMPORT_BYTES) error("CSV ဖိုင် အရွယ်အစား ကြီးလွန်းပါသည်")
                val text = bytes.toString(Charsets.UTF_8)
                CsvUtils.parseHistoryCsv(text, if (mode == "d") "d" else "c")
            }
        }

    // import လုပ်လာသော data ကို type/size/format စစ်ပြီး သန့်စင်သည်
    fun sanitizeState(s: AppState): AppState {
        fun cleanName(v: String) = v.trim().replace(Regex("\\s+"), " ").take(80)
        fun cleanPhone(v: String) = v.trim().replace(Regex("[^0-9+\\-, ]"), "").take(30)
        val customers = s.customers.mapNotNull {
            val n = cleanName(it.name); if (n.isBlank()) null else Customer(n, cleanPhone(it.phone))
        }.distinctBy { it.name.lowercase() }.take(2000)

        val products = s.products.mapNotNull {
            val n = cleanName(it.name); if (n.isBlank()) null else Product(n, it.defaultPrice.coerceAtLeast(0))
        }.distinctBy { it.name.lowercase() }.take(3000)

        val dealerProducts = s.dealerProducts.mapNotNull {
            val n = cleanName(it.name); if (n.isBlank()) null else Product(n, it.defaultPrice.coerceAtLeast(0))
        }.distinctBy { it.name.lowercase() }.take(3000)

        val dealers = s.dealers.mapNotNull {
            val n = cleanName(it.name); if (n.isBlank()) null else Dealer(n, cleanPhone(it.phone))
        }.distinctBy { it.name.lowercase() }.take(2000)

        fun cleanRecords(list: List<VoucherRecord>, mode: String) = list.mapNotNull { r ->
            val no = normalizeNo(r.no).take(20)
            if (no.isBlank() && r.name.isBlank() && r.total == 0L) null else VoucherRecord(
                no = no,
                name = cleanName(r.name),
                phone = cleanPhone(r.phone),
                date = r.date.trim().take(20),
                total = r.total.coerceAtLeast(0),
                prev = r.prev,
                nst = r.nst,
                bal = r.bal,
                itemsSummary = r.itemsSummary.trim().take(500),
                // item များကိုလည်း sanitize လုပ်ထားသည် (backup import injection/oversize ကာကွယ်)
                items = r.items.take(200).map { it.copy(
                    customer = cleanName(it.customer),
                    description = cleanName(it.description),
                    qtyText = it.qtyText.trim().take(40),
                    price = it.price.coerceAtLeast(0),
                    amount = it.amount.coerceAtLeast(0)
                ) },
                mode = mode
            )
        }.take(5000)

        val mode = if (s.mode == "d") "d" else "c"
        val theme = if (Regex("^#[0-9A-Fa-f]{6}$").matches(s.themeColor)) s.themeColor else "#E87524"
        return AppState(
            customers = customers,
            products = products,
            dealerProducts = dealerProducts,
            dealers = dealers,
            history = cleanRecords(s.history, "c"),
            dealerHistory = cleanRecords(s.dealerHistory, "d"),
            lastNo = s.lastNo.coerceAtLeast(0),
            lastNoDealer = s.lastNoDealer.coerceAtLeast(0),
            themeColor = theme,
            mode = mode,
            logoBase64 = s.logoBase64.take(500_000), // logo size ကန့်သတ်
            watermark = s.watermark.copy(
                type = if (s.watermark.type == "logo") "logo" else "text",
                position = if (s.watermark.position == "diagonal") "diagonal" else "center",
                text = s.watermark.text.trim().take(40).ifBlank { "VOUCHER MAKER" },
                opacity = s.watermark.opacity.coerceIn(1f, 20f),
                size = s.watermark.size.coerceIn(18, 80),
                textColor = if (Regex("^#[0-9A-Fa-f]{6}$").matches(s.watermark.textColor)) s.watermark.textColor else "#E87524"
            ),
            lastBackupMs = s.lastBackupMs.coerceAtLeast(0)
        )
    }

    // restore လုပ်သောအခါ history ကို merge လုပ်ပြီး master data ကို အစားထိုးသည်
    fun mergeRestore(current: AppState, imported: AppState): AppState {
        fun mergeHistory(cur: List<VoucherRecord>, inc: List<VoucherRecord>): List<VoucherRecord> {
            val have = cur.map { it.no }.toMutableSet()
            val merged = cur.toMutableList()
            for (r in inc) if (r.no.isBlank() || have.add(r.no)) merged.add(r)
            return merged.take(5000)
        }
        val mergedCustomer = mergeHistory(current.history, imported.history)
        val mergedDealer = mergeHistory(current.dealerHistory, imported.dealerHistory)
        val maxC = (mergedCustomer.mapNotNull { normalizeNo(it.no).toLongOrNull() } + imported.lastNo).maxOrNull() ?: 0L
        val maxD = (mergedDealer.mapNotNull { normalizeNo(it.no).toLongOrNull() } + imported.lastNoDealer).maxOrNull() ?: 0L
        return imported.copy(
            history = mergedCustomer,
            dealerHistory = mergedDealer,
            lastNo = maxOf(imported.lastNo, maxC),
            lastNoDealer = maxOf(imported.lastNoDealer, maxD),
            lastBackupMs = current.lastBackupMs
        )
    }

    // -------------------- Helpers --------------------
    fun nowMs(): Long = Instant.now().toEpochMilli()
}
