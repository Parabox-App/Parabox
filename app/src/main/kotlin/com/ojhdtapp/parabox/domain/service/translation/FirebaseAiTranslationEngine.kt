package com.ojhdtapp.parabox.domain.service.translation

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseAiTranslationEngine @Inject constructor() {
    companion object {
        private const val TAG = "FirebaseAiTranslation"
        private const val MODEL_NAME = "gemini-2.5-flash-lite"
    }

    private val model by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                temperature = 0.1f
            },
            systemInstruction = content {
                text(
                    "You are an instant-messaging translator. Translate the user's message naturally into the requested target language. " +
                        "Preserve URLs, @mentions, code snippets, formatting, line breaks, and emojis intact. " +
                        "Output ONLY the translated text with no quotes, explanations, or commentary."
                )
            },
        )
    }

    suspend fun translate(
        text: String,
        sourceLang: String,
        targetLang: String,
    ): Result<TranslationResult> = withContext(Dispatchers.IO) {
        val targetDisplay = MessageTextPreprocessor.displayLanguageName(targetLang, Locale.ENGLISH)
        val sourceDisplay = MessageTextPreprocessor.displayLanguageName(sourceLang, Locale.ENGLISH)
        val prompt = "Translate from $sourceDisplay ($sourceLang) to $targetDisplay ($targetLang):\n\n$text"
        runCatching {
            val response = model.generateContent(prompt)
            val translated = response.text?.trim()
                ?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("Empty response from Gemini Flash-Lite")
            TranslationResult(
                translatedText = translated,
                sourceLang = sourceLang,
                targetLang = targetLang,
                engine = TranslationEngineKind.CLOUD_GEMINI,
            )
        }.onFailure { err ->
            Log.w(TAG, "Firebase AI translation ($sourceLang -> $targetLang) failed: ${err.message}")
        }
    }
}
