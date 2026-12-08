package com.example.util

import com.example.model.AppLanguage

/**
 * Bilingual English / Urdu copy helper for instant runtime language switching.
 */
fun tr(lang: AppLanguage, en: String, ur: String): String =
    if (lang == AppLanguage.UR) ur else en

fun formatPkr(amount: Long, lang: AppLanguage): String {
    val formatted = "%,d".format(amount)
    return if (lang == AppLanguage.UR) "روپے $formatted" else "RS/- $formatted"
}
