package com.vpet.mobile.brain

import java.text.Normalizer
import java.util.Locale

object TextNormalizer {

    private val DIACRITICS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val PUNCTUATION_REGEX = Regex("[^a-z0-9\\s]")
    private val MULTI_SPACE_REGEX = Regex("\\s+")

    private val SHORTHAND_MAP: Map<String, String> = mapOf(
        "ko" to "khong",
        "k" to "khong",
        "kh" to "khong",
        "hok" to "khong",
        "hong" to "khong",
        "dc" to "duoc",
        "dk" to "duoc",
        "bt" to "binh thuong",
        "ntn" to "nhu the nao",
        "ng" to "nguoi",
        "mk" to "minh",
        "mik" to "minh",
        "vs" to "voi",
        "trc" to "truoc",
        "bth" to "binh thuong",
        "cg" to "cung",
        "cx" to "cung",
        "bn" to "ban",
    )

    /**
     * Normalizes Vietnamese text for offline matching:
     * 1. Lowercases and maps đ/Đ -> d explicitly.
     * 2. Strips all Unicode combining diacritical marks via NFD normalization.
     * 3. Strips punctuation and collapses whitespace.
     * 4. Expands common Vietnamese mobile shorthand tokens.
     */
    fun normalize(rawText: String): String {
        if (rawText.isBlank()) return ""

        val stripped = stripDiacritics(rawText)
        val cleaned = PUNCTUATION_REGEX.replace(stripped, " ")
        val tokens = cleaned
            .trim()
            .split(MULTI_SPACE_REGEX)
            .filter { it.isNotEmpty() }

        if (tokens.isEmpty()) return ""

        return tokens.joinToString(" ") { token ->
            SHORTHAND_MAP[token] ?: token
        }
    }

    /**
     * Strips Vietnamese diacritics and lowercases without expanding shorthand or removing punctuation.
     */
    fun stripDiacritics(text: String): String {
        val lowered = text
            .replace('Đ', 'd')
            .replace('đ', 'd')
            .lowercase(Locale.ROOT)
        val decomposed = Normalizer.normalize(lowered, Normalizer.Form.NFD)
        return DIACRITICS_REGEX.replace(decomposed, "")
    }
}
