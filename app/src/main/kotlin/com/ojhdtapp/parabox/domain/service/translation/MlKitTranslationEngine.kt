package com.ojhdtapp.parabox.domain.service.translation

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

class WifiRequiredForModelDownloadException(
    val missingLangs: List<String>,
) : IllegalStateException(
    "Wi-Fi required to download ML Kit language model(s): ${missingLangs.joinToString()}"
)

@Singleton
class TranslationModelManager @Inject constructor() {
    companion object {
        private const val TAG = "TranslationModelManager"
        private const val MODEL_DOWNLOAD_TIMEOUT_MS = 45_000L
    }

    private val modelManager: RemoteModelManager by lazy { RemoteModelManager.getInstance() }

    suspend fun getDownloadedLanguages(): Set<String> = withContext(Dispatchers.IO) {
        runCatching {
            modelManager.getDownloadedModels(TranslateRemoteModel::class.java)
                .await()
                .map { it.language }
                .toSet()
        }.getOrDefault(emptySet())
    }

    suspend fun isModelDownloaded(langCode: String): Boolean = withContext(Dispatchers.IO) {
        val mlKitLang = TranslateLanguage.fromLanguageTag(langCode) ?: return@withContext false
        val model = TranslateRemoteModel.Builder(mlKitLang).build()
        runCatching {
            modelManager.isModelDownloaded(model).await()
        }.getOrDefault(false)
    }

    suspend fun downloadLanguageModel(langCode: String, requireWifi: Boolean): Result<Unit> =
        withContext(Dispatchers.IO) {
            val mlKitLang = TranslateLanguage.fromLanguageTag(langCode)
                ?: return@withContext Result.failure(IllegalArgumentException("Unsupported ML Kit language: $langCode"))
            val model = TranslateRemoteModel.Builder(mlKitLang).build()
            val conditions = DownloadConditions.Builder().apply {
                if (requireWifi) requireWifi()
            }.build()
            runCatching {
                // If not already downloaded and cellular is allowed, clear any stale Wi-Fi-paused
                // DownloadManager job so ML Kit enqueues a fresh download with updated conditions.
                if (!requireWifi && !isModelDownloaded(mlKitLang)) {
                    runCatching { modelManager.deleteDownloadedModel(model).await() }
                }
                withTimeout(MODEL_DOWNLOAD_TIMEOUT_MS) {
                    modelManager.download(model, conditions).await()
                }
                Unit
            }.onFailure { err ->
                Log.w(TAG, "Failed to download model '$langCode' (requireWifi=$requireWifi): ${err.message}")
            }
        }

    suspend fun deleteLanguageModel(langCode: String): Result<Unit> = withContext(Dispatchers.IO) {
        val mlKitLang = TranslateLanguage.fromLanguageTag(langCode)
            ?: return@withContext Result.failure(IllegalArgumentException("Unsupported ML Kit language: $langCode"))
        val model = TranslateRemoteModel.Builder(mlKitLang).build()
        runCatching {
            modelManager.deleteDownloadedModel(model).await()
            Unit
        }
    }

    fun getAllSupportedLanguages(): List<String> = TranslateLanguage.getAllLanguages()
}

@Singleton
class MlKitTranslationEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    private val modelManager: TranslationModelManager,
) {
    companion object {
        private const val TAG = "MlKitTranslationEngine"
        private const val MODEL_DOWNLOAD_TIMEOUT_MS = 25_000L
        private const val TRANSLATE_TIMEOUT_MS = 15_000L
    }

    private val translators = ConcurrentHashMap<String, Translator>()
    private val translatorMutex = Mutex()

    fun supportsLanguagePair(sourceLang: String, targetLang: String): Boolean {
        return TranslateLanguage.fromLanguageTag(sourceLang) != null &&
            TranslateLanguage.fromLanguageTag(targetLang) != null
    }

    fun isOnUnmeteredNetwork(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val activeNetwork = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }

    suspend fun translate(
        text: String,
        sourceLang: String,
        targetLang: String,
        requireWifiForDownload: Boolean,
        onDownloadingModel: suspend (missingLangs: List<String>) -> Unit = {},
    ): Result<TranslationResult> = withContext(Dispatchers.IO) {
        val mlSource = TranslateLanguage.fromLanguageTag(sourceLang)
            ?: return@withContext Result.failure(IllegalArgumentException("Unsupported source language: $sourceLang"))
        val mlTarget = TranslateLanguage.fromLanguageTag(targetLang)
            ?: return@withContext Result.failure(IllegalArgumentException("Unsupported target language: $targetLang"))

        runCatching {
            val sourceReady = modelManager.isModelDownloaded(mlSource)
            val targetReady = modelManager.isModelDownloaded(mlTarget)
            val missingLangs = buildList {
                if (!sourceReady) add(sourceLang)
                if (!targetReady && targetLang != sourceLang) add(targetLang)
            }

            if (missingLangs.isNotEmpty()) {
                if (requireWifiForDownload && !isOnUnmeteredNetwork()) {
                    Log.i(
                        TAG,
                        "Skipping ML Kit model download for $missingLangs: Wi-Fi required but device is on metered network"
                    )
                    throw WifiRequiredForModelDownloadException(missingLangs)
                }
                onDownloadingModel(missingLangs)
                val missingMlCodes = buildList {
                    if (!sourceReady) add(mlSource)
                    if (!targetReady && mlTarget != mlSource) add(mlTarget)
                }
                for (code in missingMlCodes) {
                    val downloadRes = modelManager.downloadLanguageModel(code, requireWifi = requireWifiForDownload)
                    downloadRes.getOrThrow()
                }
            }

            val translator = getOrCreateTranslator(mlSource, mlTarget)
            val translated = withTimeout(TRANSLATE_TIMEOUT_MS) {
                translator.translate(text).await().trim()
            }
            TranslationResult(
                translatedText = translated,
                sourceLang = sourceLang,
                targetLang = targetLang,
                engine = TranslationEngineKind.ML_KIT,
            )
        }.onFailure { err ->
            Log.w(TAG, "ML Kit translation ($sourceLang -> $targetLang) failed: ${err.message}")
        }
    }

    private suspend fun getOrCreateTranslator(source: String, target: String): Translator {
        val key = "$source->$target"
        translators[key]?.let { return it }
        return translatorMutex.withLock {
            translators.getOrPut(key) {
                val options = TranslatorOptions.Builder()
                    .setSourceLanguage(source)
                    .setTargetLanguage(target)
                    .build()
                Translation.getClient(options)
            }
        }
    }
}
