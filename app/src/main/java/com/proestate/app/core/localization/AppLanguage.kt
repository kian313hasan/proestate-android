package com.proestate.app.core.localization

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import com.proestate.app.R

/**
 * Application supported languages.
 * displayName/nativeName are resolved at runtime via string resources.
 */
enum class AppLanguage(
    val code: String,
    val displayNameRes: Int,
    val nativeNameRes: Int,
    val direction: LayoutDirection
) {
    ENGLISH(
        code = "en",
        displayNameRes = R.string.language_english_display,
        nativeNameRes = R.string.language_english_native,
        direction = LayoutDirection.Ltr
    ),
    ARABIC(
        code = "ar",
        displayNameRes = R.string.language_arabic_display,
        nativeNameRes = R.string.language_arabic_native,
        direction = LayoutDirection.Rtl
    ),
    PERSIAN(
        code = "fa",
        displayNameRes = R.string.language_persian_display,
        nativeNameRes = R.string.language_persian_native,
        direction = LayoutDirection.Rtl
    );

    @Composable
    fun displayName(): String = stringResource(id = displayNameRes)

    @Composable
    fun nativeName(): String = stringResource(id = nativeNameRes)

    companion object {
        val DEFAULT: AppLanguage = ENGLISH

        fun fromCode(code: String?): AppLanguage {
            if (code.isNullOrBlank()) return DEFAULT
            val cleanCode = code.lowercase().take(2)
            return entries.firstOrNull { it.code == cleanCode } ?: DEFAULT
        }
    }
}
