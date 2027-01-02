package com.jehutyx.apps.trvehero.data.prefs

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import androidx.core.content.edit
import java.util.Locale

/** @property tag empty for the one of the phone */
enum class Language(val tag: String) { PHONE(""), SPANISH("es"), ENGLISH("en") }

/**
 * The language of the game. Since Android 13 the phone keeps it, and it can be changed in its settings too. Before, it is kept here,
 * and each context has to be [dressed] in it.
 */
object Languages {
    private const val FILE = "language"
    private const val TAG = "tag"
    private val isOfPhone = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    private fun kept(context: Context) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun of(context: Context): Language {
        val tag = if (isOfPhone) context.getSystemService(LocaleManager::class.java).applicationLocales.let { if (it.isEmpty) "" else it[0].language } else kept(context).getString(TAG, "")
        return Language.entries.find { it.tag == tag } ?: Language.PHONE
    }

    /** @param onKept when who shows it has to begin again by itself */
    fun choose(context: Context, language: Language, onKept: () -> Unit) {
        if (language == of(context)) return
        if (isOfPhone) context.getSystemService(LocaleManager::class.java).applicationLocales = LocaleList.forLanguageTags(language.tag)
        else {
            // At once, as it is read again right after
            kept(context).edit(commit = true) { putString(TAG, language.tag) }
            onKept()
        }
    }

    /** The same context, with its texts in the language that was chosen. */
    fun dressed(context: Context): Context {
        val language = if (isOfPhone) Language.PHONE else of(context)
        if (language == Language.PHONE) return context
        return context.createConfigurationContext(Configuration(context.resources.configuration).apply { setLocale(Locale.forLanguageTag(language.tag)) })
    }
}
