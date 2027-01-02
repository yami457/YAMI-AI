package com.yami.ai

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.yami.ai.data.SecureStore
import com.yami.ai.live.LiveService
import com.yami.ai.ui.home.HomeScreen
import com.yami.ai.ui.settings.SettingsScreen
import com.yami.ai.ui.theme.Bg
import com.yami.ai.ui.theme.Ink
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
                val context = LocalContext.current
                val store = remember { SecureStore(applicationContext) }
                val voice = LiveService.voice
                var screen by remember { mutableStateOf("home") }
                var hasKey by remember { mutableStateOf(store.hasGeminiKey()) }

                val permLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestMultiplePermissions()
                ) { grants ->
                    if (grants[Manifest.permission.RECORD_AUDIO] == true) {
                        LiveService.start(context)
                    } else {
                        voice.stop("মাইক্রোফোন অনুমতি দিন")
                    }
                }

                BackHandler(enabled = screen == "settings") { screen = "home" }

                if (screen == "settings") {
                    SettingsScreen(
                        store = store,
                        onBack = { screen = "home" },
                        onKeyChanged = { hasKey = store.hasGeminiKey() }
                    )
                } else {
                    HomeScreen(
                        hasKey = hasKey,
                        orbState = voice.orbState,
                        level = voice.level,
                        status = voice.statusText,
                        onOrbTap = {
                            if (voice.active) {
                                LiveService.stop(context)
                            } else if (!store.hasGeminiKey()) {
                                voice.stop("আগে ⚙ থেকে Gemini key যোগ করুন")
                            } else {
                                val needed = mutableListOf(Manifest.permission.RECORD_AUDIO)
                                if (Build.VERSION.SDK_INT >= 33) {
                                    needed.add(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                val missing = needed.filter {
                                    ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
                                }
                                if (missing.isEmpty()) {
                                    LiveService.start(context)
                                } else {
                                    permLauncher.launch(missing.toTypedArray())
                                }
                            }
                        },
                        onSettings = { screen = "settings" }
                    )
                }
            }
        }
    }
}
