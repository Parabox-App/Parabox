package com.ojhdtapp.parabox.domain.service.translation

import com.ojhdtapp.parabox.core.util.DataStoreKeys
import com.ojhdtapp.parabox.data.local.entity.MessageTranslationEntity
import java.util.Locale

enum class TranslationEngineKind(val dbCode: Int) {
    ML_KIT(MessageTranslationEntity.ENGINE_ML_KIT),
    CLOUD_GEMINI(MessageTranslationEntity.ENGINE_CLOUD_GEMINI);

    companion object {
        fun fromDbCode(code: Int): TranslationEngineKind =
            entries.firstOrNull { it.dbCode == code } ?: ML_KIT
    }
}

data class TranslationResult(
    val translatedText: String,
    val sourceLang: String,
    val targetLang: String,
    val engine: TranslationEngineKind,
)

sealed interface MessageTranslationUiState {
    data object None : MessageTranslationUiState

    data class Translating(
        val sourceLang: String? = null,
    ) : MessageTranslationUiState

    data class DownloadingModel(
        val missingLangs: List<String>,
    ) : MessageTranslationUiState

    data class Success(
        val sourceLang: String,
        val targetLang: String,
        val translatedText: String,
        val engine: TranslationEngineKind,
    ) : MessageTranslationUiState

    data class Collapsed(
        val sourceLang: String,
        val targetLang: String,
        val translatedText: String,
        val engine: TranslationEngineKind,
    ) : MessageTranslationUiState

    data class Failed(
        val errorMessage: String,
        val sourceLang: String? = null,
    ) : MessageTranslationUiState
}

data class TranslationSettingsSnapshot(
    val enabled: Boolean = false,
    val autoTranslateIncoming: Boolean = false,
    val displayMode: DataStoreKeys.TranslationDisplayMode = DataStoreKeys.TranslationDisplayMode.INLINE_BILINGUAL,
    val engineMode: DataStoreKeys.TranslationEngineMode = DataStoreKeys.TranslationEngineMode.HYBRID_ON_DEVICE_FIRST,
    val targetLangOverride: String = "",
    val ignoredLangs: Set<String> = emptySet(),
    val wifiOnlyDownload: Boolean = true,
) {
    fun resolveTargetLanguage(): String {
        val raw = targetLangOverride.trim().ifBlank { Locale.getDefault().language }
        return MessageTextPreprocessor.normalizeLanguageTag(raw) ?: "en"
    }
}

fun MessageTranslationEntity.toUiState(): MessageTranslationUiState {
    val engineKind = TranslationEngineKind.fromDbCode(engine)
    return if (isVisible) {
        MessageTranslationUiState.Success(
            sourceLang = sourceLang,
            targetLang = targetLang,
            translatedText = translatedText,
            engine = engineKind,
        )
    } else {
        MessageTranslationUiState.Collapsed(
            sourceLang = sourceLang,
            targetLang = targetLang,
            translatedText = translatedText,
            engine = engineKind,
        )
    }
}
