package com.rainsunkist.vouchermaker.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rainsunkist.vouchermaker.model.VoucherRecord
import com.rainsunkist.vouchermaker.ui.AppViewModel
import com.rainsunkist.vouchermaker.ui.UiState
import com.rainsunkist.vouchermaker.util.formatMoney
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun HistoryScreen(state: UiState, vm: AppViewModel) {
    var tab by remember { mutableIntStateOf(0) } // 0=invoices,1=monthly
    var month by remember { mutableStateOf(LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"))) }
    val exportCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) vm.exportMonthlyCsv(uri, month)
    }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("မှတ်တမ်း", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Invoices") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Monthly") })
        }
        if (tab == 0) {
            val list = (state.app.history + state.app.dealerHistory).sortedByDescending { it.date + it.no.padStart(10, '0') }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (list.isEmpty()) item { Text("မှတ်တမ်း မရှိသေးပါ") }
                items(list) { r -> HistoryRow(r, onOpen = { vm.loadRecord(r) }, onDelete = { vm.deleteRecord(r.mode, r.no) }) }
            }
        } else {
            OutlinedTextField(value = month, onValueChange = { month = it }, label = { Text("လ (YYYY-MM)") }, modifier = Modifier.fillMaxWidth())
            val data = vm.monthlyData(month)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Card { Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("ဒိုင်ဝယ်ယူမှု: ${formatMoney(data.purchaseTotal)} Ks (${data.purchases.size})")
                        Text("Customer ရောင်းချမှု: ${formatMoney(data.saleTotal)} Ks (${data.sales.size})")
                        Text("ကွာခြားချက်: ${formatMoney(data.difference)} Ks", fontWeight = FontWeight.SemiBold)
                    } }
                }
                item { Button(onClick = { exportCsv.launch("monthly_summary_$month.csv") }) { Text("Monthly CSV ထုတ်မယ်") } }
                item { Text("ဒိုင်အလိုက် ဝယ်ယူမှု", fontWeight = FontWeight.SemiBold) }
                if (data.purchaseGroups.isEmpty()) item { Text("မရှိပါ") }
                items(data.purchaseGroups) { g -> GroupRow(g.name, g.count, g.total) }
                item { Text("Customer အလိုက် ရောင်းချမှု", fontWeight = FontWeight.SemiBold) }
                if (data.saleGroups.isEmpty()) item { Text("မရှိပါ") }
                items(data.saleGroups) { g -> GroupRow(g.name, g.count, g.total) }
            }
        }
    }
}

@Composable
private fun HistoryRow(r: VoucherRecord, onOpen: () -> Unit, onDelete: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("${r.name.ifBlank { "အမည်မရှိ" }}  •  INV-${r.no}", fontWeight = FontWeight.SemiBold)
            Text("${r.date} • ${if (r.mode == "d") "Dealer" else "Customer"} • ${formatMoney(r.total)} Ks")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onOpen) { Text("ဖွင့်") }
                OutlinedButton(onClick = onDelete) { Text("ဖျက်") }
            }
        }
    }
}

@Composable
private fun GroupRow(name: String, count: Int, total: Long) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Column { Text(name, fontWeight = FontWeight.Medium); Text("$count စောင်") }
            Text("${formatMoney(total)} Ks", fontWeight = FontWeight.SemiBold)
        }
    }
}
