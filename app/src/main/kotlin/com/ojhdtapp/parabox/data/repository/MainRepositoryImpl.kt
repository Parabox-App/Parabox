import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.edit
import androidx.room.withTransaction
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.DataStoreKeys
import com.ojhdtapp.parabox.core.util.ExtensionResourceUri
import com.ojhdtapp.parabox.core.util.NotificationUtil
import com.ojhdtapp.parabox.core.util.Resource
import com.ojhdtapp.parabox.core.util.dataStore
import com.ojhdtapp.parabox.core.util.getDataStoreValue
import com.ojhdtapp.parabox.data.local.AppDatabase
import com.ojhdtapp.parabox.data.local.buildChatEntity
import com.ojhdtapp.parabox.data.local.buildContactEntity
import com.ojhdtapp.parabox.data.local.buildMessageEntity
import com.ojhdtapp.parabox.data.local.buildOutgoingMessageEntity
import com.ojhdtapp.parabox.data.local.entity.ChatBasicInfoUpdate
import com.ojhdtapp.parabox.data.local.entity.ChatLatestMessageIdUpdate
import com.ojhdtapp.parabox.data.local.entity.ChatUnreadMessagesNumUpdate
import com.ojhdtapp.parabox.data.local.entity.ContactBasicInfoUpdate
import com.ojhdtapp.parabox.data.local.entity.ContactChatCrossRef
import com.ojhdtapp.parabox.data.local.entity.ContactEntity
import com.ojhdtapp.parabox.data.local.entity.ContactFriendStatusUpdate
import com.ojhdtapp.parabox.data.local.entity.ContactFriendSyncUpdate
import com.ojhdtapp.parabox.data.local.entity.MessageSendResultUpdate
import com.ojhdtapp.parabox.data.local.entity.MessageVerifyStateUpdate
import com.ojhdtapp.parabox.data.local.entity.RecentQueryEntity
import com.ojhdtapp.parabox.data.local.entity.RecentQueryTimestampUpdate
import com.ojhdtapp.parabox.domain.model.Connection
import com.ojhdtapp.parabox.domain.model.RecentQuery
import com.ojhdtapp.parabox.domain.repository.MainRepository
import com.ojhdtapp.parabox.domain.service.ActiveChatTracker
import com.ojhdtapp.parabox.domain.service.automation.AutomationEngine
import com.ojhdtapp.parabox.domain.service.translation.MessageTranslationOrchestrator
import com.ojhdtapp.paraboxdevelopmentkit.model.ReceiveMessage
import com.ojhdtapp.paraboxdevelopmentkit.model.ParaboxResult
import com.ojhdtapp.paraboxdevelopmentkit.model.SendMessage
import com.ojhdtapp.paraboxdevelopmentkit.model.chat.ParaboxChat
import com.ojhdtapp.paraboxdevelopmentkit.model.contact.ParaboxContact
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class MainRepositoryImpl @Inject constructor(
    val context: Context,
    private val db: AppDatabase,
    val notificationUtil: NotificationUtil,
    private val automationEngine: AutomationEngine? = null,
    private val translationOrchestrator: MessageTranslationOrchestrator? = null,
    private val activeChatTracker: ActiveChatTracker = ActiveChatTracker(),
) : MainRepository {
    private val backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val pendingBadgeDelta = AtomicInteger(0)
    @Volatile
    private var badgeFlushJob: Job? = null
    private val inFlightContactRefresh = ConcurrentHashMap.newKeySet<Long>()
    private val inFlightChatRefresh = ConcurrentHashMap.newKeySet<Long>()

    private fun scheduleBadgeIncrement() {
        pendingBadgeDelta.incrementAndGet()
        if (badgeFlushJob?.isActive == true) return
        badgeFlushJob = backgroundScope.launch {
            delay(BADGE_FLUSH_DEBOUNCE_MS)
            val delta = pendingBadgeDelta.getAndSet(0)
            if (delta > 0) {
                runCatching {
                    context.dataStore.edit { preferences ->
                        val current = preferences[DataStoreKeys.MESSAGE_BADGE_NUM] ?: 0
                        preferences[DataStoreKeys.MESSAGE_BADGE_NUM] = current + delta
                    }
                }
            }
        }
    }

    override suspend fun receiveMessage(
        msg: ReceiveMessage,
        ext: Connection.ConnectionSuccess,
        isBackfill: Boolean,
    ): ParaboxResult {
        return withContext(Dispatchers.IO) {
            try {
                val info = ext.toExtensionInfo()
                if (msg.uuid.isNotBlank()) {
                    val existingMessageId = db.messageDao.checkMessage(info.pkg, info.connectionId, msg.uuid)
                    if (existingMessageId != null && existingMessageId > 0L) {
                        return@withContext ParaboxResult(ParaboxResult.SUCCESS, ParaboxResult.SUCCESS_MSG)
                    }
                }

                var resolvedChatId = -1L
                var resolvedContactId = -1L
                var resolvedMessageId = -1L
                var needContactInfoRefresh = false
                var needChatInfoRefresh = false
                var originalContactName: String? = null
                var originalContactAvatar: ParaboxResourceInfo = ParaboxResourceInfo.ParaboxEmptyInfo
                var originalChatName: String? = null
                var originalChatAvatar: ParaboxResourceInfo = ParaboxResourceInfo.ParaboxEmptyInfo
                var originalChatType: Int = msg.chat.type
                var isChatActive = false

                db.withTransaction {
                    val chatEntity = buildChatEntity(msg.chat, info.pkg, info.connectionId)
                    resolvedChatId = db.chatDao.checkChat(chatEntity.pkg, info.connectionId, chatEntity.uid)
                        ?: db.chatDao.insertChat(chatEntity)

                    resolvedContactId = if (msg.sentByMe) {
                        getOrCreateSelfContactId(info.pkg, info.connectionId)
                    } else {
                        val contactEntity = buildContactEntity(msg, info)
                        db.contactDao.checkContact(contactEntity.pkg, info.connectionId, contactEntity.uid)
                            ?: db.contactDao.insertContact(contactEntity)
                    }

                    if (!msg.sentByMe && resolvedContactId != -1L && resolvedChatId != -1L) {
                        db.contactChatCrossRefDao.insertContactChatCrossRef(
                            ContactChatCrossRef(resolvedContactId, resolvedChatId)
                        )
                    }

                    val messageEntity = buildMessageEntity(msg, info, resolvedContactId, resolvedChatId)
                    resolvedMessageId = db.messageDao.insertMessage(messageEntity)

                    if (resolvedChatId != -1L) {
                        isChatActive = activeChatTracker.isChatActive(resolvedChatId)
                        val originalChat = db.chatDao.getChatByIdWithoutObserve(resolvedChatId)
                        val latestMessage = db.messageDao.getLatestMessageByChatId(resolvedChatId)
                        val targetLatestId = latestMessage?.messageId ?: resolvedMessageId
                        if (targetLatestId > 0L && originalChat?.latestMessageId != targetLatestId) {
                            db.chatDao.updateLatestMessageId(
                                ChatLatestMessageIdUpdate(
                                    chatId = resolvedChatId,
                                    latestMessageId = targetLatestId,
                                )
                            )
                        }
                        updateParentCompiledChats(
                            subChatId = resolvedChatId,
                            latestMessageId = targetLatestId,
                            incrementUnread = !msg.sentByMe && !isChatActive,
                        )
                        originalChatName = originalChat?.name
                        originalChatAvatar = originalChat?.avatar ?: ParaboxResourceInfo.ParaboxEmptyInfo
                        originalChatType = originalChat?.type ?: msg.chat.type
                        val chatNameNeedsRefresh = originalChat?.name.isMissingOrPlaceholderName()
                        val chatAvatarNeedsRefresh = originalChat == null ||
                            originalChat.avatar is ParaboxResourceInfo.ParaboxEmptyInfo ||
                            ExtensionResourceUri.isExpiredTdlibFileProviderUri(originalChat.avatar)
                        val incomingChatName = msg.chat.basicInfo.name
                            ?.takeIf { !it.isMissingOrPlaceholderName() }
                        val incomingChatAvatar = msg.chat.basicInfo.avatar
                            .takeIf { it !is ParaboxResourceInfo.ParaboxEmptyInfo }
                        if ((chatNameNeedsRefresh && incomingChatName != null) ||
                            (chatAvatarNeedsRefresh && incomingChatAvatar != null && !chatNameNeedsRefresh)
                        ) {
                            db.chatDao.updateBasicInfo(
                                ChatBasicInfoUpdate(
                                    chatId = resolvedChatId,
                                    name = if (chatNameNeedsRefresh) incomingChatName else originalChat?.name,
                                    avatar = if (chatAvatarNeedsRefresh && incomingChatAvatar != null) {
                                        incomingChatAvatar
                                    } else {
                                        originalChatAvatar
                                    },
                                )
                            )
                            if (chatAvatarNeedsRefresh && incomingChatAvatar == null) {
                                needChatInfoRefresh = true
                            }
                        } else if (chatNameNeedsRefresh || chatAvatarNeedsRefresh) {
                            needChatInfoRefresh = true
                        }

                        val originalNum = originalChat?.unreadMessageNum ?: 0
                        if (msg.sentByMe) {
                            if (!isBackfill && originalNum > 0) {
                                db.chatDao.updateUnreadMessageNum(
                                    ChatUnreadMessagesNumUpdate(
                                        chatId = resolvedChatId,
                                        unreadMessageNum = 0,
                                    )
                                )
                            }
                        } else if (!isChatActive) {
                            db.chatDao.updateUnreadMessageNum(
                                ChatUnreadMessagesNumUpdate(
                                    chatId = resolvedChatId,
                                    unreadMessageNum = originalNum + 1,
                                )
                            )
                        }
                    }

                    if (!msg.sentByMe && resolvedContactId != -1L) {
                        val originalContact = db.contactDao.getContactById(resolvedContactId)
                        originalContactName = originalContact?.name
                        originalContactAvatar = originalContact?.avatar ?: ParaboxResourceInfo.ParaboxEmptyInfo
                        val contactNameNeedsRefresh = originalContact?.name.isMissingOrPlaceholderName()
                        val contactAvatarNeedsRefresh = originalContact == null ||
                            originalContact.avatar is ParaboxResourceInfo.ParaboxEmptyInfo ||
                            ExtensionResourceUri.isExpiredTdlibFileProviderUri(originalContact.avatar)
                        val incomingContactName = msg.sender.basicInfo.name
                            ?.takeIf { !it.isMissingOrPlaceholderName() }
                        val incomingContactAvatar = msg.sender.basicInfo.avatar
                            .takeIf { it !is ParaboxResourceInfo.ParaboxEmptyInfo }
                        if ((contactNameNeedsRefresh && incomingContactName != null) ||
                            (contactAvatarNeedsRefresh && incomingContactAvatar != null && !contactNameNeedsRefresh)
                        ) {
                            db.contactDao.updateBasicInfo(
                                ContactBasicInfoUpdate(
                                    contactId = resolvedContactId,
                                    name = if (contactNameNeedsRefresh) incomingContactName else originalContact?.name,
                                    avatar = if (contactAvatarNeedsRefresh && incomingContactAvatar != null) {
                                        incomingContactAvatar
                                    } else {
                                        originalContactAvatar
                                    },
                                )
                            )
                            if (contactAvatarNeedsRefresh && incomingContactAvatar == null) {
                                needContactInfoRefresh = true
                            }
                        } else if (contactNameNeedsRefresh || contactAvatarNeedsRefresh) {
                            needContactInfoRefresh = true
                        }
                    }
                }

                if (needContactInfoRefresh && resolvedContactId != -1L && inFlightContactRefresh.add(resolvedContactId)) {
                    backgroundScope.launch {
                        try {
                            val basicInfo = runCatching { ext.getUserBasicInfo(msg.sender.uid) }.getOrNull()
                            if (basicInfo != null) {
                                db.contactDao.updateBasicInfo(
                                    ContactBasicInfoUpdate(
                                        contactId = resolvedContactId,
                                        name = basicInfo.name ?: originalContactName,
                                        avatar = basicInfo.avatar.takeIf { it !is ParaboxResourceInfo.ParaboxEmptyInfo }
                                            ?: originalContactAvatar,
                                    )
                                )
                            }
                        } finally {
                            inFlightContactRefresh.remove(resolvedContactId)
                        }
                    }
                }

                if (needChatInfoRefresh && resolvedChatId != -1L && inFlightChatRefresh.add(resolvedChatId)) {
                    backgroundScope.launch {
                        try {
                            val basicInfo = runCatching {
                                when (originalChatType) {
                                    ParaboxChat.TYPE_PRIVATE -> ext.getUserBasicInfo(msg.chat.uid.ifBlank { msg.sender.uid })
                                    ParaboxChat.TYPE_GROUP -> ext.getGroupBasicInfo(msg.chat.uid)
                                    else -> null
                                }
                            }.getOrNull()
                            if (basicInfo != null) {
                                db.chatDao.updateBasicInfo(
                                    ChatBasicInfoUpdate(
                                        chatId = resolvedChatId,
                                        name = basicInfo.name ?: originalChatName,
                                        avatar = basicInfo.avatar.takeIf { it !is ParaboxResourceInfo.ParaboxEmptyInfo }
                                            ?: originalChatAvatar,
                                    )
                                )
                            }
                        } finally {
                            inFlightChatRefresh.remove(resolvedChatId)
                        }
                    }
                }

                if (!msg.sentByMe) {
                    if (!isChatActive) {
                        scheduleBadgeIncrement()
                    }
                    if (!isBackfill) {
                        Log.d("parabox", "receiveMessage notify uuid=${msg.uuid} chatId=$resolvedChatId msgId=$resolvedMessageId")
                        notificationUtil.enqueueNewMessageNotification(
                            messageId = resolvedMessageId,
                            contactId = resolvedContactId,
                            chatId = resolvedChatId,
                            connectionInfo = info,
                        )
                        if (resolvedMessageId > 0L) {
                            val resolvedChatDisplayName = originalChatName?.takeIf { it.isNotBlank() }
                                ?: msg.chat.basicInfo.name?.takeIf { it.isNotBlank() }
                                ?: context.getString(R.string.core_unknown_chat)
                            val resolvedConnName = info.alias.ifBlank { info.name }
                            automationEngine?.onIncomingMessage(
                                messageId = resolvedMessageId,
                                chatId = resolvedChatId,
                                chatName = resolvedChatDisplayName,
                                connectionId = info.connectionId,
                                connectionName = resolvedConnName,
                                elements = msg.contents,
                            )
                            translationOrchestrator?.onIncomingRealtimeMessage(
                                messageId = resolvedMessageId,
                                chatId = resolvedChatId,
                                contents = msg.contents,
                            )
                        }
                    } else {
                        Log.d("parabox", "receiveMessage silent-backfill uuid=${msg.uuid} chatId=$resolvedChatId msgId=$resolvedMessageId")
                    }
                }
                ParaboxResult(ParaboxResult.SUCCESS, ParaboxResult.SUCCESS_MSG)
            } catch (e: Exception) {
                Log.e("parabox", "receiveMessage failed", e)
                ParaboxResult(ParaboxResult.ERROR_UNKNOWN, e.message ?: ParaboxResult.ERROR_UNKNOWN_MSG)
            }
        }
    }

    override suspend fun syncChatMessages(
        messages: List<ReceiveMessage>,
        ext: Connection.ConnectionSuccess,
        suppressNotification: Boolean,
        incrementUnread: Boolean,
    ): Int = withContext(Dispatchers.IO) {
        if (messages.isEmpty()) return@withContext 0
        try {
            val info = ext.toExtensionInfo()
            val sorted = messages.sortedBy { it.timestamp }

            // Deduplicate both within this batch and against Room in chunked queries
            val existingUids = HashSet<String>()
            val candidateUids = sorted.mapNotNull { it.uuid.takeIf(String::isNotBlank) }.distinct()
            candidateUids.chunked(UID_QUERY_CHUNK_SIZE).forEach { chunk ->
                existingUids.addAll(db.messageDao.getExistingUids(info.pkg, info.connectionId, chunk))
            }

            val seenInBatch = HashSet<String>()
            val toInsert = sorted.filter { msg ->
                val uid = msg.uuid
                if (uid.isBlank()) {
                    true
                } else {
                    uid !in existingUids && seenInBatch.add(uid)
                }
            }
            if (toInsert.isEmpty()) return@withContext 0

            val insertedForNotify = ArrayList<Triple<Long, Long, Long>>()
            val contactsToRefresh = LinkedHashMap<Long, Triple<String, String?, ParaboxResourceInfo>>()
            val chatsToRefresh = LinkedHashMap<Long, Triple<Pair<Int, String>, String?, ParaboxResourceInfo>>()
            var insertedCount = 0
            var unreadAddedCount = 0

            db.withTransaction {
                val txExistingUids = HashSet<String>()
                val txCandidateUids = toInsert.mapNotNull { it.uuid.takeIf(String::isNotBlank) }.distinct()
                txCandidateUids.chunked(UID_QUERY_CHUNK_SIZE).forEach { chunk ->
                    txExistingUids.addAll(db.messageDao.getExistingUids(info.pkg, info.connectionId, chunk))
                }
                val finalToInsert = if (txExistingUids.isEmpty()) {
                    toInsert
                } else {
                    toInsert.filter { it.uuid.isBlank() || it.uuid !in txExistingUids }
                }
                if (finalToInsert.isEmpty()) return@withTransaction

                val touchedChatIds = LinkedHashSet<Long>()
                val unreadDeltaByChat = LinkedHashMap<Long, Int>()
                var cachedSelfContactId: Long? = null
                val chatIdByUid = HashMap<String, Long>()
                val checkedChatIds = HashSet<Long>()
                val contactIdByUid = HashMap<String, Long>()
                val checkedContactIds = HashSet<Long>()
                val linkedContactChats = HashSet<Pair<Long, Long>>()
                val pendingBatchEntities = if (suppressNotification) {
                    ArrayList<com.ojhdtapp.parabox.data.local.entity.MessageEntity>(finalToInsert.size)
                } else {
                    null
                }

                for (msg in finalToInsert) {
                    val chatEntity = buildChatEntity(msg.chat, info.pkg, info.connectionId)
                    val resolvedChatId = chatIdByUid[chatEntity.uid]
                        ?: (db.chatDao.checkChat(chatEntity.pkg, info.connectionId, chatEntity.uid)
                            ?: db.chatDao.insertChat(chatEntity)).also { id ->
                            if (id > 0L) chatIdByUid[chatEntity.uid] = id
                        }

                    val resolvedContactId = if (msg.sentByMe) {
                        cachedSelfContactId ?: getOrCreateSelfContactId(info.pkg, info.connectionId).also {
                            cachedSelfContactId = it
                        }
                    } else {
                        val contactEntity = buildContactEntity(msg, info)
                        contactIdByUid[contactEntity.uid]
                            ?: (db.contactDao.checkContact(contactEntity.pkg, info.connectionId, contactEntity.uid)
                                ?: db.contactDao.insertContact(contactEntity)).also { id ->
                                if (id > 0L) contactIdByUid[contactEntity.uid] = id
                            }
                    }

                    if (!msg.sentByMe && resolvedContactId != -1L && resolvedChatId != -1L &&
                        linkedContactChats.add(resolvedContactId to resolvedChatId)
                    ) {
                        db.contactChatCrossRefDao.insertContactChatCrossRef(
                            ContactChatCrossRef(resolvedContactId, resolvedChatId)
                        )
                    }

                    val messageEntity = buildMessageEntity(msg, info, resolvedContactId, resolvedChatId)
                    if (pendingBatchEntities != null) {
                        pendingBatchEntities.add(messageEntity)
                    } else {
                        val resolvedMessageId = db.messageDao.insertMessage(messageEntity)
                        if (resolvedMessageId <= 0L) continue
                        insertedCount += 1
                        if (resolvedChatId != -1L && !msg.sentByMe) {
                            insertedForNotify.add(Triple(resolvedMessageId, resolvedContactId, resolvedChatId))
                        }
                    }

                    if (resolvedChatId != -1L) {
                        touchedChatIds.add(resolvedChatId)
                        if (incrementUnread && !msg.sentByMe && !activeChatTracker.isChatActive(resolvedChatId)) {
                            unreadDeltaByChat[resolvedChatId] = (unreadDeltaByChat[resolvedChatId] ?: 0) + 1
                        }

                        if (checkedChatIds.add(resolvedChatId)) {
                            val originalChat = db.chatDao.getChatByIdWithoutObserve(resolvedChatId)
                            val chatAvatarNeedsRefresh = originalChat == null ||
                                originalChat.avatar is ParaboxResourceInfo.ParaboxEmptyInfo ||
                                ExtensionResourceUri.isExpiredTdlibFileProviderUri(originalChat.avatar)
                            val incomingChatAvatar = msg.chat.basicInfo.avatar
                                .takeIf { it !is ParaboxResourceInfo.ParaboxEmptyInfo }
                            if (chatAvatarNeedsRefresh && incomingChatAvatar != null && originalChat?.name?.isNotEmpty() == true) {
                                db.chatDao.updateBasicInfo(
                                    ChatBasicInfoUpdate(
                                        chatId = resolvedChatId,
                                        name = if (originalChat?.name.isMissingOrPlaceholderName()) {
                                            msg.chat.basicInfo.name?.takeIf { !it.isMissingOrPlaceholderName() } ?: originalChat?.name
                                        } else {
                                            originalChat?.name
                                        },
                                        avatar = incomingChatAvatar,
                                    )
                                )
                            } else if (originalChat?.name.isMissingOrPlaceholderName() || chatAvatarNeedsRefresh) {
                                val incomingChatName = msg.chat.basicInfo.name?.takeIf { !it.isMissingOrPlaceholderName() }
                                if (originalChat?.name.isMissingOrPlaceholderName() && incomingChatName != null) {
                                    db.chatDao.updateBasicInfo(
                                        ChatBasicInfoUpdate(
                                            chatId = resolvedChatId,
                                            name = incomingChatName,
                                            avatar = incomingChatAvatar ?: (originalChat?.avatar ?: ParaboxResourceInfo.ParaboxEmptyInfo),
                                        )
                                    )
                                } else {
                                    val chatType = originalChat?.type ?: msg.chat.type
                                    val lookupId = if (chatType == ParaboxChat.TYPE_PRIVATE) {
                                        msg.chat.uid.ifBlank { msg.sender.uid }
                                    } else {
                                        msg.chat.uid
                                    }
                                    chatsToRefresh[resolvedChatId] = Triple(
                                        chatType to lookupId,
                                        originalChat?.name,
                                        originalChat?.avatar ?: ParaboxResourceInfo.ParaboxEmptyInfo,
                                    )
                                }
                            }
                        }
                    }

                    if (!msg.sentByMe && resolvedContactId != -1L && checkedContactIds.add(resolvedContactId)) {
                        val originalContact = db.contactDao.getContactById(resolvedContactId)
                        val contactAvatarNeedsRefresh = originalContact == null ||
                            originalContact.avatar is ParaboxResourceInfo.ParaboxEmptyInfo ||
                            ExtensionResourceUri.isExpiredTdlibFileProviderUri(originalContact.avatar)
                        val incomingContactAvatar = msg.sender.basicInfo.avatar
                            .takeIf { it !is ParaboxResourceInfo.ParaboxEmptyInfo }
                        if (contactAvatarNeedsRefresh && incomingContactAvatar != null && originalContact?.name?.isNotEmpty() == true) {
                            db.contactDao.updateBasicInfo(
                                ContactBasicInfoUpdate(
                                    contactId = resolvedContactId,
                                    name = originalContact.name,
                                    avatar = incomingContactAvatar,
                                )
                            )
                        } else if (originalContact?.name?.isNotEmpty() != true || contactAvatarNeedsRefresh) {
                            contactsToRefresh[resolvedContactId] = Triple(
                                msg.sender.uid,
                                originalContact?.name,
                                originalContact?.avatar ?: ParaboxResourceInfo.ParaboxEmptyInfo,
                            )
                        }
                    }
                }

                if (pendingBatchEntities != null && pendingBatchEntities.isNotEmpty()) {
                    val ids = db.messageDao.insertMessages(pendingBatchEntities)
                    insertedCount += ids.count { it > 0L }
                }

                for (chatId in touchedChatIds) {
                    val originalChat = db.chatDao.getChatByIdWithoutObserve(chatId)
                    val latestMessage = db.messageDao.getLatestMessageByChatId(chatId)
                    if (latestMessage != null && originalChat?.latestMessageId != latestMessage.messageId) {
                        db.chatDao.updateLatestMessageId(
                            ChatLatestMessageIdUpdate(
                                chatId = chatId,
                                latestMessageId = latestMessage.messageId,
                            )
                        )
                    }
                    val delta = unreadDeltaByChat[chatId] ?: 0
                    if (delta > 0) {
                        unreadAddedCount += delta
                        db.chatDao.updateUnreadMessageNum(
                            ChatUnreadMessagesNumUpdate(
                                chatId = chatId,
                                unreadMessageNum = (originalChat?.unreadMessageNum ?: 0) + delta,
                            )
                        )
                    }
                }
            }

            contactsToRefresh.forEach { (contactId, meta) ->
                val (uid, origName, origAvatar) = meta
                if (inFlightContactRefresh.add(contactId)) {
                    backgroundScope.launch {
                        try {
                            val basicInfo = runCatching { ext.getUserBasicInfo(uid) }.getOrNull()
                            if (basicInfo != null) {
                                db.contactDao.updateBasicInfo(
                                    ContactBasicInfoUpdate(
                                        contactId = contactId,
                                        name = basicInfo.name ?: origName,
                                        avatar = basicInfo.avatar.takeIf { it !is ParaboxResourceInfo.ParaboxEmptyInfo }
                                            ?: origAvatar,
                                    )
                                )
                            }
                        } finally {
                            inFlightContactRefresh.remove(contactId)
                        }
                    }
                }
            }

            chatsToRefresh.forEach { (chatId, meta) ->
                val (typeAndId, origName, origAvatar) = meta
                val (chatType, targetUid) = typeAndId
                if (inFlightChatRefresh.add(chatId)) {
                    backgroundScope.launch {
                        try {
                            val basicInfo = runCatching {
                                when (chatType) {
                                    ParaboxChat.TYPE_PRIVATE -> ext.getUserBasicInfo(targetUid)
                                    ParaboxChat.TYPE_GROUP -> ext.getGroupBasicInfo(targetUid)
                                    else -> null
                                }
                            }.getOrNull()
                            if (basicInfo != null) {
                                db.chatDao.updateBasicInfo(
                                    ChatBasicInfoUpdate(
                                        chatId = chatId,
                                        name = basicInfo.name ?: origName,
                                        avatar = basicInfo.avatar.takeIf { it !is ParaboxResourceInfo.ParaboxEmptyInfo }
                                            ?: origAvatar,
                                    )
                                )
                            }
                        } finally {
                            inFlightChatRefresh.remove(chatId)
                        }
                    }
                }
            }

            if (incrementUnread && unreadAddedCount > 0) {
                scheduleBadgeIncrement()
            }
            if (!suppressNotification) {
                insertedForNotify.forEach { (msgId, contactId, chatId) ->
                    notificationUtil.enqueueNewMessageNotification(
                        messageId = msgId,
                        contactId = contactId,
                        chatId = chatId,
                        connectionInfo = info,
                    )
                }
            }

            insertedCount
        } catch (e: Exception) {
            Log.e("parabox", "syncChatMessages failed", e)
            0
        }
    }

    override suspend fun insertOutgoingMessage(
        msg: SendMessage,
        pkg: String,
        extensionId: Long,
        chatId: Long,
    ): Long = withContext(Dispatchers.IO) {
        val selfContactId = getOrCreateSelfContactId(pkg, extensionId)
        val messageEntity = buildOutgoingMessageEntity(
            msg = msg,
            pkg = pkg,
            extensionId = extensionId,
            senderId = selfContactId,
            chatId = chatId,
        )
        val messageId = db.messageDao.insertMessage(messageEntity)
        if (messageId > 0L) {
            db.chatDao.updateLatestMessageId(
                ChatLatestMessageIdUpdate(
                    chatId = chatId,
                    latestMessageId = messageId,
                )
            )
            updateParentCompiledChats(
                subChatId = chatId,
                latestMessageId = messageId,
                incrementUnread = false,
            )
        }
        messageId
    }

    private suspend fun updateParentCompiledChats(
        subChatId: Long,
        latestMessageId: Long,
        incrementUnread: Boolean,
    ) {
        if (subChatId <= 0L || latestMessageId <= 0L) return
        val parentIndex = getOrLoadCompiledChatParentIndex()
        val parentIds = parentIndex[subChatId] ?: return
        if (parentIds.isEmpty()) return
        val parents = db.chatDao.getChatsByIds(parentIds)
        parents.forEach { parent ->
            if (subChatId in parent.subChatIds) {
                db.chatDao.updateLatestMessageId(
                    ChatLatestMessageIdUpdate(
                        chatId = parent.chatId,
                        latestMessageId = latestMessageId,
                    )
                )
                if (incrementUnread && !activeChatTracker.isChatActive(parent.chatId)) {
                    db.chatDao.updateUnreadMessageNum(
                        ChatUnreadMessagesNumUpdate(
                            chatId = parent.chatId,
                            unreadMessageNum = parent.unreadMessageNum + 1,
                        )
                    )
                }
            }
        }
    }

    private suspend fun getOrLoadCompiledChatParentIndex(): Map<Long, List<Long>> {
        compiledChatParentIndexCache?.let { return it }
        val compiledChats = db.chatDao.getCompiledChats()
        val map = HashMap<Long, MutableList<Long>>()
        compiledChats.forEach { parent ->
            parent.subChatIds.forEach { subId ->
                map.getOrPut(subId) { mutableListOf() }.add(parent.chatId)
            }
        }
        compiledChatParentIndexCache = map
        return map
    }

    override suspend fun markMessageSendSuccess(messageId: Long, remoteUid: String?) = withContext(Dispatchers.IO) {
        if (!remoteUid.isNullOrBlank()) {
            db.messageDao.updateSendResult(
                MessageSendResultUpdate(
                    messageId = messageId,
                    verified = true,
                    uid = remoteUid,
                )
            )
        } else {
            db.messageDao.updateVerifiedState(
                MessageVerifyStateUpdate(
                    messageId = messageId,
                    verified = true,
                )
            )
        }
        Unit
    }

    override suspend fun resetMessageForRetry(messageId: Long, timestamp: Long) = withContext(Dispatchers.IO) {
        db.messageDao.updateTimestampAndUnverify(messageId, timestamp)
        Unit
    }

    override suspend fun deleteMessage(messageId: Long) = withContext(Dispatchers.IO) {
        db.messageDao.deleteMessageById(messageId)
        Unit
    }

    private suspend fun getOrCreateSelfContactId(pkg: String, extensionId: Long): Long {
        val existing = db.contactDao.checkContact(pkg, extensionId, SELF_CONTACT_UID)
        if (existing != null && existing > 0L) return existing
        val defaultSelfName = context.getString(R.string.core_self_name)
        val localName = context.getDataStoreValue(DataStoreKeys.USER_NAME, defaultSelfName).ifBlank { defaultSelfName }
        val localAvatarStr = context.getDataStoreValue(DataStoreKeys.USER_AVATAR, "")
        val localAvatar = if (localAvatarStr.isNotBlank()) {
            ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo(android.net.Uri.parse(localAvatarStr))
        } else {
            ParaboxResourceInfo.ParaboxEmptyInfo
        }
        return db.contactDao.insertContact(
            ContactEntity(
                name = localName,
                avatar = localAvatar,
                isFriend = false,
                pkg = pkg,
                connectionId = extensionId,
                uid = SELF_CONTACT_UID,
            )
        )
    }

    companion object {
        private const val SELF_CONTACT_UID = "__parabox_self__"
        private const val BADGE_FLUSH_DEBOUNCE_MS = 2_000L
        private const val UID_QUERY_CHUNK_SIZE = 500

        @Volatile
        private var compiledChatParentIndexCache: Map<Long, List<Long>>? = null

        fun invalidateCompiledChatsCache() {
            compiledChatParentIndexCache = null
        }

        internal fun isMissingOrPlaceholderNameStatic(value: String?): Boolean {
            val trimmed = value?.trim().orEmpty()
            return trimmed.isEmpty() || trimmed.equals("null", ignoreCase = true)
        }

        internal fun planFriendContactSync(
            pkg: String,
            connectionId: Long,
            existingContacts: List<ContactEntity>,
            incomingFriends: List<ParaboxContact>,
        ): FriendSyncPlan {
            if (pkg.isBlank() || connectionId <= 0L || incomingFriends.isEmpty()) {
                return FriendSyncPlan(emptyList(), emptyList(), emptyList())
            }
            val existingByUid = existingContacts.associateBy { it.uid }
            val fetchedUids = HashSet<String>(incomingFriends.size)
            val toInsert = mutableListOf<ContactEntity>()
            val toUpdate = mutableListOf<ContactFriendSyncUpdate>()

            for (friend in incomingFriends) {
                val uid = friend.uid.trim()
                if (uid.isEmpty() || uid == SELF_CONTACT_UID || !fetchedUids.add(uid)) continue

                val incomingName = friend.basicInfo.name
                    ?.trim()
                    ?.takeIf { !isMissingOrPlaceholderNameStatic(it) }
                val incomingAvatar = friend.basicInfo.avatar
                    .takeIf { it !is ParaboxResourceInfo.ParaboxEmptyInfo }

                val existing = existingByUid[uid]
                if (existing != null) {
                    val targetName = incomingName ?: existing.name
                    val targetAvatar = incomingAvatar ?: existing.avatar
                    if (!existing.isFriend ||
                        targetName != existing.name ||
                        targetAvatar != existing.avatar
                    ) {
                        toUpdate.add(
                            ContactFriendSyncUpdate(
                                contactId = existing.contactId,
                                name = targetName,
                                avatar = targetAvatar,
                                isFriend = true,
                            )
                        )
                    }
                } else {
                    toInsert.add(
                        ContactEntity(
                            name = incomingName ?: uid,
                            avatar = incomingAvatar ?: ParaboxResourceInfo.ParaboxEmptyInfo,
                            pkg = pkg,
                            uid = uid,
                            connectionId = connectionId,
                            isFriend = true,
                        )
                    )
                }
            }

            val toDemote = if (fetchedUids.isEmpty()) {
                emptyList()
            } else {
                existingByUid.values
                    .filter { it.isFriend && it.uid != SELF_CONTACT_UID && it.uid !in fetchedUids }
                    .map { ContactFriendStatusUpdate(contactId = it.contactId, isFriend = false) }
            }

            return FriendSyncPlan(
                toInsert = toInsert,
                toUpdate = toUpdate,
                toDemote = toDemote,
            )
        }
    }

    override fun getRecentQuery(): Flow<Resource<List<RecentQuery>>> {
        return flow {
            emit(Resource.Loading())
            try {
                emit(
                    Resource.Success(db.recentQueryDao.getAllRecentQuery().map { it.toRecentQuery() })
                )
            } catch (e: Exception) {
                emit(Resource.Error(context.getString(R.string.core_unknown_error)))
            }
        }
    }

    override suspend fun submitRecentQuery(value: String): Boolean {
        return db.recentQueryDao.getRecentQueryByValue(value)?.let {
            return db.recentQueryDao.updateTimestamp(
                RecentQueryTimestampUpdate(it.id, System.currentTimeMillis())
            ) == 1
        } ?: kotlin.run {
            db.recentQueryDao.insertRecentQuery(
                RecentQueryEntity(value, System.currentTimeMillis())
            )
            true
        }
    }

    override suspend fun deleteRecentQuery(id: Long): Boolean {
        return db.recentQueryDao.deleteRecentQueryById(id) == 1
    }

    override suspend fun syncFriendContacts(
        pkg: String,
        connectionId: Long,
        friends: List<ParaboxContact>,
    ): Int {
        if (pkg.isBlank() || connectionId <= 0L || friends.isEmpty()) return 0
        return withContext(Dispatchers.IO) {
            db.withTransaction {
                val existing = db.contactDao.getContactsByConnection(pkg, connectionId)
                val plan = planFriendContactSync(
                    pkg = pkg,
                    connectionId = connectionId,
                    existingContacts = existing,
                    incomingFriends = friends,
                )
                plan.toInsert.forEach { db.contactDao.insertContact(it) }
                plan.toUpdate.forEach { db.contactDao.updateFriendSync(it) }
                plan.toDemote.forEach { db.contactDao.updateFriendStatus(it) }
                plan.totalChanges
            }
        }
    }

    internal data class FriendSyncPlan(
        val toInsert: List<ContactEntity>,
        val toUpdate: List<ContactFriendSyncUpdate>,
        val toDemote: List<ContactFriendStatusUpdate>,
    ) {
        val totalChanges: Int
            get() = toInsert.size + toUpdate.size + toDemote.size
    }

    private fun String?.isMissingOrPlaceholderName(): Boolean = isMissingOrPlaceholderNameStatic(this)
}
