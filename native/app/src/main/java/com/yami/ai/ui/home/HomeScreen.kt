package com.yami.ai.ui.home

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yami.ai.R
import com.yami.ai.ui.orb.OrbCanvas
import com.yami.ai.ui.orb.OrbState
import com.yami.ai.ui.theme.Ink
import com.yami.ai.ui.theme.NeonBlue
import com.yami.ai.ui.theme.NeonGold

@Composable
fun HomeScreen(
    hasKey: Boolean,
    orbState: OrbState,
    level: Float,
    status: String,
    onOrbTap: () -> Unit,
    onSettings: () -> Unit
) {
    Box(Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(R.drawable.yami),
            contentDescription = "YAMI",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(Modifier.fillMaxSize().background(Color(0xB307040F)))

        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("YAMI AI (闇)", color = NeonGold, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("Silent Darkness, Infinite Intelligence", color = Ink, fontSize = 11.sp)
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, NeonGold, CircleShape)
                    .clickable { onSettings() },
                contentAlignment = Alignment.Center
            ) {
                Text("⚙", color = NeonGold, fontSize = 18.sp)
            }
        }

        OrbCanvas(
            state = orbState,
            level = level,
            modifier = Modifier
                .align(Alignment.Center)
                .size(280.dp)
                .clickable { onOrbTap() }
        )

        Column(
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (hasKey) status else "Gemini key যোগ করুন ⚙",
                color = NeonBlue,
                fontSize = 12.sp
            )
        }
    }
}
