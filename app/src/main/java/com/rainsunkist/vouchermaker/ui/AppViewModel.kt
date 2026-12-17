package com.rainsunkist.vouchermaker.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rainsunkist.vouchermaker.data.AppRepository
import com.rainsunkist.vouchermaker.export.ExportUtils
import com.rainsunkist.vouchermaker.model.*
import com.rainsunkist.vouchermaker.util.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max
import kotlin.math.round

// UI state တစ်ခုတည်းမှာ screen အားလုံးအတွက် data ထားသည်
data class UiState(
    val loading: Boolean = true,
    val app: AppState = AppState(),
    val draft: VoucherDraft = VoucherDraft(),
    val selectedTab: Int = 0, // 0=Home,1=Voucher,2=History,3=More
    val autoBatch: AutoBatch? = null,
    val message: String? = null
)

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = AppRepository(application)
    private val _ui = MutableStateFlow(UiState())
    val ui: StateFlow<UiState> = _ui

    init {
        // App စဖွင့်ချိန်တွင် local state ကို load လုပ်သည်
        viewModelScope.launch {
            val state = repo.loadState()
            val batch = repo.loadAutoBatch()
            val mode = batch?.let { "d" } ?: state.mode
            _ui.value = UiState(
                loading = false,
                app = state,
                draft = newDraft(mode, state),
                autoBatch = batch
            )
            maybeBackupReminder(state)
        }
    }

    // -------------------- Draft / Voucher --------------------
    private fun newDraft(mode: String, app: AppState, preserveItems: List<VoucherItem>? = null): VoucherDraft {
        val minRows = if (mode == "d") 10 else 3
        val baseItems = (preserveItems ?: emptyList()).toMutableList()
        while (baseItems.size < minRows) baseItems.add(VoucherItem())
        return VoucherDraft(
            mode = mode,
            invoiceNo = nextFreeNo(mode, app).toString(),
            date = todayText(),
            name = "",
            phone = "",
            previousDue = "",
            nstDue = "",
            items = baseItems
        )
    }

    private fun nextFreeNo(mode: String, app: AppState): Long {
        val records = if (mode == "d") app.dealerHistory else app.history
        val base = if (mode == "d") 0L else 1013L
        val last = if (mode == "d") app.lastNoDealer else app.lastNo
        val maxInHistory = records.mapNotNull { normalizeNo(it.no).toLongOrNull() }.maxOrNull() ?: 0L
        return max(base, max(last, maxInHistory)) + 1
    }

    fun selectTab(tab: Int) = _ui.update { it.copy(selectedTab = tab) }
    fun consumeMessage() = _ui.update { it.copy(message = null) }
    private fun msg(text: String) = _ui.update { it.copy(message = text) }
    // UI ကနေ error/message ပြရန် (export စသည်)
    fun showMessage(text: String) = msg(text)

    fun switchMode(mode: String) {
        val m = if (mode == "d") "d" else "c"
        _ui.update {
            val app = it.app.copy(mode = m)
            it.copy(app = app, draft = newDraft(m, app))
        }
        persistApp { it.copy(mode = m) }
    }

    fun updateDraft(transform: (VoucherDraft) -> VoucherDraft) {
        _ui.update { state -> state.copy(draft = recalc(transform(state.draft))) }
    }

    fun updateItem(index: Int, transform: (VoucherItem) -> VoucherItem) {
        updateDraft { d ->
            val list = d.items.toMutableList()
            if (index in list.indices) list[index] = normalizeItem(transform(list[index]))
            d.copy(items = list)
        }
    }

    fun addRow() = updateDraft { d -> d.copy(items = d.items + VoucherItem()) }

    fun removeRow(index: Int) = updateDraft { d ->
        val minRows = if (d.mode == "d") 10 else 3
        val list = d.items.toMutableList()
        if (index in list.indices) list.removeAt(index)
        while (list.size < minRows) list.add(VoucherItem())
        d.copy(items = list)
    }

    fun clearDraft() {
        _ui.update { it.copy(draft = newDraft(it.draft.mode, it.app)) }
        msg("ဗောင်ချာ အသစ် ပြန်စပြီ")
    }

    // qty/amount/balance ကို ပြန်တွက်သည်
    private fun normalizeItem(item: VoucherItem): VoucherItem {
        val parsed = QtyParser.parse(item.qtyText)
        val qty = parsed.value ?: 0.0
        val amount = round(qty * item.price.toDouble()).toLong().coerceAtLeast(0)
        val cleanQtyText = when {
            item.qtyText.isBlank() -> ""
            parsed.value != null && parsed.isExpr -> formatQty(parsed.value) + (if (parsed.unit.isNotBlank()) " ${parsed.unit}" else "")
            else -> item.qtyText
        }
        return item.copy(qty = qty, amount = amount, qtyText = cleanQtyText)
    }

    private fun recalc(d: VoucherDraft): VoucherDraft {
        val items = d.items.map { normalizeItem(it) }
        return d.copy(items = items)
    }

    fun draftTotal(d: VoucherDraft = _ui.value.draft): Long = d.items.sumOf { it.amount }
    fun draftBalance(d: VoucherDraft = _ui.value.draft): Long =
        draftTotal(d) + parseMoney(d.previousDue) - parseMoney(d.nstDue)

    // -------------------- Save / History --------------------
    fun saveCurrentVoucher() {
        val s = _ui.value
        val d = recalc(s.draft)
        val no = normalizeNo(d.invoiceNo).ifBlank { nextFreeNo(d.mode, s.app).toString() }
        val total = draftTotal(d)
        val prev = parseMoney(d.previousDue)
        val nst = parseMoney(d.nstDue)
        val filledItems = d.items.filter { it.description.isNotBlank() || it.amount > 0 || it.qtyText.isNotBlank() || it.customer.isNotBlank() }
        val record = VoucherRecord(
            no = no,
            name = d.name.trim(),
            phone = d.phone.trim(),
            date = d.date.trim().ifBlank { todayText() },
            total = total,
            prev = prev,
            nst = nst,
            bal = total + prev - nst,
            itemsSummary = filledItems.joinToString(" | ") { it.description.ifBlank { "-" } }.take(500),
            items = filledItems, // item အပြည့်အစုံကို သိမ်းထား၍ နောက်မှ ပြန်ဖွင့်နိုင်စေရန်
            mode = d.mode
        )
        if (record.name.isBlank() && record.total == 0L && record.items.isEmpty()) {
            msg("သိမ်းရန် အချက်အလက် မရှိပါ"); return
        }

        viewModelScope.launch {
            _ui.update { state ->
                val app = upsertCustomerByMode(state.app, d.mode, record.name, record.phone)
                val next = if (d.mode == "d") {
                    val list = upsertRecord(app.dealerHistory, record)
                    app.copy(dealerHistory = list, lastNoDealer = max(app.lastNoDealer, normalizeNo(no).toLongOrNull() ?: 0L))
                } else {
                    val list = upsertRecord(app.history, record)
                    app.copy(history = list, lastNo = max(app.lastNo, normalizeNo(no).toLongOrNull() ?: 0L))
                }
                state.copy(app = next, draft = newDraft(d.mode, next))
            }
            persistCurrentState()
            msg("Voucher သိမ်းပြီးပါပြီ")
        }
    }

    private fun upsertRecord(list: List<VoucherRecord>, rec: VoucherRecord): List<VoucherRecord> {
        val idx = list.indexOfFirst { it.no == rec.no && it.mode == rec.mode }
        return if (idx >= 0) list.toMutableList().also { it[idx] = rec } else (list + rec)
    }

    private fun upsertCustomerByMode(app: AppState, mode: String, name: String, phone: String): AppState {
        val clean = name.trim().replace(Regex("\\s+"), " ")
        if (clean.isBlank()) return app
        return if (mode == "d") {
            val dealers = app.dealers.toMutableList()
            val i = dealers.indexOfFirst { it.name.equals(clean, true) }
            if (i >= 0) dealers[i] = dealers[i].copy(phone = phone.ifBlank { dealers[i].phone }) else dealers.add(Dealer(clean, phone))
            app.copy(dealers = dealers)
        } else {
            val customers = app.customers.toMutableList()
            val i = customers.indexOfFirst { it.name.equals(clean, true) }
            if (i >= 0) customers[i] = customers[i].copy(phone = phone.ifBlank { customers[i].phone }) else customers.add(Customer(clean, phone))
            app.copy(customers = customers)
        }
    }

    fun deleteRecord(mode: String, no: String) {
        _ui.update { s ->
            val app = if (mode == "d") s.app.copy(dealerHistory = s.app.dealerHistory.filterNot { it.no == no })
            else s.app.copy(history = s.app.history.filterNot { it.no == no })
            s.copy(app = app)
        }
        persistCurrentState()
        msg("မှတ်တမ်း ဖျက်ပြီးပါပြီ")
    }

    fun loadRecord(record: VoucherRecord) {
        // history record မှ draft ပြန်တင်သည် (items အပြည့်အစုံပါ သိမ်းထားသဖြင့် ပြန်ဖွင့်နိုင်သည်)
        _ui.update { s ->
            val items = if (record.items.isNotEmpty()) record.items else emptyList()
            val d = newDraft(record.mode, s.app, preserveItems = items).copy(
                invoiceNo = record.no,
                date = record.date,
                name = record.name,
                phone = record.phone,
                previousDue = if (record.prev == 0L) "" else formatMoney(record.prev),
                nstDue = if (record.nst == 0L) "" else formatMoney(record.nst)
            )
            s.copy(draft = recalc(d), selectedTab = 1, app = s.app.copy(mode = record.mode))
        }
    }

    // -------------------- Master data (customers/products/dealers/logo/theme) --------------------
    fun addCustomer(name: String, phone: String) = updateMaster { app ->
        val n = name.trim(); if (n.isBlank()) return@updateMaster app
        if (app.customers.any { it.name.equals(n, true) }) return@updateMaster app
        app.copy(customers = app.customers + Customer(n, phone.trim()))
    }

    fun deleteCustomer(name: String) = updateMaster { it.copy(customers = it.customers.filterNot { c -> c.name == name }) }

    fun addProduct(name: String, price: Long, dealerMode: Boolean) = updateMaster { app ->
        val n = name.trim(); if (n.isBlank()) return@updateMaster app
        if (dealerMode) app.copy(dealerProducts = upsertProduct(app.dealerProducts, Product(n, price)))
        else app.copy(products = upsertProduct(app.products, Product(n, price)))
    }

    private fun upsertProduct(list: List<Product>, p: Product): List<Product> {
        val idx = list.indexOfFirst { it.name.equals(p.name, true) }
        return if (idx >= 0) list.toMutableList().also { it[idx] = p } else list + p
    }

    fun deleteProduct(name: String, dealerMode: Boolean) = updateMaster { app ->
        if (dealerMode) app.copy(dealerProducts = app.dealerProducts.filterNot { it.name == name })
        else app.copy(products = app.products.filterNot { it.name == name })
    }

    fun addDealer(name: String, phone: String) = updateMaster { app ->
        val n = name.trim(); if (n.isBlank()) return@updateMaster app
        if (app.dealers.any { it.name.equals(n, true) }) return@updateMaster app
        app.copy(dealers = app.dealers + Dealer(n, phone.trim()))
    }
    fun deleteDealer(name: String) = updateMaster { it.copy(dealers = it.dealers.filterNot { d -> d.name == name }) }

    fun setTheme(color: String) {
        if (!Regex("^#[0-9A-Fa-f]{6}$").matches(color)) return
        _ui.update { it.copy(app = it.app.copy(themeColor = color)) }
        persistCurrentState()
    }

    fun setWatermark(w: WatermarkSettings) {
        // watermark text/values ကို sanitize လုပ်ပြီးသိမ်းသည်
        val clean = w.copy(
            text = w.text.trim().take(40).ifBlank { "VOUCHER MAKER" },
            opacity = w.opacity.coerceIn(1f, 20f),
            size = w.size.coerceIn(18, 80),
            textColor = if (Regex("^#[0-9A-Fa-f]{6}$").matches(w.textColor)) w.textColor else "#E87524",
            type = if (w.type == "logo") "logo" else "text",
            position = if (w.position == "diagonal") "diagonal" else "center"
        )
        _ui.update { it.copy(app = it.app.copy(watermark = clean)) }
        persistCurrentState()
        msg("Watermark သိမ်းပြီးပါပြီ")
    }

    fun resetWatermark() { setWatermark(WatermarkSettings()); msg("Watermark မူလအတိုင်း ပြန်ထားပြီးပါပြီ") }

    // Logo ကို Uri မှ ဖတ်ပြီး base64 အဖြစ် သိမ်းသည် (size limit ဖြင့်)
    fun importLogo(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = getApplication<Application>().contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: error("Logo ဖိုင် မဖတ်နိုင်ပါ")
                    if (bytes.size > 1_500_000) error("Logo ပုံ အရွယ်အစား ကြီးလွန်းပါသည်")
                    val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: error("ပုံဖိုင် မမှန်ပါ")
                    val scaled = scaleBitmap(bmp, 512)
                    val out = ByteArrayOutputStream()
                    scaled.compress(Bitmap.CompressFormat.PNG, 100, out)
                    if (scaled !== bmp) scaled.recycle()
                    Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                }
            }
            result.onSuccess { b64 ->
                _ui.update { it.copy(app = it.app.copy(logoBase64 = b64)) }
                persistCurrentState(); msg("Logo သိမ်းပြီးပါပြီ")
            }.onFailure { msg(it.message ?: "Logo သိမ်းမရပါ") }
        }
    }

    fun clearLogo() { _ui.update { it.copy(app = it.app.copy(logoBase64 = "")) }; persistCurrentState(); msg("Logo ဖျက်ပြီးပါပြီ") }

    private fun scaleBitmap(src: Bitmap, maxSide: Int): Bitmap {
        val w = src.width; val h = src.height
        if (w <= maxSide && h <= maxSide) return src
        val r = minOf(maxSide.toFloat() / w, maxSide.toFloat() / h)
        return Bitmap.createScaledBitmap(src, (w * r).toInt().coerceAtLeast(1), (h * r).toInt().coerceAtLeast(1), true)
    }

    private fun updateMaster(transform: (AppState) -> AppState) {
        _ui.update { it.copy(app = transform(it.app)) }
        persistCurrentState()
    }

    private fun persistApp(transform: (AppState) -> AppState) {
        _ui.update { it.copy(app = transform(it.app)) }; persistCurrentState()
    }

    private fun persistCurrentState() {
        val snapshot = _ui.value.app
        viewModelScope.launch { repo.saveState(snapshot) }
    }

    // -------------------- Backup / Restore / CSV --------------------
    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            val json = repo.exportBackupJson(_ui.value.app)
            val res = repo.writeTextToUri(uri, json)
            res.onSuccess {
                _ui.update { it.copy(app = it.app.copy(lastBackupMs = repo.nowMs())) }
                persistCurrentState()
                msg("Backup သိမ်းပြီးပါပြီ")
            }.onFailure { msg(it.message ?: "Backup မသိမ်းနိုင်ပါ") }
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            val res = repo.readBackupFromUri(uri)
            res.onSuccess { imported ->
                _ui.update { s ->
                    val merged = repo.mergeRestore(s.app, imported)
                    s.copy(app = merged, draft = newDraft(merged.mode, merged), autoBatch = null)
                }
                repo.saveAutoBatch(null)
                persistCurrentState()
                msg("Backup ပြန်ထည့်ပြီးပါပြီ")
            }.onFailure { msg("Backup ဖိုင် မမှန်ပါ: ${it.message ?: ""}") }
        }
    }

    // မူလ app က ထုတ်ထားသော invoice_history.csv / dealer_history.csv ကို ပြန်ထည့်သည်
    fun importHistoryCsv(uri: Uri, dealerMode: Boolean) {
        viewModelScope.launch {
            val res = repo.readHistoryCsvFromUri(uri, if (dealerMode) "d" else "c")
            res.onSuccess { imported ->
                if (imported.isEmpty()) {
                    msg("CSV ထဲမှာ မှတ်တမ်း မတွေ့ပါ")
                    return@onSuccess
                }

                val current = _ui.value.app
                val target = if (dealerMode) current.dealerHistory else current.history
                val existingNos = target.map { it.no }.toSet()
                val addedCount = imported.count { it.no.isBlank() || it.no !in existingNos }
                val updatedCount = imported.size - addedCount

                _ui.update { s ->
                    val app = s.app
                    var nextNo = if (dealerMode) app.lastNoDealer else app.lastNo
                    val list = (if (dealerMode) app.dealerHistory else app.history).toMutableList()
                    imported.forEach { original ->
                        var rec = original
                        if (rec.no.isBlank()) {
                            nextNo += 1
                            rec = rec.copy(no = nextNo.toString())
                        }
                        val idx = list.indexOfFirst { it.no == rec.no }
                        if (idx >= 0) list[idx] = rec else list.add(rec)
                        nextNo = max(nextNo, normalizeNo(rec.no).toLongOrNull() ?: 0L)
                    }
                    val limited = list.takeLast(5000)
                    var newApp = if (dealerMode) {
                        app.copy(dealerHistory = limited, lastNoDealer = nextNo)
                    } else {
                        app.copy(history = limited, lastNo = nextNo)
                    }
                    // မှတ်တမ်းထဲက နာမည်များကို customer/dealer စာရင်းထဲပါ ဖြည့်ပေးသည်
                    val names = imported.map { it.name.trim() }.filter { it.isNotBlank() }.distinct()
                    if (dealerMode) {
                        val existing = newApp.dealers.map { it.name.lowercase(Locale.ROOT) }.toSet()
                        val additions = names.filter { it.lowercase(Locale.ROOT) !in existing }.map { Dealer(it, "") }
                        newApp = newApp.copy(dealers = (newApp.dealers + additions).take(2000))
                    } else {
                        val existing = newApp.customers.map { it.name.lowercase(Locale.ROOT) }.toSet()
                        val additions = names.filter { it.lowercase(Locale.ROOT) !in existing }.map { Customer(it, "") }
                        newApp = newApp.copy(customers = (newApp.customers + additions).take(2000))
                    }
                    s.copy(app = newApp)
                }
                persistCurrentState()
                msg("CSV မှ မှတ်တမ်း ${imported.size} ခု ထည့်ပြီးပါပြီ (အသစ် $addedCount / အပ်ဒိတ် $updatedCount)")
            }.onFailure { msg("CSV ပြန်ထည့်၍ မရပါ: ${it.message ?: "ဖိုင်မမှန်"}") }
        }
    }

    fun exportHistoryCsv(uri: Uri, dealerMode: Boolean) {
        viewModelScope.launch {
            val list = if (dealerMode) _ui.value.app.dealerHistory else _ui.value.app.history
            val csv = buildString {
                append('\uFEFF')
                appendLine("No,Name,Phone,Date,Total,Previous,NST,Balance,Items")
                list.forEach { r ->
                    appendLine(listOf(r.no, r.name, r.phone, r.date, r.total.toString(), r.prev.toString(), r.nst.toString(), r.bal.toString(), CsvUtils.recordToItemsText(r))
                        .joinToString(",") { csvQuote(it) })
                }
            }
            repo.writeTextToUri(uri, csv).onSuccess { msg("CSV ထုတ်ပြီးပါပြီ") }.onFailure { msg(it.message ?: "CSV မထုတ်နိုင်ပါ") }
        }
    }

    fun exportMonthlyCsv(uri: Uri, month: String) {
        viewModelScope.launch {
            val d = monthlyData(month)
            val rows = mutableListOf<List<String>>()
            rows += listOf("လချုပ်စာရင်း", d.month, "", "", "", "")
            rows += listOf("ဒိုင်ဝယ်ယူမှု စုစုပေါင်း", "", "", "", d.purchaseTotal.toString(), "")
            rows += listOf("Customer ရောင်းချမှု စုစုပေါင်း", "", "", "", d.saleTotal.toString(), "")
            rows += listOf("အရောင်းအဝယ် ကွာခြားချက်", "", "", "", d.difference.toString(), "")
            rows.add(emptyList())
            rows += listOf("အမျိုးအစား", "အမည်", "Invoice No", "ရက်စွဲ", "စုစုပေါင်း", "ပေးရန်ကျန်")
            d.purchases.forEach { r -> rows += listOf("ဒိုင်ဝယ်ယူမှု", r.name, r.no, r.date, r.total.toString(), r.bal.toString()) }
            d.sales.forEach { r -> rows += listOf("Customer ရောင်းချမှု", r.name, r.no, r.date, r.total.toString(), r.bal.toString()) }
            val csv = "\uFEFF" + rows.joinToString("\n") { row -> row.joinToString(",") { csvQuote(it) } }
            repo.writeTextToUri(uri, csv).onSuccess { msg("Monthly CSV ထုတ်ပြီးပါပြီ") }.onFailure { msg(it.message ?: "CSV မထုတ်နိုင်ပါ") }
        }
    }

    private fun csvQuote(v: String): String = "\"" + v.replace("\"", "\"\"") + "\""

    // -------------------- Monthly summary --------------------
    data class MonthGroup(val name: String, val count: Int, val total: Long, val records: List<VoucherRecord>)
    data class MonthlyData(
        val month: String,
        val sales: List<VoucherRecord>,
        val purchases: List<VoucherRecord>,
        val saleTotal: Long,
        val purchaseTotal: Long,
        val difference: Long,
        val saleGroups: List<MonthGroup>,
        val purchaseGroups: List<MonthGroup>
    )

    fun monthlyData(month: String): MonthlyData {
        val s = _ui.value.app
        val sales = s.history.filter { monthKeyFromDate(it.date) == month }
        val purchases = s.dealerHistory.filter { monthKeyFromDate(it.date) == month }
        return MonthlyData(
            month = month,
            sales = sales,
            purchases = purchases,
            saleTotal = sales.sumOf { it.total },
            purchaseTotal = purchases.sumOf { it.total },
            difference = sales.sumOf { it.total } - purchases.sumOf { it.total },
            saleGroups = groupByName(sales),
            purchaseGroups = groupByName(purchases)
        )
    }

    private fun groupByName(records: List<VoucherRecord>): List<MonthGroup> {
        val map = linkedMapOf<String, MutableList<VoucherRecord>>()
        for (r in records) {
            val name = r.name.trim().ifBlank { "အမည်မရှိ" }
            val key = name.lowercase(Locale.ROOT)
            map.getOrPut(key) { mutableListOf() }.add(r)
        }
        return map.values.map { list ->
            val first = list.first().name.trim().ifBlank { "အမည်မရှိ" }
            MonthGroup(first, list.size, list.sumOf { it.total }, list.sortedByDescending { it.date })
        }.sortedByDescending { it.total }
    }

    // -------------------- Auto Buyer Batch (dealer rows -> customer vouchers) --------------------
    fun startAutoBatchFromDraft() {
        val d = recalc(_ui.value.draft)
        if (d.mode != "d") { msg("Auto Generate ကို ဒိုင် mode မှာသာ သုံးပါ"); return }
        val lines = d.items.mapNotNull { item ->
            val name = item.customer.trim()
            val desc = item.description.trim()
            if (name.isBlank() && desc.isBlank() && item.qtyText.isBlank()) return@mapNotNull null
            if (name.isBlank() || desc.isBlank()) return@mapNotNull null
            val q = QtyParser.parse(item.qtyText)
            val unit = q.unit
            DealerLineInput(customer = name, description = desc, qtyText = item.qtyText.ifBlank { "1" }, unit = unit)
        }
        if (lines.isEmpty()) { msg("ဒိုင်စာရင်းမှာ customer/ပစ္စည်း အချက်အလက် မရှိပါ"); return }

        // customer အလိုက် group လုပ်သည်
        val byCustomer = linkedMapOf<String, MutableList<DealerLineInput>>()
        for (l in lines) {
            val key = l.customer.lowercase(Locale.ROOT).trim()
            byCustomer.getOrPut(key) { mutableListOf() }.add(l)
        }
        val customers = byCustomer.values.map { group ->
            val custName = group.first().customer.trim()
            val productGroups = linkedMapOf<String, MutableList<DealerLineInput>>()
            for (g in group) {
                val pkey = g.description.lowercase(Locale.ROOT).trim() + "||" + g.unit.lowercase(Locale.ROOT).trim()
                productGroups.getOrPut(pkey) { mutableListOf() }.add(g)
            }
            val outLines = productGroups.values.map { pg ->
                val first = pg.first()
                val qtyTotal = pg.sumOf { QtyParser.parse(it.qtyText).value ?: parseMoney(it.qtyText).toDouble() }
                val dealerPrices = "" // dealer mode တွင် buy price များကို သီးခြားမထည့်ထားသော်လည်း UI မှာ ပြနိုင်
                val suggested = suggestPriceFor(first.description)
                AutoOutputLine(
                    key = (custName + "|" + first.description + "|" + first.unit).lowercase(Locale.ROOT),
                    product = first.description.trim(),
                    unit = first.unit,
                    merged = pg.size > 1,
                    qtyTotal = qtyTotal,
                    displayQty = formatQty(qtyTotal) + (if (first.unit.isNotBlank()) " ${first.unit}" else ""),
                    dealerPrices = dealerPrices,
                    price = suggested
                )
            }
            val phone = _ui.value.app.customers.firstOrNull { it.name.equals(custName, true) }?.phone ?: ""
            AutoCustomerDraft(name = custName, phone = phone, lines = outLines)
        }
        val batch = AutoBatch(dealerName = d.name, invoiceDate = d.date, customers = customers, createdAtMs = repo.nowMs())
        _ui.update { it.copy(autoBatch = batch) }
        viewModelScope.launch { repo.saveAutoBatch(batch) }
        msg("Auto batch ပြင်ဆင်ရန် ပြသထားပါသည်")
    }

    // ရောင်းစျေးစာရင်းမှ price အကြံပြုချက် ရှာသည်
    private fun suggestPriceFor(productName: String): Long {
        val p = _ui.value.app.products.firstOrNull { it.name.equals(productName.trim(), true) }
        return p?.defaultPrice ?: 0L
    }

    fun updateAutoBatch(transform: (AutoBatch) -> AutoBatch) {
        _ui.update { s -> val b = s.autoBatch?.let(transform); if (b != null) viewModelScope.launch { repo.saveAutoBatch(b) }; s.copy(autoBatch = b) }
    }

    fun updateAutoCustomer(index: Int, transform: (AutoCustomerDraft) -> AutoCustomerDraft) {
        updateAutoBatch { b ->
            val list = b.customers.toMutableList()
            if (index in list.indices) list[index] = transform(list[index])
            b.copy(customers = list)
        }
    }

    fun updateAutoLine(customerIndex: Int, lineIndex: Int, transform: (AutoOutputLine) -> AutoOutputLine) {
        updateAutoCustomer(customerIndex) { c ->
            val lines = c.lines.toMutableList()
            if (lineIndex in lines.indices) lines[lineIndex] = transform(lines[lineIndex])
            c.copy(lines = lines)
        }
    }

    fun clearAutoBatch() {
        _ui.update { it.copy(autoBatch = null) }
        viewModelScope.launch { repo.saveAutoBatch(null) }
    }

    // Auto batch မှ customer voucher များကို history ထဲသိမ်းသည်
    fun generateAutoVouchers() {
        val batch = _ui.value.autoBatch ?: return
        if (batch.customers.isEmpty()) { msg("Batch မရှိပါ"); return }
        viewModelScope.launch {
            var nextNo = nextFreeNo("c", _ui.value.app)
            val updatedCustomers = batch.customers.map { c ->
                if (!c.approved) return@map c.copy(status = "pending", message = "အတည်မပြုရသေးပါ")
                if (c.lines.any { it.price <= 0L }) return@map c.copy(status = "failed", message = "စျေးနှုန်း မပြည့်စုံပါ")
                val total = c.lines.sumOf { round(it.qtyTotal * it.price.toDouble()).toLong() }
                val prev = parseMoney(c.previousDue)
                val nst = parseMoney(c.nstDue)
                // Auto batch line များကို history ထဲပြန်ဖွင့်နိုင်ရန် VoucherItem များအဖြစ် ပြောင်းသည်
                val recItems = c.lines.map { line ->
                    VoucherItem(
                        customer = c.name,
                        description = line.product,
                        qtyText = line.displayQty,
                        qty = line.qtyTotal,
                        price = line.price,
                        amount = round(line.qtyTotal * line.price.toDouble()).toLong().coerceAtLeast(0)
                    )
                }
                val rec = VoucherRecord(
                    no = nextNo.toString(),
                    name = c.name,
                    phone = c.phone,
                    date = batch.invoiceDate.ifBlank { todayText() },
                    total = total,
                    prev = prev,
                    nst = nst,
                    bal = total + prev - nst,
                    itemsSummary = c.lines.joinToString(" | ") { "${it.product} ${it.displayQty}" }.take(500),
                    items = recItems,
                    mode = "c"
                )
                // customer master ကိုပါ update လုပ်သည်
                _ui.update { s ->
                    val app = upsertCustomerByMode(s.app, "c", rec.name, rec.phone)
                        .let { a -> a.copy(history = upsertRecord(a.history, rec), lastNo = max(a.lastNo, nextNo)) }
                    s.copy(app = app)
                }
                nextNo++
                c.copy(status = "saved", message = "INV-${rec.no} သိမ်းပြီး")
            }
            val newBatch = batch.copy(customers = updatedCustomers)
            _ui.update { it.copy(autoBatch = newBatch) }
            repo.saveAutoBatch(newBatch)
            persistCurrentState()
            val saved = updatedCustomers.count { it.status == "saved" }
            msg("Customer voucher $saved စောင် ဖန်တီးပြီးပါပြီ")
        }
    }

    // -------------------- JPG export (UI က bitmap ပြန်ပို့ပေးမည်) --------------------
    suspend fun saveJpgBitmap(bitmap: Bitmap, filename: String): Result<String> {
        val res = ExportUtils.saveJpg(getApplication(), bitmap, filename)
        res.onSuccess { msg("JPG သိမ်းပြီးပါပြီ: $it") }.onFailure { msg(it.message ?: "JPG မသိမ်းနိုင်ပါ") }
        return res
    }

    // -------------------- Helpers for UI --------------------
    fun suggestionsFor(field: String, query: String, dealerMode: Boolean): List<String> {
        val q = query.trim().lowercase(Locale.ROOT)
        val source: List<String> = when (field) {
            "name" -> if (dealerMode) _ui.value.app.dealers.map { it.name } else _ui.value.app.customers.map { it.name }
            "itemCustomer" -> _ui.value.app.customers.map { it.name }
            "desc" -> if (dealerMode) _ui.value.app.dealerProducts.map { it.name } else _ui.value.app.products.map { it.name }
            else -> emptyList()
        }
        val filtered = if (q.isBlank()) source else source.filter { it.lowercase(Locale.ROOT).contains(q) }
        return filtered.distinct().take(8)
    }

    fun priceForProduct(name: String, dealerMode: Boolean): Long? {
        val list = if (dealerMode) _ui.value.app.dealerProducts else _ui.value.app.products
        return list.firstOrNull { it.name.equals(name.trim(), true) }?.defaultPrice
    }

    fun phoneForName(name: String, dealerMode: Boolean): String? {
        return if (dealerMode) _ui.value.app.dealers.firstOrNull { it.name.equals(name.trim(), true) }?.phone
        else _ui.value.app.customers.firstOrNull { it.name.equals(name.trim(), true) }?.phone
    }

    private fun maybeBackupReminder(state: AppState) {
        val hasData = state.history.isNotEmpty() || state.dealerHistory.isNotEmpty()
        val last = state.lastBackupMs
        val days14 = 14L * 24 * 60 * 60 * 1000
        if (hasData && (last == 0L || repo.nowMs() - last > days14)) {
            msg("Backup မယူတာ ကြာပြီ — More > Backup မှာ သိမ်းပါ")
        }
    }
}
