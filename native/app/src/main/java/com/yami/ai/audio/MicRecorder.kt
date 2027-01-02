package com.yami.ai.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.AudioEffect
import android.media.audiofx.NoiseSuppressor

// Records 16 kHz mono PCM and hands out 20 ms chunks (640 bytes).
class MicRecorder(private val onChunk: (ByteArray) -> Unit) {
    private var record: AudioRecord? = null
    private var thread: Thread? = null
    private val effects = mutableListOf<AudioEffect>()

    @Volatile
    private var running = false

    @SuppressLint("MissingPermission")
    fun start(): Boolean {
        val minBuf = AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        if (minBuf <= 0) return false
        val rec = openRecord(MediaRecorder.AudioSource.VOICE_COMMUNICATION, minBuf)
            ?: openRecord(MediaRecorder.AudioSource.MIC, minBuf)
            ?: return false
        record = rec
        attachEffects(rec.audioSessionId)
        rec.startRecording()
        if (rec.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
            releaseRecord()
            return false
        }
        running = true
        thread = Thread({ pump(rec) }, "yami-mic").apply {
            priority = Thread.MAX_PRIORITY
            start()
        }
        return true
    }

    private fun openRecord(source: Int, minBuf: Int): AudioRecord? {
        return try {
            val r = AudioRecord(
                source, RATE, AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT, maxOf(minBuf, CHUNK_BYTES * 4)
            )
            if (r.state == AudioRecord.STATE_INITIALIZED) r else {
                r.release()
                null
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun attachEffects(sessionId: Int) {
        if (AcousticEchoCanceler.isAvailable()) {
            AcousticEchoCanceler.create(sessionId)?.let { it.enabled = true; effects.add(it) }
        }
        if (NoiseSuppressor.isAvailable()) {
            NoiseSuppressor.create(sessionId)?.let { it.enabled = true; effects.add(it) }
        }
    }

    private fun pump(rec: AudioRecord) {
        val buf = ByteArray(CHUNK_BYTES)
        while (running) {
            val n = rec.read(buf, 0, buf.size)
            if (n > 0) onChunk(buf.copyOf(n))
        }
    }

    fun stop() {
        running = false
        thread?.join(500)
        thread = null
        releaseRecord()
    }

    private fun releaseRecord() {
        effects.forEach { it.release() }
        effects.clear()
        record?.let {
            try { it.stop() } catch (_: Exception) {}
            it.release()
        }
        record = null
    }

    companion object {
        const val RATE = 16000
        const val CHUNK_BYTES = 640
    }
}
