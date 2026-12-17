package com.rainsunkist.vouchermaker.ui.screens

import android.app.DatePickerDialog
import android.content.Context
import android.graphics.Bitmap
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rainsunkist.vouchermaker.model.VoucherItem
import com.rainsunkist.vouchermaker.ui.AppViewModel
import com.rainsunkist.vouchermaker.ui.UiState
import com.rainsunkist.vouchermaker.ui.parseColorSafe
import com.rainsunkist.vouchermaker.util.displayToIso
import com.rainsunkist.vouchermaker.util.formatMoney
import com.rainsunkist.vouchermaker.util.isoToDisplay
import com.rainsunkist.vouchermaker.util.parseMoney
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

@Composable
fun DateField(label: String, value: String, onChange: (String) -> Unit) {
    val ctx = LocalContext.current
    val iso = displayToIso(value)
    val date = runCatching { LocalDate.parse(iso) }.getOrElse { LocalDate.now() }
    OutlinedButton(onClick = {
        // Date picker ဖြင့် ရက်စွဲရွေးနိုင်သည်
        DatePickerDialog(ctx, { _, y, m, d ->
            val picked = LocalDate.of(y, m + 1, d)
            onChange(isoToDisplay(picked.toString()))
        }, date.year, date.monthValue - 1, date.dayOfMonth).show()
    }, modifier = Modifier.fillMaxWidth()) {
        Text("$label: ${value.ifBlank { "ရွေးပါ" }}")
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuggestField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    suggestions: List<String>,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded && suggestions.isNotEmpty(), onExpandedChange = { expanded = it }, modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = { onValueChange(it); expanded = true },
            label = { Text(label) },
            modifier = Modifier.menuAnchor().fillMaxWidth(),
            singleLine = true
        )
        ExposedDropdownMenu(expanded = expanded && suggestions.isNotEmpty(), onDismissRequest = { expanded = false }) {
            suggestions.forEach { s ->
                DropdownMenuItem(text = { Text(s) }, onClick = { onValueChange(s); expanded = false })
            }
        }
    }
}

@Composable
fun ItemRow(
    index: Int,
    item: VoucherItem,
    dealerMode: Boolean,
    vm: AppViewModel,
    onChange: (VoucherItem) -> Unit,
    onDelete: () -> Unit
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("#${index + 1}", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, contentDescription = "delete") }
            }
            if (dealerMode) {
                // Dealer mode တွင် item တိုင်းအတွက် customer နာမည် ပါနိုင်သည်
                SuggestField(
                    label = "Customer (item)",
                    value = item.customer,
                    onValueChange = { onChange(item.copy(customer = it)) },
                    suggestions = vm.suggestionsFor("itemCustomer", item.customer, true)
                )
            }
            SuggestField(
                label = "Description",
                value = item.description,
                onValueChange = { v ->
                    val price = vm.priceForProduct(v, dealerMode)
                    onChange(item.copy(description = v, price = if (item.price == 0L && price != null) price else item.price))
                },
                suggestions = vm.suggestionsFor("desc", item.description, dealerMode)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = item.qtyText,
                    onValueChange = { onChange(item.copy(qtyText = it)) },
                    label = { Text("Qty (40+50/30x2)") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = if (item.price == 0L) "" else item.price.toString(),
                    onValueChange = { v -> onChange(item.copy(price = parseMoney(v))) },
                    label = { Text("Price") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }
            Text("Amount: ${formatMoney(item.amount)} Ks", fontWeight = FontWeight.SemiBold)
        }
    }
}

// Auto batch panel: dealer rows မှ customer voucher များ အလိုအလျောက် ဖန်တီးခြင်း
@Composable
fun AutoBatchPanel(state: UiState, vm: AppViewModel, onClose: () -> Unit) {
    val batch = state.autoBatch ?: return
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Auto Generate (Customer Vouchers)", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                TextButton(onClick = onClose) { Text("ပိတ်") }
            }
            Text("Dealer: ${batch.dealerName} • Date: ${batch.invoiceDate}")
            batch.customers.forEachIndexed { ci, c ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(c.name, fontWeight = FontWeight.SemiBold)
                        OutlinedTextField(value = c.phone, onValueChange = { v -> vm.updateAutoCustomer(ci) { it.copy(phone = v) } }, label = { Text("Phone") }, singleLine = true)
                        c.lines.forEachIndexed { li, line ->
                            Column(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                                Text("${line.product} (${line.displayQty})${if (line.merged) " [merged]" else ""}", fontSize = 13.sp)
                                OutlinedTextField(
                                    value = if (line.price == 0L) "" else line.price.toString(),
                                    onValueChange = { v -> vm.updateAutoLine(ci, li) { it.copy(price = parseMoney(v)) } },
                                    label = { Text("စျေးနှုန်း") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = c.previousDue, onValueChange = { v -> vm.updateAutoCustomer(ci) { it.copy(previousDue = v) } }, label = { Text("ယခင်ကျန်") }, modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(value = c.nstDue, onValueChange = { v -> vm.updateAutoCustomer(ci) { it.copy(nstDue = v) } }, label = { Text("NST") }, modifier = Modifier.weight(1f), singleLine = true)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = c.approved, onCheckedChange = { checked -> vm.updateAutoCustomer(ci) { it.copy(approved = checked) } })
                            Text("Approve")
                            Spacer(Modifier.width(8.dp))
                            Text(c.message, color = if (c.status == "saved") Color(0xFF23845B) else MaterialTheme.colorScheme.error, fontSize = 12.sp)
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { vm.generateAutoVouchers() }) { Text("Generate/Save") }
                OutlinedButton(onClick = { vm.clearAutoBatch(); onClose() }) { Text("Clear") }
            }
        }
    }
}

// Voucher ကို bitmap အဖြစ် render လုပ်သည် (JPG export အတွက်)
suspend fun renderVoucherBitmap(context: Context, state: UiState): Bitmap = withContext(Dispatchers.Main) {
    val widthPx = 1080 // export အရည်အသွေးအတွက် fixed width
    val composeView = ComposeView(context).apply {
        layoutParams = FrameLayout.LayoutParams(widthPx, ViewGroup.LayoutParams.WRAP_CONTENT)
        setContent {
            MaterialTheme {
                VoucherPrintable(state = state)
            }
        }
    }
    val widthSpec = android.view.View.MeasureSpec.makeMeasureSpec(widthPx, android.view.View.MeasureSpec.EXACTLY)
    val heightSpec = android.view.View.MeasureSpec.makeMeasureSpec(0, android.view.View.MeasureSpec.UNSPECIFIED)
    composeView.measure(widthSpec, heightSpec)
    val h = composeView.measuredHeight.coerceAtLeast(1)
    composeView.layout(0, 0, widthPx, h)
    val bitmap = Bitmap.createBitmap(widthPx, h, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    canvas.drawColor(android.graphics.Color.WHITE)
    composeView.draw(canvas)
    bitmap
}

// Printable voucher composable (export နှင့် preview အတွက် သုံးနိုင်)
@Composable
fun VoucherPrintable(state: UiState) {
    val draft = state.draft
    val theme = parseColorSafe(state.app.themeColor, Color(0xFFE87524))
    val wm = state.app.watermark
    val total = draft.items.sumOf { it.amount }
    val prev = parseMoney(draft.previousDue)
    val nst = parseMoney(draft.nstDue)
    val bal = total + prev - nst

    Box(Modifier.fillMaxWidth().background(Color.White).padding(16.dp)) {
        // watermark overlay
        if (wm.enabled) {
            val alpha = (wm.opacity / 100f).coerceIn(0.01f, 0.2f)
            Box(Modifier.matchParentSize(), contentAlignment = Alignment.Center) {
                if (wm.type == "text") {
                    Text(
                        text = wm.text,
                        color = parseColorSafe(wm.textColor, theme),
                        fontSize = wm.size.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .alpha(alpha)
                            .then(if (wm.position == "diagonal") Modifier.rotate(-25f) else Modifier)
                    )
                } else {
                    // Logo watermark: base64 logo ကို decode ပြီး ပြသသည် (မရှိရင် text fallback)
                    val logoBitmap = remember(state.app.logoBase64) {
                        runCatching {
                            val bytes = android.util.Base64.decode(state.app.logoBase64, android.util.Base64.DEFAULT)
                            android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                        }.getOrNull()
                    }
                    if (logoBitmap != null) {
                        androidx.compose.foundation.Image(
                            bitmap = logoBitmap,
                            contentDescription = "watermark logo",
                            modifier = Modifier.size((wm.size * 4).dp).alpha(alpha).then(if (wm.position == "diagonal") Modifier.rotate(-25f) else Modifier)
                        )
                    } else {
                        Text(wm.text, color = theme, fontSize = wm.size.sp, modifier = Modifier.alpha(alpha))
                    }
                }
            }
        }

        Column(Modifier.fillMaxWidth().border(2.dp, theme, RoundedCornerShape(10.dp)).padding(16.dp)) {
            // Logo (ရွေးထားပါက) နှင့် voucher အမျိုးအစား ခေါင်းစဉ်
            val headerLogo = remember(state.app.logoBase64) {
                runCatching {
                    if (state.app.logoBase64.isBlank()) null else {
                        val bytes = android.util.Base64.decode(state.app.logoBase64, android.util.Base64.DEFAULT)
                        android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                    }
                }.getOrNull()
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (headerLogo != null) {
                    androidx.compose.foundation.Image(
                        bitmap = headerLogo,
                        contentDescription = "logo",
                        modifier = Modifier.size(56.dp).padding(end = 8.dp)
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text("VOUCHER", color = theme, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                    Text(if (draft.mode == "d") "Dealer Purchase List" else "Customer Voucher", color = theme)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    Text("Name: ${draft.name}", fontWeight = FontWeight.SemiBold)
                    Text("Phone: ${draft.phone}")
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Date: ${draft.date}")
                    Text("INV: ${draft.invoiceNo}", fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(10.dp))
            // table header
            Row(Modifier.fillMaxWidth().background(theme).padding(6.dp)) {
                Text("No", color = Color.White, modifier = Modifier.width(34.dp), fontSize = 12.sp)
                if (draft.mode == "d") Text("Customer", color = Color.White, modifier = Modifier.weight(0.8f), fontSize = 12.sp)
                Text("Description", color = Color.White, modifier = Modifier.weight(1.4f), fontSize = 12.sp)
                Text("Qty", color = Color.White, modifier = Modifier.width(56.dp), fontSize = 12.sp)
                Text("Price", color = Color.White, modifier = Modifier.width(72.dp), fontSize = 12.sp)
                Text("Amount", color = Color.White, modifier = Modifier.width(80.dp), fontSize = 12.sp)
            }
            draft.items.forEachIndexed { i, item ->
                val show = item.description.isNotBlank() || item.qtyText.isNotBlank() || item.amount > 0L || item.customer.isNotBlank()
                if (show || i < 3) {
                    Row(Modifier.fillMaxWidth().border(0.5.dp, Color(0xFFCCCCCC)).padding(6.dp)) {
                        Text("${i + 1}", modifier = Modifier.width(34.dp), fontSize = 12.sp)
                        if (draft.mode == "d") Text(item.customer, modifier = Modifier.weight(0.8f), fontSize = 12.sp)
                        Text(item.description, modifier = Modifier.weight(1.4f), fontSize = 12.sp)
                        Text(item.qtyText, modifier = Modifier.width(56.dp), fontSize = 12.sp)
                        Text(if (item.price == 0L) "" else formatMoney(item.price), modifier = Modifier.width(72.dp), fontSize = 12.sp)
                        Text(if (item.amount == 0L) "" else formatMoney(item.amount), modifier = Modifier.width(80.dp), fontSize = 12.sp)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Column(Modifier.align(Alignment.End).widthIn(min = 220.dp).border(1.dp, Color(0xFF444444), RoundedCornerShape(6.dp))) {
                TotalRow("စုစုပေါင်း", total)
                TotalRow("ယခင်ကျန်ငွေ", prev)
                TotalRow("NSTမှ ပေးရန်ကျန်ငွေ", nst)
                TotalRow("ပေးရန်ကျန်ငွေ", bal, bold = true)
            }
            Spacer(Modifier.height(10.dp))
            Text("ယုံကြည်စွာ ဝယ်ယူအားပေးမှုအတွက် ကျေးဇူးအထူးတင်ပါသည်။", fontSize = 12.sp)
        }
    }
}

@Composable
private fun TotalRow(label: String, value: Long, bold: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, fontSize = 12.sp)
        Text(formatMoney(value), fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, fontSize = 12.sp)
    }
}
