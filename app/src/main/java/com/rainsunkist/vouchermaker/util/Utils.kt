package com.rainsunkist.vouchermaker.util

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.round

// မြန်မာဂဏန်းများကို အင်္ဂလိပ်ဂဏန်းသို့ ပြောင်းခြင်း
fun toLatinDigits(input: String): String = input
    .replace('၀', '0').replace('၁', '1').replace('၂', '2').replace('၃', '3').replace('၄', '4')
    .replace('၅', '5').replace('၆', '6').replace('၇', '7').replace('၈', '8').replace('၉', '9')

// စာသားထဲက ဂဏန်းကို Long အဖြစ် ဖတ်ခြင်း (comma/space များ ဖယ်ထုတ်)
fun parseMoney(text: String): Long {
    val clean = toLatinDigits(text).replace(",", "").replace(" ", "").trim()
    if (clean.isEmpty()) return 0L
    return clean.toDoubleOrNull()?.let { round(it).toLong() } ?: 0L
}

// ဂဏန်းကို 1,234 ပုံစံ format လုပ်ခြင်း
fun formatMoney(value: Long): String = if (value == 0L) "0" else String.format(Locale.US, "%,d", value)

// qty ကို လူဖတ်လွယ်အောင် format လုပ်ခြင်း (5.0 -> 5, 5.5 -> 5.5)
fun formatQty(value: Double): String {
    if (value.isNaN() || value.isInfinite()) return "0"
    val rounded = round(value * 100000.0) / 100000.0
    return if (rounded % 1.0 == 0.0) rounded.toLong().toString() else rounded.toString().trimEnd('0').trimEnd('.')
}

// ယနေ့ရက်စွဲကို dd/MM/yyyy format ဖြင့် ပြန်ပေးခြင်း
fun todayText(): String = LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))

// ဖိုင်နာမည်အတွက် မလိုလားအပ်သော စာလုံးများ ဖယ်ထုတ်ခြင်း (path traversal ကာကွယ်ရန်)
fun safeFileName(name: String, fallback: String = "voucher"): String {
    val cleaned = name.trim().replace(Regex("""[\\/:*?"<>|\n\r\t]"""), "_").take(80)
    val base = cleaned.ifBlank { fallback }
    return base
}

fun ensureJpgName(name: String): String {
    val safe = safeFileName(name)
    return if (safe.lowercase(Locale.ROOT).endsWith(".jpg")) safe else "$safe.jpg"
}

// Invoice number ကို သန့်စင်ခြင်း
fun normalizeNo(input: String): String = toLatinDigits(input).trim().filter { it.isDigit() || it == '-' || it == '/' }

fun pad2(n: Int): String = n.toString().padStart(2, '0')

// dd/MM/yyyy သို့ yyyy-MM-dd ကို yyyy-MM (monthly summary key) သို့ ပြောင်းခြင်း
fun monthKeyFromDate(raw: String): String {
    val s = toLatinDigits(raw).trim()
    val dmy = Regex("""^(\d{1,2})\D+(\d{1,2})\D+(\d{4})$""").find(s)
    if (dmy != null) return "${dmy.groupValues[3]}-${pad2(dmy.groupValues[2].toIntOrNull() ?: 0)}"
    val ymd = Regex("""^(\d{4})-(\d{1,2})-(\d{1,2})""").find(s)
    if (ymd != null) return "${ymd.groupValues[1]}-${pad2(ymd.groupValues[2].toIntOrNull() ?: 0)}"
    return ""
}

// yyyy-MM-dd (date picker) -> dd/MM/yyyy
fun isoToDisplay(iso: String): String {
    val m = Regex("""^(\d{4})-(\d{2})-(\d{2})$""").find(iso.trim()) ?: return iso
    return "${m.groupValues[3]}/${m.groupValues[2]}/${m.groupValues[1]}"
}

// dd/MM/yyyy -> yyyy-MM-dd
fun displayToIso(display: String): String {
    val m = Regex("""^(\d{1,2})\D+(\d{1,2})\D+(\d{4})$""").find(toLatinDigits(display).trim()) ?: return ""
    return "${m.groupValues[3]}-${pad2(m.groupValues[2].toIntOrNull() ?: 0)}-${pad2(m.groupValues[1].toIntOrNull() ?: 0)}"
}
