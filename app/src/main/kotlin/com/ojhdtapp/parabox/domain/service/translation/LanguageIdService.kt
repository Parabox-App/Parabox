package com.ojhdtapp.parabox.domain.service.translation

import android.util.Log
import android.util.LruCache
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.languageid.LanguageIdentificationOptions
import com.google.mlkit.nl.languageid.LanguageIdentifier
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxMessageElement
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LanguageIdService @Inject constructor() {
    companion object {
        private const val TAG = "LanguageIdService"
        private const val CONFIDENCE_THRESHOLD = 0.65f
        private const val UNDETERMINED_SENTINEL = "__und__"
    }

    private val client: LanguageIdentifier by lazy {
        val options = LanguageIdentificationOptions.Builder()
            .setConfidenceThreshold(CONFIDENCE_THRESHOLD)
            .build()
        LanguageIdentification.getClient(options)
    }

    private val cache = LruCache<String, String>(512)

    suspend fun identifyLanguage(elements: List<ParaboxMessageElement>): String? {
        val rawText = MessageTextPreprocessor.extractTranslatableText(elements)
        return identifyLanguage(rawText)
    }

    suspend fun identifyLanguage(rawText: String): String? {
        val cleaned = MessageTextPreprocessor.prepareForLanguageId(rawText) ?: return null
        val cacheKey = cleaned.take(256)
        synchronized(cache) {
            cache.get(cacheKey)?.let { cached ->
                return cached.takeIf { it != UNDETERMINED_SENTINEL }
            }
        }
        return withContext(Dispatchers.Default) {
            val detected = runCatching {
                val rawTag = client.identifyLanguage(cleaned).await()
                MessageTextPreprocessor.normalizeLanguageTag(rawTag)
            }.onFailure { err ->
                Log.w(TAG, "Language identification failed: ${err.message}")
            }.getOrNull()

            synchronized(cache) {
                cache.put(cacheKey, detected ?: UNDETERMINED_SENTINEL)
            }
            detected
        }
    }
}
