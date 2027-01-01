package dev.wafla.tap

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.wafla.tap.ui.QuickLaunchApp
import dev.wafla.tap.ui.QuickLaunchTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            QuickLaunchTheme {
                QuickLaunchApp()
            }
        }
    }
}
