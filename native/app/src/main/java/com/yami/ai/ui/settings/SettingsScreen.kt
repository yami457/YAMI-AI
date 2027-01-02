package com.yami.ai.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yami.ai.data.GeminiChecker
import com.yami.ai.data.SecureStore
import com.yami.ai.ui.theme.Bg
import com.yami.ai.ui.theme.NeonBlue
import com.yami.ai.ui.theme.NeonGold
import com.yami.ai.ui.theme.NeonPurple
import kotlinx.coroutines.launch

val SETTING_ITEMS = listOf(
    "Language", "Choose AI Mode", "Themes (38+)", "Voice and Volume", "Gemini API",
    "App and Background", "Call & Message Alerts", "Owner Voice", "YAMI Wake Up",
    "Awareness", "Train YAMI", "Contacts", "License", "Save Settings"
)

@Composable
fun SettingsScreen(store: SecureStore, onBack: () -> Unit, onKeyChanged: () -> Unit) {
    var openItem by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Bg)
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Settings", color = NeonGold, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(
                "✕",
                color = NeonGold,
                fontSize = 20.sp,
                modifier = Modifier.clickable {
                    if (openItem != null) openItem = null else onBack()
                }
            )
        }
        Spacer(Modifier.height(12.dp))

        SETTING_ITEMS.forEach { item ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .border(1.5.dp, NeonPurple, RoundedCornerShape(18.dp))
                    .clickable { openItem = item }
                    .padding(16.dp)
            ) {
                Text(item, color = NeonGold, fontSize = 15.sp)
            }
            if (openItem == item) {
                if (item == "Gemini API") {
                    GeminiPanel(store, onKeyChanged)
                } else {
                    Text(
                        "এই সেটিং পরের ধাপে যুক্ত হবে।",
                        color = NeonBlue,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun GeminiPanel(store: SecureStore, onKeyChanged: () -> Unit) {
    val scope = rememberCoroutineScope()
    var input by remember { mutableStateOf("") }
    var status by remember { mutableStateOf(if (store.hasGeminiKey()) "saved" else "not set") }
    var busy by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp)) {
        Text("Key স্ট্যাটাস: $status", color = NeonBlue, fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            label = { Text("Gemini API key") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Button(
            enabled = !busy && input.isNotBlank(),
            onClick = {
                busy = true
                status = "checking..."
                val key = input.trim()
                scope.launch {
                    val result = GeminiChecker.test(key)
                    if (result == "ok") {
                        store.saveGeminiKey(key)
                        input = ""
                        status = "saved ✔"
                        onKeyChanged()
                    } else {
                        status = result
                    }
                    busy = false
                }
            }
        ) {
            Text("যাচাই ও সেভ")
        }
    }
}
