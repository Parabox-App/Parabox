package com.ojhdtapp.parabox.domain.service.translation

import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxPlainText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MessageTextPreprocessorTest {
    @Test
    fun `prepareForLanguageId strips urls, mentions, and short slang`() {
        assertNull(MessageTextPreprocessor.prepareForLanguageId("ok"))
        assertNull(MessageTextPreprocessor.prepareForLanguageId("https://example.com/hello"))
        assertNull(MessageTextPreprocessor.prepareForLanguageId("@alice 666"))
        assertNull(MessageTextPreprocessor.prepareForLanguageId("hi"))
        assertEquals("こんにちは", MessageTextPreprocessor.prepareForLanguageId("こんにちは"))
        assertEquals("Good morning everyone!", MessageTextPreprocessor.prepareForLanguageId("Good morning everyone!"))
    }

    @Test
    fun `normalizeLanguageTag normalizes tags and excludes romanized variants`() {
        assertEquals("zh", MessageTextPreprocessor.normalizeLanguageTag("zh-Hans"))
        assertEquals("zh", MessageTextPreprocessor.normalizeLanguageTag("zh_CN"))
        assertEquals("en", MessageTextPreprocessor.normalizeLanguageTag("en-US"))
        assertEquals("he", MessageTextPreprocessor.normalizeLanguageTag("iw"))
        assertNull(MessageTextPreprocessor.normalizeLanguageTag("und"))
        assertNull(MessageTextPreprocessor.normalizeLanguageTag("zh-Latn"))
        assertNull(MessageTextPreprocessor.normalizeLanguageTag("ja-Latn"))
    }

    @Test
    fun `isForeignLanguage respects target language and ignored set`() {
        assertTrue(MessageTextPreprocessor.isForeignLanguage("ja", "zh", emptySet()))
        assertFalse(MessageTextPreprocessor.isForeignLanguage("zh-Hans", "zh", emptySet()))
        assertFalse(MessageTextPreprocessor.isForeignLanguage("en", "zh", setOf("en")))
        assertFalse(MessageTextPreprocessor.isForeignLanguage("und", "zh", emptySet()))
    }

    @Test
    fun `extractTranslatableText joins non-blank plain text elements`() {
        val text = MessageTextPreprocessor.extractTranslatableText(
            listOf(
                ParaboxPlainText("Hello"),
                ParaboxPlainText("   "),
                ParaboxPlainText("World"),
            )
        )
        assertEquals("Hello\nWorld", text)
    }
}
