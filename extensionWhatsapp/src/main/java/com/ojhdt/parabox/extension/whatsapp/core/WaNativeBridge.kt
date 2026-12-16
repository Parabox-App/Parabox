package com.ojhdt.parabox.extension.whatsapp.core

interface WaNativeCallback {
    fun onNativeEvent(accountId: String, eventJson: String)
}

object WaNativeBridge {
    @Volatile
    private var loaded: Boolean = false

    fun ensureLoaded(): Boolean {
        if (loaded) return true
        return synchronized(this) {
            if (loaded) return@synchronized true
            try {
                System.loadLibrary("parabox_whatsapp_jni")
                loaded = true
                true
            } catch (t: Throwable) {
                false
            }
        }
    }

    external fun nativeInit(callback: WaNativeCallback): Boolean
    external fun nativeStartLoginQr(accountId: String, dataDir: String): String
    external fun nativeStartLoginPairCode(accountId: String, dataDir: String, phoneNumber: String): String
    external fun nativeStartSession(accountId: String, dataDir: String): String
    external fun nativeStopSession(accountId: String): String
    external fun nativeLogout(accountId: String): String
    external fun nativeSendMessage(accountId: String, requestJson: String): String
    external fun nativeRevokeMessage(
        accountId: String,
        chatJid: String,
        messageId: String,
        senderJid: String,
        fromMe: Boolean,
    ): String
    external fun nativeDownloadMedia(accountId: String, mediaJson: String, destPath: String): String
    external fun nativeListGroups(accountId: String): String
    external fun nativeGetGroupMetadata(accountId: String, groupJid: String): String
    external fun nativeGetUserInfo(accountId: String, userJid: String): String
    external fun nativeGetProfilePicture(accountId: String, jid: String): String
    external fun nativeIsOnWhatsApp(accountId: String, phoneNumber: String): String
    external fun nativeCreateGroup(accountId: String, subject: String, participantsJson: String): String
    external fun nativeMarkChatRead(accountId: String, chatJid: String, messageIdsJson: String, senderJid: String): String
}
