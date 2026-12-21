package com.ojhdtapp.parabox.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.system.Os
import android.util.Log
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.withTransaction
import com.ojhdtapp.parabox.domain.util.GsonParser
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

object DatabaseBackup {
    internal const val DATABASE_NAME = "main_db"
    private const val PENDING_RESTORE = "main_db.pending-restore"
    private val operations = Mutex()

    fun openDatabase(context: Context): AppDatabase {
        applyPendingRestore(context)
        return databaseBuilder(context, DATABASE_NAME).build()
    }

    suspend fun export(context: Context, database: AppDatabase, destination: Uri) =
        withContext(Dispatchers.IO) {
            operations.withLock {
                val snapshot = File.createTempFile("parabox-export-", ".db", context.cacheDir)
                try {
                    val source = context.getDatabasePath(DATABASE_NAME)
                    // Hold the writer transaction while copying both SQLite files.
                    database.withTransaction {
                        source.copyTo(snapshot, overwrite = true)
                        walFile(source).takeIf(File::exists)?.copyTo(walFile(snapshot))
                    }
                    makeStandalone(snapshot)
                    checkNotNull(context.contentResolver.openOutputStream(destination, "wt")).use { output ->
                        snapshot.inputStream().use { input -> input.copyTo(output) }
                    }
                    Unit
                } finally {
                    SQLiteDatabase.deleteDatabase(snapshot)
                }
            }
        }

    suspend fun stageRestore(context: Context, source: Uri) = withContext(Dispatchers.IO) {
        operations.withLock {
            val pending = context.getDatabasePath(PENDING_RESTORE)
            val directory = checkNotNull(pending.parentFile)
            check(directory.isDirectory || directory.mkdirs())
            val candidate = File.createTempFile("parabox-import-", ".db", directory)
            try {
                checkNotNull(context.contentResolver.openInputStream(source)).use { input ->
                    candidate.outputStream().use { output ->
                        input.copyTo(output)
                        output.fd.sync()
                    }
                }
                // Reject unrelated databases before Room has a chance to initialize them.
                SQLiteDatabase.openDatabase(candidate.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
                    db.rawQuery("SELECT identity_hash FROM room_master_table WHERE id = 42", null).use {
                        check(it.moveToFirst())
                    }
                }
                val validationDb = databaseBuilder(context, candidate.name)
                    .setJournalMode(RoomDatabase.JournalMode.TRUNCATE)
                    .build()
                try {
                    validationDb.openHelper.writableDatabase.query("PRAGMA quick_check").use {
                        check(it.moveToFirst() && it.getString(0) == "ok")
                    }
                } finally {
                    validationDb.close()
                }
                makeStandalone(candidate)
                Os.rename(candidate.path, pending.path)
            } finally {
                SQLiteDatabase.deleteDatabase(candidate)
            }
        }
    }

    private fun databaseBuilder(context: Context, name: String) =
        Room.databaseBuilder(context, AppDatabase::class.java, context.getDatabasePath(name).path)
            .addMigrations(
                AppDatabase.MIGRATION_1_2,
                AppDatabase.MIGRATION_2_3,
                AppDatabase.MIGRATION_3_4,
                AppDatabase.MIGRATION_4_5,
                AppDatabase.MIGRATION_5_6,
                AppDatabase.MIGRATION_6_7,
                AppDatabase.MIGRATION_7_8,
                AppDatabase.MIGRATION_8_9,
            )
            .addCallback(object : RoomDatabase.Callback() {
                override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                    super.onCreate(db)
                    val now = System.currentTimeMillis()
                    db.execSQL(
                        "INSERT OR IGNORE INTO `favorite_tag_entity` (`name`, `emoji`, `colorToken`, `sortOrder`, `isPreset`, `createdAt`) VALUES ('工作', '💼', 0, 0, 1, $now)"
                    )
                    db.execSQL(
                        "INSERT OR IGNORE INTO `favorite_tag_entity` (`name`, `emoji`, `colorToken`, `sortOrder`, `isPreset`, `createdAt`) VALUES ('学习', '📚', 1, 1, 1, ${now + 1})"
                    )
                    db.execSQL(
                        "INSERT OR IGNORE INTO `favorite_tag_entity` (`name`, `emoji`, `colorToken`, `sortOrder`, `isPreset`, `createdAt`) VALUES ('待读', '📌', 2, 2, 1, ${now + 2})"
                    )
                }
            })
            .addTypeConverter(Converters(GsonParser()))

    private fun applyPendingRestore(context: Context) {
        val pending = context.getDatabasePath(PENDING_RESTORE)
        if (!pending.exists()) return

        val live = context.getDatabasePath(DATABASE_NAME)
        try {
            // Complete recovery of the old database before replacing its main file.
            if (live.exists()) makeStandalone(live)
            Os.rename(pending.path, live.path)
        } catch (error: Exception) {
            Log.e("DatabaseBackup", "Could not apply the pending database restore", error)
        }
    }

    private fun makeStandalone(file: File) {
        SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
            db.rawQuery("PRAGMA journal_mode=DELETE", null).use {
                check(it.moveToFirst() && it.getString(0).equals("delete", ignoreCase = true))
            }
        }
    }

    private fun walFile(database: File) = File(database.path + "-wal")
}
