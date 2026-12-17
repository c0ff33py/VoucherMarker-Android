package com.rainsunkist.vouchermaker.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.*
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rainsunkist.vouchermaker.model.WatermarkSettings
import com.rainsunkist.vouchermaker.ui.AppViewModel
import com.rainsunkist.vouchermaker.ui.UiState
import com.rainsunkist.vouchermaker.util.formatMoney
import com.rainsunkist.vouchermaker.util.parseMoney

@Composable
fun MoreScreen(state: UiState, vm: AppViewModel) {
    var section by remember { mutableStateOf("menu") } // menu|master|backup|watermark|theme
    val app = state.app

    // Backup/restore launchers (SAF - permission မလို)
    val backupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) vm.exportBackup(uri)
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importBackup(uri)
    }
    val logoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) vm.importLogo(uri)
    }
    val csvCustomerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) vm.exportHistoryCsv(uri, dealerMode = false)
    }
    val csvDealerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) vm.exportHistoryCsv(uri, dealerMode = true)
    }
    val importCustomerCsvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importHistoryCsv(uri, dealerMode = false)
    }
    val importDealerCsvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importHistoryCsv(uri, dealerMode = true)
    }

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text("More / Settings", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            if (section != "menu") TextButton(onClick = { section = "menu" }) { Text("← Back") }
        }

        if (section == "menu") {
            item { MenuBtn("စာရင်းစီမံ (Customers/Products/Dealers)") { section = "master" } }
            item { MenuBtn("Backup / Restore / CSV") { section = "backup" } }
            item { MenuBtn("Watermark Settings") { section = "watermark" } }
            item { MenuBtn("Theme Color") { section = "theme" } }
            item {
                Card { Column(Modifier.padding(12.dp)) {
                    Text("Logo", fontWeight = FontWeight.SemiBold)
                    Text(if (app.logoBase64.isBlank()) "Logo မရှိသေးပါ" else "Logo သိမ်းထားပြီး")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { logoLauncher.launch("image/*") }) { Text("Logo ရွေးမယ်") }
                        OutlinedButton(onClick = { vm.clearLogo() }, enabled = app.logoBase64.isNotBlank()) { Text("ဖျက်") }
                    }
                } }
            }
        }

        if (section == "master") {
            item { Text("Master Data", fontWeight = FontWeight.SemiBold) }
            item { MasterEditor(title = "Customers (ဝယ်သူ)", placeholderName = "နာမည်", placeholder2 = "ဖုန်း",
                items = app.customers.map { it.name to it.phone },
                onAdd = { n, p -> vm.addCustomer(n, p) }, onDelete = { vm.deleteCustomer(it) }) }
            item { MasterEditor(title = "Products (ရောင်းစျေး)", placeholderName = "ပစ္စည်း", placeholder2 = "စျေး",
                items = app.products.map { it.name to if (it.defaultPrice == 0L) "" else it.defaultPrice.toString() },
                onAdd = { n, p -> vm.addProduct(n, parseMoney(p), dealerMode = false) }, onDelete = { vm.deleteProduct(it, false) }) }
            item { MasterEditor(title = "Dealer Products (ဒိုင်ယူစျေး)", placeholderName = "ပစ္စည်း", placeholder2 = "စျေး",
                items = app.dealerProducts.map { it.name to if (it.defaultPrice == 0L) "" else it.defaultPrice.toString() },
                onAdd = { n, p -> vm.addProduct(n, parseMoney(p), dealerMode = true) }, onDelete = { vm.deleteProduct(it, true) }) }
            item { MasterEditor(title = "Dealers (ဒိုင်)", placeholderName = "နာမည်", placeholder2 = "ဖုန်း",
                items = app.dealers.map { it.name to it.phone },
                onAdd = { n, p -> vm.addDealer(n, p) }, onDelete = { vm.deleteDealer(it) }) }
        }

        if (section == "backup") {
            item { Text("Backup/Restore", fontWeight = FontWeight.SemiBold) }
            item { Text("အချက်အလက်များကို device ထဲတွင် offline သိမ်းထားပါသည်။ Backup ကို JSON ဖိုင်အဖြစ် export လုပ်နိုင်ပါသည်။ အရင် HTML app က Backup JSON ဖိုင်ကိုလည်း ပြန်ထည့်နိုင်ပါသည်။") }
            item { Button(onClick = { backupLauncher.launch("voucher_backup.json") }, modifier = Modifier.fillMaxWidth()) { Text("Backup သိမ်းမယ် (JSON)") } }
            item { OutlinedButton(onClick = { restoreLauncher.launch(arrayOf("application/json", "text/*", "application/octet-stream")) }, modifier = Modifier.fillMaxWidth()) { Text("JSON Backup ပြန်ထည့်မယ်") } }
            item { HorizontalDivider() }
            item { Text("CSV မှတ်တမ်း ပြန်ထည့်ရန်", fontWeight = FontWeight.SemiBold) }
            item {
                Text(
                    "အရင် app က ထုတ်ထားတဲ့ invoice_history.csv (Customer) သို့မဟုတ် dealer_history.csv (Dealer) ဖိုင်ကို ရွေးပါ။ " +
                        "မှတ်တမ်းအသစ်များ ပေါင်းထည့်ပြီး နံပါတ်တူရှိပါက အစားထိုးပေးပါမည်။",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            item {
                OutlinedButton(
                    onClick = {
                        importCustomerCsvLauncher.launch(
                            arrayOf("text/*", "application/csv", "application/vnd.ms-excel", "application/octet-stream")
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("invoice_history.csv ပြန်ထည့် (Customer)") }
            }
            item {
                OutlinedButton(
                    onClick = {
                        importDealerCsvLauncher.launch(
                            arrayOf("text/*", "application/csv", "application/vnd.ms-excel", "application/octet-stream")
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("dealer_history.csv ပြန်ထည့် (Dealer)") }
            }
            item { HorizontalDivider() }
            item { Text("မှတ်တမ်း CSV ထုတ်ရန်", fontWeight = FontWeight.SemiBold) }
            item { OutlinedButton(onClick = { csvCustomerLauncher.launch("invoice_history.csv") }, modifier = Modifier.fillMaxWidth()) { Text("Customer History CSV") } }
            item { OutlinedButton(onClick = { csvDealerLauncher.launch("dealer_history.csv") }, modifier = Modifier.fillMaxWidth()) { Text("Dealer History CSV") } }
            item {
                val last = app.lastBackupMs
                val txt = if (last == 0L) "မလုပ်ရသေးပါ" else java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US).format(java.util.Date(last))
                Text("နောက်ဆုံး Backup: $txt")
            }
        }

        if (section == "watermark") {
            item { Text("Watermark", fontWeight = FontWeight.SemiBold) }
            item { WatermarkEditor(app.watermark, onSave = { vm.setWatermark(it) }, onReset = { vm.resetWatermark() }) }
        }

        if (section == "theme") {
            item { Text("Theme Color", fontWeight = FontWeight.SemiBold) }
            item {
                val colors = listOf("#E87524", "#8b1a1a", "#2457a6", "#24734b", "#7040a0", "#087f8c", "#333333", "#b83268")
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    colors.chunked(4).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { c ->
                                OutlinedButton(onClick = { vm.setTheme(c) }) { Text(c) }
                            }
                        }
                    }
                    Text("လက်ရှိ: ${app.themeColor}")
                }
            }
        }
    }
}

@Composable
private fun MenuBtn(text: String, onClick: () -> Unit) {
    // Card ကို click လုပ်နိုင်အောင် modifier ဖြင့် သတ်မှတ်သည် (experimental overload မသုံး)
    Card(modifier = Modifier.fillMaxWidth().clickable { onClick() }) {
        Text(text, modifier = Modifier.padding(16.dp))
    }
}

@Composable
private fun MasterEditor(
    title: String,
    placeholderName: String,
    placeholder2: String,
    items: List<Pair<String, String>>,
    onAdd: (String, String) -> Unit,
    onDelete: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var second by remember { mutableStateOf("") }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(placeholderName) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = second, onValueChange = { second = it }, label = { Text(placeholder2) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Button(onClick = { onAdd(name, second); name = ""; second = "" }) { Text("Add") }
            items.forEach { (n, p) ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (p.isBlank()) n else "$n  ($p)", modifier = Modifier.weight(1f))
                    TextButton(onClick = { onDelete(n) }) { Text("Delete") }
                }
            }
        }
    }
}

@Composable
private fun WatermarkEditor(wm: WatermarkSettings, onSave: (WatermarkSettings) -> Unit, onReset: () -> Unit) {
    // local editable copy (UI မှာ ချက်ချင်း ပြင်နိုင်ရန်)
    var enabled by remember(wm) { mutableStateOf(wm.enabled) }
    var type by remember(wm) { mutableStateOf(wm.type) }
    var text by remember(wm) { mutableStateOf(wm.text) }
    var color by remember(wm) { mutableStateOf(wm.textColor) }
    var opacity by remember(wm) { mutableFloatStateOf(wm.opacity) }
    var size by remember(wm) { mutableIntStateOf(wm.size) }
    var position by remember(wm) { mutableStateOf(wm.position) }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = enabled, onCheckedChange = { enabled = it }); Text("Watermark ဖွင့်မယ်")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = type == "text", onClick = { type = "text" }, label = { Text("Text") })
                FilterChip(selected = type == "logo", onClick = { type = "logo" }, label = { Text("Logo") })
            }
            if (type == "text") {
                OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Watermark text") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = color, onValueChange = { color = it }, label = { Text("Text color (#RRGGBB)") }, modifier = Modifier.fillMaxWidth())
            } else {
                Text("Logo watermark သုံးရန် More > Logo ကို အရင်ရွေးပါ (မရွေးထားရင် text fallback ပြမည်)")
            }
            Text("Opacity: ${opacity.toInt()}%")
            Slider(value = opacity, onValueChange = { opacity = it }, valueRange = 1f..20f)
            Text("Size: $size px")
            Slider(value = size.toFloat(), onValueChange = { size = it.toInt() }, valueRange = 18f..80f)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = position == "center", onClick = { position = "center" }, label = { Text("Center") })
                FilterChip(selected = position == "diagonal", onClick = { position = "diagonal" }, label = { Text("Diagonal") })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onSave(WatermarkSettings(enabled, type, text, color, opacity, size, position)) }) { Text("Save") }
                OutlinedButton(onClick = onReset) { Text("Reset") }
            }
        }
    }
}
