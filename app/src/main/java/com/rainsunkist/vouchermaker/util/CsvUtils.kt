package com.rainsunkist.vouchermaker.util

import com.rainsunkist.vouchermaker.model.VoucherItem
import com.rainsunkist.vouchermaker.model.VoucherRecord
import java.util.Locale
import kotlin.math.round

/**
 * CSV ဖိုင်များ ဖတ်/ရေးရာတွင် သုံးသော helper များ။
 *
 * မူလ HTML app က ထုတ်ပေးသော invoice_history.csv / dealer_history.csv
 * ပုံစံအတိုင်း ပြန်လည်ထည့်နိုင်ရန် ဒီနေရာတွင် parse လုပ်ပါသည်။
 */
object CsvUtils {

    private const val MAX_IMPORT_ROWS = 5000
    private const val MAX_ITEMS_PER_RECORD = 200

    /** RFC 4180 အတိုင်း quote/comma/newline ပါသော CSV ကို row များအဖြစ် ခွဲထုတ်သည်။ */
    fun parseRows(text: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val row = mutableListOf<String>()
        val cell = StringBuilder()
        var inQuotes = false
        var i = 0

        while (i < text.length) {
            val c = text[i]
            when {
                inQuotes -> {
                    if (c == '"') {
                        if (i + 1 < text.length && text[i + 1] == '"') {
                            cell.append('"')
                            i++
                        } else {
                            inQuotes = false
                        }
                    } else {
                        cell.append(c)
                    }
                }
                c == '"' -> inQuotes = true
                c == ',' -> {
                    row.add(cell.toString())
                    cell.clear()
                }
                c == '\r' -> Unit // CRLF ကို နောက်လာမည့် \n ဖြင့် ကိုင်တွယ်မည်
                c == '\n' -> {
                    row.add(cell.toString())
                    cell.clear()
                    rows.add(row.toList())
                    row.clear()
                }
                else -> cell.append(c)
            }
            i++
        }

        if (cell.isNotEmpty() || row.isNotEmpty()) {
            row.add(cell.toString())
            rows.add(row.toList())
        }
        return rows
    }

    /**
     * History CSV ကို VoucherRecord စာရင်းအဖြစ် ဖတ်သည်။
     * @param mode "c" = customer, "d" = dealer
     */
    fun parseHistoryCsv(text: String, mode: String): List<VoucherRecord> {
        val rows = parseRows(text.removePrefix("\uFEFF"))
        if (rows.isEmpty()) error("CSV ဖိုင် ဗလာဖြစ်နေပါသည်")

        // header row ကို ရှာသည် (No, Name ... ပါသော row)
        val headerIndex = rows.indexOfFirst { row ->
            val normalized = row.map { it.trim().lowercase(Locale.ROOT) }
            "no" in normalized && "name" in normalized
        }
        if (headerIndex < 0) {
            val first = rows.firstOrNull()?.joinToString(" ") { it.trim() }.orEmpty()
            if (first.contains("အမျိုးအစား") || first.contains("လချုပ်စာရင်း")) {
                error("Monthly Summary CSV ကို မှတ်တမ်းအဖြစ် ပြန်ထည့်၍ မရပါ။ invoice_history.csv သို့မဟုတ် dealer_history.csv ကို ရွေးပါ")
            }
            error("CSV header မမှန်ပါ — No,Name,Phone,Date,Total,Previous,NST,Balance,Items လိုအပ်ပါသည်")
        }

        val header = rows[headerIndex].map { it.trim().lowercase(Locale.ROOT) }
        fun indexOf(name: String): Int = header.indexOf(name)

        val noIdx = indexOf("no")
        val nameIdx = indexOf("name")
        val phoneIdx = indexOf("phone")
        val dateIdx = indexOf("date")
        val totalIdx = indexOf("total")
        val prevIdx = indexOf("previous")
        val nstIdx = indexOf("nst")
        val balIdx = indexOf("balance")
        val itemsIdx = indexOf("items")

        return rows.drop(headerIndex + 1)
            .asSequence()
            .mapNotNull { row ->
                fun cell(index: Int): String = if (index >= 0) row.getOrNull(index).orEmpty().trim() else ""

                val no = normalizeNo(cell(noIdx)).take(20)
                val name = cell(nameIdx).replace(Regex("\\s+"), " ").take(80)
                val phone = cell(phoneIdx).take(30)
                val date = cell(dateIdx).take(20)
                val itemsText = cell(itemsIdx)
                val items = parseItems(itemsText, mode)

                if (no.isBlank() && name.isBlank() && items.isEmpty() && cell(totalIdx).isBlank()) {
                    null
                } else {
                    val itemsTotal = items.sumOf { it.amount }
                    val total = if (cell(totalIdx).isBlank()) itemsTotal else parseMoney(cell(totalIdx))
                    val prev = parseMoney(cell(prevIdx))
                    val nst = parseMoney(cell(nstIdx))
                    val bal = if (cell(balIdx).isBlank()) total + prev - nst else parseMoney(cell(balIdx))
                    VoucherRecord(
                        no = no,
                        name = name,
                        phone = phone,
                        date = date,
                        total = total.coerceAtLeast(0),
                        prev = prev,
                        nst = nst,
                        bal = bal,
                        itemsSummary = itemsText.take(500),
                        items = items,
                        mode = mode
                    )
                }
            }
            .take(MAX_IMPORT_ROWS)
            .toList()
    }

    /**
     * VoucherRecord ကို မူလ app ရဲ့ Items ကော်လံပုံစံသို့ ပြန်ပြောင်းသည်။
     * ဥပမာ customer: "ဆန်း | 30x2 x 7000 ; ထောပတ် | 5 x 3000"
     * ဥပမာ dealer: "ဦးမောင် | ဆန်း | 30x2 x 7000"
     */
    fun recordToItemsText(record: VoucherRecord): String {
        if (record.items.isNotEmpty()) {
            return record.items.joinToString(" ; ") { item ->
                val prefix = if (record.mode == "d") "${item.customer} | " else ""
                val qty = item.qtyText.ifBlank { formatQty(item.qty) }
                "$prefix${item.description} | $qty x ${item.price}"
            }
        }
        return record.itemsSummary
    }

    /** Items ကော်လံ စာသားမှ ပစ္စည်းစာရင်းကို ပြန်ဖြည်သည်။ */
    fun parseItems(text: String, mode: String): List<VoucherItem> {
        if (text.isBlank()) return emptyList()
        return text.split(Regex("\\s*;\\s*"))
            .mapNotNull { segment ->
                val clean = segment.trim()
                if (clean.isBlank()) return@mapNotNull null
                val parts = clean.split("|").map { it.trim() }

                val customer: String
                val description: String
                val qtyPrice: String
                if (mode == "d" && parts.size >= 3) {
                    customer = parts[0]
                    description = parts[1]
                    qtyPrice = parts.drop(2).joinToString(" | ")
                } else if (parts.size >= 2) {
                    customer = ""
                    description = parts[0]
                    qtyPrice = parts.drop(1).joinToString(" | ")
                } else {
                    customer = ""
                    description = clean
                    qtyPrice = ""
                }

                // "30x2 x 7000" ကဲ့သို့ နောက်ဆုံး " x " ကို qty/price ခွဲသည်
                val separator = Regex("\\s+x\\s+", RegexOption.IGNORE_CASE)
                    .findAll(qtyPrice)
                    .lastOrNull()
                val qtyText: String
                val priceText: String
                if (separator != null) {
                    qtyText = qtyPrice.substring(0, separator.range.first).trim()
                    priceText = qtyPrice.substring(separator.range.last + 1).trim()
                } else {
                    qtyText = qtyPrice.trim()
                    priceText = ""
                }

                val qty = QtyParser.parse(qtyText).value ?: parseMoney(qtyText).toDouble()
                val price = parseMoney(priceText)
                VoucherItem(
                    customer = customer,
                    description = description,
                    qtyText = qtyText,
                    qty = qty,
                    price = price,
                    amount = round(qty * price).toLong().coerceAtLeast(0)
                )
            }
            .take(MAX_ITEMS_PER_RECORD)
    }
}
