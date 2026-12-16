package com.rainsunkist.vouchermaker.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rainsunkist.vouchermaker.ui.screens.HistoryScreen
import com.rainsunkist.vouchermaker.ui.screens.HomeScreen
import com.rainsunkist.vouchermaker.ui.screens.MoreScreen
import com.rainsunkist.vouchermaker.ui.screens.VoucherScreen

// App root: theme + scaffold + bottom navigation tabs
@Composable
fun VoucherApp(vm: AppViewModel = viewModel()) {
    val state by vm.ui.collectAsState()
    val snack = remember { SnackbarHostState() }

    // ViewModel မှ message ကို snackbar ဖြင့် ပြသသည်
    LaunchedEffect(state.message) {
        state.message?.let {
            snack.showSnackbar(it)
            vm.consumeMessage()
        }
    }

    val themeColor = parseColorSafe(state.app.themeColor, Color(0xFFE87524))
    val scheme = lightColorScheme(primary = themeColor, secondary = themeColor, tertiary = Color(0xFF23845B))

    MaterialTheme(colorScheme = scheme) {
        Scaffold(
            snackbarHost = { SnackbarHost(snack) },
            bottomBar = {
                NavigationBar {
                    val tabs = listOf(
                        "Home" to Icons.Default.Home,
                        "Voucher" to Icons.Default.ReceiptLong,
                        "History" to Icons.Default.List,
                        "More" to Icons.Default.MoreHoriz
                    )
                    tabs.forEachIndexed { i, (label, icon) ->
                        NavigationBarItem(
                            selected = state.selectedTab == i,
                            onClick = { vm.selectTab(i) },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label) }
                        )
                    }
                }
            }
        ) { pad ->
            if (state.loading) {
                Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                Box(Modifier.fillMaxSize().padding(pad)) {
                    when (state.selectedTab) {
                        0 -> HomeScreen(state, vm)
                        1 -> VoucherScreen(state, vm)
                        2 -> HistoryScreen(state, vm)
                        3 -> MoreScreen(state, vm)
                    }
                }
            }
        }
    }
}

// Hex color string ကို Compose Color သို့ ဘေးကင်းစွာ ပြောင်းသည်
fun parseColorSafe(hex: String, fallback: Color): Color = runCatching {
    val clean = hex.removePrefix("#")
    Color(android.graphics.Color.parseColor("#$clean"))
}.getOrElse { fallback }
