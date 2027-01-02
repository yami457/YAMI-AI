package com.yami.ai.live

import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.yami.ai.audio.MicRecorder
import com.yami.ai.audio.PcmPlayer
import com.yami.ai.ui.orb.OrbState
import kotlin.math.min
import kotlin.math.sqrt

// Connects the mic, the Gemini Live session and the speaker, and exposes UI state.
class VoiceController {
    private val main = Handler(Looper.getMainLooper())

    var orbState: OrbState by mutableStateOf(OrbState.STANDBY)
        private set
    var level: Float by mutableFloatStateOf(0f)
        private set
    var statusText: String by mutableStateOf("standby")
        private set
    var active: Boolean = false
        private set

    var onIdle: (() -> Unit)? = null
    private var session: LiveSession? = null
    private var mic: MicRecorder? = null
    private var player: PcmPlayer? = null

    fun start(apiKey: String, voice: String, systemPrompt: String) {
        if (active) return
        active = true
        orbState = OrbState.THINKING
        statusText = "connecting"
        player = PcmPlayer()
        val s = LiveSession(apiKey, voice, listener())
        session = s
        s.connect(systemPrompt)
    }

    fun stop(message: String = "standby") {
        active = false
        mic?.stop()
        mic = null
        session?.close()
        session = null
        player?.release()
        player = null
        orbState = OrbState.STANDBY
        level = 0f
        statusText = message
        onIdle?.invoke()
    }

    private fun post(block: () -> Unit) {
        main.post { block() }
    }

    private fun startMic() {
        val recorder = MicRecorder { chunk ->
            session?.sendAudio(chunk)
            val lv = rms(chunk)
            post { if (orbState == OrbState.LISTENING) level = lv }
        }
        if (recorder.start()) {
            mic = recorder
        } else {
            post { stop("মাইক্রোফোন চালু হয়নি") }
        }
    }

    private fun listener() = object : LiveSession.Listener {
        override fun onReady() {
            post {
                orbState = OrbState.LISTENING
                statusText = "listening"
                startMic()
            }
        }

        override fun onAudio(pcm: ByteArray) {
            player?.play(pcm)
            post {
                orbState = OrbState.SPEAKING
                statusText = "speaking"
                level = rms(pcm)
            }
        }

        override fun onInterrupted() {
            player?.interrupt()
            post {
                orbState = OrbState.LISTENING
                statusText = "listening"
            }
        }

        override fun onTurnComplete() {
            post {
                if (active) {
                    orbState = OrbState.LISTENING
                    statusText = "listening"
                }
            }
        }

        override fun onError(message: String) {
            post { stop("error: $message") }
        }

        override fun onClosed() {
            post { stop() }
        }
    }

    companion object {
        const val DEFAULT_VOICE = "Kore"
        const val SYSTEM_PROMPT =
            "You are YAMI, a warm, sharp, confident female voice assistant on the user's Android phone. " +
            "Reply in the language the user speaks (Bengali, English, Japanese or Hindi). " +
            "Keep replies to one or two short spoken sentences. No lists, no markdown, no emoji."
    }
}

// Loudness of 16-bit little-endian PCM, scaled to 0..1.
private fun rms(pcm: ByteArray): Float {
    var sum = 0.0
    var i = 0
    while (i + 1 < pcm.size) {
        val sample = ((pcm[i].toInt() and 0xff) or (pcm[i + 1].toInt() shl 8)).toShort().toDouble() / 32768.0
        sum += sample * sample
        i += 2
    }
    val count = pcm.size / 2
    if (count == 0) return 0f
    return min(1f, sqrt(sum / count).toFloat() * 4f)
}
