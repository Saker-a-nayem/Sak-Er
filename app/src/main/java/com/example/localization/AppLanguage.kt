package com.example.localization

import androidx.compose.ui.unit.LayoutDirection
import java.util.Locale

enum class AppLanguage(
    val code: String,
    val nativeLabel: String,
    val speechLocaleTag: String,
    val layoutDirection: LayoutDirection
) {
    BN("bn", "বাংলা", "bn-BD", LayoutDirection.Ltr),
    EN("en", "English", "en-US", LayoutDirection.Ltr),
    AR("ar", "العربية", "ar-SA", LayoutDirection.Rtl);

    fun toLocale(): Locale = when (this) {
        BN -> Locale.forLanguageTag("bn-BD")
        EN -> Locale.US
        AR -> Locale.forLanguageTag("ar-SA")
    }

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: BN
    }
}
