package com.rainsunkist.vouchermaker.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.ContextCompat
import androidx.compose.ui.unit.dp
import com.rainsunkist.vouchermaker.model.VoucherItem
import com.rainsunkist.vouchermaker.ui.AppViewModel
import com.rainsunkist.vouchermaker.ui.UiState
import com.rainsunkist.vouchermaker.util.displayToIso
import com.rainsunkist.vouchermaker.util.formatMoney
import com.rainsunkist.vouchermaker.util.isoToDisplay
import com.rainsunkist.vouchermaker.util.parseMoney
import com.rainsunkist.vouchermaker.util.safeFileName
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun VoucherScreen(state: UiState, vm: AppViewModel) {
    val draft = state.draft
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var exporting by remember { mutableStateOf(false) }
    var showAuto by remember { mutableStateOf(state.autoBatch != null) }
    // 0 = ရေးသားရန် form, 1 = live preview
    var previewTab by remember { mutableStateOf(false) }

    // JPG export: native Canvas ဖြင့် bitmap ဆွဲပြီး Downloads ထဲ သိမ်းသည်
    fun doExportJpg() {
        if (exporting) return
        exporting = true
        scope.launch {
            try {
                val bitmap = renderVoucherBitmap(ctx, state)
                val name = safeFileName("voucher_${draft.invoiceNo.ifBlank { "draft" }}") + ".jpg"
                vm.saveJpgBitmap(bitmap, name)
                // memory leak မဖြစ်အောင် recycle လုပ်သည်
                bitmap.recycle()
            } catch (e: Exception) {
                vm.showMessage("JPG မထုတ်နိုင်ပါ: ${e.message ?: "Unknown error"}")
            } finally {
                exporting = false
            }
        }
    }

    // Android 9 နှင့် အောက်တွင် public Downloads ထဲ သိမ်းရန် storage permission တောင်းသည်
    val storagePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) doExportJpg()
        else vm.showMessage("JPG သိမ်းရန် Storage permission ခွင့်ပြုပေးပါ")
    }

    fun exportJpg() {
        val needPermission = Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.WRITE_EXTERNAL_STORAGE) !=
            PackageManager.PERMISSION_GRANTED
        if (needPermission) {
            storagePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            doExportJpg()
        }
    }

    Column(Modifier.fillMaxSize()) {
        // Form နှင့် တိုက်ရိုက် Preview ကြားပြောင်းရန် tab များ
        TabRow(selectedTabIndex = if (previewTab) 1 else 0) {
            Tab(
                selected = !previewTab,
                onClick = { previewTab = false },
                text = { Text("ရေးသားရန်") }
            )
            Tab(
                selected = previewTab,
                onClick = { previewTab = true },
                text = { Text("Preview") }
            )
        }

        if (previewTab) {
            // ရေးလက်စ voucher ကို ချက်ချင်း အသက်ဝင်ပြသည့် preview
            LazyColumn(
                Modifier.fillMaxSize().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text("Invoice Preview", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "ရေးလက်စ အချက်အလက်များနှင့် ပစ္စည်းစာရင်းများ အလိုအလျောက် ပြောင်းလဲပြပါသည်",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                item {
                    Card(Modifier.fillMaxWidth()) {
                        VoucherPrintable(state)
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { previewTab = false }, modifier = Modifier.weight(1f)) {
                            Text("ပြန်ပြင်မယ်")
                        }
                        Button(onClick = { exportJpg() }, enabled = !exporting, modifier = Modifier.weight(1f)) {
                            Text(if (exporting) "Export..." else "JPG Export")
                        }
                    }
                }
            }
        } else {
        LazyColumn(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Text("Voucher", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = draft.mode == "c", onClick = { vm.switchMode("c") }, label = { Text("Customer") })
                    FilterChip(selected = draft.mode == "d", onClick = { vm.switchMode("d") }, label = { Text("Dealer") })
                    if (draft.mode == "d") {
                        OutlinedButton(onClick = { vm.startAutoBatchFromDraft(); showAuto = true }) { Text("Auto Generate") }
                    }
                }
            }

            // အခြေခံအချက်အလက်များ
            item {
                Card { Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = draft.invoiceNo, onValueChange = { v -> vm.updateDraft { it.copy(invoiceNo = v) } }, label = { Text("Invoice No") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    DateField(label = "Date", value = draft.date, onChange = { v -> vm.updateDraft { it.copy(date = v) } })
                    SuggestField(
                        label = if (draft.mode == "d") "Dealer Name" else "Customer Name",
                        value = draft.name,
                        onValueChange = { v ->
                            vm.updateDraft { it.copy(name = v) }
                            val phone = vm.phoneForName(v, draft.mode == "d")
                            if (!phone.isNullOrBlank()) vm.updateDraft { it.copy(phone = phone) }
                        },
                        suggestions = vm.suggestionsFor("name", draft.name, draft.mode == "d")
                    )
                    OutlinedTextField(value = draft.phone, onValueChange = { v -> vm.updateDraft { it.copy(phone = v) } }, label = { Text("Phone") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                } }
            }

            item { Text("ပစ္စည်းများ", fontWeight = FontWeight.SemiBold) }

            // item rows
            itemsIndexed(draft.items, key = { i, _ -> i }) { index, item ->
                ItemRow(
                    index = index,
                    item = item,
                    dealerMode = draft.mode == "d",
                    vm = vm,
                    onChange = { newItem -> vm.updateItem(index) { newItem } },
                    onDelete = { vm.removeRow(index) }
                )
            }

            item {
                OutlinedButton(onClick = { vm.addRow() }) { Icon(Icons.Default.Add, null); Spacer(Modifier.width(6.dp)); Text("Row ထည့်") }
            }

            // totals
            item {
                Card { Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val total = vm.draftTotal(draft)
                    val balance = vm.draftBalance(draft)
                    Text("စုစုပေါင်း: ${formatMoney(total)} Ks", fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = draft.previousDue, onValueChange = { v -> vm.updateDraft { it.copy(previousDue = v) } }, label = { Text("ယခင်ကျန်ငွေ") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = draft.nstDue, onValueChange = { v -> vm.updateDraft { it.copy(nstDue = v) } }, label = { Text("NST မှ ပေးရန်ကျန်") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Text("ပေးရန်ကျန်ငွေ: ${formatMoney(balance)} Ks", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                } }
            }

            // actions
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = { vm.saveCurrentVoucher() }, modifier = Modifier.weight(1f)) { Text("Save") }
                    OutlinedButton(onClick = { exportJpg() }, enabled = !exporting, modifier = Modifier.weight(1f)) { Text(if (exporting) "Export..." else "JPG Export") }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { previewTab = true }, modifier = Modifier.fillMaxWidth()) { Text("Preview ကြည့်မယ်") }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { vm.clearDraft() }, modifier = Modifier.fillMaxWidth()) { Text("အသစ်ရှင်းမယ်") }
            }

            // Auto batch panel (dealer mode)
            if (draft.mode == "d" && state.autoBatch != null && showAuto) {
                item { AutoBatchPanel(state, vm, onClose = { showAuto = false }) }
            }
        }
        }
    }
}
