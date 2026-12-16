package com.ojhdt.parabox.extension.whatsapp.core

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

class JniWaClient : WaClientApi {
    private val eventFlows = ConcurrentHashMap<String, MutableSharedFlow<WaEvent>>()
    @Volatile
    private var initialized: Boolean = false

    private val callback = object : WaNativeCallback {
        override fun onNativeEvent(accountId: String, eventJson: String) {
            val event = parseEvent(eventJson) ?: return
            flowFor(accountId).tryEmit(event)
        }
    }

    private fun ensureInitialized(): Boolean {
        if (initialized) return true
        return synchronized(this) {
            if (initialized) return@synchronized true
            if (!WaNativeBridge.ensureLoaded()) {
                Log.e(TAG, "Failed to load libparabox_whatsapp_jni.so")
                return@synchronized false
            }
            initialized = runCatching { WaNativeBridge.nativeInit(callback) }.getOrDefault(false)
            initialized
        }
    }

    private fun flowFor(accountId: String): MutableSharedFlow<WaEvent> =
        eventFlows.computeIfAbsent(accountId) {
            MutableSharedFlow(
                replay = 0,
                extraBufferCapacity = 256,
                onBufferOverflow = BufferOverflow.DROP_OLDEST,
            )
        }

    override fun eventsFor(accountId: String): SharedFlow<WaEvent> = flowFor(accountId).asSharedFlow()

    override suspend fun startLoginQr(accountId: String, dataDir: String): Boolean =
        withContext(Dispatchers.IO) {
            if (!ensureInitialized()) return@withContext false
            parseOk(WaNativeBridge.nativeStartLoginQr(accountId, dataDir))
        }

    override suspend fun startLoginPairCode(accountId: String, dataDir: String, phoneNumber: String): Boolean =
        withContext(Dispatchers.IO) {
            if (!ensureInitialized()) return@withContext false
            parseOk(WaNativeBridge.nativeStartLoginPairCode(accountId, dataDir, phoneNumber))
        }

    override suspend fun startSession(accountId: String, dataDir: String): Boolean =
        withContext(Dispatchers.IO) {
            if (!ensureInitialized()) return@withContext false
            parseOk(WaNativeBridge.nativeStartSession(accountId, dataDir))
        }

    override suspend fun stopSession(accountId: String) {
        withContext(Dispatchers.IO) {
            if (!ensureInitialized()) return@withContext
            runCatching { WaNativeBridge.nativeStopSession(accountId) }
        }
    }

    override suspend fun logout(accountId: String): Boolean =
        withContext(Dispatchers.IO) {
            if (!ensureInitialized()) return@withContext false
            parseOk(WaNativeBridge.nativeLogout(accountId))
        }

    override suspend fun sendMessage(accountId: String, request: WaSendRequest): WaSendResult =
        withContext(Dispatchers.IO) {
            if (!ensureInitialized()) return@withContext WaSendResult(ok = false, error = "JNI not loaded")
            val raw = runCatching { WaNativeBridge.nativeSendMessage(accountId, request.toJson().toString()) }
                .getOrElse { return@withContext WaSendResult(ok = false, error = it.message ?: "JNI error") }
            val json = runCatching { JSONObject(raw) }.getOrNull()
                ?: return@withContext WaSendResult(ok = false, error = "Invalid JSON response")
            WaSendResult(
                ok = json.optBoolean("ok", false),
                messageId = json.optString("message_id"),
                timestampMs = json.optLong("timestamp_ms", System.currentTimeMillis()),
                error = json.optString("error"),
            )
        }

    override suspend fun revokeMessage(
        accountId: String,
        chatJid: String,
        messageId: String,
        senderJid: String?,
        fromMe: Boolean,
    ): Boolean = withContext(Dispatchers.IO) {
        if (!ensureInitialized()) return@withContext false
        parseOk(
            WaNativeBridge.nativeRevokeMessage(
                accountId,
                chatJid,
                messageId,
                senderJid.orEmpty(),
                fromMe,
            )
        )
    }

    override suspend fun downloadMedia(accountId: String, media: WaMediaMeta, destPath: String): Boolean =
        withContext(Dispatchers.IO) {
            if (!ensureInitialized()) return@withContext false
            parseOk(WaNativeBridge.nativeDownloadMedia(accountId, media.toJson().toString(), destPath))
        }

    override suspend fun listParticipatingGroups(accountId: String): List<WaGroupMetadata> =
        withContext(Dispatchers.IO) {
            if (!ensureInitialized()) return@withContext emptyList()
            val raw = runCatching { WaNativeBridge.nativeListGroups(accountId) }.getOrNull() ?: return@withContext emptyList()
            val json = runCatching { JSONObject(raw) }.getOrNull() ?: return@withContext emptyList()
            if (!json.optBoolean("ok", false)) return@withContext emptyList()
            val arr = json.optJSONArray("groups") ?: return@withContext emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    parseGroup(arr.optJSONObject(i))?.let(::add)
                }
            }
        }

    override suspend fun fetchGroupMetadata(accountId: String, groupJid: String): WaGroupMetadata? =
        withContext(Dispatchers.IO) {
            if (!ensureInitialized()) return@withContext null
            val raw = runCatching { WaNativeBridge.nativeGetGroupMetadata(accountId, groupJid) }.getOrNull() ?: return@withContext null
            val json = runCatching { JSONObject(raw) }.getOrNull() ?: return@withContext null
            if (!json.optBoolean("ok", false)) return@withContext null
            parseGroup(json.optJSONObject("group"))
        }

    override suspend fun fetchUserInfo(accountId: String, userJid: String): WaContactRecord? =
        withContext(Dispatchers.IO) {
            if (!ensureInitialized()) return@withContext null
            val raw = runCatching { WaNativeBridge.nativeGetUserInfo(accountId, userJid) }.getOrNull() ?: return@withContext null
            val json = runCatching { JSONObject(raw) }.getOrNull() ?: return@withContext null
            if (!json.optBoolean("ok", false)) return@withContext null
            val obj = json.optJSONObject("contact") ?: return@withContext null
            WaContactRecord(
                jid = obj.optString("jid", userJid),
                name = obj.optString("name"),
                pushName = obj.optString("push_name"),
                phone = obj.optString("phone"),
                avatarUrl = obj.optString("avatar_url"),
            )
        }

    override suspend fun fetchProfilePictureUrl(accountId: String, jid: String): String? =
        withContext(Dispatchers.IO) {
            if (!ensureInitialized()) return@withContext null
            val raw = runCatching { WaNativeBridge.nativeGetProfilePicture(accountId, jid) }.getOrNull() ?: return@withContext null
            val json = runCatching { JSONObject(raw) }.getOrNull() ?: return@withContext null
            if (!json.optBoolean("ok", false)) return@withContext null
            json.optString("url").takeIf { it.isNotBlank() }
        }

    override suspend fun isOnWhatsApp(accountId: String, phoneNumber: String): String? =
        withContext(Dispatchers.IO) {
            if (!ensureInitialized()) return@withContext null
            val raw = runCatching { WaNativeBridge.nativeIsOnWhatsApp(accountId, phoneNumber) }.getOrNull() ?: return@withContext null
            val json = runCatching { JSONObject(raw) }.getOrNull() ?: return@withContext null
            if (!json.optBoolean("ok", false)) return@withContext null
            json.optString("jid").takeIf { it.isNotBlank() }
        }

    override suspend fun createGroup(
        accountId: String,
        subject: String,
        participantJids: List<String>,
    ): WaGroupMetadata? = withContext(Dispatchers.IO) {
        if (!ensureInitialized()) return@withContext null
        val raw = runCatching {
            WaNativeBridge.nativeCreateGroup(accountId, subject, JSONArray(participantJids).toString())
        }.getOrNull() ?: return@withContext null
        val json = runCatching { JSONObject(raw) }.getOrNull() ?: return@withContext null
        if (!json.optBoolean("ok", false)) return@withContext null
        parseGroup(json.optJSONObject("group"))
    }

    override suspend fun markChatRead(
        accountId: String,
        chatJid: String,
        messageIds: List<String>,
        senderJid: String?,
    ): Boolean = withContext(Dispatchers.IO) {
        if (!ensureInitialized()) return@withContext false
        parseOk(
            WaNativeBridge.nativeMarkChatRead(
                accountId,
                chatJid,
                JSONArray(messageIds).toString(),
                senderJid.orEmpty(),
            )
        )
    }

    private fun parseOk(raw: String): Boolean =
        runCatching { JSONObject(raw).optBoolean("ok", false) }.getOrDefault(false)

    private fun parseGroup(obj: JSONObject?): WaGroupMetadata? {
        if (obj == null) return null
        val jid = obj.optString("jid").ifBlank { return null }
        val pArr = obj.optJSONArray("participants")
        val participants = buildList {
            if (pArr != null) {
                for (i in 0 until pArr.length()) {
                    pArr.optString(i).takeIf { it.isNotBlank() }?.let(::add)
                }
            }
        }
        return WaGroupMetadata(
            jid = jid,
            subject = obj.optString("subject"),
            participantJids = participants,
            avatarUrl = obj.optString("avatar_url"),
        )
    }

    private fun parseEvent(raw: String): WaEvent? {
        val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        return when (obj.optString("type")) {
            "qr_code" -> WaEvent.QrCode(
                code = obj.optString("code"),
                timeoutSeconds = obj.optInt("timeout_seconds", 60),
            )
            "pair_code" -> WaEvent.PairCode(
                code = obj.optString("code"),
                timeoutSeconds = obj.optInt("timeout_seconds", 160),
            )
            "pair_success" -> WaEvent.PairSuccess(
                jid = obj.optString("jid"),
                pushName = obj.optString("push_name"),
            )
            "connected" -> WaEvent.Connected(
                jid = obj.optString("jid"),
                pushName = obj.optString("push_name"),
            )
            "disconnected" -> WaEvent.Disconnected(obj.optString("reason"))
            "logged_out" -> WaEvent.LoggedOut(obj.optString("reason"))
            "restriction" -> WaEvent.RestrictionError(obj.optString("reason"))
            "message" -> {
                val msgObj = obj.optJSONObject("message") ?: return null
                val msg = SqliteWaIndexStore.decodeWireMessage(msgObj) ?: return null
                WaEvent.MessageReceived(
                    message = msg,
                    isHistorySync = obj.optBoolean("is_history_sync", false),
                )
            }
            "message_revoked" -> WaEvent.MessageRevoked(
                chatJid = obj.optString("chat_jid"),
                messageId = obj.optString("message_id"),
            )
            "history_chats" -> {
                val chatsArr = obj.optJSONArray("chats")
                val contactsArr = obj.optJSONArray("contacts")
                val chats = buildList {
                    if (chatsArr != null) {
                        for (i in 0 until chatsArr.length()) {
                            val c = chatsArr.optJSONObject(i)
                            val jid = c?.optString("jid").orEmpty()
                            if (c != null && jid.isNotBlank()) {
                                add(
                                    WaChatRecord(
                                        jid = jid,
                                        name = c.optString("name"),
                                        isGroup = c.optBoolean("is_group", jid.endsWith("@g.us")),
                                        lastTimestampMs = c.optLong("last_ts", 0L),
                                    )
                                )
                            }
                        }
                    }
                }
                val contacts = buildList {
                    if (contactsArr != null) {
                        for (i in 0 until contactsArr.length()) {
                            val c = contactsArr.optJSONObject(i)
                            val jid = c?.optString("jid").orEmpty()
                            if (c != null && jid.isNotBlank()) {
                                add(
                                    WaContactRecord(
                                        jid = jid,
                                        name = c.optString("name"),
                                        pushName = c.optString("push_name"),
                                        phone = c.optString("phone"),
                                    )
                                )
                            }
                        }
                    }
                }
                WaEvent.HistoryChatsSynced(chats, contacts)
            }
            "group_updated" -> parseGroup(obj.optJSONObject("group"))?.let { WaEvent.GroupUpdated(it) }
            "contact_updated" -> {
                val c = obj.optJSONObject("contact") ?: return null
                val jid = c.optString("jid").ifBlank { return null }
                WaEvent.ContactUpdated(
                    WaContactRecord(
                        jid = jid,
                        name = c.optString("name"),
                        pushName = c.optString("push_name"),
                        phone = c.optString("phone"),
                    )
                )
            }
            "error" -> WaEvent.Error(obj.optString("message"))
            else -> null
        }
    }

    companion object {
        private const val TAG = "JniWaClient"
    }
}
