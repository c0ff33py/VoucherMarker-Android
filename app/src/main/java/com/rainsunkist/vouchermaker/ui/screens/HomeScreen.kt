package com.rainsunkist.vouchermaker.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rainsunkist.vouchermaker.ui.AppViewModel
import com.rainsunkist.vouchermaker.ui.UiState
import com.rainsunkist.vouchermaker.util.formatMoney
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun HomeScreen(state: UiState, vm: AppViewModel) {
    // လက်ရှိလ၏ summary ကို တွက်ပြသည်
    val month = remember { LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM")) }
    val data = remember(state.app.history, state.app.dealerHistory, month) { vm.monthlyData(month) }
    val recent = (state.app.history + state.app.dealerHistory)
        .sortedWith(compareByDescending<com.rainsunkist.vouchermaker.model.VoucherRecord> { it.date }.thenByDescending { it.no.toLongOrNull() ?: 0L })
        .take(5)

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Voucher Maker", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Offline Android • Kotlin + Jetpack Compose", style = MaterialTheme.typography.bodySmall)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard("ရောင်းရငွေ", formatMoney(data.saleTotal) + " Ks", Modifier.weight(1f))
                StatCard("ဝယ်ငွေ", formatMoney(data.purchaseTotal) + " Ks", Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard("ကွာခြားချက်", formatMoney(data.difference) + " Ks", Modifier.weight(1f))
                StatCard("Voucher", (data.sales.size + data.purchases.size).toString(), Modifier.weight(1f))
            }
        }
        item {
            Button(onClick = { vm.selectTab(1) }, modifier = Modifier.fillMaxWidth()) { Text("Voucher အသစ် ဖန်တီးမယ်") }
        }
        item { Text("နောက်ဆုံး မှတ်တမ်းများ", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
        if (recent.isEmpty()) {
            item { Text("မှတ်တမ်း မရှိသေးပါ") }
        } else {
            items(recent) { r ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text("${r.name.ifBlank { "အမည်မရှိ" }}  •  INV-${r.no}", fontWeight = FontWeight.SemiBold)
                        Text("${r.date} • ${if (r.mode == "d") "Dealer" else "Customer"} • ${formatMoney(r.total)} Ks")
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier) {
        Column(Modifier.padding(12.dp)) {
            Text(title, style = MaterialTheme.typography.bodySmall)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}
