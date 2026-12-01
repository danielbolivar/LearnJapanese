package io.github.danielbolivar.learnjapanese.ui

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import android.os.LocaleList

/** The app's language: the phone's, or Spanish or English whatever the phone uses. */
enum class AppLanguage(val tag: String?) {
    System(null),
    Spanish("es"),
    English("en"),
    ;

    companion object {
        /**
         * Per-app languages are an Android 13 feature. On Android 12 the app follows the phone,
         * and settings hides the choice instead of offering one that can't work.
         */
        val supported: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

        fun current(context: Context): AppLanguage {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return System
            val language = context.getSystemService(LocaleManager::class.java).applicationLocales.get(0)?.language
            return entries.firstOrNull { it.tag != null && it.tag == language } ?: System
        }

        /** Android saves the choice and recreates the screen in the new language; no restart needed. */
        fun set(context: Context, language: AppLanguage) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
            context.getSystemService(LocaleManager::class.java).applicationLocales =
                language.tag?.let(LocaleList::forLanguageTags) ?: LocaleList.getEmptyLocaleList()
        }
    }
}
