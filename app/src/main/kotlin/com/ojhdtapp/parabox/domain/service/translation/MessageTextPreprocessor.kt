package com.ojhdtapp.parabox.domain.service.translation

import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxAnnotatedText
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxMessageElement
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxPlainText
import java.util.Locale

object MessageTextPreprocessor {
    private val urlRegex = Regex("""https?://\S+|www\.\S+""", RegexOption.IGNORE_CASE)
    private val emailRegex = Regex("""[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}""")
    private val mentionLikeRegex = Regex("""@\S+""")
    private val universalTokens = setOf(
        "ok", "okay", "kk", "lol", "lmao", "rofl", "haha", "hahaha", "hehe",
        "omg", "wtf", "thx", "ty", "np", "gg", "wp", "brb", "afk", "idk",
        "www", "wwww", "666", "233", "2333", "yes", "no", "hi", "hey", "yo",
    )

    /**
     * Extracts translatable text from a message's elements (plain text & annotated text only).
     */
    fun extractTranslatableText(elements: List<ParaboxMessageElement>): String {
        val parts = elements.mapNotNull { elem ->
            when (elem) {
                is ParaboxPlainText -> elem.text.takeIf { it.isNotBlank() }
                is ParaboxAnnotatedText -> elem.contentToString().takeIf { it.isNotBlank() }
                else -> null
            }
        }
        return parts.joinToString("\n").trim()
    }

    /**
     * Cleans text for Language Identification to prevent false positives on URLs,
     * numbers, emojis, and universal chat slang.
     */
    fun prepareForLanguageId(rawText: String): String? {
        if (rawText.isBlank()) return null
        val stripped = rawText
            .replace(urlRegex, " ")
            .replace(emailRegex, " ")
            .replace(mentionLikeRegex, " ")
            .trim()
        if (stripped.isBlank()) return null

        val lowerTrimmed = stripped.lowercase(Locale.ROOT)
        if (lowerTrimmed in universalTokens) return null

        var cjkOrIdeographCount = 0
        var letterCount = 0
        for (ch in stripped) {
            when {
                isCjkOrKanaOrHangul(ch) -> {
                    cjkOrIdeographCount++
                    letterCount++
                }
                ch.isLetter() -> letterCount++
            }
        }
        if (cjkOrIdeographCount >= 2) return stripped
        if (letterCount >= 4) return stripped
        return null
    }

    /**
     * Normalizes a BCP-47 language tag into a canonical primary language code
     * (e.g. "zh-Hans" / "zh-CN" -> "zh", "en-US" -> "en").
     * Excludes romanized script tags like "zh-Latn" / "ja-Latn" / "ru-Latn"
     * which ML Kit LID emits for pinyin/romaji.
     */
    fun normalizeLanguageTag(rawTag: String?): String? {
        if (rawTag.isNullOrBlank()) return null
        val trimmed = rawTag.trim()
        if (trimmed.equals("und", ignoreCase = true)) return null
        val parts = trimmed.split('-', '_')
        if (parts.any { it.equals("latn", ignoreCase = true) } &&
            parts.firstOrNull()?.lowercase(Locale.ROOT) in setOf("zh", "ja", "ko", "ru", "ar", "hi", "th", "el", "uk", "bg")
        ) {
            return null
        }
        val primary = parts.firstOrNull()?.lowercase(Locale.ROOT)?.takeIf { it.length in 2..3 } ?: return null
        return when (primary) {
            "iw" -> "he"
            "in" -> "id"
            "ji" -> "yi"
            else -> primary
        }
    }

    fun isForeignLanguage(
        detectedLang: String?,
        targetLang: String,
        ignoredLangs: Set<String>,
    ): Boolean {
        val normalizedDetected = normalizeLanguageTag(detectedLang) ?: return false
        val normalizedTarget = normalizeLanguageTag(targetLang) ?: return false
        if (normalizedDetected == normalizedTarget) return false
        if (ignoredLangs.any { normalizeLanguageTag(it) == normalizedDetected }) return false
        return true
    }

    fun displayLanguageName(langCode: String, displayLocale: Locale = Locale.getDefault()): String {
        val normalized = normalizeLanguageTag(langCode) ?: return langCode
        val locale = Locale.forLanguageTag(normalized)
        return locale.getDisplayLanguage(displayLocale)
            .takeIf { it.isNotBlank() && !it.equals(normalized, ignoreCase = true) }
            ?: normalized.uppercase(Locale.ROOT)
    }

    private fun isCjkOrKanaOrHangul(ch: Char): Boolean {
        val block = Character.UnicodeBlock.of(ch)
        return block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS ||
            block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_A ||
            block == Character.UnicodeBlock.CJK_COMPATIBILITY_IDEOGRAPHS ||
            block == Character.UnicodeBlock.HIRAGANA ||
            block == Character.UnicodeBlock.KATAKANA ||
            block == Character.UnicodeBlock.HANGUL_SYLLABLES ||
            block == Character.UnicodeBlock.HANGUL_JAMO
    }
}
