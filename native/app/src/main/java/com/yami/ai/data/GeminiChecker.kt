package com.yami.ai.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

object GeminiChecker {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    // Returns "ok" when Google accepts the key, otherwise a short reason.
    suspend fun test(key: String): String = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models")
                .header("x-goog-api-key", key)
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) "ok" else "failed (${response.code})"
            }
        } catch (e: Exception) {
            "failed (${e.message ?: "network"})"
        }
    }
}
