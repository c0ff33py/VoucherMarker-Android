package com.rainsunkist.vouchermaker.model

import kotlinx.serialization.Serializable

// ငွေတွက်ချက်မှုတွင် floating point အမှားအယွင်းမရှိစေရန် ကျပ်ငွေကို Long ဖြင့်သိမ်းသည်
@Serializable
data class Customer(val name: String = "", val phone: String = "")

@Serializable
data class Product(val name: String = "", val defaultPrice: Long = 0)

@Serializable
data class Dealer(val name: String = "", val phone: String = "")

// Voucher ထဲရှိ ပစ္စည်းတစ်ကြောင်းချင်းစီ၏ data model
@Serializable
data class VoucherItem(
    val customer: String = "",      // dealer mode တွင် item အလိုက် customer နာမည်
    val description: String = "",
    val qtyText: String = "",       // "40+50" / "30x2" စသည်ဖြင့် user ရိုက်ထားသော text
    val qty: Double = 0.0,          // တွက်ချက်ပြီးသား qty
    val price: Long = 0,            // တစ်ခုချင်းစျေးနှုန်း (ကျပ်)
    val amount: Long = 0            // qty * price
)

// သိမ်းဆည်းထားသော voucher မှတ်တမ်း (history + backup အတွက်)
@Serializable
data class VoucherRecord(
    val no: String = "",
    val name: String = "",
    val phone: String = "",
    val date: String = "",
    val total: Long = 0,
    val prev: Long = 0,             // ယခင်ကျန်ငွေ
    val nst: Long = 0,              // NST မှ ပေးရန်ကျန်
    val bal: Long = 0,              // ပေးရန်ကျန်ငွေ
    val itemsSummary: String = "",  // ဖော်ပြချက်အကျဉ်း (CSV/ပြသရန်)
    val items: List<VoucherItem> = emptyList(), // item အပြည့်အစုံ (ပြန်ဖွင့်နိုင်ရန်)
    val mode: String = "c"          // c = customer voucher, d = dealer list
)

@Serializable
data class WatermarkSettings(
    val enabled: Boolean = true,
    val type: String = "text",      // text | logo
    val text: String = "VOUCHER MAKER",
    val textColor: String = "#E87524",
    val opacity: Float = 7.5f,      // 1..20 (%)
    val size: Int = 30,             // px
    val position: String = "center" // center | diagonal
)

// App အချက်အလက်အားလုံးကို တစ်နေရာတည်း သိမ်းရန် state
@Serializable
data class AppState(
    val customers: List<Customer> = emptyList(),
    val products: List<Product> = emptyList(),          // ရောင်းစျေးစာရင်း
    val dealerProducts: List<Product> = emptyList(),    // ဒိုင်ဆီက ယူစျေးစာရင်း
    val dealers: List<Dealer> = emptyList(),
    val history: List<VoucherRecord> = emptyList(),    // vh (customer)
    val dealerHistory: List<VoucherRecord> = emptyList(), // vhd (dealer)
    val lastNo: Long = 1013,
    val lastNoDealer: Long = 0,
    val themeColor: String = "#E87524",
    val mode: String = "c",
    val logoBase64: String = "",
    val watermark: WatermarkSettings = WatermarkSettings(),
    val lastBackupMs: Long = 0L
)

// လက်ရှိ voucher ဖောင်၏ UI state (history ထဲမသိမ်းမီ)
data class VoucherDraft(
    val mode: String = "c",
    val invoiceNo: String = "",
    val date: String = "",
    val name: String = "",
    val phone: String = "",
    val previousDue: String = "",   // user ရိုက်ထားသော text
    val nstDue: String = "",
    val items: List<VoucherItem> = emptyList()
)

// Auto generate batch အတွက် model များ
@Serializable
data class DealerLineInput(
    val customer: String = "",
    val description: String = "",
    val qtyText: String = "",
    val unit: String = ""
)

@Serializable
data class AutoOutputLine(
    val key: String = "",
    val product: String = "",
    val unit: String = "",
    val merged: Boolean = false,
    val qtyTotal: Double = 0.0,
    val displayQty: String = "",
    val dealerPrices: String = "",
    val price: Long = 0
)

@Serializable
data class AutoCustomerDraft(
    val name: String = "",
    val phone: String = "",
    val lines: List<AutoOutputLine> = emptyList(),
    val previousDue: String = "",
    val nstDue: String = "",
    val approved: Boolean = false,
    val status: String = "pending", // pending | saved | failed
    val message: String = ""
)

@Serializable
data class AutoBatch(
    val dealerName: String = "",
    val invoiceDate: String = "",
    val customers: List<AutoCustomerDraft> = emptyList(),
    val createdAtMs: Long = 0L
)
