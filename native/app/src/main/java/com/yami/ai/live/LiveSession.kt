package com.yami.ai.live

import android.util.Base64
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

// One Gemini Live session over WebSocket: sends mic audio, receives voice audio.
class LiveSession(
    private val apiKey: String,
    private val voice: String,
    private val listener: Listener
) {
    interface Listener {
        fun onReady()
        fun onAudio(pcm: ByteArray)
        fun onInterrupted()
        fun onTurnComplete()
        fun onError(message: String)
        fun onClosed()
    }

    private val client = OkHttpClient.Builder()
        .pingInterval(20, TimeUnit.SECONDS)
        .build()
    private var socket: WebSocket? = null
    @Volatile
    private var ready = false

    fun connect(systemPrompt: String) {
        val url = "wss://generativelanguage.googleapis.com/ws/" +
            "google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContent?key=$apiKey"
        val request = Request.Builder().url(url).build()
        socket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                webSocket.send(setupMessage(systemPrompt))
            }

            override fun onMessage(webSocket: WebSocket, text: String) = handle(text)

            override fun onMessage(webSocket: WebSocket, bytes: ByteString) = handle(bytes.utf8())

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                ready = false
                webSocket.close(1000, null)
                listener.onClosed()
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                ready = false
                val reason = response?.let { "HTTP ${it.code}" } ?: (t.message ?: "connection failed")
                listener.onError(reason)
            }
        })
    }

    private fun setupMessage(systemPrompt: String): String {
        val speech = JSONObject().put(
            "voiceConfig",
            JSONObject().put("prebuiltVoiceConfig", JSONObject().put("voiceName", voice))
        )
        val generation = JSONObject()
            .put("responseModalities", JSONArray().put("AUDIO"))
            .put("speechConfig", speech)
        val systemInstruction = JSONObject().put(
            "parts", JSONArray().put(JSONObject().put("text", systemPrompt))
        )
        val setup = JSONObject()
            .put("model", MODEL)
            .put("generationConfig", generation)
            .put("systemInstruction", systemInstruction)
            .put(
                "realtimeInputConfig",
                JSONObject().put(
                    "automaticActivityDetection",
                    JSONObject().put("disabled", false).put("silenceDurationMs", 600)
                )
            )
            .put("inputAudioTranscription", JSONObject())
        return JSONObject().put("setup", setup).toString()
    }

    private fun handle(text: String) {
        val msg = try { JSONObject(text) } catch (e: Exception) { return }
        if (msg.has("setupComplete")) {
            ready = true
            listener.onReady()
            return
        }
        val content = msg.optJSONObject("serverContent") ?: return
        if (content.optBoolean("interrupted")) listener.onInterrupted()
        val parts = content.optJSONObject("modelTurn")?.optJSONArray("parts")
        if (parts != null) {
            for (i in 0 until parts.length()) {
                val inline = parts.getJSONObject(i).optJSONObject("inlineData") ?: continue
                val data = inline.optString("data")
                if (data.isNotEmpty()) listener.onAudio(Base64.decode(data, Base64.DEFAULT))
            }
        }
        if (content.optBoolean("turnComplete")) listener.onTurnComplete()
    }

    fun sendAudio(pcm: ByteArray) {
        if (!ready) return
        val audio = JSONObject()
            .put("mimeType", "audio/pcm;rate=16000")
            .put("data", Base64.encodeToString(pcm, Base64.NO_WRAP))
        val msg = JSONObject().put("realtimeInput", JSONObject().put("audio", audio))
        socket?.send(msg.toString())
    }

    fun close() {
        ready = false
        socket?.close(1000, null)
        socket = null
    }

    companion object {
        const val MODEL = "models/gemini-3.1-flash-live-preview"
    }
}
