package com.yami.ai.ui.orb

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import com.yami.ai.ui.theme.NeonPurple
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

private const val POINTS = 700

// Evenly spaced points on a unit sphere (golden-angle spiral), built once.
private val SPHERE: List<FloatArray> = run {
    val golden = PI * (3.0 - sqrt(5.0))
    List(POINTS) { i ->
        val y = 1.0 - (i / (POINTS - 1.0)) * 2.0
        val r = sqrt(1.0 - y * y)
        val theta = golden * i
        floatArrayOf((cos(theta) * r).toFloat(), y.toFloat(), (sin(theta) * r).toFloat())
    }
}

private fun speedOf(state: OrbState): Float = when (state) {
    OrbState.STANDBY -> 0.25f
    OrbState.LISTENING -> 0.6f
    OrbState.THINKING -> 1.65f
    OrbState.SPEAKING -> 0.9f
}

@Composable
fun OrbCanvas(state: OrbState, level: Float, modifier: Modifier = Modifier) {
    var angle by remember { mutableFloatStateOf(0f) }
    var time by remember { mutableFloatStateOf(0f) }
    val currentState by rememberUpdatedState(state)

    LaunchedEffect(Unit) {
        var last = -1L
        while (true) {
            withFrameNanos { now ->
                if (last < 0) last = now
                val dt = (now - last) / 1_000_000_000f
                last = now
                time += dt
                angle += speedOf(currentState) * dt
            }
        }
    }

    Canvas(modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val base = min(size.width, size.height) * 0.36f
        val scale = when (currentState) {
            OrbState.STANDBY -> 1f + 0.025f * sin(time * 1.2f)
            OrbState.LISTENING -> 1f + 0.25f * level
            OrbState.THINKING -> 0.72f
            OrbState.SPEAKING -> 1f + 0.35f * level
        }
        val dotScale = if (currentState == OrbState.THINKING) 0.72f else 1f
        val dimmer = if (currentState == OrbState.STANDBY) 0.42f else 1f
        val speakBoost = if (currentState == OrbState.SPEAKING) 1f + 0.4f * level else 1f

        val sy = sin(angle)
        val cyA = cos(angle)
        val sx = sin(angle * 0.4f)
        val cxA = cos(angle * 0.4f)

        for (p in SPHERE) {
            val x = p[0]
            val y = p[1]
            val z = p[2]
            // Rotate around Y, then around X.
            val x1 = x * cyA + z * sy
            val z1 = -x * sy + z * cyA
            val y2 = y * cxA - z1 * sx
            val z2 = y * sx + z1 * cxA
            // Perspective projection.
            val persp = 2.8f / (2.8f - z2 * 0.6f)
            val px = cx + x1 * base * scale * persp
            val py = cy + y2 * base * scale * persp
            val depth = (z2 + 1f) / 2f
            val radius = (1.2f + depth) * dotScale * speakBoost
            drawCircle(
                color = NeonPurple.copy(alpha = (0.25f + 0.75f * depth) * dimmer),
                radius = radius,
                center = Offset(px, py)
            )
        }
    }
}
