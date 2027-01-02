package com.yami.ai

import android.Manifest
import android.content.pm.PackageManager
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
import com.yami.ai.live.VoiceController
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
                val voice = remember { VoiceController() }
                var screen by remember { mutableStateOf("home") }
                var hasKey by remember { mutableStateOf(store.hasGeminiKey()) }

                val micLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission()
                ) { granted ->
                    if (granted) {
                        startVoice(store, voice)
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
                            when {
                                voice.active -> voice.stop()
                                !store.hasGeminiKey() -> voice.stop("আগে ⚙ থেকে Gemini key যোগ করুন")
                                ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                                    PackageManager.PERMISSION_GRANTED -> startVoice(store, voice)
                                else -> micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        onSettings = { screen = "settings" }
                    )
                }
            }
        }
    }
}

private fun startVoice(store: SecureStore, voice: VoiceController) {
    voice.start(store.getGeminiKey(), VoiceController.DEFAULT_VOICE, VoiceController.SYSTEM_PROMPT)
}
