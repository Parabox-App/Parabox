package com.ojhdtapp.parabox.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.ojhdtapp.parabox.data.local.entity.AutomationLogEntity
import com.ojhdtapp.parabox.data.local.entity.AutomationRuleEntity
import com.ojhdtapp.parabox.data.local.entity.ChatDraftEntity
import com.ojhdtapp.parabox.data.local.entity.ChatEntity
import com.ojhdtapp.parabox.data.local.entity.ContactChatCrossRef
import com.ojhdtapp.parabox.data.local.entity.ContactEntity
import com.ojhdtapp.parabox.data.local.entity.ConnectionInfoEntity
import com.ojhdtapp.parabox.data.local.entity.MessageEntity
import com.ojhdtapp.parabox.data.local.entity.MessageTranslationEntity
import com.ojhdtapp.parabox.data.local.entity.RecentQueryEntity
import com.ojhdtapp.parabox.data.local.entity.TransferTaskEntity

@Database(
    entities = [
        MessageEntity::class,
        ContactEntity::class,
        ChatEntity::class,
        RecentQueryEntity::class,
        ConnectionInfoEntity::class,
        ContactChatCrossRef::class,
        TransferTaskEntity::class,
        AutomationRuleEntity::class,
        AutomationLogEntity::class,
        MessageTranslationEntity::class,
        ChatDraftEntity::class,
    ],
    version = 7,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract val messageDao: MessageDao
    abstract val contactDao: ContactDao
    abstract val chatDao: ChatDao
    abstract val recentQueryDao: RecentQueryDao
    abstract val connectionInfoDao: ExtensionInfoDao
    abstract val contactChatCrossRefDao: ContactChatCrossRefDao
    abstract val transferTaskDao: TransferTaskDao
    abstract val automationDao: AutomationDao
    abstract val messageTranslationDao: MessageTranslationDao
    abstract val chatDraftDao: ChatDraftDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_message_entity_chatId_timestamp` ON `message_entity` (`chatId`, `timestamp`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_message_entity_pkg_extensionId_uid` ON `message_entity` (`pkg`, `extensionId`, `uid`)"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `transfer_task_entity` (
                        `taskId` TEXT NOT NULL,
                        `resourceKey` TEXT NOT NULL,
                        `direction` INTEGER NOT NULL,
                        `destination` INTEGER NOT NULL,
                        `mediaType` INTEGER NOT NULL,
                        `fileName` TEXT NOT NULL,
                        `mimeType` TEXT NOT NULL,
                        `extension` TEXT NOT NULL,
                        `resourceInfo` TEXT NOT NULL,
                        `status` INTEGER NOT NULL,
                        `transferredBytes` INTEGER NOT NULL,
                        `totalBytes` INTEGER NOT NULL,
                        `speedBytesPerSec` INTEGER NOT NULL,
                        `partFilePath` TEXT,
                        `localUri` TEXT,
                        `remoteFileId` TEXT,
                        `systemDownloadId` INTEGER NOT NULL,
                        `chatId` INTEGER,
                        `chatName` TEXT,
                        `connectionName` TEXT,
                        `messageId` INTEGER,
                        `errorMessage` TEXT,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`taskId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_transfer_task_entity_resourceKey` ON `transfer_task_entity` (`resourceKey`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_transfer_task_entity_status_updatedAt` ON `transfer_task_entity` (`status`, `updatedAt`)"
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `automation_rule_entity` (
                        `ruleId` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `enabled` INTEGER NOT NULL,
                        `connectionIdsJson` TEXT NOT NULL,
                        `chatIdsJson` TEXT NOT NULL,
                        `fileCategoriesJson` TEXT NOT NULL,
                        `minSizeBytes` INTEGER,
                        `maxSizeBytes` INTEGER,
                        `actionType` INTEGER NOT NULL,
                        `cloudProvider` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`ruleId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `automation_log_entity` (
                        `logId` TEXT NOT NULL,
                        `ruleId` TEXT NOT NULL,
                        `ruleName` TEXT NOT NULL,
                        `actionType` INTEGER NOT NULL,
                        `cloudProvider` INTEGER NOT NULL,
                        `messageId` INTEGER NOT NULL,
                        `elementIndex` INTEGER NOT NULL,
                        `chatId` INTEGER NOT NULL,
                        `chatName` TEXT NOT NULL,
                        `connectionId` INTEGER NOT NULL,
                        `connectionName` TEXT NOT NULL,
                        `fileName` TEXT NOT NULL,
                        `fileSize` INTEGER NOT NULL,
                        `fileCategory` TEXT NOT NULL,
                        `status` INTEGER NOT NULL,
                        `downloadTaskId` TEXT,
                        `uploadTaskId` TEXT,
                        `detailMessage` TEXT,
                        `triggeredAt` INTEGER NOT NULL,
                        `finishedAt` INTEGER,
                        PRIMARY KEY(`logId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_automation_log_entity_ruleId_triggeredAt` ON `automation_log_entity` (`ruleId`, `triggeredAt`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_automation_log_entity_status_triggeredAt` ON `automation_log_entity` (`status`, `triggeredAt`)"
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_message_entity_timestamp_messageId` ON `message_entity` (`timestamp`, `messageId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_chat_entity_pkg_extensionId_uid` ON `chat_entity` (`pkg`, `extensionId`, `uid`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_chat_entity_latestMessageId` ON `chat_entity` (`latestMessageId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_contact_entity_pkg_connectionId_uid` ON `contact_entity` (`pkg`, `connectionId`, `uid`)"
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `message_translation_entity` (
                        `messageId` INTEGER NOT NULL,
                        `chatId` INTEGER NOT NULL,
                        `sourceLang` TEXT NOT NULL,
                        `targetLang` TEXT NOT NULL,
                        `translatedText` TEXT NOT NULL,
                        `engine` INTEGER NOT NULL,
                        `isVisible` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`messageId`, `targetLang`),
                        FOREIGN KEY(`messageId`) REFERENCES `message_entity`(`messageId`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_message_translation_entity_chatId_targetLang` ON `message_translation_entity` (`chatId`, `targetLang`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_message_translation_entity_messageId` ON `message_translation_entity` (`messageId`)"
                )
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `chat_draft_entity` (
                        `chatId` INTEGER NOT NULL,
                        `text` TEXT NOT NULL,
                        `quoteReplyMessageId` INTEGER,
                        `quoteReplySenderName` TEXT,
                        `quoteReplyPreview` TEXT,
                        `atMentionsJson` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`chatId`),
                        FOREIGN KEY(`chatId`) REFERENCES `chat_entity`(`chatId`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
            }
        }
    }
}
