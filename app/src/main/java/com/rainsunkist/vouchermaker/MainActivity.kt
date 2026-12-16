package com.rainsunkist.vouchermaker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.rainsunkist.vouchermaker.ui.VoucherApp

// App ၏ entry point Activity
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge() // status/navigation bar ကို modern style ဖြင့် ပြသရန်
        setContent {
            VoucherApp() // Compose UI root
        }
    }
}
