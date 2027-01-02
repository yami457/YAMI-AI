package com.yami.ai.data

import android.content.Context

object Prefs {
    private const val FILE = "yami_prefs"
    private const val KEY_LANG = "language"
    private const val KEY_OTHER = "other_language"

    val LANGUAGES = listOf(
        "bn" to "Bangla",
        "rur" to "Roman Urdu/English",
        "ja" to "Japan (日本語)",
        "ko" to "Korea (한국어)",
        "hi" to "Hindi (हिन्दी)",
        "ne" to "Nepali (नेपाली)",
        "ar" to "Arabic (العربية)",
        "zh" to "China (中文)",
        "other" to "Others language"
    )

    private fun prefs(c: Context) = c.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun language(c: Context): String = prefs(c).getString(KEY_LANG, "bn") ?: "bn"

    fun setLanguage(c: Context, code: String) {
        prefs(c).edit().putString(KEY_LANG, code).apply()
    }

    fun otherName(c: Context): String = prefs(c).getString(KEY_OTHER, "") ?: ""

    fun setOtherName(c: Context, name: String) {
        prefs(c).edit().putString(KEY_OTHER, name).apply()
    }

    fun languageRule(c: Context): String {
        val name = when (language(c)) {
            "rur" -> "Roman Urdu mixed with English (Urdu written in Latin letters)"
            "ja" -> "Japanese"
            "ko" -> "Korean"
            "hi" -> "Hindi"
            "ne" -> "Nepali"
            "ar" -> "Arabic"
            "zh" -> "Chinese"
            "other" -> otherName(c).ifBlank { "English" }
            else -> "Bengali"
        }
        return " Always reply in $name."
    }
}
