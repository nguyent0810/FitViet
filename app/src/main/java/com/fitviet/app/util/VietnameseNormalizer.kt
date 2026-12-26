package com.fitviet.app.util

import java.text.Normalizer

/** Accent-insensitive text helpers for Vietnamese search and sort. */
object VietnameseText {
    private val COMBINING_MARKS = Regex("\\p{Mn}+")
    private val WHITESPACE = Regex("\\s+")

    /**
     * Lowercase, diacritic-stripped, whitespace-collapsed form of [text]: "Phở bò" -> "pho bo",
     * "Đậu  hũ" -> "dau hu". Stored in [com.fitviet.app.data.local.entity.FoodEntity.normalizedName]
     * and applied to the user's query, so typing without accents still matches.
     */
    fun normalize(text: String): String {
        val decomposed = Normalizer.normalize(text, Normalizer.Form.NFD)
        return decomposed.replace(COMBINING_MARKS, "")
            .replace('đ', 'd')
            .replace('Đ', 'D')
            .lowercase()
            .replace(WHITESPACE, " ")
            .trim()
    }

    /** True when every word of [query] (normalized) occurs in [normalizedText], in any order. */
    fun matches(normalizedText: String, query: String): Boolean {
        val words = normalize(query).split(' ').filter { it.isNotEmpty() }
        return words.all { normalizedText.contains(it) }
    }
}

/** Lowercase, diacritic-stripped form of a Vietnamese string — "Ức gà" -> "uc ga". Kept for
 * existing callers; same as [VietnameseText.normalize]. */
fun normalizeVietnamese(text: String): String = VietnameseText.normalize(text)
