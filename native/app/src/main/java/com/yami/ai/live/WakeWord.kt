package com.yami.ai.live

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.yami.ai.audio.MicRecorder
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import java.io.File

// Listens offline for the word "yami" and calls onWake when it is heard.
class WakeWord(private val context: Context, private val onWake: () -> Unit) {
    private val main = Handler(Looper.getMainLooper())
    private var model: Model? = null
    private var recognizer: Recognizer? = null
    private var mic: MicRecorder? = null
    @Volatile private var running = false

    fun start() {
        if (running) return
        running = true
        Thread {
            try {
                val m = model ?: Model(prepareModel().absolutePath).also { model = it }
                if (!running) return@Thread
                val r = Recognizer(m, 16000f, "[\"yami\", \"[unk]\"]")
                recognizer = r
                val recorder = MicRecorder { chunk -> feed(r, chunk) }
                if (running && recorder.start()) {
                    mic = recorder
                } else {
                    stop()
                }
            } catch (e: Exception) {
                stop()
            }
        }.start()
    }

    fun stop() {
        running = false
        mic?.stop()
        mic = null
        recognizer?.close()
        recognizer = null
    }

    private fun feed(r: Recognizer, chunk: ByteArray) {
        if (!running) return
        try {
            val text = if (r.acceptWaveForm(chunk, chunk.size)) {
                JSONObject(r.result).optString("text")
            } else {
                JSONObject(r.partialResult).optString("partial")
            }
            if (text.contains("yami")) {
                running = false
                main.post {
                    stop()
                    onWake()
                }
            }
        } catch (e: Exception) {
            // ignore a bad chunk; the next one is fine
        }
    }

    // Copies the bundled model out of the APK once, then reuses it.
    private fun prepareModel(): File {
        val dir = File(context.filesDir, "vosk-model")
        if (!File(dir, "am").exists()) {
            dir.deleteRecursively()
            copyAssets("vosk-model-small-en-us-0.15", dir)
        }
        return dir
    }

    private fun copyAssets(path: String, dest: File) {
        val assets = context.assets
        val children = assets.list(path) ?: emptyArray()
        if (children.isEmpty()) {
            dest.parentFile?.mkdirs()
            assets.open(path).use { input -> dest.outputStream().use { input.copyTo(it) } }
        } else {
            dest.mkdirs()
            for (child in children) {
                copyAssets("$path/$child", File(dest, child))
            }
        }
    }
}
