package com.ojhdtapp.parabox.domain.service.translation

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.edit
import com.ojhdtapp.parabox.core.util.DataStoreKeys
import com.ojhdtapp.parabox.core.util.dataStore
import com.ojhdtapp.parabox.data.local.AppDatabase
import com.ojhdtapp.parabox.data.local.entity.MessageTranslationEntity
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxMessageElement
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MessageTranslationOrchestrator @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: AppDatabase,
    private val languageIdService: LanguageIdService,
    private val mlKitEngine: MlKitTranslationEngine,
    private val firebaseAiEngine: FirebaseAiTranslationEngine,
    val modelManager: TranslationModelManager,
) {
    companion object {
        private const val TAG = "TranslationOrchestrator"
        private const val MAX_CONCURRENT_TRANSLATIONS = 2
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val translationSemaphore = Semaphore(MAX_CONCURRENT_TRANSLATIONS)
    private val inFlightMessageIds = ConcurrentHashMap.newKeySet<Long>()

    private val _inFlightStates = MutableStateFlow<Map<Long, MessageTranslationUiState>>(emptyMap())
    val inFlightStates: StateFlow<Map<Long, MessageTranslationUiState>> = _inFlightStates.asStateFlow()

    private val _detectedLanguages = MutableStateFlow<Map<Long, String>>(emptyMap())
    val detectedLanguages: StateFlow<Map<Long, String>> = _detectedLanguages.asStateFlow()

    suspend fun currentSettings(): TranslationSettingsSnapshot {
        val prefs = context.dataStore.data.firstOrNull() ?: return TranslationSettingsSnapshot()
        return TranslationSettingsSnapshot(
            enabled = prefs[DataStoreKeys.SETTINGS_ML_KIT_TRANSLATION] ?: false,
            autoTranslateIncoming = prefs[DataStoreKeys.SETTINGS_TRANSLATION_AUTO_TRIGGER] ?: false,
            displayMode = prefs[DataStoreKeys.SETTINGS_TRANSLATION_DISPLAY_MODE]
                ?.let { DataStoreKeys.TranslationDisplayMode.fromOrdinal(it) }
                ?: DataStoreKeys.TranslationDisplayMode.INLINE_BILINGUAL,
            engineMode = prefs[DataStoreKeys.SETTINGS_TRANSLATION_ENGINE]
                ?.let { DataStoreKeys.TranslationEngineMode.fromOrdinal(it) }
                ?: DataStoreKeys.TranslationEngineMode.HYBRID_ON_DEVICE_FIRST,
            targetLangOverride = prefs[DataStoreKeys.SETTINGS_TRANSLATION_TARGET_LANG] ?: "",
            ignoredLangs = prefs[DataStoreKeys.SETTINGS_TRANSLATION_IGNORED_LANGS] ?: emptySet(),
            wifiOnlyDownload = prefs[DataStoreKeys.SETTINGS_TRANSLATION_WIFI_ONLY_DOWNLOAD] ?: true,
        )
    }

    /**
     * Observes persisted translations for the given chat IDs merged with live in-flight states.
     */
    fun observeChatTranslations(
        chatIds: List<Long>,
        targetLang: String,
    ): Flow<Map<Long, MessageTranslationUiState>> {
        val normalizedTarget = MessageTextPreprocessor.normalizeLanguageTag(targetLang) ?: "en"
        val dbFlow = if (chatIds.isEmpty()) {
            MutableStateFlow(emptyList())
        } else {
            db.messageTranslationDao.observeByChatIds(chatIds, normalizedTarget)
        }
        return combine(dbFlow, _inFlightStates) { entities, inFlight ->
            val result = HashMap<Long, MessageTranslationUiState>(entities.size + inFlight.size)
            for (entity in entities) {
                result[entity.messageId] = entity.toUiState()
            }
            for ((msgId, state) in inFlight) {
                result[msgId] = state
            }
            result
        }
    }

    /**
     * Identifies and caches the language for a message so long-press menus know whether to offer translation.
     */
    suspend fun detectAndCacheLanguage(
        messageId: Long,
        contents: List<ParaboxMessageElement>,
    ): String? {
        _detectedLanguages.value[messageId]?.let { return it }
        val detected = languageIdService.identifyLanguage(contents) ?: return null
        _detectedLanguages.update { current ->
            if (current[messageId] == detected) current else current + (messageId to detected)
        }
        return detected
    }

    /**
     * Hook invoked by MainRepositoryImpl for newly received real-time messages (non-backfill, !sentByMe).
     */
    fun onIncomingRealtimeMessage(
        messageId: Long,
        chatId: Long,
        contents: List<ParaboxMessageElement>,
    ) {
        if (messageId <= 0L) return
        scope.launch {
            val settings = currentSettings()
            if (!settings.enabled || !settings.autoTranslateIncoming) return@launch
            val detected = detectAndCacheLanguage(messageId, contents) ?: return@launch
            val targetLang = settings.resolveTargetLanguage()
            if (!MessageTextPreprocessor.isForeignLanguage(detected, targetLang, settings.ignoredLangs)) {
                return@launch
            }
            val existing = db.messageTranslationDao.get(messageId, targetLang)
            if (existing != null) return@launch
            translateMessageInternal(
                messageId = messageId,
                chatId = chatId,
                contents = contents,
                settings = settings,
                knownSourceLang = detected,
                forceCloud = false,
                forceRetranslate = false,
            )
        }
    }

    /**
     * Called gently when a message enters the chat viewport.
     * Always runs lightweight LID (when translation is enabled) so the long-press menu is instant;
     * if auto-translate is enabled and message is not sentByMe, triggers translation if not cached.
     */
    suspend fun onMessageVisibleInViewport(
        messageId: Long,
        chatId: Long,
        contents: List<ParaboxMessageElement>,
        sentByMe: Boolean,
    ) {
        if (messageId <= 0L) return
        val settings = currentSettings()
        if (!settings.enabled) return
        val detected = detectAndCacheLanguage(messageId, contents) ?: return
        if (sentByMe || !settings.autoTranslateIncoming) return
        val targetLang = settings.resolveTargetLanguage()
        if (!MessageTextPreprocessor.isForeignLanguage(detected, targetLang, settings.ignoredLangs)) {
            return
        }
        val existing = db.messageTranslationDao.get(messageId, targetLang)
        if (existing != null) return
        scope.launch {
            translateMessageInternal(
                messageId = messageId,
                chatId = chatId,
                contents = contents,
                settings = settings,
                knownSourceLang = detected,
                forceCloud = false,
                forceRetranslate = false,
            )
        }
    }

    /**
     * Manual trigger (e.g. from CascadeDropdownMenu secondary menu or retry button).
     */
    fun translateMessage(
        messageId: Long,
        chatId: Long,
        contents: List<ParaboxMessageElement>,
        forceCloud: Boolean = false,
        forceRetranslate: Boolean = false,
    ) {
        if (messageId <= 0L) return
        scope.launch {
            val settings = currentSettings()
            translateMessageInternal(
                messageId = messageId,
                chatId = chatId,
                contents = contents,
                settings = settings,
                knownSourceLang = _detectedLanguages.value[messageId],
                forceCloud = forceCloud,
                forceRetranslate = forceRetranslate,
            )
        }
    }

    fun toggleTranslationVisibility(messageId: Long) {
        if (messageId <= 0L) return
        scope.launch {
            val settings = currentSettings()
            val targetLang = settings.resolveTargetLanguage()
            val existing = db.messageTranslationDao.get(messageId, targetLang) ?: return@launch
            db.messageTranslationDao.updateVisibility(
                messageId = messageId,
                targetLang = targetLang,
                isVisible = !existing.isVisible,
            )
        }
    }

    fun ignoreSourceLanguage(langCode: String) {
        val normalized = MessageTextPreprocessor.normalizeLanguageTag(langCode) ?: return
        scope.launch {
            context.dataStore.edit { prefs ->
                val current = prefs[DataStoreKeys.SETTINGS_TRANSLATION_IGNORED_LANGS] ?: emptySet()
                prefs[DataStoreKeys.SETTINGS_TRANSLATION_IGNORED_LANGS] = current + normalized
            }
        }
    }

    private suspend fun translateMessageInternal(
        messageId: Long,
        chatId: Long,
        contents: List<ParaboxMessageElement>,
        settings: TranslationSettingsSnapshot,
        knownSourceLang: String?,
        forceCloud: Boolean,
        forceRetranslate: Boolean,
    ) {
        if (!inFlightMessageIds.add(messageId)) return
        val targetLang = settings.resolveTargetLanguage()
        try {
            if (!forceRetranslate) {
                val existing = db.messageTranslationDao.get(messageId, targetLang)
                if (existing != null) {
                    if (!existing.isVisible) {
                        db.messageTranslationDao.updateVisibility(messageId, targetLang, true)
                    }
                    return
                }
            }

            val rawText = MessageTextPreprocessor.extractTranslatableText(contents)
            if (rawText.isBlank()) return

            val sourceLang = knownSourceLang ?: detectAndCacheLanguage(messageId, contents)
            if (sourceLang == null) {
                setInFlightState(messageId, MessageTranslationUiState.Failed("Unable to detect language"))
                return
            }
            if (sourceLang == targetLang) {
                clearInFlightState(messageId)
                return
            }

            setInFlightState(messageId, MessageTranslationUiState.Translating(sourceLang))

            val result = translationSemaphore.withPermit {
                executeWithEngineStrategy(
                    messageId = messageId,
                    text = rawText,
                    sourceLang = sourceLang,
                    targetLang = targetLang,
                    settings = settings,
                    forceCloud = forceCloud,
                )
            }

            result.onSuccess { translated ->
                db.messageTranslationDao.upsert(
                    MessageTranslationEntity(
                        messageId = messageId,
                        chatId = chatId,
                        sourceLang = translated.sourceLang,
                        targetLang = translated.targetLang,
                        translatedText = translated.translatedText,
                        engine = translated.engine.dbCode,
                        isVisible = true,
                        updatedAt = System.currentTimeMillis(),
                    )
                )
                clearInFlightState(messageId)
            }.onFailure { err ->
                Log.w(TAG, "Translation failed for message=$messageId: ${err.message}")
                setInFlightState(
                    messageId,
                    MessageTranslationUiState.Failed(
                        errorMessage = err.message ?: "Translation failed",
                        sourceLang = sourceLang,
                    ),
                )
            }
        } finally {
            inFlightMessageIds.remove(messageId)
        }
    }

    private suspend fun executeWithEngineStrategy(
        messageId: Long,
        text: String,
        sourceLang: String,
        targetLang: String,
        settings: TranslationSettingsSnapshot,
        forceCloud: Boolean,
    ): Result<TranslationResult> {
        if (forceCloud || settings.engineMode == DataStoreKeys.TranslationEngineMode.CLOUD_GEMINI) {
            return firebaseAiEngine.translate(text, sourceLang, targetLang)
        }

        val mlKitSupported = mlKitEngine.supportsLanguagePair(sourceLang, targetLang)
        if (mlKitSupported) {
            val onDeviceResult = mlKitEngine.translate(
                text = text,
                sourceLang = sourceLang,
                targetLang = targetLang,
                requireWifiForDownload = settings.wifiOnlyDownload,
                onDownloadingModel = { missingLangs ->
                    setInFlightState(
                        messageId,
                        MessageTranslationUiState.DownloadingModel(
                            missingLangs = missingLangs,
                        ),
                    )
                },
            )
            if (onDeviceResult.isSuccess) {
                return onDeviceResult
            }
            // If user explicitly chose ON_DEVICE_ONLY, do not fall back to cloud.
            if (settings.engineMode == DataStoreKeys.TranslationEngineMode.ON_DEVICE_ONLY) {
                return onDeviceResult
            }
            Log.i(TAG, "On-device ML Kit failed; falling back to Firebase AI Logic (Gemini Flash-Lite)")
            setInFlightState(messageId, MessageTranslationUiState.Translating(sourceLang))
            return firebaseAiEngine.translate(text, sourceLang, targetLang)
        }

        return if (settings.engineMode == DataStoreKeys.TranslationEngineMode.HYBRID_ON_DEVICE_FIRST) {
            firebaseAiEngine.translate(text, sourceLang, targetLang)
        } else {
            Result.failure(IllegalArgumentException("Language pair $sourceLang -> $targetLang not supported on-device"))
        }
    }

    private fun setInFlightState(messageId: Long, state: MessageTranslationUiState) {
        _inFlightStates.update { it + (messageId to state) }
    }

    private fun clearInFlightState(messageId: Long) {
        _inFlightStates.update { it - messageId }
    }
}
