package com.ojhdt.parabox.extension.whatsapp.core

import org.json.JSONObject
import java.io.File

data class WaAccountMeta(
    val accountId: String,
    val jid: String,
    val phone: String = "",
    val pushName: String = "",
    val updatedAtMs: Long = System.currentTimeMillis(),
)

class WaAccountStorage(
    private val rootDir: File,
) {
    private val accountsRoot: File
        get() = File(rootDir, "whatsapp").apply { if (!exists()) mkdirs() }

    fun getAccountDir(accountId: String): File =
        File(accountsRoot, sanitize(accountId)).apply { if (!exists()) mkdirs() }

    fun getSessionDbFile(accountId: String): File =
        File(getAccountDir(accountId), "whatsapp.db")

    fun getIndexDbFile(accountId: String): File =
        File(getAccountDir(accountId), "parabox_index.db")

    fun getSyncStateFile(accountId: String): File =
        File(getAccountDir(accountId), "sync_state.json")

    fun getMediaCacheDir(accountId: String): File =
        File(getAccountDir(accountId), "media_cache").apply { if (!exists()) mkdirs() }

    fun hasSessionDb(accountId: String): Boolean {
        val db = getSessionDbFile(accountId)
        return db.exists() && db.length() > 0L
    }

    fun saveMeta(meta: WaAccountMeta) {
        val file = File(getAccountDir(meta.accountId), "meta.json")
        val json = JSONObject().apply {
            put("account_id", meta.accountId)
            put("jid", meta.jid)
            put("phone", meta.phone)
            put("push_name", meta.pushName)
            put("updated_at_ms", meta.updatedAtMs)
        }
        file.writeText(json.toString())
    }

    fun readMeta(accountId: String): WaAccountMeta? {
        val file = File(getAccountDir(accountId), "meta.json")
        if (!file.exists()) return null
        return runCatching {
            val json = JSONObject(file.readText())
            WaAccountMeta(
                accountId = json.optString("account_id", accountId),
                jid = json.optString("jid"),
                phone = json.optString("phone"),
                pushName = json.optString("push_name"),
                updatedAtMs = json.optLong("updated_at_ms", 0L),
            )
        }.getOrNull()
    }

    fun listAccounts(): List<WaAccountMeta> {
        val dir = accountsRoot
        if (!dir.exists()) return emptyList()
        return dir.listFiles()
            ?.filter { it.isDirectory }
            ?.mapNotNull { readMeta(it.name) }
            ?.sortedByDescending { it.updatedAtMs }
            ?: emptyList()
    }

    fun clearMediaCache(accountId: String): Long {
        val cacheDir = getMediaCacheDir(accountId)
        if (!cacheDir.exists()) return 0L
        var freed = 0L
        cacheDir.walkBottomUp().forEach { f ->
            if (f != cacheDir) {
                if (f.isFile) freed += f.length()
                f.delete()
            }
        }
        return freed
    }

    fun deleteAccount(accountId: String) {
        val dir = File(accountsRoot, sanitize(accountId))
        if (dir.exists()) {
            dir.deleteRecursively()
        }
    }

    private fun sanitize(id: String): String =
        id.replace(Regex("[^a-zA-Z0-9._-]"), "_")
}
