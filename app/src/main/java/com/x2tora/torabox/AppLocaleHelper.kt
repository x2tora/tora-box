package com.x2tora.torabox

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale

/**
 * Manages in-app language switching (`system`, `ko`, `en`).
 * Uses [LocaleManager] on API 33+ and falls back to [Context.createConfigurationContext]
 * wrapping in [MainActivity.attachBaseContext] on API 26–32.
 */
object AppLocaleHelper {
    const val LANG_SYSTEM = "system"
    const val LANG_KO = "ko"
    const val LANG_EN = "en"

    private const val PREFS_NAME = "torabox_locale_prefs"
    private const val KEY_LANGUAGE = "app_language"

    fun normalizeTag(raw: String): String = when (raw.trim().lowercase(Locale.ROOT)) {
        LANG_KO -> LANG_KO
        LANG_EN -> LANG_EN
        else -> LANG_SYSTEM
    }

    fun readStoredLanguage(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return normalizeTag(prefs.getString(KEY_LANGUAGE, LANG_SYSTEM).orEmpty())
    }

    fun getEffectiveLanguage(context: Context, fallbackTag: String = LANG_SYSTEM): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val manager = context.getSystemService(LocaleManager::class.java)
            val locales = manager?.applicationLocales
            if (locales != null && !locales.isEmpty) {
                val tag = locales.get(0)?.language?.lowercase(Locale.ROOT).orEmpty()
                if (tag == LANG_KO || tag == LANG_EN) return tag
            }
            return LANG_SYSTEM
        }
        val stored = readStoredLanguage(context)
        return if (stored != LANG_SYSTEM) stored else normalizeTag(fallbackTag)
    }

    fun wrapContext(base: Context): Context {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return base
        }
        val tag = readStoredLanguage(base)
        if (tag == LANG_SYSTEM) return base
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLocales(LocaleList(locale))
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }

    fun applyLanguage(context: Context, languageTag: String) {
        val normalized = normalizeTag(languageTag)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANGUAGE, normalized)
            .commit()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val manager = context.getSystemService(LocaleManager::class.java)
            if (manager != null) {
                val desired = if (normalized == LANG_SYSTEM) {
                    LocaleList.getEmptyLocaleList()
                } else {
                    LocaleList.forLanguageTags(normalized)
                }
                if (manager.applicationLocales != desired) {
                    manager.applicationLocales = desired
                }
            }
        } else {
            val locale = if (normalized == LANG_SYSTEM) {
                LocaleList.getDefault().get(0) ?: Locale.getDefault()
            } else {
                Locale.forLanguageTag(normalized)
            }
            Locale.setDefault(locale)
            (context as? Activity)?.recreate()
        }
    }
}
