package com.yami.ai.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yami.ai.data.Prefs
import com.yami.ai.ui.theme.Ink
import com.yami.ai.ui.theme.NeonGold

@Composable
fun LanguagePanel() {
    val context = LocalContext.current
    var selected by remember { mutableStateOf(Prefs.language(context)) }
    var other by remember { mutableStateOf(Prefs.otherName(context)) }

    Column(Modifier.padding(top = 16.dp)) {
        Text("ভাষা বেছে নিন", color = NeonGold, fontSize = 16.sp)
        Prefs.LANGUAGES.forEach { (code, label) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        selected = code
                        Prefs.setLanguage(context, code)
                    }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = selected == code, onClick = null)
                Text(label, color = Ink, fontSize = 16.sp)
            }
        }
        if (selected == "other") {
            OutlinedTextField(
                value = other,
                onValueChange = {
                    other = it
                    Prefs.setOtherName(context, it.trim())
                },
                label = { Text("ভাষার নাম লিখুন") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            )
        }
        Text(
            "পরের কথোপকথন থেকে কার্যকর হবে।",
            color = Ink,
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}
