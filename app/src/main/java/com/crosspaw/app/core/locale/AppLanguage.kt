package com.crosspaw.app.core.locale

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import androidx.core.content.edit
import java.util.Locale

/** Interface languages, in the order of the language list. [ownName] is never translated. */
enum class AppLanguage(val tag: String, val ownName: String) {
    TURKISH("tr", "Türkçe"),
    ENGLISH("en", "English"),
    SPANISH("es", "Español"),
    PORTUGUESE("pt-BR", "Português (Brasil)"),
    FRENCH("fr", "Français"),
    GERMAN("de", "Deutsch"),
    ITALIAN("it", "Italiano"),
    ;

    val locale: Locale get() = Locale.forLanguageTag(tag)

    companion object {
        private const val FILE = "language"
        private const val KEY = "tag"

        /** The language chosen in the app; null while it follows the phone. */
        fun chosen(context: Context): AppLanguage? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.getSystemService(LocaleManager::class.java).applicationLocales.takeIf { !it.isEmpty }?.let { best(it.toList()) }
        } else {
            val tag = preferences(context).getString(KEY, null)
            entries.firstOrNull { it.tag == tag }
        }

        /** What the app shows when it follows the phone. */
        fun ofPhone(context: Context): AppLanguage = best(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.getSystemService(LocaleManager::class.java).systemLocales.toList()
            } else {
                Resources.getSystem().configuration.locales.toList()
            },
        )

        /**
         * Changes the language and rebuilds [activity] in it; null follows the phone again. From
         * Android 13 on the system keeps the choice, so it also shows in the phone's own settings.
         */
        fun choose(activity: Activity, language: AppLanguage?) {
            if (language == chosen(activity)) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                activity.getSystemService(LocaleManager::class.java).applicationLocales =
                    if (language == null) LocaleList.getEmptyLocaleList() else LocaleList(language.locale)
            } else {
                preferences(activity).edit { if (language == null) remove(KEY) else putString(KEY, language.tag) }
                activity.recreate()
            }
        }

        /** Puts the chosen language into an activity's context; needed before Android 13 only. */
        fun wrap(base: Context): Context {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return base
            val language = chosen(base) ?: return base
            return base.createConfigurationContext(Configuration().apply { setLocales(LocaleList(language.locale)) })
        }

        /** The first of [locales] the app speaks, else English. */
        fun best(locales: List<Locale>): AppLanguage =
            locales.firstNotNullOfOrNull { wanted -> entries.firstOrNull { it.locale.language == wanted.language } } ?: ENGLISH

        private fun LocaleList.toList(): List<Locale> = List(size()) { get(it) }

        private fun preferences(context: Context) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    }
}
