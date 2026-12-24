package com.proestate.app.core.localization

import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale

object LocaleManager {

    fun setLocale(language: AppLanguage) {
        Locale.setDefault(Locale.forLanguageTag(language.code))
        val appLocale = LocaleListCompat.forLanguageTags(language.code)
        AppCompatDelegate.setApplicationLocales(appLocale)
    }

    fun getCurrentLanguage(configuration: Configuration? = null): AppLanguage {
        val appLocales = runCatching { AppCompatDelegate.getApplicationLocales() }.getOrNull()
        val appTag = appLocales?.takeIf { !it.isEmpty }?.get(0)?.language
        if (!appTag.isNullOrBlank()) {
            return AppLanguage.fromCode(appTag)
        }
        val configTag = configuration?.locales?.takeIf { !it.isEmpty }?.get(0)?.language
        if (!configTag.isNullOrBlank()) {
            return AppLanguage.fromCode(configTag)
        }
        return AppLanguage.fromCode(Locale.getDefault().language)
    }

    fun getCurrentLocale(configuration: Configuration? = null): Locale =
        Locale.forLanguageTag(getCurrentLanguage(configuration).code)

    fun syncDefaultLocale(configuration: Configuration? = null) {
        Locale.setDefault(getCurrentLocale(configuration))
    }
}
