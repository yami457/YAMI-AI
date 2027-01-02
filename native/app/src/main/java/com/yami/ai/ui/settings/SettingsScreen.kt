package com.yami.ai.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yami.ai.data.GeminiChecker
import com.yami.ai.data.SecureStore
import com.yami.ai.ui.theme.Bg
import com.yami.ai.ui.theme.Ink
import com.yami.ai.ui.theme.NeonGold
import com.yami.ai.ui.theme.NeonPurple
import kotlinx.coroutines.launch

private val ITEMS = listOf(
    "Language", "Choose AI Mode", "Themes (38+)", "Voice and Volume", "Gemini API",
    "App and Background", "Call & Message Alerts", "Owner Voice", "YAMI Wake Up",
    "Awareness", "Train YAMI", "Contacts", "License", "Save Settings"
)

@Composable
fun SettingsScreen(
    store: SecureStore,
    onBack: () -> Unit,
    onKeyChanged: () -> Unit
) {
    var panel by remember { mutableStateOf<String?>(null) }
    BackHandler(enabled = panel != null) { panel = null }

    Column(Modifier.fillMaxSize().background(Bg).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Settings",
                color = NeonGold,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = { if (panel != null) panel = null else onBack() }) {
                Text("✕", color = NeonGold, fontSize = 22.sp)
            }
        }

        when (val current = panel) {
            null -> LazyColumn(
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier.padding(top = 16.dp)
            ) {
                items(ITEMS) { name ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(2.dp, NeonPurple, RoundedCornerShape(30.dp))
                            .clickable { panel = name }
                            .padding(horizontal = 24.dp, vertical = 20.dp)
                    ) {
                        Text(name, color = NeonGold, fontSize = 18.sp)
                    }
                }
            }
            "Gemini API" -> GeminiPanel(store, onKeyChanged)
            "Language" -> LanguagePanel()
            "Choose AI Mode" -> ModePanel()
            else -> Text(
                "এই সেটিং পরের ধাপে যুক্ত হবে।",
                color = Ink,
                modifier = Modifier.padding(top = 16.dp)
            )
        }
    }
}

@Composable
private fun GeminiPanel(store: SecureStore, onKeyChanged: () -> Unit) {
    var key by remember { mutableStateOf("") }
    var msg by remember {
        mutableStateOf(if (store.hasGeminiKey()) "key সেভ করা আছে" else "key নেই")
    }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(Modifier.padding(top = 16.dp)) {
        OutlinedTextField(
            value = key,
            onValueChange = { key = it },
            label = { Text("Gemini API key") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = {
                val k = key.trim()
                busy = true
                msg = "যাচাই হচ্ছে..."
                scope.launch {
                    val result = GeminiChecker.test(k)
                    busy = false
                    if (result == "ok") {
                        store.saveGeminiKey(k)
                        key = ""
                        msg = "সেভ হয়েছে"
                        onKeyChanged()
                    } else {
                        msg = result
                    }
                }
            },
            enabled = !busy && key.isNotBlank(),
            modifier = Modifier.padding(top = 12.dp)
        ) {
            Text("যাচাই ও সেভ")
        }
        Text(msg, color = Ink, modifier = Modifier.padding(top = 12.dp))
    }
}
