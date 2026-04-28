package com.example.quizz_app.utils

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

object AppLocaleHelper {

    val supportedTags: List<String> = listOf("en", "hi", "mr", "bn", "kn", "ta")

    fun applyStoredLocale(context: Context) {
        val tag = SessionManager(context).getAppLanguage()
        val normalized = if (tag in supportedTags) tag else "en"
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(normalized))
    }

    fun setLocale(context: Context, languageTag: String) {
        val tag = if (languageTag in supportedTags) languageTag else "en"
        SessionManager(context).setAppLanguage(tag)
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
    }
}
