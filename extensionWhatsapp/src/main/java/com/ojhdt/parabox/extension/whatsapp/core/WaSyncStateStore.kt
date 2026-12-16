package com.ojhdt.parabox.extension.whatsapp.core

import org.json.JSONObject
import java.io.File
import java.util.concurrent.ConcurrentHashMap

class WaSyncStateStore(
    private val file: File,
) {
    private val lastTimestampByChat = ConcurrentHashMap<String, Long>()
    @Volatile
    private var initialized: Boolean = false

    init {
        load()
    }

    fun isInitialized(): Boolean = initialized

    fun markInitialized() {
        initialized = true
        persist()
    }

    fun getLastTimestamp(chatJid: String): Long = lastTimestampByChat[chatJid] ?: 0L

    fun recordMessageTimestamp(chatJid: String, timestampMs: Long) {
        val prev = lastTimestampByChat[chatJid] ?: 0L
        if (timestampMs > prev) {
            lastTimestampByChat[chatJid] = timestampMs
            persist()
        }
    }

    private fun load() {
        if (!file.exists()) return
        runCatching {
            val root = JSONObject(file.readText())
            initialized = root.optBoolean("initialized", false)
            val chats = root.optJSONObject("chats") ?: return
            chats.keys().forEach { key ->
                lastTimestampByChat[key] = chats.optLong(key, 0L)
            }
        }
    }

    @Synchronized
    private fun persist() {
        runCatching {
            file.parentFile?.let { if (!it.exists()) it.mkdirs() }
            val chats = JSONObject()
            lastTimestampByChat.forEach { (k, v) -> chats.put(k, v) }
            val root = JSONObject().apply {
                put("initialized", initialized)
                put("chats", chats)
            }
            file.writeText(root.toString())
        }
    }
}
