package com.ojhdt.parabox.extension.whatsapp.core

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ConcurrentHashMap

interface WaIndexStore {
    fun upsertChat(chat: WaChatRecord)
    fun upsertContact(contact: WaContactRecord)
    fun upsertMessage(message: WaWireMessage)
    fun deleteMessage(chatJid: String, messageId: String)

    fun listChats(): List<WaChatRecord>
    fun listContacts(): List<WaContactRecord>
    fun getChat(chatJid: String): WaChatRecord?
    fun getContact(jid: String): WaContactRecord?
    fun getMessage(chatJid: String, messageId: String): WaWireMessage?
    fun getLatestMessages(chatJid: String, limit: Int): List<WaWireMessage>
    fun getMessagesBefore(chatJid: String, beforeMessageId: String, limit: Int): List<WaWireMessage>
    fun searchMessages(
        chatJid: String? = null,
        query: String = "",
        senderJid: String? = null,
        minTimestampMs: Long = 0L,
        maxTimestampMs: Long = 0L,
        kind: String? = null,
        limit: Int = 50,
    ): List<WaWireMessage>

    fun close() {}
}

class InMemoryWaIndexStore : WaIndexStore {
    private val chats = ConcurrentHashMap<String, WaChatRecord>()
    private val contacts = ConcurrentHashMap<String, WaContactRecord>()
    private val messages = ConcurrentHashMap<Pair<String, String>, WaWireMessage>()

    override fun upsertChat(chat: WaChatRecord) {
        chats.compute(chat.jid) { _, existing ->
            if (existing == null) chat
            else existing.copy(
                name = chat.name.ifBlank { existing.name },
                isGroup = chat.isGroup || existing.isGroup,
                lastTimestampMs = maxOf(chat.lastTimestampMs, existing.lastTimestampMs),
                avatarUrl = chat.avatarUrl.ifBlank { existing.avatarUrl },
            )
        }
    }

    override fun upsertContact(contact: WaContactRecord) {
        contacts.compute(contact.jid) { _, existing ->
            if (existing == null) contact
            else existing.copy(
                name = contact.name.ifBlank { existing.name },
                pushName = contact.pushName.ifBlank { existing.pushName },
                phone = contact.phone.ifBlank { existing.phone },
                avatarUrl = contact.avatarUrl.ifBlank { existing.avatarUrl },
            )
        }
    }

    override fun upsertMessage(message: WaWireMessage) {
        messages[message.chatJid to message.id] = message
        upsertChat(
            WaChatRecord(
                jid = message.chatJid,
                name = message.chatName,
                isGroup = message.isGroup,
                lastTimestampMs = message.timestampMs,
            )
        )
    }

    override fun deleteMessage(chatJid: String, messageId: String) {
        messages.remove(chatJid to messageId)
    }

    override fun listChats(): List<WaChatRecord> =
        chats.values.sortedByDescending { it.lastTimestampMs }

    override fun listContacts(): List<WaContactRecord> =
        contacts.values.sortedBy { it.name.ifBlank { it.pushName.ifBlank { it.jid } } }

    override fun getChat(chatJid: String): WaChatRecord? = chats[chatJid]

    override fun getContact(jid: String): WaContactRecord? = contacts[jid]

    override fun getMessage(chatJid: String, messageId: String): WaWireMessage? =
        messages[chatJid to messageId]

    override fun getLatestMessages(chatJid: String, limit: Int): List<WaWireMessage> =
        messages.values
            .filter { it.chatJid == chatJid }
            .sortedByDescending { it.timestampMs }
            .take(limit.coerceAtLeast(1))
            .reversed()

    override fun getMessagesBefore(chatJid: String, beforeMessageId: String, limit: Int): List<WaWireMessage> {
        val anchor = messages[chatJid to beforeMessageId] ?: return emptyList()
        return messages.values
            .filter { it.chatJid == chatJid && it.id != beforeMessageId && it.timestampMs <= anchor.timestampMs }
            .sortedByDescending { it.timestampMs }
            .take(limit.coerceAtLeast(1))
            .reversed()
    }

    override fun searchMessages(
        chatJid: String?,
        query: String,
        senderJid: String?,
        minTimestampMs: Long,
        maxTimestampMs: Long,
        kind: String?,
        limit: Int,
    ): List<WaWireMessage> {
        val q = query.trim().lowercase()
        return messages.values
            .asSequence()
            .filter { chatJid.isNullOrBlank() || it.chatJid == chatJid }
            .filter { senderJid.isNullOrBlank() || it.senderJid == senderJid }
            .filter { minTimestampMs <= 0L || it.timestampMs >= minTimestampMs }
            .filter { maxTimestampMs <= 0L || it.timestampMs <= maxTimestampMs }
            .filter { kind.isNullOrBlank() || it.kind == kind }
            .filter { q.isBlank() || it.text.lowercase().contains(q) || (it.media?.fileName?.lowercase()?.contains(q) == true) }
            .sortedByDescending { it.timestampMs }
            .take(limit.coerceAtLeast(1))
            .toList()
    }
}

class SqliteWaIndexStore(
    context: Context,
    dbFile: File,
) : WaIndexStore {

    private val helper = object : SQLiteOpenHelper(context, dbFile.absolutePath, null, 1) {
        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS chats (
                    jid TEXT PRIMARY KEY,
                    name TEXT NOT NULL DEFAULT '',
                    is_group INTEGER NOT NULL DEFAULT 0,
                    last_ts INTEGER NOT NULL DEFAULT 0,
                    avatar_url TEXT NOT NULL DEFAULT ''
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS contacts (
                    jid TEXT PRIMARY KEY,
                    name TEXT NOT NULL DEFAULT '',
                    push_name TEXT NOT NULL DEFAULT '',
                    phone TEXT NOT NULL DEFAULT '',
                    avatar_url TEXT NOT NULL DEFAULT ''
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS messages (
                    chat_jid TEXT NOT NULL,
                    msg_id TEXT NOT NULL,
                    sender_jid TEXT NOT NULL,
                    sender_name TEXT NOT NULL DEFAULT '',
                    from_me INTEGER NOT NULL DEFAULT 0,
                    timestamp_ms INTEGER NOT NULL DEFAULT 0,
                    kind TEXT NOT NULL DEFAULT 'text',
                    text_body TEXT NOT NULL DEFAULT '',
                    payload_json TEXT NOT NULL,
                    PRIMARY KEY (chat_jid, msg_id)
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_messages_chat_ts ON messages(chat_jid, timestamp_ms DESC)")
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_messages_ts ON messages(timestamp_ms DESC)")
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
    }

    override fun upsertChat(chat: WaChatRecord) {
        val db = helper.writableDatabase
        val existing = getChat(chat.jid)
        val cv = ContentValues().apply {
            put("jid", chat.jid)
            put("name", chat.name.ifBlank { existing?.name.orEmpty() })
            put("is_group", if (chat.isGroup || existing?.isGroup == true) 1 else 0)
            put("last_ts", maxOf(chat.lastTimestampMs, existing?.lastTimestampMs ?: 0L))
            put("avatar_url", chat.avatarUrl.ifBlank { existing?.avatarUrl.orEmpty() })
        }
        db.insertWithOnConflict("chats", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    override fun upsertContact(contact: WaContactRecord) {
        val db = helper.writableDatabase
        val existing = getContact(contact.jid)
        val cv = ContentValues().apply {
            put("jid", contact.jid)
            put("name", contact.name.ifBlank { existing?.name.orEmpty() })
            put("push_name", contact.pushName.ifBlank { existing?.pushName.orEmpty() })
            put("phone", contact.phone.ifBlank { existing?.phone.orEmpty() })
            put("avatar_url", contact.avatarUrl.ifBlank { existing?.avatarUrl.orEmpty() })
        }
        db.insertWithOnConflict("contacts", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    override fun upsertMessage(message: WaWireMessage) {
        val db = helper.writableDatabase
        val cv = ContentValues().apply {
            put("chat_jid", message.chatJid)
            put("msg_id", message.id)
            put("sender_jid", message.senderJid)
            put("sender_name", message.senderName)
            put("from_me", if (message.fromMe) 1 else 0)
            put("timestamp_ms", message.timestampMs)
            put("kind", message.kind)
            put("text_body", message.text)
            put("payload_json", encodeWireMessage(message).toString())
        }
        db.insertWithOnConflict("messages", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        upsertChat(
            WaChatRecord(
                jid = message.chatJid,
                name = message.chatName,
                isGroup = message.isGroup,
                lastTimestampMs = message.timestampMs,
            )
        )
    }

    override fun deleteMessage(chatJid: String, messageId: String) {
        helper.writableDatabase.delete(
            "messages",
            "chat_jid = ? AND msg_id = ?",
            arrayOf(chatJid, messageId),
        )
    }

    override fun listChats(): List<WaChatRecord> {
        val result = mutableListOf<WaChatRecord>()
        helper.readableDatabase.rawQuery(
            "SELECT jid, name, is_group, last_ts, avatar_url FROM chats ORDER BY last_ts DESC",
            null,
        ).use { c ->
            while (c.moveToNext()) {
                result.add(
                    WaChatRecord(
                        jid = c.getString(0),
                        name = c.getString(1),
                        isGroup = c.getInt(2) != 0,
                        lastTimestampMs = c.getLong(3),
                        avatarUrl = c.getString(4),
                    )
                )
            }
        }
        return result
    }

    override fun listContacts(): List<WaContactRecord> {
        val result = mutableListOf<WaContactRecord>()
        helper.readableDatabase.rawQuery(
            "SELECT jid, name, push_name, phone, avatar_url FROM contacts ORDER BY name ASC, push_name ASC",
            null,
        ).use { c ->
            while (c.moveToNext()) {
                result.add(
                    WaContactRecord(
                        jid = c.getString(0),
                        name = c.getString(1),
                        pushName = c.getString(2),
                        phone = c.getString(3),
                        avatarUrl = c.getString(4),
                    )
                )
            }
        }
        return result
    }

    override fun getChat(chatJid: String): WaChatRecord? {
        helper.readableDatabase.rawQuery(
            "SELECT jid, name, is_group, last_ts, avatar_url FROM chats WHERE jid = ? LIMIT 1",
            arrayOf(chatJid),
        ).use { c ->
            if (c.moveToFirst()) {
                return WaChatRecord(
                    jid = c.getString(0),
                    name = c.getString(1),
                    isGroup = c.getInt(2) != 0,
                    lastTimestampMs = c.getLong(3),
                    avatarUrl = c.getString(4),
                )
            }
        }
        return null
    }

    override fun getContact(jid: String): WaContactRecord? {
        helper.readableDatabase.rawQuery(
            "SELECT jid, name, push_name, phone, avatar_url FROM contacts WHERE jid = ? LIMIT 1",
            arrayOf(jid),
        ).use { c ->
            if (c.moveToFirst()) {
                return WaContactRecord(
                    jid = c.getString(0),
                    name = c.getString(1),
                    pushName = c.getString(2),
                    phone = c.getString(3),
                    avatarUrl = c.getString(4),
                )
            }
        }
        return null
    }

    override fun getMessage(chatJid: String, messageId: String): WaWireMessage? {
        helper.readableDatabase.rawQuery(
            "SELECT payload_json FROM messages WHERE chat_jid = ? AND msg_id = ? LIMIT 1",
            arrayOf(chatJid, messageId),
        ).use { c ->
            if (c.moveToFirst()) {
                return decodeWireMessage(JSONObject(c.getString(0)))
            }
        }
        return null
    }

    override fun getLatestMessages(chatJid: String, limit: Int): List<WaWireMessage> {
        val result = mutableListOf<WaWireMessage>()
        helper.readableDatabase.rawQuery(
            "SELECT payload_json FROM messages WHERE chat_jid = ? ORDER BY timestamp_ms DESC LIMIT ?",
            arrayOf(chatJid, limit.coerceAtLeast(1).toString()),
        ).use { c ->
            while (c.moveToNext()) {
                decodeWireMessage(JSONObject(c.getString(0)))?.let(result::add)
            }
        }
        return result.reversed()
    }

    override fun getMessagesBefore(chatJid: String, beforeMessageId: String, limit: Int): List<WaWireMessage> {
        val anchor = getMessage(chatJid, beforeMessageId) ?: return emptyList()
        val result = mutableListOf<WaWireMessage>()
        helper.readableDatabase.rawQuery(
            "SELECT payload_json FROM messages WHERE chat_jid = ? AND msg_id != ? AND timestamp_ms <= ? ORDER BY timestamp_ms DESC LIMIT ?",
            arrayOf(chatJid, beforeMessageId, anchor.timestampMs.toString(), limit.coerceAtLeast(1).toString()),
        ).use { c ->
            while (c.moveToNext()) {
                decodeWireMessage(JSONObject(c.getString(0)))?.let(result::add)
            }
        }
        return result.reversed()
    }

    override fun searchMessages(
        chatJid: String?,
        query: String,
        senderJid: String?,
        minTimestampMs: Long,
        maxTimestampMs: Long,
        kind: String?,
        limit: Int,
    ): List<WaWireMessage> {
        val where = mutableListOf<String>()
        val args = mutableListOf<String>()
        if (!chatJid.isNullOrBlank()) {
            where.add("chat_jid = ?")
            args.add(chatJid)
        }
        if (!senderJid.isNullOrBlank()) {
            where.add("sender_jid = ?")
            args.add(senderJid)
        }
        if (minTimestampMs > 0L) {
            where.add("timestamp_ms >= ?")
            args.add(minTimestampMs.toString())
        }
        if (maxTimestampMs > 0L) {
            where.add("timestamp_ms <= ?")
            args.add(maxTimestampMs.toString())
        }
        if (!kind.isNullOrBlank()) {
            where.add("kind = ?")
            args.add(kind)
        }
        if (query.isNotBlank()) {
            where.add("text_body LIKE ?")
            args.add("%${query.trim()}%")
        }
        val sql = buildString {
            append("SELECT payload_json FROM messages")
            if (where.isNotEmpty()) {
                append(" WHERE ")
                append(where.joinToString(" AND "))
            }
            append(" ORDER BY timestamp_ms DESC LIMIT ?")
        }
        args.add(limit.coerceAtLeast(1).toString())

        val result = mutableListOf<WaWireMessage>()
        helper.readableDatabase.rawQuery(sql, args.toTypedArray()).use { c ->
            while (c.moveToNext()) {
                decodeWireMessage(JSONObject(c.getString(0)))?.let(result::add)
            }
        }
        return result
    }

    override fun close() {
        helper.close()
    }

    companion object {
        fun encodeWireMessage(msg: WaWireMessage): JSONObject = JSONObject().apply {
            put("id", msg.id)
            put("chat_jid", msg.chatJid)
            put("sender_jid", msg.senderJid)
            put("sender_name", msg.senderName)
            put("chat_name", msg.chatName)
            put("is_group", msg.isGroup)
            put("from_me", msg.fromMe)
            put("timestamp_ms", msg.timestampMs)
            put("kind", msg.kind)
            put("text", msg.text)
            if (msg.mentionedJids.isNotEmpty()) {
                put("mentioned_jids", JSONArray(msg.mentionedJids))
            }
            msg.media?.let { put("media", it.toJson()) }
            msg.quote?.let { q ->
                put(
                    "quote",
                    JSONObject().apply {
                        put("stanza_id", q.stanzaId)
                        put("participant_jid", q.participantJid)
                        put("text", q.text)
                    },
                )
            }
            msg.location?.let { loc ->
                put(
                    "location",
                    JSONObject().apply {
                        put("latitude", loc.latitude)
                        put("longitude", loc.longitude)
                        put("name", loc.name)
                        put("address", loc.address)
                    },
                )
            }
            put("is_forwarded", msg.isForwarded)
        }

        fun decodeWireMessage(obj: JSONObject): WaWireMessage? {
            val id = obj.optString("id").ifBlank { return null }
            val chatJid = obj.optString("chat_jid").ifBlank { return null }
            val mentionsArr = obj.optJSONArray("mentioned_jids")
            val mentions = buildList {
                if (mentionsArr != null) {
                    for (i in 0 until mentionsArr.length()) {
                        mentionsArr.optString(i).takeIf { it.isNotBlank() }?.let(::add)
                    }
                }
            }
            val quoteObj = obj.optJSONObject("quote")
            val quote = quoteObj?.optString("stanza_id")?.takeIf { it.isNotBlank() }?.let { sid ->
                WaQuoteMeta(
                    stanzaId = sid,
                    participantJid = quoteObj.optString("participant_jid"),
                    text = quoteObj.optString("text"),
                )
            }
            val locObj = obj.optJSONObject("location")
            val location = if (locObj != null && locObj.has("latitude") && locObj.has("longitude")) {
                WaLocationMeta(
                    latitude = locObj.optDouble("latitude", 0.0),
                    longitude = locObj.optDouble("longitude", 0.0),
                    name = locObj.optString("name"),
                    address = locObj.optString("address"),
                )
            } else {
                null
            }
            return WaWireMessage(
                id = id,
                chatJid = chatJid,
                senderJid = obj.optString("sender_jid"),
                senderName = obj.optString("sender_name"),
                chatName = obj.optString("chat_name"),
                isGroup = obj.optBoolean("is_group", chatJid.endsWith("@g.us")),
                fromMe = obj.optBoolean("from_me", false),
                timestampMs = obj.optLong("timestamp_ms", 0L),
                kind = obj.optString("kind", "text"),
                text = obj.optString("text"),
                mentionedJids = mentions,
                media = WaMediaMeta.fromJson(obj.optJSONObject("media")),
                quote = quote,
                location = location,
                isForwarded = obj.optBoolean("is_forwarded", false),
                rawJson = obj.toString(),
            )
        }
    }
}
