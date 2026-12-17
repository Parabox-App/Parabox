package com.ojhdtapp.parabox.core.util

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.ojhdtapp.parabox.R
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

suspend fun <T> Context.getDataStoreValue(key: Preferences.Key<T>, defaultValue: T): T {
    return dataStore.data.map { preferences ->
        preferences[key]
    }.firstOrNull() ?: defaultValue
}

fun <T> Context.getDataStoreValueFlow(key: Preferences.Key<T>, defaultValue: T): Flow<T> {
    return dataStore.data.map { preferences ->
        preferences[key] ?: defaultValue
    }
}

object DataStoreKeys {
    val SEND_MESSAGE_ID = longPreferencesKey("send_message_id")
    val USER_NAME = stringPreferencesKey("user_name")
    val USER_AVATAR = stringPreferencesKey("user_avatar")
    val GUIDE_STEP = stringPreferencesKey("guide_step")
    val IS_FIRST_LAUNCH = booleanPreferencesKey("is_first_launch")

    val SETTINGS_ENABLE_MARQUEE_EFFECT_ON_CHAT_NAME = booleanPreferencesKey("settings_enable_marquee_effect_on_chat_name")
    val SETTINGS_ENABLE_SWIPE_TO_DISMISS = booleanPreferencesKey("settings_enable_swipe_to_dismiss")
    val SETTINGS_DISPLAY_AVATAR_ON_TOP_APPBAR = booleanPreferencesKey("settings_display_avatar_on_top_appbar")
    val SETTINGS_DISPLAY_TIME_ON_EACH_MSG = booleanPreferencesKey("settings_display_time_on_each_msg")
    val SETTINGS_ENABLE_INNER_BROWSER = booleanPreferencesKey("settings_enable_inner_browser")
    val SETTINGS_SEND_VIA_ENTER = booleanPreferencesKey("settings_send_via_enter")
    val SETTINGS_ENABLE_HISTORY_GAP_HEAL = booleanPreferencesKey("settings_enable_history_gap_heal")
    val SETTINGS_ENABLE_IMAGE_STACK = booleanPreferencesKey("settings_enable_image_stack")
    val SETTINGS_DISPLAY_VIDEO_FILE_AS_VIDEO = booleanPreferencesKey("settings_display_video_file_as_video")


    val SETTINGS_WORKING_MODE = intPreferencesKey("settings_working_mode")
    val SETTINGS_CLOUD_SERVICE = intPreferencesKey("settings_cloud_service")
    val SETTINGS_AUTO_BACKUP = booleanPreferencesKey("settings_auto_backup")
    val SETTINGS_AUTO_BACKUP_FILE_MAX_SIZE =
        floatPreferencesKey("settings_auto_backup_file_max_size")
    val SETTINGS_AUTO_DELETE_LOCAL_FILE = booleanPreferencesKey("settings_auto_delete_local_file")
    val SETTINGS_ENABLE_FCM = booleanPreferencesKey("settings_enable_fcm")
    val SETTINGS_ENABLE_FCM_CUSTOM_URL = booleanPreferencesKey("settings_enable_fcm_custom_url")
    val SETTINGS_FCM_OFFICIAL_URL = stringPreferencesKey("settings_fcm_official_url")
    val SETTINGS_FCM_URL = stringPreferencesKey("settings_fcm_url")
    val SETTINGS_FCM_HTTPS = booleanPreferencesKey("settings_fcm_https")
    val SETTINGS_FCM_ROLE = intPreferencesKey("settings_fcm_role")
    val SETTINGS_FCM_CLOUD_STORAGE = intPreferencesKey("settings_fcm_cloud_storage")
    val SETTINGS_FCM_ENABLE_CACHE = booleanPreferencesKey("settings_fcm_enable_cache")
    val SETTINGS_FCM_ENABLE_FILE_CACHE = booleanPreferencesKey("settings_fcm_enable_file_cache")
    val SETTINGS_AUTO_DELETE_LOCAL_RESOURCE =
        booleanPreferencesKey("settings_auto_delete_local_resource")
    val SETTINGS_AUTO_DELETE_LOCAL_RESOURCE_BEFORE_DAYS =
        floatPreferencesKey("settings_auto_delete_local_resource_before_days")
    val SETTINGS_ENABLE_DYNAMIC_COLOR = booleanPreferencesKey("settings_enable_dynamic_color")
    val SETTINGS_THEME = intPreferencesKey("settings_theme")
    val SETTINGS_DARK_MODE = intPreferencesKey("settings_dark_mode")
    val SETTINGS_FONT_FAMILY = stringPreferencesKey("settings_font_family")
    val SETTINGS_CHINESE_FONT_FAMILY = stringPreferencesKey("settings_chinese_font_family")
    val SETTINGS_AVATAR_SHAPE = stringPreferencesKey("settings_avatar_shape")
    val SETTINGS_USE_FLOATING_NAVIGATION = booleanPreferencesKey("settings_use_floating_navigation")
    val SETTINGS_DISABLE_COMPACT_DRAWER = booleanPreferencesKey("settings_disable_compact_drawer")
    val SETTINGS_ENABLE_STATUS_BAR_BLUR = booleanPreferencesKey("settings_enable_status_bar_blur")
    val SETTINGS_CHAT_BACKGROUND_URI = stringPreferencesKey("settings_chat_background_uri")
    val SETTINGS_CHAT_BACKGROUND_SEED_COLOR = intPreferencesKey("settings_chat_background_seed_color")
    val SETTINGS_CHAT_BACKGROUND_TOP_LUMINANCE = floatPreferencesKey("settings_chat_background_top_luminance")
    val SETTINGS_CHAT_BACKGROUND_BOTTOM_LUMINANCE = floatPreferencesKey("settings_chat_background_bottom_luminance")
    val SETTINGS_CHAT_BACKGROUND_ENABLE_MONET = booleanPreferencesKey("settings_chat_background_enable_monet")
    val SETTINGS_CHAT_BACKGROUND_ENABLE_BLUR = booleanPreferencesKey("settings_chat_background_enable_blur")
    val SETTINGS_ML_KIT_ENTITY_EXTRACTION =
        booleanPreferencesKey("settings_ml_kit_entity_extraction")
    val SETTINGS_ML_KIT_SMART_REPLY = booleanPreferencesKey("settings_ml_kit_smart_reply")
    val SETTINGS_ML_KIT_TRANSLATION = booleanPreferencesKey("settings_ml_kit_translation")
    val SETTINGS_TRANSLATION_AUTO_TRIGGER = booleanPreferencesKey("settings_translation_auto_trigger")
    val SETTINGS_TRANSLATION_DISPLAY_MODE = intPreferencesKey("settings_translation_display_mode")
    val SETTINGS_TRANSLATION_ENGINE = intPreferencesKey("settings_translation_engine")
    val SETTINGS_TRANSLATION_TARGET_LANG = stringPreferencesKey("settings_translation_target_lang")
    val SETTINGS_TRANSLATION_IGNORED_LANGS = stringSetPreferencesKey("settings_translation_ignored_langs")
    val SETTINGS_TRANSLATION_WIFI_ONLY_DOWNLOAD = booleanPreferencesKey("settings_translation_wifi_only_download")
    val SETTINGS_ALLOW_BUBBLE_HOME = booleanPreferencesKey("settings_allow_bubble_home")
    val SETTINGS_ALLOW_FOREGROUND_NOTIFICATION =
        booleanPreferencesKey("settings_allow_foreground_notification")


    val GOOGLE_MAIL = stringPreferencesKey("google_mail")
    val GOOGLE_NAME = stringPreferencesKey("google_name")

    //    val GOOGLE_LOGIN = booleanPreferencesKey("google_login")
    val GOOGLE_AVATAR = stringPreferencesKey("google_avatar")
    val GOOGLE_WORK_FOLDER_ID = stringPreferencesKey("google_work_folder_id")

    val CLOUD_TOTAL_SPACE = longPreferencesKey("cloud_total_space")
    val CLOUD_USED_SPACE = longPreferencesKey("cloud_used_space")
    val CLOUD_APP_USED_SPACE = longPreferencesKey("cloud_app_used_space")

    val ONEDRIVE_NAME = stringPreferencesKey("onedrive_name")
    val ONEDRIVE_MAIL = stringPreferencesKey("onedrive_mail")
    val ONEDRIVE_TOTAL_SPACE = longPreferencesKey("onedrive_total_space")
    val ONEDRIVE_USED_SPACE = longPreferencesKey("onedrive_used_space")
    val ONEDRIVE_APP_USED_SPACE = longPreferencesKey("onedrive_app_used_space")

    val REQUEST_NOTIFICATION_PERMISSION_FIRST_TIME =
        booleanPreferencesKey("show_notification_first_time")

    val FCM_TOKEN = stringPreferencesKey("fcm_token")
    val FCM_TARGET_TOKENS = stringSetPreferencesKey("fcm_target_tokens")
    val FCM_LOOPBACK_TOKEN = stringPreferencesKey("fcm_loopback_token")

    val TENCENT_COS_SECRET_ID = stringPreferencesKey("tencent_cos_secret_id")
    val TENCENT_COS_SECRET_KEY = stringPreferencesKey("tencent_cos_secret_key")
    val TENCENT_COS_BUCKET = stringPreferencesKey("tencent_cos_bucket")
    val TENCENT_COS_REGION = stringPreferencesKey("tencent_cos_region")

    val QINIU_KODO_ACCESS_KEY = stringPreferencesKey("qiniu_kodo_access_key")
    val QINIU_KODO_SECRET_KEY = stringPreferencesKey("qiniu_kodo_secret_key")
    val QINIU_KODO_BUCKET = stringPreferencesKey("qiniu_kodo_bucket")
    val QINIU_KODO_DOMAIN = stringPreferencesKey("qiniu_kodo_domain")

    val MESSAGE_BADGE_NUM = intPreferencesKey("message_badge_num")

    const val DEFAULT_USER_NAME = "Me"

    val CHAT_FILTERS = stringPreferencesKey("chat_filters")
    val TRUSTED_EXTENSION_SIGNATURES = stringPreferencesKey("trusted_extension_signatures")

    enum class DarkMode(val nameResId: Int) {
        NO(R.string.darkmode_night_no),
        YES(R.string.darkmode_night_yes),
        FOLLOW_SYSTEM(R.string.darkmode_follow_system);
        companion object {
            fun fromOrdinal(ordinal: Int) = entries.first { it.ordinal == ordinal }
        }
    }

    enum class TranslationDisplayMode {
        INLINE_BILINGUAL,
        REPLACE_ORIGINAL;

        companion object {
            fun fromOrdinal(ordinal: Int): TranslationDisplayMode =
                entries.getOrElse(ordinal) { INLINE_BILINGUAL }
        }
    }

    enum class TranslationEngineMode {
        HYBRID_ON_DEVICE_FIRST,
        ON_DEVICE_ONLY,
        CLOUD_GEMINI;

        companion object {
            fun fromOrdinal(ordinal: Int): TranslationEngineMode =
                entries.getOrElse(ordinal) { HYBRID_ON_DEVICE_FIRST }
        }
    }
}