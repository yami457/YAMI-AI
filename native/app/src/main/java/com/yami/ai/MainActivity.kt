package com.yami.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.yami.ai.data.SecureStore
import com.yami.ai.ui.home.HomeScreen
import com.yami.ai.ui.settings.SettingsScreen
import com.yami.ai.ui.theme.Bg
import com.yami.ai.ui.theme.Ink
import com.yami.ai.ui.theme.NeonGold
import com.yami.ai.ui.theme.NeonPurple

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val colors = darkColorScheme(
                primary = NeonPurple,
                background = Bg,
                surface = Bg,
                onBackground = Ink,
                onSurface = Ink,
                onPrimary = Ink
            )
            MaterialTheme(colorScheme = colors) {
                val store = remember { SecureStore(applicationContext) }
                var screen by remember { mutableStateOf("home") }
                var hasKey by remember { mutableStateOf(store.hasGeminiKey()) }

                BackHandler(enabled = screen == "settings") { screen = "home" }

                if (screen == "settings") {
                    SettingsScreen(
                        store = store,
                        onBack = { screen = "home" },
                        onKeyChanged = { hasKey = store.hasGeminiKey() }
                    )
                } else {
                    HomeScreen(hasKey = hasKey, onSettings = { screen = "settings" })
                }
            }
        }
    }
}
