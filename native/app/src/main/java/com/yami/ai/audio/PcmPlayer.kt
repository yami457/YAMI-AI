package com.yami.ai.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

// Plays 24 kHz mono PCM from Gemini. interrupt() drops everything queued so far.
class PcmPlayer {
    private val generation = AtomicInteger(0)
    private val executor: ExecutorService = Executors.newSingleThreadExecutor()
    private val track: AudioTrack

    init {
        val minBuf = AudioTrack.getMinBufferSize(
            RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT
        )
        track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .build()
            )
            .setBufferSizeInBytes(maxOf(minBuf, RATE))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
            .build()
        track.play()
    }

    fun play(chunk: ByteArray) {
        val gen = generation.get()
        executor.execute {
            if (gen == generation.get()) track.write(chunk, 0, chunk.size)
        }
    }

    fun interrupt() {
        generation.incrementAndGet()
        executor.execute {
            track.pause()
            track.flush()
            track.play()
        }
    }

    fun release() {
        executor.shutdownNow()
        try { track.stop() } catch (_: Exception) {}
        track.release()
    }

    companion object {
        const val RATE = 24000
    }
}
