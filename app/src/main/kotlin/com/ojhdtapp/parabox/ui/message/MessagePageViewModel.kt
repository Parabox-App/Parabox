package com.ojhdtapp.parabox.ui.message

import android.content.Context
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.delete
import androidx.compose.foundation.text.input.insert
import androidx.compose.ui.text.TextRange
import androidx.core.net.toUri
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.google.android.gms.maps.model.LatLng
import com.google.android.libraries.places.api.model.AutocompleteSessionToken
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.FileUtil
import com.ojhdtapp.parabox.core.util.LoadState
import com.ojhdtapp.parabox.core.util.LocationUtil
import com.ojhdtapp.parabox.core.util.PlaceCandidate
import com.ojhdtapp.parabox.core.util.PlacesSearchService
import com.ojhdtapp.parabox.core.util.Resource
import com.ojhdtapp.parabox.core.util.buildFileName
import com.ojhdtapp.parabox.domain.model.Chat
import com.ojhdtapp.parabox.domain.model.ChatDraft
import com.ojhdtapp.parabox.domain.model.ChatDraftHelper
import com.ojhdtapp.parabox.domain.model.ChatReadPosition
import com.ojhdtapp.parabox.domain.model.ChatWithLatestMessage
import com.ojhdtapp.parabox.domain.model.Connection
import com.ojhdtapp.parabox.domain.model.Contact
import com.ojhdtapp.parabox.domain.model.ContactWithExtensionInfo
import com.ojhdtapp.parabox.domain.model.Message
import com.ojhdtapp.parabox.domain.model.filter.ChatFilter
import com.ojhdtapp.parabox.domain.model.filter.MessageFilter
import com.ojhdtapp.parabox.domain.repository.MainRepository
import com.ojhdtapp.parabox.domain.service.extension.ExtensionManager
import com.ojhdtapp.parabox.domain.use_case.GetChat
import com.ojhdtapp.parabox.domain.use_case.GetContact
import com.ojhdtapp.parabox.domain.use_case.GetMessage
import com.ojhdtapp.parabox.domain.use_case.UpdateChat
import com.ojhdtapp.parabox.ui.base.BaseViewModel
import com.ojhdtapp.parabox.ui.contact.ContactListBuilder
import com.ojhdtapp.parabox.ui.contact.ContactListData
import com.ojhdtapp.parabox.ui.message.chat.AudioRecorderState
import com.ojhdtapp.parabox.ui.message.chat.EditAreaMode
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.model.ChatPageUiModel
import com.ojhdtapp.paraboxdevelopmentkit.model.ParaboxBasicInfo
import com.ojhdtapp.paraboxdevelopmentkit.model.ParaboxResult
import com.ojhdtapp.paraboxdevelopmentkit.model.SendMessage
import com.ojhdtapp.paraboxdevelopmentkit.model.chat.ParaboxChat
import com.ojhdtapp.paraboxdevelopmentkit.model.contact.ParaboxContact
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxAudio
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxFile
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxImage
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxLocation
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxMessageElement
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxPlainText
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxQuoteReply
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxVideo
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.firstOrNull
import com.ojhdtapp.parabox.core.util.DataStoreKeys
import com.ojhdtapp.parabox.core.util.dataStore
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.apache.commons.io.FileUtils
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

@HiltViewModel
class MessagePageViewModel @Inject constructor(
    @ApplicationContext val context: Context,
    val getChat: GetChat,
    val getMessage: GetMessage,
    val getContact: GetContact,
    val updateChat: UpdateChat,
    val locationUtil: LocationUtil,
    val placesSearchService: PlacesSearchService,
    val fileUtil: FileUtil,
    val extensionManager: ExtensionManager,
    val mainRepository: MainRepository,
    val messageRepository: com.ojhdtapp.parabox.domain.repository.MessageRepository,
    val transferManager: com.ojhdtapp.parabox.domain.service.transfer.TransferManager,
    val messageForwardHelper: com.ojhdtapp.parabox.domain.service.forward.MessageForwardHelper,
    val entityExtractionEngine: com.ojhdtapp.parabox.domain.service.entity_extraction.EntityExtractionEngine,
    val translationOrchestrator: com.ojhdtapp.parabox.domain.service.translation.MessageTranslationOrchestrator,
    val favoriteRepository: com.ojhdtapp.parabox.domain.repository.FavoriteRepository,
    val activeChatTracker: com.ojhdtapp.parabox.domain.service.ActiveChatTracker,
) : BaseViewModel<MessagePageState, MessagePageEvent, MessagePageEffect>() {

    init {
        viewModelScope.launch {
            transferManager.observeAllTasks().collect { tasks ->
                val map = buildMap {
                    tasks.forEach { t ->
                        if (!containsKey(t.resourceKey)) put(t.resourceKey, t)
                    }
                }
                sendEvent(MessagePageEvent.UpdateTransferTaskMap(map))
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            getContact.repository.getContactWithLimit(500).collect { res ->
                if (res is Resource.Success) {
                    val candidates = res.data.orEmpty().map { contact ->
                        com.ojhdtapp.parabox.domain.service.entity_extraction.ContactNameCandidate(
                            contactId = contact.contactId,
                            name = contact.name,
                        )
                    }
                    entityExtractionEngine.updateKnownContacts(candidates)
                }
            }
        }
        viewModelScope.launch {
            translationOrchestrator.detectedLanguages.collect { detected ->
                sendEvent(MessagePageEvent.UpdateDetectedLanguagesMap(detected))
            }
        }
    }

    @Volatile
    private var activeFocusedChat: Chat? = null
    private var chatSyncJob: Job? = null
    private var chatTranslationsJob: Job? = null
    private var chatFavoritesJob: Job? = null
    private var chatSearchJob: Job? = null
    private val lastChatSyncAtMs = ConcurrentHashMap<Long, Long>()
    private val historySyncController = com.ojhdtapp.parabox.ui.message.chat.ChatHistorySyncController()
    private val historySyncJobs = ConcurrentHashMap<Long, Job>()

    private data class HydratedChatDraft(
        val text: String,
        val quoteReply: ChatPageUiModel.MessageWithSender?,
        val atMentions: List<Contact>,
    )

    private val draftCache = ConcurrentHashMap<Long, HydratedChatDraft>()
    private val draftPersistScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var draftSaveJob: Job? = null
    private var draftLoadJob: Job? = null
    @Volatile
    private var hydratedDraftChatId: Long? = null

    data class RestorableReadPosition(
        val position: ChatReadPosition,
        val estimatedIndex: Int,
    )

    private val readPositionCache = ConcurrentHashMap<Long, ChatReadPosition>()
    private var readPositionSaveJob: Job? = null
    @Volatile
    private var pendingExplicitScrollChatId: Long? = null

    fun consumeExplicitScrollPending(chatId: Long): Boolean {
        return if (pendingExplicitScrollChatId == chatId) {
            pendingExplicitScrollChatId = null
            true
        } else {
            false
        }
    }

    fun onReadPositionObserved(position: ChatReadPosition) {
        val prev = readPositionCache[position.chatId]
        if (prev != null &&
            prev.anchorMessageId == position.anchorMessageId &&
            prev.anchorScrollOffsetPx == position.anchorScrollOffsetPx &&
            prev.atLatest == position.atLatest
        ) {
            return
        }
        val stamped = if (position.updatedAt <= 0L) {
            position.copy(updatedAt = System.currentTimeMillis())
        } else {
            position
        }
        readPositionCache[stamped.chatId] = stamped
        readPositionSaveJob?.cancel()
        readPositionSaveJob = viewModelScope.launch {
            delay(READ_POSITION_SAVE_DEBOUNCE_MS)
            withContext(NonCancellable + Dispatchers.IO) {
                runCatching {
                    getChat.repository.saveReadPosition(stamped)
                }.onFailure { err ->
                    Log.w("parabox", "Failed to save read position for chat=${stamped.chatId}", err)
                }
            }
        }
    }

    fun flushReadPosition(chatId: Long? = uiState.value.chatDetail.chat?.chatId) {
        val targetChatId = chatId ?: return
        val position = readPositionCache[targetChatId] ?: return
        readPositionSaveJob?.cancel()
        readPositionSaveJob = null
        draftPersistScope.launch {
            runCatching {
                getChat.repository.saveReadPosition(position)
            }.onFailure { err ->
                Log.w("parabox", "Failed to flush read position for chat=$targetChatId", err)
            }
        }
    }

    suspend fun loadReadPositionForRestore(chat: Chat): RestorableReadPosition? =
        withContext(Dispatchers.IO) {
            val saved = readPositionCache[chat.chatId]
                ?: runCatching { getChat.repository.getReadPosition(chat.chatId) }
                    .getOrNull()
                    ?.also { readPositionCache[chat.chatId] = it }
                ?: return@withContext null

            val msgRes = getMessage.byId(saved.anchorMessageId)
                .firstOrNull { it is Resource.Success || it is Resource.Error }
            val anchorMsg = (msgRes as? Resource.Success)?.data
            if (anchorMsg == null) {
                readPositionCache.remove(chat.chatId)
                runCatching { getChat.repository.clearReadPosition(chat.chatId) }
                return@withContext null
            }

            val chatIds = buildList {
                add(chat.chatId)
                addAll(chat.subChatIds)
            }.distinct()
            val estimatedIndex = getMessage.countNewerThan(
                chatIdList = chatIds,
                timestamp = anchorMsg.timestamp,
                messageId = anchorMsg.messageId,
            )
            RestorableReadPosition(
                position = saved.copy(anchorMessageTimestamp = anchorMsg.timestamp),
                estimatedIndex = estimatedIndex,
            )
        }

    fun onDraftInputChanged(chatId: Long) {
        val detail = uiState.value.chatDetail
        if (detail.chat?.chatId != chatId) return
        val edit = detail.editAreaState
        val text = edit.input.text.toString()
        val quote = edit.chosenQuoteReply
        val mentions = edit.pendingAtMentions
        if (hydratedDraftChatId != chatId) {
            if (!ChatDraftHelper.isEmptyDraft(text, quote?.message?.messageId)) {
                draftLoadJob?.cancel()
                draftLoadJob = null
                hydratedDraftChatId = chatId
            } else {
                return
            }
        }
        persistDraftSnapshot(
            chatId = chatId,
            text = text,
            quoteReply = quote,
            atMentions = mentions,
            immediate = false,
        )
    }

    fun flushCurrentDraft() {
        val detail = uiState.value.chatDetail
        val chatId = detail.chat?.chatId ?: return
        if (hydratedDraftChatId != chatId) return
        val edit = detail.editAreaState
        persistDraftSnapshot(
            chatId = chatId,
            text = edit.input.text.toString(),
            quoteReply = edit.chosenQuoteReply,
            atMentions = edit.pendingAtMentions,
            immediate = true,
        )
    }

    private fun buildChatDraft(
        chatId: Long,
        text: String,
        quoteReply: ChatPageUiModel.MessageWithSender?,
        atMentions: List<Contact>,
    ): ChatDraft {
        val quotePreview = quoteReply?.message?.let { msg ->
            val raw = if (msg.contents.size > 1) {
                msg.contents.joinToString(" ") { it.contentToString() }
            } else {
                msg.contentString
            }
            ChatDraftHelper.formatPreviewText(raw)
        }
        return ChatDraft(
            chatId = chatId,
            text = text,
            quoteReplyMessageId = quoteReply?.message?.messageId,
            quoteReplySenderName = quoteReply?.sender?.name?.takeIf { it.isNotBlank() },
            quoteReplyPreview = quotePreview?.takeIf { it.isNotBlank() },
            atMentions = ChatDraftHelper.toDraftAtMentions(text, atMentions),
            updatedAt = System.currentTimeMillis(),
        )
    }

    private fun persistDraftSnapshot(
        chatId: Long,
        text: String,
        quoteReply: ChatPageUiModel.MessageWithSender?,
        atMentions: List<Contact>,
        immediate: Boolean,
    ) {
        val prunedMentions = ChatDraftHelper.pruneMentions(text, atMentions)
        if (ChatDraftHelper.isEmptyDraft(text, quoteReply?.message?.messageId)) {
            draftCache.remove(chatId)
        } else {
            draftCache[chatId] = HydratedChatDraft(
                text = text,
                quoteReply = quoteReply,
                atMentions = prunedMentions,
            )
        }
        draftSaveJob?.cancel()
        draftSaveJob = null
        val draft = buildChatDraft(chatId, text, quoteReply, prunedMentions)
        if (immediate) {
            draftPersistScope.launch {
                runCatching {
                    if (draft.isEmpty) {
                        getChat.repository.clearDraft(chatId)
                    } else {
                        getChat.repository.saveDraft(draft)
                    }
                }.onFailure { err ->
                    Log.w("parabox", "Failed to flush draft for chat=$chatId", err)
                }
            }
        } else {
            draftSaveJob = viewModelScope.launch {
                delay(DRAFT_SAVE_DEBOUNCE_MS)
                withContext(NonCancellable + Dispatchers.IO) {
                    runCatching {
                        if (draft.isEmpty) {
                            getChat.repository.clearDraft(chatId)
                        } else {
                            getChat.repository.saveDraft(draft)
                        }
                    }.onFailure { err ->
                        Log.w("parabox", "Failed to save draft for chat=$chatId", err)
                    }
                }
            }
        }
    }

    private fun clearDraftForChat(chatId: Long) {
        draftSaveJob?.cancel()
        draftSaveJob = null
        draftCache.remove(chatId)
        draftPersistScope.launch {
            runCatching {
                getChat.repository.clearDraft(chatId)
            }.onFailure { err ->
                Log.w("parabox", "Failed to clear draft for chat=$chatId", err)
            }
        }
    }

    fun onChatForegroundStart(chat: Chat) {
        val activeIds = buildSet {
            add(chat.chatId)
            addAll(chat.subChatIds)
        }
        activeChatTracker.setActiveChat(this, activeIds)
    }

    fun onChatForegroundStop() {
        activeChatTracker.clearActiveChat(this)
    }

    fun onChatFocusEnter(chat: Chat, forceSync: Boolean = false) {
        val previous = activeFocusedChat
        if (previous != null && previous.chatId != chat.chatId) {
            findConnectionSuccess(previous.extensionId)?.notifyChatFocus(previous.uid, opened = false)
        }
        activeFocusedChat = chat
        onChatForegroundStart(chat)
        viewModelScope.launch(Dispatchers.IO) {
            updateChat.unreadMessagesNum(chat.chatId, 0)
            chat.subChatIds.forEach { subId ->
                updateChat.unreadMessagesNum(subId, 0)
            }
        }
        val connection = findConnectionSuccess(chat.extensionId) ?: return
        connection.notifyChatFocus(chat.uid, opened = true)

        val now = System.currentTimeMillis()
        val lastSynced = lastChatSyncAtMs[chat.chatId] ?: 0L
        if (!forceSync && now - lastSynced < CHAT_ENTRY_SYNC_DEBOUNCE_MS) {
            return
        }
        lastChatSyncAtMs[chat.chatId] = now
        chatSyncJob?.cancel()
        chatSyncJob = viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val latest = connection.syncChatLatestMessages(
                    chatUid = chat.uid,
                    limit = DEFAULT_CHAT_ENTRY_SYNC_LIMIT,
                )
                if (latest.isNotEmpty()) {
                    mainRepository.syncChatMessages(
                        messages = latest,
                        ext = connection,
                        suppressNotification = true,
                        incrementUnread = false,
                    )
                }
            }.onFailure { err ->
                Log.w("parabox", "onChatFocusEnter sync failed for chat ${chat.chatId}: ${err.message}")
            }
        }
    }

    fun onChatFocusExit(chat: Chat) {
        flushCurrentDraft()
        flushReadPosition(chat.chatId)
        onChatForegroundStop()
        if (activeFocusedChat?.chatId != chat.chatId) return
        activeFocusedChat = null
        chatSyncJob?.cancel()
        chatSyncJob = null
        findConnectionSuccess(chat.extensionId)?.notifyChatFocus(chat.uid, opened = false)
    }

    fun loadOlderHistory(chat: Chat, forceRetry: Boolean = false) {
        val connection = findConnectionSuccess(chat.extensionId) ?: return
        val chatIds = buildList {
            add(chat.chatId)
            addAll(chat.subChatIds)
        }.distinct()
        historySyncJobs[chat.chatId]?.takeIf { it.isActive }?.let { return }
        historySyncJobs[chat.chatId] = viewModelScope.launch(Dispatchers.IO) {
            val oldest = runCatching { getMessage.oldestByChatIds(chatIds) }.getOrNull() ?: return@launch
            if (oldest.uid.isBlank()) return@launch
            val allowed = historySyncController.tryBegin(
                chatId = chat.chatId,
                trigger = com.ojhdtapp.parabox.ui.message.chat.HistorySyncTrigger.BOUNDARY,
                anchorUid = oldest.uid,
                anchorTimestamp = oldest.timestamp,
                forceRetry = forceRetry,
            )
            if (!allowed) return@launch
            sendEvent(
                MessagePageEvent.UpdateHistorySyncState(
                    chatId = chat.chatId,
                    status = com.ojhdtapp.parabox.ui.message.chat.HistorySyncStatus.LOADING,
                )
            )
            runCatching {
                val fetched = connection.queryMessageHistoryOrThrow(oldest.uid)
                val inserted = if (fetched.isNotEmpty()) {
                    mainRepository.syncChatMessages(
                        messages = fetched,
                        ext = connection,
                        suppressNotification = true,
                        incrementUnread = false,
                    )
                } else {
                    0
                }
                val newOldest = runCatching { getMessage.oldestByChatIds(chatIds) }.getOrNull()
                val nextStatus = historySyncController.onSuccess(
                    chatId = chat.chatId,
                    trigger = com.ojhdtapp.parabox.ui.message.chat.HistorySyncTrigger.BOUNDARY,
                    anchorUid = oldest.uid,
                    anchorTimestamp = oldest.timestamp,
                    returnedCount = fetched.size,
                    insertedCount = inserted,
                    minReturnedTimestamp = fetched.minOfOrNull { it.timestamp },
                    newOldestUid = newOldest?.uid,
                )
                Log.d(
                    "parabox",
                    "loadOlderHistory chat=${chat.chatId} anchor=${oldest.uid} fetched=${fetched.size} inserted=$inserted status=$nextStatus"
                )
                sendEvent(MessagePageEvent.UpdateHistorySyncState(chat.chatId, nextStatus))
                drainPendingGapHeal(chat)
            }.onFailure { err ->
                Log.w("parabox", "loadOlderHistory failed for chat ${chat.chatId}: ${err.message}")
                val nextStatus = historySyncController.onFailure(
                    chatId = chat.chatId,
                    trigger = com.ojhdtapp.parabox.ui.message.chat.HistorySyncTrigger.BOUNDARY,
                )
                sendEvent(MessagePageEvent.UpdateHistorySyncState(chat.chatId, nextStatus))
            }
        }
    }

    fun healHistoryGapAt(
        chat: Chat,
        anchorUid: String,
        anchorTimestamp: Long,
        targetOlderUid: String? = null,
        targetOlderTimestamp: Long? = null,
    ) {
        if (anchorUid.isBlank()) return
        val connection = findConnectionSuccess(chat.extensionId) ?: return
        val allowed = historySyncController.tryBegin(
            chatId = chat.chatId,
            trigger = com.ojhdtapp.parabox.ui.message.chat.HistorySyncTrigger.GAP_HEAL,
            anchorUid = anchorUid,
            anchorTimestamp = anchorTimestamp,
            targetOlderUid = targetOlderUid,
            targetOlderTimestamp = targetOlderTimestamp,
        )
        if (!allowed) {
            Log.d("parabox", "healHistoryGapAt skipped/queued chat=${chat.chatId} anchor=$anchorUid ts=$anchorTimestamp")
            return
        }
        historySyncJobs[chat.chatId] = viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                var currentAnchorUid = anchorUid
                var currentAnchorTs = anchorTimestamp
                var totalFetched = 0
                var totalInserted = 0
                var overallMinTs: Long? = null

                for (round in 0 until MAX_GAP_HEAL_CHAIN_ROUNDS) {
                    val fetched = connection.queryMessageHistoryOrThrow(currentAnchorUid)
                    totalFetched += fetched.size
                    val inserted = if (fetched.isNotEmpty()) {
                        mainRepository.syncChatMessages(
                            messages = fetched,
                            ext = connection,
                            suppressNotification = true,
                            incrementUnread = false,
                        )
                    } else {
                        0
                    }
                    totalInserted += inserted

                    val oldestReturned = fetched.minWithOrNull(
                        compareBy<com.ojhdtapp.paraboxdevelopmentkit.model.ReceiveMessage> { it.timestamp }
                            .thenBy { it.uuid }
                    )
                    if (oldestReturned != null) {
                        overallMinTs = overallMinTs?.let { minOf(it, oldestReturned.timestamp) }
                            ?: oldestReturned.timestamp
                    }

                    // Continue chaining when a single page inserted new messages yet hasn't bridged
                    // down to the older visible neighbor across a large gap.
                    val shouldChain = inserted > 0 &&
                        fetched.size >= GAP_HEAL_CHAIN_MIN_BATCH &&
                        oldestReturned != null &&
                        oldestReturned.uuid.isNotBlank() &&
                        oldestReturned.uuid != currentAnchorUid &&
                        targetOlderUid != null &&
                        targetOlderTimestamp != null &&
                        oldestReturned.uuid != targetOlderUid &&
                        oldestReturned.timestamp > targetOlderTimestamp &&
                        fetched.none { it.uuid == targetOlderUid }

                    if (!shouldChain) break
                    currentAnchorUid = oldestReturned!!.uuid
                    currentAnchorTs = oldestReturned.timestamp
                }

                historySyncController.onSuccess(
                    chatId = chat.chatId,
                    trigger = com.ojhdtapp.parabox.ui.message.chat.HistorySyncTrigger.GAP_HEAL,
                    anchorUid = anchorUid,
                    anchorTimestamp = anchorTimestamp,
                    returnedCount = totalFetched,
                    insertedCount = totalInserted,
                    minReturnedTimestamp = overallMinTs,
                    newOldestUid = null,
                )
                Log.d(
                    "parabox",
                    "healHistoryGapAt chat=${chat.chatId} anchor=$anchorUid targetOlder=$targetOlderUid fetched=$totalFetched inserted=$totalInserted minTs=$overallMinTs"
                )
                drainPendingGapHeal(chat)
            }.onFailure { err ->
                Log.w("parabox", "healHistoryGapAt failed for chat ${chat.chatId} anchor=$anchorUid: ${err.message}")
                historySyncController.onFailure(
                    chatId = chat.chatId,
                    trigger = com.ojhdtapp.parabox.ui.message.chat.HistorySyncTrigger.GAP_HEAL,
                )
            }
        }
    }

    private fun drainPendingGapHeal(chat: Chat) {
        val pending = historySyncController.consumePendingGapHeal(chat.chatId) ?: return
        Log.d("parabox", "drainPendingGapHeal chat=${chat.chatId} anchor=${pending.anchorUid}")
        healHistoryGapAt(
            chat = chat,
            anchorUid = pending.anchorUid,
            anchorTimestamp = pending.anchorTimestamp,
            targetOlderUid = pending.targetOlderUid,
            targetOlderTimestamp = pending.targetOlderTimestamp,
        )
    }

    private fun findConnectionSuccess(extensionId: Long?): Connection.ConnectionSuccess? {
        if (extensionId == null) return null
        return extensionManager.connectionFlow.value
            .firstOrNull { it.connectionId == extensionId } as? Connection.ConnectionSuccess
    }

    override fun onCleared() {
        flushCurrentDraft()
        flushReadPosition()
        draftSaveJob?.cancel()
        draftLoadJob?.cancel()
        readPositionSaveJob?.cancel()
        activeFocusedChat?.let { focused ->
            findConnectionSuccess(focused.extensionId)?.notifyChatFocus(focused.uid, opened = false)
        }
        activeFocusedChat = null
        onChatForegroundStop()
        chatSyncJob?.cancel()
        chatSearchJob?.cancel()
        subChatsLoadJob?.cancel()
        historySyncJobs.values.forEach { it.cancel() }
        historySyncJobs.clear()
        super.onCleared()
    }

    companion object {
        private const val DEFAULT_CHAT_ENTRY_SYNC_LIMIT = 30
        private const val CHAT_ENTRY_SYNC_DEBOUNCE_MS = 3_000L
        private const val MAX_GAP_HEAL_CHAIN_ROUNDS = 3
        private const val GAP_HEAL_CHAIN_MIN_BATCH = 15
        private const val DRAFT_SAVE_DEBOUNCE_MS = 350L
        private const val READ_POSITION_SAVE_DEBOUNCE_MS = 500L
    }

    private val chatUpdates = ChatUpdateHandler(context, updateChat, viewModelScope, ::sendEffect)

    override fun initialState(): MessagePageState {
        return MessagePageState()
    }


    @OptIn(ExperimentalFoundationApi::class)
    override suspend fun handleEvent(
        event: MessagePageEvent,
        state: MessagePageState
    ): MessagePageState? {
        return when (event) {
            is MessagePageEvent.OpenEnabledChatFilterDialog -> {
                state.copy(
                    openEnabledChatFilterDialog = event.open
                )
            }

            is MessagePageEvent.UpdateEditingChatTags -> {
                state.copy(
                    editingChatTags = event.obj
                )
            }

            is MessagePageEvent.UpdateChatBasicInfo -> {
                val trimmedName = event.name.trim()
                if (trimmedName.isEmpty()) return state
                val resolvedAvatar = withContext(Dispatchers.IO) {
                    if (event.customAvatarSourceUri != null) {
                        com.ojhdtapp.parabox.ui.message.chat.ChatOriginalAvatarStore.saveOriginalAvatarIfAbsent(
                            context = context,
                            chatId = event.chatId,
                            originalAvatar = event.oldAvatar,
                        )
                        val persisted = persistChatAvatar(event.chatId, event.customAvatarSourceUri)
                        if (persisted != null) {
                            ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo(persisted)
                        } else {
                            event.avatar
                        }
                    } else {
                        event.avatar
                    }
                }
                val succeeded = withContext(Dispatchers.IO) {
                    updateChat.basicInfo(event.chatId, trimmedName, resolvedAvatar)
                }
                if (succeeded) {
                    sendEffect(
                        MessagePageEffect.ShowSnackBar(
                            message = context.getString(R.string.msg_action_succeeded),
                            label = context.getString(R.string.cancel),
                            callback = {
                                viewModelScope.launch(Dispatchers.IO) {
                                    if (!updateChat.basicInfo(event.chatId, event.oldName, event.oldAvatar)) {
                                        sendEffect(MessagePageEffect.ShowSnackBar(context.getString(R.string.msg_action_failed)))
                                    }
                                }
                            },
                        )
                    )
                } else {
                    sendEffect(MessagePageEffect.ShowSnackBar(context.getString(R.string.msg_action_failed)))
                }
                state
            }

            is MessagePageEvent.AddOrRemoveSelectedChatFilter -> {
                if (event.filter is ChatFilter.Normal) return state
                val newList = if (state.selectedChatFilterLists.contains(event.filter)) {
                    state.selectedChatFilterLists.toMutableList().apply {
                        remove(event.filter)
                    }
                } else {
                    state.selectedChatFilterLists.toMutableList().apply {
                        add(event.filter)
                    }
                }.apply {
                    if (isEmpty()) {
                        add(ChatFilter.Normal)
                    } else {
                        remove(ChatFilter.Normal)
                    }
                }
                return state.copy(
                    selectedChatFilterLists = newList
                )
            }

            is MessagePageEvent.UpdateSelectedChatFilter -> {
                state.copy(
                    selectedChatFilterLists = event.list
                )
            }

            is MessagePageEvent.ChatUpdate -> {
                chatUpdates.handle(event)
                null // Room invalidates the list. Do not republish a stale page snapshot.
            }

            is MessagePageEvent.DeleteCompiledChat -> {
                val deleted = withContext(Dispatchers.IO) {
                    updateChat.deleteCompiledChat(event.chatId)
                }
                if (deleted) {
                    cancelRealTimeChatCollection()
                    subChatsLoadJob?.cancel()
                    chatSearchJob?.cancel()
                    chatSearchJob = null
                    selectedSubChatByCompiledChat.remove(event.chatId)
                    if (hydratedDraftChatId == event.chatId) {
                        hydratedDraftChatId = null
                    }
                    withContext(Dispatchers.Main) {
                        event.onSuccess()
                    }
                    state.copy(
                        chatDetail = MessagePageState.ChatDetail()
                    )
                } else {
                    sendEffect(
                        MessagePageEffect.ShowSnackBar(
                            message = context.getString(R.string.msg_delete_compiled_chat_failed)
                        )
                    )
                    state
                }
            }

            is MessagePageEvent.ShowChatDetail -> {
                Toast.makeText(context, event.detail.chatId.toString(), Toast.LENGTH_SHORT).show()
                state
            }

            is MessagePageEvent.LoadMessage -> {
                val prevChatId = state.chatDetail.chat?.chatId
                if (prevChatId != null && prevChatId != event.chat.chatId) {
                    flushReadPosition(prevChatId)
                }
                if (event.scrollToMessageId != null) {
                    pendingExplicitScrollChatId = event.chat.chatId
                } else if (pendingExplicitScrollChatId == event.chat.chatId) {
                    pendingExplicitScrollChatId = null
                }
                if (prevChatId != null && hydratedDraftChatId == prevChatId) {
                    val prevEdit = state.chatDetail.editAreaState
                    persistDraftSnapshot(
                        chatId = prevChatId,
                        text = prevEdit.input.text.toString(),
                        quoteReply = prevEdit.chosenQuoteReply,
                        atMentions = prevEdit.pendingAtMentions,
                        immediate = true,
                    )
                }
                draftLoadJob?.cancel()
                draftLoadJob = null
                if (state.chatDetail.infoAreaState.expanded) {
                    cancelRealTimeChatCollection()
                }
                chatSearchJob?.cancel()
                chatSearchJob = null
                loadSubChatsForCompiledChat(event.chat)
                observeTranslationsForChat(event.chat)
                observeFavoritesForChat(event.chat)
                event.scrollToMessageId?.let { targetMsgId ->
                    viewModelScope.launch(Dispatchers.IO) {
                        val msgRes = getMessage.byId(targetMsgId)
                            .firstOrNull { it is Resource.Success || it is Resource.Error }
                        val targetMsg = (msgRes as? Resource.Success)?.data ?: return@launch
                        val chatIds = buildList {
                            add(event.chat.chatId)
                            addAll(event.chat.subChatIds)
                        }.distinct()
                        val estimatedIndex = getMessage.countNewerThan(
                            chatIdList = chatIds,
                            timestamp = targetMsg.timestamp,
                            messageId = targetMsg.messageId,
                        )
                        sendEffect(
                            MessagePageEffect.ScrollToMessage(
                                messageId = targetMsg.messageId,
                                uid = targetMsg.uid,
                                estimatedIndex = estimatedIndex,
                            )
                        )
                    }
                }
                val targetChatId = event.chat.chatId
                val cachedDraft = draftCache[targetChatId]
                val initialEditAreaState = if (cachedDraft != null) {
                    hydratedDraftChatId = targetChatId
                    MessagePageState.EditAreaState(
                        input = TextFieldState(
                            initialText = cachedDraft.text,
                            initialSelection = TextRange(cachedDraft.text.length),
                        ),
                        pendingAtMentions = cachedDraft.atMentions,
                        chosenQuoteReply = cachedDraft.quoteReply,
                        iconShrink = cachedDraft.text.length > 6,
                        memeList = refreshMemeList(),
                    )
                } else {
                    hydratedDraftChatId = null
                    draftLoadJob = viewModelScope.launch(Dispatchers.IO) {
                        val saved = runCatching { getChat.repository.getDraft(targetChatId) }.getOrNull()
                        if (saved == null || saved.isEmpty) {
                            if (uiState.value.chatDetail.chat?.chatId == targetChatId) {
                                hydratedDraftChatId = targetChatId
                            }
                            return@launch
                        }
                        val quoteReply = saved.quoteReplyMessageId?.let { msgId ->
                            runCatching { getChat.repository.resolveQuoteReply(msgId) }.getOrNull()
                        }
                        val mentions = runCatching {
                            getChat.repository.resolveAtMentions(saved.text, saved.atMentions)
                        }.getOrDefault(emptyList())
                        if (ChatDraftHelper.isEmptyDraft(saved.text, quoteReply?.message?.messageId)) {
                            runCatching { getChat.repository.clearDraft(targetChatId) }
                            if (uiState.value.chatDetail.chat?.chatId == targetChatId) {
                                hydratedDraftChatId = targetChatId
                            }
                            return@launch
                        }
                        draftCache[targetChatId] = HydratedChatDraft(
                            text = saved.text,
                            quoteReply = quoteReply,
                            atMentions = mentions,
                        )
                        sendEvent(
                            MessagePageEvent.ApplyRestoredDraft(
                                chatId = targetChatId,
                                text = saved.text,
                                quoteReply = quoteReply,
                                atMentions = mentions,
                            )
                        )
                    }
                    MessagePageState.EditAreaState(
                        memeList = refreshMemeList(),
                    )
                }
                return state.copy(
                    chatDetail = MessagePageState.ChatDetail(
                        chat = event.chat,
                        entryUnreadCount = event.chat.unreadMessageNum.coerceAtLeast(0),
                        editAreaState = initialEditAreaState,
                        historySyncState = historySyncController.getStatus(event.chat.chatId),
                        detectedLanguagesByMessageId = translationOrchestrator.detectedLanguages.value,
                    )
                )
            }

            is MessagePageEvent.ClearEntryUnreadCount -> {
                if (state.chatDetail.entryUnreadCount == 0) return state
                return state.copy(
                    chatDetail = state.chatDetail.copy(entryUnreadCount = 0)
                )
            }

            is MessagePageEvent.ApplyRestoredDraft -> {
                if (state.chatDetail.chat?.chatId != event.chatId) return state
                val currentEdit = state.chatDetail.editAreaState
                if (!ChatDraftHelper.isEmptyDraft(
                        currentEdit.input.text.toString(),
                        currentEdit.chosenQuoteReply?.message?.messageId,
                    )
                ) {
                    hydratedDraftChatId = event.chatId
                    return state
                }
                hydratedDraftChatId = event.chatId
                return state.copy(
                    chatDetail = state.chatDetail.copy(
                        editAreaState = currentEdit.copy(
                            input = TextFieldState(
                                initialText = event.text,
                                initialSelection = TextRange(event.text.length),
                            ),
                            pendingAtMentions = event.atMentions,
                            chosenQuoteReply = event.quoteReply,
                            iconShrink = event.text.length > 6,
                        )
                    )
                )
            }

            is MessagePageEvent.UpdateTranslationsMap -> {
                return state.copy(
                    chatDetail = state.chatDetail.copy(
                        translationsByMessageId = event.map,
                    )
                )
            }

            is MessagePageEvent.UpdateDetectedLanguagesMap -> {
                return state.copy(
                    chatDetail = state.chatDetail.copy(
                        detectedLanguagesByMessageId = event.map,
                    )
                )
            }

            is MessagePageEvent.TranslateMessage -> {
                translationOrchestrator.translateMessage(
                    messageId = event.message.messageId,
                    chatId = event.message.chatId,
                    contents = event.message.contents,
                    forceCloud = event.forceCloud,
                    forceRetranslate = event.forceRetranslate,
                )
                return state
            }

            is MessagePageEvent.ToggleTranslationVisibility -> {
                translationOrchestrator.toggleTranslationVisibility(event.messageId)
                return state
            }

            is MessagePageEvent.IgnoreTranslationLanguage -> {
                translationOrchestrator.ignoreSourceLanguage(event.langCode)
                return state
            }

            is MessagePageEvent.MessageEnteredViewport -> {
                viewModelScope.launch(Dispatchers.Default) {
                    translationOrchestrator.onMessageVisibleInViewport(
                        messageId = event.message.messageId,
                        chatId = event.message.chatId,
                        contents = event.message.contents,
                        sentByMe = event.message.sentByMe,
                    )
                }
                return state
            }

            is MessagePageEvent.UpdateHistorySyncState -> {
                if (state.chatDetail.chat?.chatId != event.chatId) return state
                return state.copy(
                    chatDetail = state.chatDetail.copy(
                        historySyncState = event.status,
                    )
                )
            }


            is MessagePageEvent.OpenEditArea -> {
                val edit = state.chatDetail.editAreaState
                val exitLocation = !event.open && edit.mode == EditAreaMode.LOCATION_PICKER
                if (exitLocation) cancelLocationCollection()
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        editAreaState = edit.copy(
                            expanded = event.open,
                            mode = if (exitLocation) EditAreaMode.NORMAL else edit.mode,
                            memePanelExpanded = if (!event.open) false else edit.memePanelExpanded,
                        ),
                    ),
                )
            }

            is MessagePageEvent.OpenInfoArea -> {
                if (event.open) {
                    state.chatDetail.chat?.let { beginRealTimeChatCollection(it.chatId) }
                } else {
                    cancelRealTimeChatCollection()
                }
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        infoAreaState = state.chatDetail.infoAreaState.copy(
                            expanded = event.open,
                            realTimeChat = state.chatDetail.chat,
                            loadState = LoadState.SUCCESS
                        )
                    )
                )
            }

            is MessagePageEvent.UpdateInfoAreaRealTimeChat -> {
                val currentChat = state.chatDetail.chat
                val shouldUpdateDetailChat = event.chat != null && currentChat != null && event.chat.chatId == currentChat.chatId
                if (shouldUpdateDetailChat && event.chat!!.subChatIds != currentChat!!.subChatIds) {
                    loadSubChatsForCompiledChat(event.chat)
                }
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        chat = if (shouldUpdateDetailChat) event.chat else currentChat,
                        infoAreaState = state.chatDetail.infoAreaState.copy(
                            realTimeChat = event.chat,
                            loadState = event.loadState
                        )
                    )
                )
            }

            is MessagePageEvent.AppendEditAreaInput -> {
                state.chatDetail.editAreaState.input.edit {
                    insert(this.selection.end, event.input)
                }
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        editAreaState = state.chatDetail.editAreaState.copy(
                            iconShrink = when {
                                state.chatDetail.editAreaState.input.text.length > 6 -> true
                                state.chatDetail.editAreaState.input.text.isEmpty() -> false
                                else -> state.chatDetail.editAreaState.iconShrink
                            }
                        )
                    )
                )
            }

            is MessagePageEvent.InsertAtMention -> {
                val mentionName = event.contact.name.trim().ifBlank { event.contact.uid }
                val mentionToken = "@$mentionName "
                state.chatDetail.editAreaState.input.edit {
                    insert(this.selection.end, mentionToken)
                }
                val updatedMentions = state.chatDetail.editAreaState.pendingAtMentions
                    .filterNot { it.uid == event.contact.uid } + event.contact
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        editAreaState = state.chatDetail.editAreaState.copy(
                            pendingAtMentions = updatedMentions,
                            mode = EditAreaMode.NORMAL,
                            iconShrink = when {
                                state.chatDetail.editAreaState.input.text.length > 6 -> true
                                state.chatDetail.editAreaState.input.text.isEmpty() -> false
                                else -> state.chatDetail.editAreaState.iconShrink
                            }
                        )
                    )
                )
            }

            is MessagePageEvent.UpdateEditAreaInput -> {
                state.chatDetail.editAreaState.input.edit {
                    delete(0, length)
                    insert(0, event.input)
                }
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        editAreaState = state.chatDetail.editAreaState.copy(
                            iconShrink = when {
                                event.input.length > 6 -> true
                                event.input.isEmpty() -> false
                                else -> state.chatDetail.editAreaState.iconShrink
                            }
                        )
                    )
                )
            }

            is MessagePageEvent.ToggleToolbar -> {
                val edit = state.chatDetail.editAreaState
                cancelLocationCollection()
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        editAreaState = edit.copy(
                            expanded = !edit.expanded || edit.toolbarState != event.toolbar,
                            toolbarState = event.toolbar,
                            memePanelExpanded = false,
                            mode = EditAreaMode.NORMAL,
                        ),
                    ),
                )
            }

            is MessagePageEvent.SetMemePanelExpanded -> {
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        editAreaState = state.chatDetail.editAreaState.copy(
                            memePanelExpanded = event.expanded,
                        ),
                    ),
                )
            }

            is MessagePageEvent.UpdateEditAreaMode -> {
                when (event.mode) {
                    EditAreaMode.NORMAL -> {
                        cancelLocationCollection()
                        state.copy(
                            chatDetail = state.chatDetail.copy(
                                editAreaState = state.chatDetail.editAreaState.copy(
                                    mode = event.mode,
                                    audioRecorderState = AudioRecorderState.Ready,
                                    recordedAudioFile = null,
                                    recordedAudioDurationMs = 0L,
                                )
                            )
                        ).also {
                            if (state.chatDetail.editAreaState.mode == EditAreaMode.AUDIO_RECORDER) {
                                com.ojhdtapp.parabox.core.util.audio.AudioRecorder.resetState()
                            }
                        }
                    }

                    EditAreaMode.AUDIO_RECORDER -> {
                        cancelLocationCollection()
                        state.copy(
                            chatDetail = state.chatDetail.copy(
                                editAreaState = state.chatDetail.editAreaState.copy(
                                    mode = event.mode,
                                    memePanelExpanded = false,
                                    audioRecorderState = AudioRecorderState.Ready,
                                    recordedAudioFile = null,
                                    recordedAudioDurationMs = 0L,
                                )
                            )
                        )
                    }

                    EditAreaMode.LOCATION_PICKER -> {
                        if (state.chatDetail.editAreaState.mode == EditAreaMode.AUDIO_RECORDER) {
                            com.ojhdtapp.parabox.core.util.audio.AudioRecorder.resetState()
                        }
                        beginLocationCollection()
                        state.copy(
                            chatDetail = state.chatDetail.copy(
                                editAreaState = state.chatDetail.editAreaState.copy(
                                    mode = event.mode,
                                    memePanelExpanded = false,
                                    audioRecorderState = AudioRecorderState.Ready,
                                    recordedAudioFile = null,
                                    recordedAudioDurationMs = 0L,
                                    locationPickerState = MessagePageState.LocationPickerState()
                                )
                            )
                        )
                    }
                }
            }

            is MessagePageEvent.UpdateAudioRecorderState -> {
                if (event.state is AudioRecorderState.Ready) {
                    com.ojhdtapp.parabox.core.util.audio.AudioRecorder.resetState()
                }
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        editAreaState = state.chatDetail.editAreaState.copy(
                            audioRecorderState = event.state,
                            recordedAudioFile = if (event.state is AudioRecorderState.Ready) null else state.chatDetail.editAreaState.recordedAudioFile,
                            recordedAudioDurationMs = if (event.state is AudioRecorderState.Ready) 0L else state.chatDetail.editAreaState.recordedAudioDurationMs,
                        )
                    )
                )
            }

            MessagePageEvent.ConsumeAudioPlayButtonAnimation -> {
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        animateAudioPlayButtonUri = null,
                    )
                )
            }

            is MessagePageEvent.ExpandImagePreviewerMenu -> {
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        imagePreviewerState = state.chatDetail.imagePreviewerState.copy(
                            expandMenu = event.expand
                        )
                    )
                )
            }

            is MessagePageEvent.ExpandImagePreviewerToolbar -> {
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        imagePreviewerState = state.chatDetail.imagePreviewerState.copy(
                            showToolbar = event.expand
                        )
                    )
                )
            }

            is MessagePageEvent.UpdateImagePreviewerSnapshotList -> {
                viewModelScope.launch {
                    delay(50)
                    sendEffect(MessagePageEffect.ImagePreviewerOpenTransform(event.targetElementIndex))
                }
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        imagePreviewerState = state.chatDetail.imagePreviewerState.copy(
                            imageSnapshotList = event.list,
                            targetElementIndex = event.targetElementIndex
                        )
                    )
                )
            }

            is MessagePageEvent.UpdateInfoMediaSnapshotList -> {
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        infoAreaState = state.chatDetail.infoAreaState.copy(
                            mediaSnapshotList = event.list,
                        )
                    )
                )
            }

            is MessagePageEvent.UpdateInfoFileSnapshotList -> {
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        infoAreaState = state.chatDetail.infoAreaState.copy(
                            fileSnapshotList = event.list,
                        )
                    )
                )
            }

            is MessagePageEvent.UpdateTransferTaskMap -> {
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        transferTasksByResourceKey = event.map,
                    )
                )
            }

            is MessagePageEvent.DownloadFile -> {
                val chat = state.chatDetail.chat
                val existingKey = com.ojhdtapp.parabox.domain.service.transfer.TransferManager.buildResourceKey(
                    event.file.resourceInfo,
                    com.ojhdtapp.parabox.data.local.entity.TransferDestination.LOCAL,
                    event.file.name,
                )
                val existing = state.chatDetail.transferTasksByResourceKey[existingKey]
                if (existing?.status == com.ojhdtapp.parabox.data.local.entity.TransferStatus.COMPLETED && !existing.localUri.isNullOrBlank()) {
                    if (!FileUtil.openFileWithSystem(context, existing.localUri, existing.mimeType)) {
                        sendEffect(MessagePageEffect.ShowSnackBar(context.getString(R.string.msg_cannot_open_file_check_local)))
                    }
                    return state
                }
                viewModelScope.launch(Dispatchers.IO) {
                    val connName = extensionManager.connectionFlow.value
                        .firstOrNull { it.connectionId == chat?.extensionId }
                        ?.let { it.alias.ifBlank { it.name } }
                    val task = transferManager.enqueueDownload(
                        resourceInfo = event.file.resourceInfo,
                        fileName = event.file.name,
                        fileSize = event.file.size,
                        mimeType = FileUtil.resolveMimeType(event.file.name),
                        mediaType = com.ojhdtapp.parabox.data.local.entity.TransferMediaType.FILE,
                        chatId = chat?.chatId,
                        chatName = chat?.name,
                        connectionName = connName,
                        messageId = event.messageId,
                    )
                    if (task.status == com.ojhdtapp.parabox.data.local.entity.TransferStatus.COMPLETED && !task.localUri.isNullOrBlank()) {
                        withContext(Dispatchers.Main) {
                            FileUtil.openFileWithSystem(context, task.localUri, task.mimeType)
                        }
                    } else {
                        sendEffect(MessagePageEffect.ShowSnackBar(context.getString(R.string.msg_downloading_file, event.file.name)))
                    }
                }
                state
            }

            is MessagePageEvent.DownloadVideo -> {
                val chat = state.chatDetail.chat
                val name = event.video.fileName?.ifBlank { null } ?: "video_${System.currentTimeMillis()}.mp4"
                val existingKey = com.ojhdtapp.parabox.domain.service.transfer.TransferManager.buildResourceKey(
                    event.video.resourceInfo,
                    com.ojhdtapp.parabox.data.local.entity.TransferDestination.LOCAL,
                    name,
                )
                val existing = state.chatDetail.transferTasksByResourceKey[existingKey]
                if (existing?.status == com.ojhdtapp.parabox.data.local.entity.TransferStatus.COMPLETED && !existing.localUri.isNullOrBlank()) {
                    if (!FileUtil.openFileWithSystem(context, existing.localUri, existing.mimeType)) {
                        sendEffect(MessagePageEffect.ShowSnackBar(context.getString(R.string.msg_cannot_open_video_check_local)))
                    }
                    return state
                }
                viewModelScope.launch(Dispatchers.IO) {
                    val connName = extensionManager.connectionFlow.value
                        .firstOrNull { it.connectionId == chat?.extensionId }
                        ?.let { it.alias.ifBlank { it.name } }
                    val task = transferManager.enqueueDownload(
                        resourceInfo = event.video.resourceInfo,
                        fileName = name,
                        fileSize = event.video.fileSize,
                        mimeType = event.video.mimeType ?: FileUtil.resolveMimeType(name, "video/mp4"),
                        mediaType = com.ojhdtapp.parabox.data.local.entity.TransferMediaType.VIDEO,
                        chatId = chat?.chatId,
                        chatName = chat?.name,
                        connectionName = connName,
                        messageId = event.messageId,
                    )
                    if (task.status == com.ojhdtapp.parabox.data.local.entity.TransferStatus.COMPLETED && !task.localUri.isNullOrBlank()) {
                        withContext(Dispatchers.Main) {
                            FileUtil.openFileWithSystem(context, task.localUri, task.mimeType)
                        }
                    } else {
                        sendEffect(MessagePageEffect.ShowSnackBar(context.getString(R.string.msg_downloading_video, name)))
                    }
                }
                state
            }

            is MessagePageEvent.UploadFileToGoogleDrive -> {
                val chat = state.chatDetail.chat
                viewModelScope.launch(Dispatchers.IO) {
                    val connName = extensionManager.connectionFlow.value
                        .firstOrNull { it.connectionId == chat?.extensionId }
                        ?.let { it.alias.ifBlank { it.name } }
                    val res = transferManager.enqueueGoogleDriveUpload(
                        resourceInfo = event.file.resourceInfo,
                        fileName = event.file.name,
                        fileSize = event.file.size,
                        mimeType = FileUtil.resolveMimeType(event.file.name),
                        mediaType = com.ojhdtapp.parabox.data.local.entity.TransferMediaType.FILE,
                        chatId = chat?.chatId,
                        chatName = chat?.name,
                        connectionName = connName,
                        messageId = event.messageId,
                    )
                    sendEffect(
                        MessagePageEffect.ShowSnackBar(
                            if (res.isSuccess) context.getString(R.string.msg_uploading_to_gdrive, event.file.name)
                            else res.exceptionOrNull()?.message ?: context.getString(R.string.msg_sign_in_gdrive_first)
                        )
                    )
                }
                state
            }

            is MessagePageEvent.PauseTransfer -> {
                viewModelScope.launch(Dispatchers.IO) {
                    transferManager.pauseTransfer(event.taskId)
                }
                state
            }

            is MessagePageEvent.ResumeTransfer -> {
                viewModelScope.launch(Dispatchers.IO) {
                    transferManager.resumeTransfer(event.taskId)
                }
                state
            }

            is MessagePageEvent.OpenDownloadedFile -> {
                if (!FileUtil.openFileWithSystem(context, event.uri, event.mimeType)) {
                    sendEffect(MessagePageEffect.ShowSnackBar(context.getString(R.string.msg_cannot_open_file_check_local)))
                }
                state
            }

            is MessagePageEvent.AddMeme -> {
                val savedPath = withContext(Dispatchers.IO) {
                    val extension = fileUtil.getFileNameExtension(event.meme)
                        ?.takeIf { it.isNotBlank() && it.all(Char::isLetterOrDigit) }
                        ?: FileUtil.DEFAULT_IMAGE_EXTENSION
                    val uniqueName = "${FileUtil.EXTERNAL_FILES_DIR_MEME}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.$extension"
                    val path = fileUtil.createPathOnExternalFilesDir(
                        FileUtil.EXTERNAL_FILES_DIR_MEME,
                        uniqueName,
                    )
                    if (fileUtil.copyFileToPath(event.meme, path)) path else null
                }
                if (savedPath != null) {
                    event.onSuccess(savedPath)
                } else {
                    event.onFailure()
                }
                val updatedMemes = withContext(Dispatchers.IO) { refreshMemeList() }
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        editAreaState = state.chatDetail.editAreaState.copy(
                            memeList = updatedMemes
                        )
                    )
                )
            }

            is MessagePageEvent.AddImagesToMeme -> {
                if (event.images.isNotEmpty()) {
                    viewModelScope.launch(Dispatchers.IO) {
                        var addedCount = 0
                        for (image in event.images) {
                            if (fileUtil.saveImageToMemeDir(image) != null) {
                                addedCount += 1
                            }
                        }
                        if (addedCount > 0) {
                            sendEvent(MessagePageEvent.UpdateMemeList(refreshMemeList()))
                        }
                        withContext(Dispatchers.Main) {
                            if (addedCount > 0) {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.add_meme_text, addedCount),
                                    Toast.LENGTH_SHORT,
                                ).show()
                            } else {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.cannot_locate_img),
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        }
                    }
                }
                state
            }

            is MessagePageEvent.UpdateMemeList -> {
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        editAreaState = state.chatDetail.editAreaState.copy(
                            memeList = event.list
                        )
                    )
                )
            }

            is MessagePageEvent.RemoveMeme -> {
                val fileName = fileUtil.getFileName(event.meme)
                if (fileName != null && fileUtil.deleteFileOnExternalFilesDir(
                        FileUtil.EXTERNAL_FILES_DIR_MEME,
                        fileName
                    )
                ) {
                    event.onSuccess()
                } else {
                    event.onFailure()
                }
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        editAreaState = state.chatDetail.editAreaState.copy(
                            memeList = refreshMemeList()
                        )
                    )
                )
            }

            is MessagePageEvent.SaveImageToLocal -> {
                viewModelScope.launch(Dispatchers.IO) {
                    val saved = fileUtil.saveImageToGallery(event.image)
                    withContext(Dispatchers.Main) {
                        if (saved) {
                            Toast.makeText(
                                context,
                                context.getString(R.string.save_to_local_text, 1),
                                Toast.LENGTH_SHORT,
                            ).show()
                        } else {
                            event.onFailure()
                            Toast.makeText(
                                context,
                                context.getString(R.string.save_to_local_error),
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    }
                }
                state
            }

            is MessagePageEvent.CopyTextToClipboard -> {
                if (event.text.isNotBlank()) {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                    cm?.setPrimaryClip(android.content.ClipData.newPlainText("Parabox Message", event.text))
                    if (android.os.Build.VERSION.SDK_INT <= android.os.Build.VERSION_CODES.S_V2) {
                        Toast.makeText(context, context.getString(R.string.msg_copied_to_clipboard), Toast.LENGTH_SHORT).show()
                    }
                }
                state
            }

            is MessagePageEvent.CopyImageToClipboard -> {
                viewModelScope.launch(Dispatchers.IO) {
                    val copied = fileUtil.copyImageToClipboard(event.image)
                    withContext(Dispatchers.Main) {
                        if (copied) {
                            if (android.os.Build.VERSION.SDK_INT <= android.os.Build.VERSION_CODES.S_V2) {
                                Toast.makeText(context, context.getString(R.string.msg_image_copied_to_clipboard), Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            Toast.makeText(context, context.getString(R.string.msg_copy_image_failed), Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                state
            }

            is MessagePageEvent.SaveImagesToLocal -> {
                if (event.images.isNotEmpty()) {
                    viewModelScope.launch(Dispatchers.IO) {
                        var savedCount = 0
                        for (image in event.images) {
                            if (fileUtil.saveImageToGallery(image)) {
                                savedCount += 1
                            }
                        }
                        withContext(Dispatchers.Main) {
                            if (savedCount > 0) {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.save_to_local_text, savedCount),
                                    Toast.LENGTH_SHORT,
                                ).show()
                            } else {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.save_to_local_error),
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        }
                    }
                }
                state
            }

            is MessagePageEvent.ChooseImageUri -> {
                val newList = if (state.chatDetail.editAreaState.chosenImageList.contains(event.imageUri)) {
                    state.chatDetail.editAreaState.chosenImageList.toMutableList().apply {
                        remove(event.imageUri)
                    }
                } else {
                    state.chatDetail.editAreaState.chosenImageList.toMutableList().apply {
                        add(event.imageUri)
                    }
                }
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        editAreaState = state.chatDetail.editAreaState.copy(
                            chosenImageList = newList
                        ),
                    )
                )
            }

            is MessagePageEvent.OpenImageEditor -> {
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        imageEditorState = MessagePageState.ImageEditorOverlayState(
                            visible = true,
                            targetUri = event.uri,
                        ),
                    )
                )
            }

            is MessagePageEvent.CloseImageEditor -> {
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        imageEditorState = MessagePageState.ImageEditorOverlayState(
                            visible = false,
                            targetUri = null,
                        ),
                    )
                )
            }

            is MessagePageEvent.ReplaceChosenImageUri -> {
                val updatedList = state.chatDetail.editAreaState.chosenImageList.map { uri ->
                    if (uri == event.oldUri) event.newUri else uri
                }
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        editAreaState = state.chatDetail.editAreaState.copy(
                            chosenImageList = updatedList,
                        ),
                        imageEditorState = MessagePageState.ImageEditorOverlayState(
                            visible = false,
                            targetUri = null,
                        ),
                    )
                )
            }

            is MessagePageEvent.ChooseQuoteReply -> {
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        editAreaState = state.chatDetail.editAreaState.copy(
                            chosenQuoteReply = event.model
                        ),
                    )
                )
            }

            is MessagePageEvent.ShowVoicePermissionDeniedDialog -> {
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        editAreaState = state.chatDetail.editAreaState.copy(
                            showVoicePermissionDeniedDialog = event.open
                        )
                    )
                )
            }

            is MessagePageEvent.ShowLocationPermissionDeniedDialog -> {
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        editAreaState = state.chatDetail.editAreaState.copy(
                            showLocationPermissionDeniedDialog = event.open
                        )
                    )
                )
            }

            is MessagePageEvent.UpdateAvailableSubChats -> {
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        editAreaState = state.chatDetail.editAreaState.copy(
                            availableSubChats = event.subChats,
                            subChatExtensionNames = event.extensionNames,
                            selectedSubChat = event.defaultSelected,
                        )
                    )
                )
            }

            is MessagePageEvent.SelectSubChatRole -> {
                state.chatDetail.chat?.chatId?.let { compiledChatId ->
                    selectedSubChatByCompiledChat[compiledChatId] = event.subChat.chatId
                }
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        editAreaState = state.chatDetail.editAreaState.copy(
                            selectedSubChat = event.subChat,
                            showSubChatRoleDialog = false,
                        )
                    )
                )
            }

            is MessagePageEvent.ShowSubChatRoleDialog -> {
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        editAreaState = state.chatDetail.editAreaState.copy(
                            showSubChatRoleDialog = event.show,
                        )
                    )
                )
            }

            is MessagePageEvent.UpdateIconShrink -> {
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        editAreaState = state.chatDetail.editAreaState.copy(
                            iconShrink = event.shouldShrink
                        )
                    )
                )
            }

            is MessagePageEvent.SendMessage -> {
                val currentChat = state.chatDetail.chat
                if (currentChat != null && currentChat.subChatIds.isNotEmpty() && state.chatDetail.editAreaState.selectedSubChat == null) {
                    sendEffect(MessagePageEffect.ShowSnackBar(context.getString(R.string.msg_select_sender_role_first)))
                    return state.copy(
                        chatDetail = state.chatDetail.copy(
                            editAreaState = state.chatDetail.editAreaState.copy(
                                showSubChatRoleDialog = true
                            )
                        )
                    )
                }
                val targetChat = resolveSendTargetChat(state)
                val sendMessage = if (targetChat != null) buildParaboxSendMessage(targetChat) else null
                if (targetChat == null || sendMessage == null) {
                    sendEffect(MessagePageEffect.ShowSnackBar(context.getString(R.string.msg_content_empty_or_unavailable)))
                    return state
                }
                val isLocationMode = state.chatDetail.editAreaState.mode == EditAreaMode.LOCATION_PICKER
                state.chatDetail.editAreaState.input.edit {
                    delete(0, length)
                }
                currentChat?.chatId?.let { clearDraftForChat(it) }
                dispatchSendMessage(sendMessage = sendMessage, targetChat = targetChat, existingMessageId = null)
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        editAreaState = state.chatDetail.editAreaState.copy(
                            expanded = if (isLocationMode) false else state.chatDetail.editAreaState.expanded,
                            chosenImageList = emptyList(),
                            chosenAtId = null,
                            pendingAtMentions = emptyList(),
                            chosenQuoteReply = null,
                            audioRecorderState = AudioRecorderState.Ready,
                            recordedAudioFile = null,
                            recordedAudioDurationMs = 0L,
                            iconShrink = false,
                            mode = state.chatDetail.editAreaState.mode.takeUnless { it == EditAreaMode.LOCATION_PICKER }
                                ?: EditAreaMode.NORMAL
                        )
                    )
                )
            }

            is MessagePageEvent.SendAudioMessage -> {
                val currentChat = state.chatDetail.chat
                if (currentChat != null && currentChat.subChatIds.isNotEmpty() && state.chatDetail.editAreaState.selectedSubChat == null) {
                    sendEffect(MessagePageEffect.ShowSnackBar(context.getString(R.string.msg_select_sender_role_first)))
                    return state.copy(
                        chatDetail = state.chatDetail.copy(
                            editAreaState = state.chatDetail.editAreaState.copy(
                                showSubChatRoleDialog = true
                            )
                        )
                    )
                }
                val uri = fileUtil.getUriForFile(event.audioFile)
                if (uri == null || !event.audioFile.exists() || event.audioFile.length() <= 0L) {
                    sendEffect(MessagePageEffect.ShowSnackBar(context.getString(R.string.msg_send_failed_audio_unreadable)))
                    return state
                }
                val durationSec = ((event.durationMs + 500L) / 1000L).coerceAtLeast(1L)
                val waveform = com.ojhdtapp.parabox.core.util.audio.AudioRecorder.consumeFinalWaveform()
                if (waveform.isNotEmpty()) {
                    com.ojhdtapp.parabox.core.util.audio.AudioWaveformCache.put(uri.toString(), waveform)
                }
                val audioElement = ParaboxAudio(
                    length = durationSec,
                    fileName = event.audioFile.name,
                    fileSize = event.audioFile.length(),
                    resourceInfo = ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo(uri),
                )
                val targetChat = resolveSendTargetChat(state)
                val sendMessage = if (targetChat != null) buildSendMessageWithElements(listOf(audioElement), targetChat) else null
                if (targetChat == null || sendMessage == null) {
                    sendEffect(MessagePageEffect.ShowSnackBar(context.getString(R.string.msg_send_failed_invalid_chat)))
                    return state
                }
                dispatchSendMessage(sendMessage = sendMessage, targetChat = targetChat, existingMessageId = null)
                com.ojhdtapp.parabox.core.util.audio.AudioRecorder.resetState()
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        animateAudioPlayButtonUri = uri.toString(),
                        editAreaState = state.chatDetail.editAreaState.copy(
                            audioRecorderState = AudioRecorderState.Ready,
                            recordedAudioFile = null,
                            recordedAudioDurationMs = 0L,
                        )
                    )
                )
            }

            is MessagePageEvent.SendMemeMessage -> {
                val currentChat = state.chatDetail.chat
                if (currentChat != null && currentChat.subChatIds.isNotEmpty() && state.chatDetail.editAreaState.selectedSubChat == null) {
                    sendEffect(MessagePageEffect.ShowSnackBar(context.getString(R.string.msg_select_sender_role_first)))
                    return state.copy(
                        chatDetail = state.chatDetail.copy(
                            editAreaState = state.chatDetail.editAreaState.copy(
                                showSubChatRoleDialog = true
                            )
                        )
                    )
                }
                val shareableUri = if (event.imageUri.scheme == "file") {
                    event.imageUri.path?.let { path -> fileUtil.getUriForFile(java.io.File(path)) } ?: event.imageUri
                } else {
                    event.imageUri
                }
                val imageElement = ParaboxImage(
                    fileName = fileUtil.getFileName(event.imageUri),
                    resourceInfo = ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo(shareableUri),
                )
                val targetChat = resolveSendTargetChat(state)
                val sendMessage = if (targetChat != null) buildSendMessageWithElements(listOf(imageElement), targetChat) else null
                if (targetChat == null || sendMessage == null) {
                    sendEffect(MessagePageEffect.ShowSnackBar(context.getString(R.string.msg_send_failed_invalid_chat)))
                    return state
                }
                dispatchSendMessage(sendMessage = sendMessage, targetChat = targetChat, existingMessageId = null)
                state
            }

            is MessagePageEvent.SendFileMessage -> {
                val currentChat = state.chatDetail.chat
                if (currentChat != null && currentChat.subChatIds.isNotEmpty() && state.chatDetail.editAreaState.selectedSubChat == null) {
                    sendEffect(MessagePageEffect.ShowSnackBar(context.getString(R.string.msg_select_sender_role_first)))
                    return state.copy(
                        chatDetail = state.chatDetail.copy(
                            editAreaState = state.chatDetail.editAreaState.copy(
                                showSubChatRoleDialog = true
                            )
                        )
                    )
                }
                val ext = event.name.substringAfterLast('.', "")
                val mimeType = runCatching { context.contentResolver.getType(event.fileUri) }.getOrNull().orEmpty()
                val element: ParaboxMessageElement = when {
                    mimeType.startsWith("video/") -> ParaboxVideo(
                        fileName = event.name.ifBlank { "video.mp4" },
                        fileSize = event.size,
                        resourceInfo = ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo(event.fileUri),
                    )
                    mimeType.startsWith("audio/") -> ParaboxAudio(
                        fileName = event.name.ifBlank { "audio.m4a" },
                        fileSize = event.size,
                        resourceInfo = ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo(event.fileUri),
                    )
                    else -> ParaboxFile(
                        name = event.name.ifBlank { "file" },
                        extension = ext,
                        size = event.size,
                        lastModifiedTime = System.currentTimeMillis(),
                        resourceInfo = ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo(event.fileUri),
                    )
                }
                val targetChat = resolveSendTargetChat(state)
                val sendMessage = if (targetChat != null) buildSendMessageWithElements(listOf(element), targetChat) else null
                if (targetChat == null || sendMessage == null) {
                    sendEffect(MessagePageEffect.ShowSnackBar(context.getString(R.string.msg_send_failed_invalid_chat)))
                    return state
                }
                dispatchSendMessage(sendMessage = sendMessage, targetChat = targetChat, existingMessageId = null)
                state
            }

            is MessagePageEvent.RetrySendMessage -> {
                val currentChat = state.chatDetail.chat
                val targetChat = when {
                    currentChat == null -> null
                    currentChat.subChatIds.isEmpty() -> currentChat
                    else -> state.chatDetail.editAreaState.availableSubChats.firstOrNull {
                        it.chatId == event.message.chatId
                    } ?: state.chatDetail.editAreaState.selectedSubChat
                }
                if (currentChat != null && currentChat.subChatIds.isNotEmpty() && targetChat == null) {
                    sendEffect(MessagePageEffect.ShowSnackBar(context.getString(R.string.msg_select_sender_role_first)))
                    return state.copy(
                        chatDetail = state.chatDetail.copy(
                            editAreaState = state.chatDetail.editAreaState.copy(
                                showSubChatRoleDialog = true
                            )
                        )
                    )
                }
                val sendMessage = if (targetChat != null) {
                    buildSendMessageWithElements(
                        contents = event.message.contents,
                        targetChat = targetChat,
                        uuid = event.message.uid.ifBlank { UUID.randomUUID().toString() },
                    )
                } else null
                if (targetChat == null || sendMessage == null) {
                    sendEffect(MessagePageEffect.ShowSnackBar(context.getString(R.string.msg_resend_failed_invalid_chat)))
                    return state
                }
                dispatchSendMessage(
                    sendMessage = sendMessage,
                    targetChat = targetChat,
                    existingMessageId = event.message.messageId,
                )
                state
            }

            is MessagePageEvent.DeleteFailedMessage -> {
                viewModelScope.launch {
                    mainRepository.deleteMessage(event.messageId)
                }
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        sendingStates = state.chatDetail.sendingStates - event.messageId,
                    )
                )
            }

            is MessagePageEvent.UpdateRecordedAudio -> {
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        editAreaState = state.chatDetail.editAreaState.copy(
                            recordedAudioFile = event.file,
                            recordedAudioDurationMs = event.durationMs,
                        )
                    )
                )
            }

            is MessagePageEvent.UpdateMessageSendStatus -> {
                val nextMap = state.chatDetail.sendingStates.toMutableMap().apply {
                    if (event.status == null) {
                        remove(event.messageId)
                    } else {
                        put(event.messageId, event.status)
                    }
                }
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        sendingStates = nextMap,
                    )
                )
            }

            is MessagePageEvent.ShowSendErrorNotice -> {
                sendEffect(MessagePageEffect.ShowSnackBar(event.message))
                state
            }

            is MessagePageEvent.AddOrRemoveSelectedMessage -> {
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        selectedMessageList = state.chatDetail.selectedMessageList.toMutableList().apply {
                            if (contains(event.msg)) {
                                remove(event.msg)
                            } else {
                                add(event.msg)
                            }
                        }
                    )
                )
            }

            is MessagePageEvent.ClearSelectedMessage -> {
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        selectedMessageList = emptyList()
                    )
                )
            }

            is MessagePageEvent.UpdateLocation -> {
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        editAreaState = state.chatDetail.editAreaState.copy(
                            locationPickerState = state.chatDetail.editAreaState.locationPickerState.copy(
                                currentLocation = event.location,
                                firstLocationGotten = true
                            )
                        ),
                    )
                )
            }

            is MessagePageEvent.UpdateSelectedLocation -> {
                queryAddressOfSelectedLocation(event.location)
                return state.copy(
                    chatDetail = state.chatDetail.copy(
                        editAreaState = state.chatDetail.editAreaState.copy(
                            locationPickerState = state.chatDetail.editAreaState.locationPickerState.copy(
                                selectedLocation = event.location,
                                selectedLocationName = "",
                                selectedLocationAddress = "",
                                selectedLocationAddressLoadState = LoadState.LOADING,
                                showSearchDropdown = false,
                            )
                        ),
                    )
                )
            }

            is MessagePageEvent.UpdateSelectedLocationAddress -> {
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        editAreaState = state.chatDetail.editAreaState.copy(
                            locationPickerState = state.chatDetail.editAreaState.locationPickerState.copy(
                                selectedLocationAddress = event.address,
                                selectedLocationAddressLoadState = event.loadState
                            )
                        ),
                    )
                )
            }

            is MessagePageEvent.UpdateLocationSearchQuery -> {
                val query = event.query
                triggerLocationPlaceSearch(query, state.chatDetail.editAreaState.locationPickerState)
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        editAreaState = state.chatDetail.editAreaState.copy(
                            locationPickerState = state.chatDetail.editAreaState.locationPickerState.copy(
                                searchQuery = query,
                                isSearching = query.isNotBlank(),
                                showSearchDropdown = query.isNotBlank(),
                                searchCandidates = if (query.isBlank()) {
                                    emptyList()
                                } else {
                                    state.chatDetail.editAreaState.locationPickerState.searchCandidates
                                },
                            )
                        )
                    )
                )
            }

            is MessagePageEvent.UpdateLocationSearchCandidates -> {
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        editAreaState = state.chatDetail.editAreaState.copy(
                            locationPickerState = state.chatDetail.editAreaState.locationPickerState.copy(
                                searchCandidates = event.candidates,
                                isSearching = event.isSearching,
                                showSearchDropdown = event.showDropdown,
                            )
                        )
                    )
                )
            }

            is MessagePageEvent.SelectPlaceCandidate -> {
                resolveSelectedPlaceCandidate(event.candidate)
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        editAreaState = state.chatDetail.editAreaState.copy(
                            locationPickerState = state.chatDetail.editAreaState.locationPickerState.copy(
                                selectedLocationName = event.candidate.primaryText,
                                selectedLocationAddress = event.candidate.secondaryText,
                                selectedLocationAddressLoadState = LoadState.LOADING,
                                showSearchDropdown = false,
                                isSearching = false,
                            )
                        )
                    )
                )
            }

            is MessagePageEvent.ApplyResolvedPlace -> {
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        editAreaState = state.chatDetail.editAreaState.copy(
                            locationPickerState = state.chatDetail.editAreaState.locationPickerState.copy(
                                selectedLocation = event.location,
                                selectedLocationName = event.name,
                                selectedLocationAddress = event.address,
                                selectedLocationAddressLoadState = LoadState.SUCCESS,
                                showSearchDropdown = false,
                                cameraMoveNonce = state.chatDetail.editAreaState.locationPickerState.cameraMoveNonce + 1,
                            )
                        )
                    )
                )
            }

            is MessagePageEvent.ClearLocationSearch -> {
                locationSearchJob?.cancel()
                locationSearchSessionToken = null
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        editAreaState = state.chatDetail.editAreaState.copy(
                            locationPickerState = state.chatDetail.editAreaState.locationPickerState.copy(
                                searchQuery = "",
                                searchCandidates = emptyList(),
                                isSearching = false,
                                showSearchDropdown = false,
                            )
                        )
                    )
                )
            }

            is MessagePageEvent.OpenLocationPreviewer -> {
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        locationPreviewerState = MessagePageState.LocationPreviewerState(
                            visible = true,
                            location = event.location,
                            expandMenu = false,
                        )
                    )
                )
            }

            is MessagePageEvent.CloseLocationPreviewer -> {
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        locationPreviewerState = MessagePageState.LocationPreviewerState(
                            visible = false,
                            location = null,
                            expandMenu = false,
                        )
                    )
                )
            }

            is MessagePageEvent.ExpandLocationPreviewerMenu -> {
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        locationPreviewerState = state.chatDetail.locationPreviewerState.copy(
                            expandMenu = event.expand,
                        )
                    )
                )
            }

            is MessagePageEvent.LoadForwardMessage -> {
                if (event.forwardId.isBlank() || event.forwardId in state.chatDetail.loadingForwardIds) {
                    state
                } else {
                    viewModelScope.launch(Dispatchers.IO) {
                        val connection = findConnectionSuccess(event.extensionId)
                        if (connection == null) {
                            sendEvent(
                                MessagePageEvent.OnForwardMessageLoadFailed(
                                    forwardId = event.forwardId,
                                    errorMessage = context.getString(R.string.msg_forward_load_ext_disconnected),
                                )
                            )
                            return@launch
                        }
                        val loaded = runCatching {
                            connection.queryForwardBundle(event.forwardId)
                        }.getOrNull()
                        if (loaded == null) {
                            sendEvent(
                                MessagePageEvent.OnForwardMessageLoadFailed(
                                    forwardId = event.forwardId,
                                    errorMessage = context.getString(R.string.msg_forward_load_empty),
                                )
                            )
                        } else {
                            if (event.messageId > 0L) {
                                runCatching {
                                    messageRepository.updateLoadedForward(
                                        messageId = event.messageId,
                                        targetForwardId = event.forwardId,
                                        loadedForward = loaded,
                                    )
                                }
                            }
                            sendEvent(
                                MessagePageEvent.OnForwardMessageLoaded(
                                    forwardId = event.forwardId,
                                    loaded = loaded,
                                )
                            )
                        }
                    }
                    state.copy(
                        chatDetail = state.chatDetail.copy(
                            loadingForwardIds = state.chatDetail.loadingForwardIds + event.forwardId,
                            forwardErrors = state.chatDetail.forwardErrors - event.forwardId,
                        )
                    )
                }
            }

            is MessagePageEvent.OnForwardMessageLoaded -> {
                val updatedStack = if (state.chatDetail.forwardViewerState.stack.isNotEmpty()) {
                    com.ojhdtapp.parabox.domain.util.ForwardTreeUpdater.replaceInStack(
                        stack = state.chatDetail.forwardViewerState.stack,
                        targetForwardId = event.forwardId,
                        loadedForward = event.loaded,
                    )
                } else {
                    state.chatDetail.forwardViewerState.stack
                }
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        loadingForwardIds = state.chatDetail.loadingForwardIds - event.forwardId,
                        forwardErrors = state.chatDetail.forwardErrors - event.forwardId,
                        forwardViewerState = state.chatDetail.forwardViewerState.copy(stack = updatedStack),
                    )
                )
            }

            is MessagePageEvent.OnForwardMessageLoadFailed -> {
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        loadingForwardIds = state.chatDetail.loadingForwardIds - event.forwardId,
                        forwardErrors = state.chatDetail.forwardErrors + (event.forwardId to event.errorMessage),
                    )
                )
            }

            is MessagePageEvent.OpenForwardViewer -> {
                val current = state.chatDetail.forwardViewerState
                val nextStack = if (current.visible && current.stack.isNotEmpty()) {
                    current.stack + event.forward
                } else {
                    listOf(event.forward)
                }
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        forwardViewerState = MessagePageState.ForwardViewerState(
                            visible = true,
                            rootMessageId = if (current.visible && current.rootMessageId > 0L) current.rootMessageId else event.messageId,
                            extensionId = if (current.visible && current.extensionId > 0L) current.extensionId else event.extensionId,
                            stack = nextStack,
                        )
                    )
                )
            }

            is MessagePageEvent.PopForwardViewer -> {
                val current = state.chatDetail.forwardViewerState
                if (current.stack.size > 1) {
                    state.copy(
                        chatDetail = state.chatDetail.copy(
                            forwardViewerState = current.copy(stack = current.stack.dropLast(1))
                        )
                    )
                } else {
                    state.copy(
                        chatDetail = state.chatDetail.copy(
                            forwardViewerState = MessagePageState.ForwardViewerState()
                        )
                    )
                }
            }

            is MessagePageEvent.CloseForwardViewer -> {
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        forwardViewerState = MessagePageState.ForwardViewerState()
                    )
                )
            }

            is MessagePageEvent.StartForwardMessages -> {
                if (event.messages.isEmpty()) {
                    state
                } else {
                    val sorted = event.messages.sortedWith(compareBy<Message> { it.timestamp }.thenBy { it.messageId })
                    val showMode = event.askModeIfMultiple && sorted.size > 1
                    viewModelScope.launch(Dispatchers.IO) {
                        val result = runCatching {
                            getChat.repository.getAllChatsSnapshot()
                                .filter { it.extensionId != null }
                        }
                        result.onSuccess { chats ->
                            sendEvent(
                                MessagePageEvent.UpdateForwardChatPickerData(
                                    chats = chats,
                                    loadState = LoadState.SUCCESS,
                                )
                            )
                        }.onFailure { e ->
                            Log.e("parabox", "Failed to load chats for forward picker", e)
                            sendEvent(
                                MessagePageEvent.UpdateForwardChatPickerData(
                                    chats = emptyList(),
                                    loadState = LoadState.ERROR,
                                )
                            )
                        }
                    }
                    state.copy(
                        chatDetail = state.chatDetail.copy(
                            forwardState = MessagePageState.ForwardState(
                                pendingMessages = sorted,
                                showModeDialog = showMode,
                                mode = MessagePageState.ForwardMode.INDIVIDUAL,
                                showChatPickerDialog = !showMode,
                                chatPickerQuery = "",
                                chatPickerLoadState = LoadState.LOADING,
                                allChats = emptyList(),
                            )
                        )
                    )
                }
            }

            is MessagePageEvent.SelectForwardMode -> {
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        forwardState = state.chatDetail.forwardState.copy(
                            mode = event.mode,
                            showModeDialog = false,
                            showChatPickerDialog = true,
                        )
                    )
                )
            }

            is MessagePageEvent.UpdateForwardChatPickerQuery -> {
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        forwardState = state.chatDetail.forwardState.copy(
                            chatPickerQuery = event.query,
                        )
                    )
                )
            }

            is MessagePageEvent.UpdateForwardChatPickerData -> {
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        forwardState = state.chatDetail.forwardState.copy(
                            allChats = event.chats,
                            chatPickerLoadState = event.loadState,
                        )
                    )
                )
            }

            is MessagePageEvent.DismissForwardFlow -> {
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        forwardState = MessagePageState.ForwardState()
                    )
                )
            }

            is MessagePageEvent.ConfirmForwardToChat -> {
                val pending = state.chatDetail.forwardState.pendingMessages
                val mode = state.chatDetail.forwardState.mode
                val sourceChat = state.chatDetail.chat
                if (pending.isNotEmpty()) {
                    viewModelScope.launch {
                        executeForwardToChat(
                            pendingMessages = pending,
                            mode = mode,
                            sourceChat = sourceChat,
                            targetChat = event.targetChat,
                        )
                    }
                }
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        forwardState = MessagePageState.ForwardState(),
                        selectedMessageList = emptyList(),
                    )
                )
            }

            is MessagePageEvent.QueryLatestMessageSenderOfChatWithCache -> {
                coroutineScope {
                    withContext(Dispatchers.IO) {
                        val res =
                            try {
                                withTimeout(500) {
                                    suspendCoroutine<Resource<Contact>> { cot ->
                                        getContact.byId(event.senderId).onEach {
                                            if (it is Resource.Success || it is Resource.Error) {
                                                cot.resume(it)
                                            }
                                        }.launchIn(this@coroutineScope)
                                    }
                                }
                            } catch (e: Exception) {
                                Resource.Error("time out")
                            }
                        state.copy(
                            chatLatestMessageSenderCache = state.chatLatestMessageSenderCache.toMutableMap().apply {
                                put(event.senderId, res)
                            }
                        )
                    }
                }
            }

            is MessagePageEvent.QueryAtTargetWithCache -> {
                coroutineScope {
                    withContext(Dispatchers.IO) {
                        val res =
                            try {
                                withTimeout(500) {
                                    suspendCoroutine<Resource<Contact>> { cot ->
                                        getContact.byPlatformInfo(event.pkg, event.uid).onEach {
                                            if (it is Resource.Success || it is Resource.Error) {
                                                cot.resume(it)
                                            }
                                        }.launchIn(this@coroutineScope)
                                    }
                                }
                            } catch (e: Exception) {
                                Resource.Error("time out")
                            }
                        Log.d("parabox", "query at res=$res,name = ${res.data?.name}")
                        state.copy(
                            chatDetail = state.chatDetail.copy(
                                atCache = state.chatDetail.atCache.toMutableMap().apply {
                                    put("${event.pkg}${event.uid}", res)
                                }
                            )
                        )
                    }
                }
            }

            is MessagePageEvent.ToggleChatSearch -> {
                val currentChat = state.chatDetail.chat
                if (!event.active) {
                    chatSearchJob?.cancel()
                    chatSearchJob = null
                    state.copy(
                        chatDetail = state.chatDetail.copy(
                            chatSearchState = MessagePageState.ChatSearchState(isActive = false),
                        )
                    )
                } else {
                    if (currentChat != null) {
                        loadAvailableSearchExtensions(currentChat)
                    }
                    state.copy(
                        chatDetail = state.chatDetail.copy(
                            chatSearchState = state.chatDetail.chatSearchState.copy(isActive = true),
                        )
                    )
                }
            }

            is MessagePageEvent.UpdateChatSearchQuery -> {
                val nextSearch = state.chatDetail.chatSearchState.copy(query = event.query)
                val nextState = state.copy(
                    chatDetail = state.chatDetail.copy(chatSearchState = nextSearch)
                )
                triggerChatSearch(state.chatDetail.chat, nextSearch, debounceMs = 250L)
                nextState
            }

            is MessagePageEvent.SubmitChatSearch -> {
                triggerChatSearch(state.chatDetail.chat, state.chatDetail.chatSearchState, debounceMs = 0L)
                state
            }

            is MessagePageEvent.UpdateChatSearchSenderFilter -> {
                val nextSearch = state.chatDetail.chatSearchState.copy(senderFilter = event.filter)
                val nextState = state.copy(
                    chatDetail = state.chatDetail.copy(chatSearchState = nextSearch)
                )
                triggerChatSearch(state.chatDetail.chat, nextSearch, debounceMs = 0L)
                nextState
            }

            is MessagePageEvent.UpdateChatSearchDateFilter -> {
                val nextSearch = state.chatDetail.chatSearchState.copy(dateFilter = event.filter)
                val nextState = state.copy(
                    chatDetail = state.chatDetail.copy(chatSearchState = nextSearch)
                )
                triggerChatSearch(state.chatDetail.chat, nextSearch, debounceMs = 0L)
                nextState
            }

            is MessagePageEvent.UpdateChatSearchContentTypeFilter -> {
                val nextSearch = state.chatDetail.chatSearchState.copy(contentTypeFilter = event.filter)
                val nextState = state.copy(
                    chatDetail = state.chatDetail.copy(chatSearchState = nextSearch)
                )
                triggerChatSearch(state.chatDetail.chat, nextSearch, debounceMs = 0L)
                nextState
            }

            is MessagePageEvent.UpdateChatSearchExtensionFilter -> {
                val nextSearch = state.chatDetail.chatSearchState.copy(extensionFilter = event.filter)
                val nextState = state.copy(
                    chatDetail = state.chatDetail.copy(chatSearchState = nextSearch)
                )
                triggerChatSearch(state.chatDetail.chat, nextSearch, debounceMs = 0L)
                nextState
            }

            is MessagePageEvent.UpdateChatSearchAvailableExtensions -> {
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        chatSearchState = state.chatDetail.chatSearchState.copy(
                            availableExtensions = event.extensions,
                        )
                    )
                )
            }

            is MessagePageEvent.UpdateChatSearchLocalResult -> {
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        chatSearchState = state.chatDetail.chatSearchState.copy(
                            localResults = event.results,
                            localLoadState = event.loadState,
                        )
                    )
                )
            }

            is MessagePageEvent.UpdateChatSearchRemoteResult -> {
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        chatSearchState = state.chatDetail.chatSearchState.copy(
                            remoteResults = event.results,
                            remoteLoadState = event.loadState,
                            remoteErrorMessage = event.errorMessage,
                        )
                    )
                )
            }

            is MessagePageEvent.JumpToMessage -> {
                val currentChat = state.chatDetail.chat
                chatSearchJob?.cancel()
                chatSearchJob = null
                if (currentChat != null) {
                    val chatIds = buildList {
                        add(currentChat.chatId)
                        addAll(currentChat.subChatIds)
                    }.distinct()
                    viewModelScope.launch(Dispatchers.IO) {
                        val estimatedIndex = getMessage.countNewerThan(
                            chatIdList = chatIds,
                            timestamp = event.timestamp,
                            messageId = event.messageId,
                        )
                        sendEffect(
                            MessagePageEffect.ScrollToMessage(
                                messageId = event.messageId,
                                uid = event.uid,
                                estimatedIndex = estimatedIndex,
                            )
                        )
                    }
                }
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        chatSearchState = MessagePageState.ChatSearchState(isActive = false),
                    )
                )
            }

            is MessagePageEvent.ToggleFavoriteMessage -> {
                val msg = event.message
                val alreadyFavorited = msg.messageId in state.chatDetail.favoritedMessageIds
                val currentChat = state.chatDetail.chat
                viewModelScope.launch(Dispatchers.IO) {
                    if (alreadyFavorited) {
                        favoriteRepository.removeFavoriteByMessageId(msg.messageId)
                        withContext(Dispatchers.Main) {
                            Toast.makeText(
                                context,
                                context.getString(R.string.favorite_removed_toast),
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    } else {
                        favoriteRepository.addFavorite(msg, currentChat)
                        withContext(Dispatchers.Main) {
                            Toast.makeText(
                                context,
                                context.getString(R.string.favorite_saved_toast),
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    }
                }
                state
            }

            is MessagePageEvent.BatchFavoriteMessages -> {
                val messages = event.messages
                val currentChat = state.chatDetail.chat
                if (messages.isNotEmpty()) {
                    viewModelScope.launch(Dispatchers.IO) {
                        val saved = favoriteRepository.addFavorites(messages, currentChat)
                        withContext(Dispatchers.Main) {
                            Toast.makeText(
                                context,
                                context.getString(R.string.favorite_batch_saved_toast, saved.size),
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    }
                }
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        selectedMessageList = emptyList(),
                    )
                )
            }

            is MessagePageEvent.UpdateFavoritedMessageIds -> {
                state.copy(
                    chatDetail = state.chatDetail.copy(
                        favoritedMessageIds = event.messageIds,
                    )
                )
            }
        }
    }

    private fun observeFavoritesForChat(chat: Chat) {
        chatFavoritesJob?.cancel()
        chatFavoritesJob = viewModelScope.launch(Dispatchers.IO) {
            favoriteRepository.observeFavoritedMessageIdsByChat(chat.chatId).collect { ids ->
                sendEvent(MessagePageEvent.UpdateFavoritedMessageIds(ids))
            }
        }
    }

    private fun loadAvailableSearchExtensions(chat: Chat) {
        viewModelScope.launch(Dispatchers.IO) {
            val allChatIds = buildList {
                add(chat.chatId)
                addAll(chat.subChatIds)
            }.distinct()
            val chats = runCatching { getChat.byIds(allChatIds) }.getOrDefault(listOf(chat))
            val extIds = buildSet {
                chat.extensionId?.let { add(it) }
                chats.forEach { c -> c.extensionId?.let { add(it) } }
            }
            val connById = extensionManager.connectionFlow.value.associateBy { it.connectionId }
            val resolved = extIds.map { extId ->
                val conn = connById[extId]
                val label = conn?.alias?.ifBlank { conn.name } ?: context.getString(R.string.msg_extension_fallback_label, extId)
                extId to label
            }
            sendEvent(MessagePageEvent.UpdateChatSearchAvailableExtensions(resolved))
        }
    }

    private fun triggerChatSearch(
        chat: Chat?,
        searchState: MessagePageState.ChatSearchState,
        debounceMs: Long,
    ) {
        chatSearchJob?.cancel()
        if (chat == null || !searchState.hasActiveCriteria) {
            sendEvent(MessagePageEvent.UpdateChatSearchLocalResult(emptyList(), LoadState.SUCCESS))
            sendEvent(MessagePageEvent.UpdateChatSearchRemoteResult(emptyList(), LoadState.SUCCESS, null))
            return
        }
        val chatIds = buildList {
            add(chat.chatId)
            addAll(chat.subChatIds)
        }.distinct()

        chatSearchJob = viewModelScope.launch(Dispatchers.IO) {
            if (debounceMs > 0L) delay(debounceMs)

            sendEvent(MessagePageEvent.UpdateChatSearchLocalResult(emptyList(), LoadState.LOADING))
            sendEvent(MessagePageEvent.UpdateChatSearchRemoteResult(emptyList(), LoadState.SUCCESS, null))

            // 1. Local database search first
            val localResults = runCatching {
                getMessage.searchInChats(
                    chatIdList = chatIds,
                    query = searchState.query,
                    senderFilter = searchState.senderFilter,
                    dateFilter = searchState.dateFilter,
                    contentTypeFilter = searchState.contentTypeFilter,
                    extensionFilter = searchState.extensionFilter,
                )
            }.getOrElse { err ->
                Log.w("parabox", "local chat search failed: ${err.message}")
                emptyList()
            }
            sendEvent(MessagePageEvent.UpdateChatSearchLocalResult(localResults, LoadState.SUCCESS))

            // 2. Remote extension search + persist to DB
            val allChats = runCatching { getChat.byIds(chatIds) }.getOrDefault(listOf(chat))
                .ifEmpty { listOf(chat) }
            val targetChats = allChats.filter { target ->
                val extId = target.extensionId ?: return@filter false
                when (val extFilter = searchState.extensionFilter) {
                    is MessageFilter.ExtensionFilter.All -> true
                    is MessageFilter.ExtensionFilter.Custom -> extFilter.extensionId == extId
                }
            }
            val targetsWithConn = targetChats.mapNotNull { target ->
                val conn = findConnectionSuccess(target.extensionId) ?: return@mapNotNull null
                target to conn
            }.distinctBy { (target, conn) -> conn.connectionId to target.uid }

            if (targetsWithConn.isEmpty()) {
                return@launch
            }

            sendEvent(MessagePageEvent.UpdateChatSearchRemoteResult(emptyList(), LoadState.LOADING, null))

            val (minTs, maxTs) = searchState.dateFilter.timeRangeMillis()
            val senderUid = (searchState.senderFilter as? MessageFilter.SenderFilter.Custom)?.senderUid
            val contentTypeOrdinal = searchState.contentTypeFilter.elementTypeOrdinal ?: -1
            val trimmedQuery = searchState.query.trim()

            val localIdSet = localResults.mapTo(HashSet()) { it.message.messageId }
            val localKeySet = localResults.mapTo(HashSet()) {
                Triple(it.message.pkg, it.message.extensionId, it.message.uid)
            }

            val remoteResolved = coroutineScope {
                targetsWithConn.map { (targetChat, conn) ->
                    async {
                        runCatching {
                            val fetched = conn.searchMessages(
                                chatUid = targetChat.uid,
                                query = trimmedQuery,
                                senderUid = senderUid,
                                minTimestamp = minTs ?: 0L,
                                maxTimestamp = maxTs ?: 0L,
                                contentType = contentTypeOrdinal,
                                limit = 50,
                            )
                            if (fetched.isEmpty()) return@async emptyList<ChatPageUiModel.MessageWithSender>()
                            mainRepository.syncChatMessages(
                                messages = fetched,
                                ext = conn,
                                suppressNotification = true,
                                incrementUnread = false,
                            )
                            val info = conn.toExtensionInfo()
                            val uids = fetched.mapNotNull { it.uuid.takeIf(String::isNotBlank) }.distinct()
                            if (uids.isEmpty()) return@async emptyList<ChatPageUiModel.MessageWithSender>()
                            getMessage.byUidsWithSender(info.pkg, info.connectionId, uids)
                        }.onFailure { err ->
                            Log.w("parabox", "remote search failed for ext=${conn.connectionId}: ${err.message}")
                        }.getOrDefault(emptyList())
                    }
                }.awaitAll().flatten()
            }

            val supplemental = remoteResolved
                .filter { item ->
                    val msg = item.message
                    val key = Triple(msg.pkg, msg.extensionId, msg.uid)
                    if (msg.messageId in localIdSet || (msg.uid.isNotBlank() && key in localKeySet)) {
                        return@filter false
                    }
                    val matchesQuery = trimmedQuery.isEmpty() ||
                        msg.contentString.contains(trimmedQuery, ignoreCase = true)
                    val matchesSender = searchState.senderFilter.check(msg)
                    val matchesDate = searchState.dateFilter.check(msg)
                    val matchesType = searchState.contentTypeFilter.check(msg)
                    val matchesExt = searchState.extensionFilter.check(msg)
                    matchesQuery && matchesSender && matchesDate && matchesType && matchesExt
                }
                .distinctBy { it.message.messageId }
                .sortedByDescending { it.message.timestamp }

            sendEvent(
                MessagePageEvent.UpdateChatSearchRemoteResult(
                    results = supplemental,
                    loadState = LoadState.SUCCESS,
                    errorMessage = null,
                )
            )
        }
    }

    private var locationCollectionJob: Job? = null
    private var locationSearchJob: Job? = null
    private var placeResolveJob: Job? = null
    private var locationSearchSessionToken: AutocompleteSessionToken? = null

    private fun beginLocationCollection() {
        locationCollectionJob?.cancel()
        locationCollectionJob = viewModelScope.launch(Dispatchers.IO) {
            locationUtil.requestLocationUpdates().collectLatest {
                if (it is Resource.Success) {
                    sendEvent(MessagePageEvent.UpdateLocation(it.data!!))
                }
            }
        }
    }

    private fun cancelLocationCollection() {
        locationCollectionJob?.cancel()
        locationSearchJob?.cancel()
        placeResolveJob?.cancel()
        locationSearchSessionToken = null
    }

    private fun triggerLocationPlaceSearch(
        query: String,
        pickerState: MessagePageState.LocationPickerState,
    ) {
        locationSearchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            locationSearchSessionToken = null
            return
        }
        val token = locationSearchSessionToken ?: placesSearchService.newSessionToken().also {
            locationSearchSessionToken = it
        }
        val biasCenter = when {
            pickerState.selectedLocation.latitude != 0.0 || pickerState.selectedLocation.longitude != 0.0 ->
                pickerState.selectedLocation
            pickerState.firstLocationGotten -> pickerState.currentLocation
            else -> null
        }
        locationSearchJob = viewModelScope.launch(Dispatchers.IO) {
            kotlinx.coroutines.delay(350L)
            val candidates = runCatching {
                placesSearchService.searchPlaces(
                    query = trimmed,
                    biasCenter = biasCenter,
                    sessionToken = token,
                )
            }.getOrDefault(emptyList())
            sendEvent(
                MessagePageEvent.UpdateLocationSearchCandidates(
                    candidates = candidates,
                    isSearching = false,
                    showDropdown = true,
                )
            )
        }
    }

    private fun resolveSelectedPlaceCandidate(candidate: PlaceCandidate) {
        placeResolveJob?.cancel()
        val token = locationSearchSessionToken ?: placesSearchService.newSessionToken()
        locationSearchSessionToken = null
        placeResolveJob = viewModelScope.launch(Dispatchers.IO) {
            val detail = runCatching {
                placesSearchService.resolveCandidate(candidate, token)
            }.getOrNull()
            if (detail != null) {
                sendEvent(
                    MessagePageEvent.ApplyResolvedPlace(
                        location = detail.latLng,
                        name = detail.name,
                        address = detail.address,
                    )
                )
            } else {
                sendEvent(MessagePageEvent.UpdateSelectedLocationAddress("", LoadState.ERROR))
            }
        }
    }

    private fun queryAddressOfSelectedLocation(location: LatLng) {
        viewModelScope.launch(Dispatchers.IO) {
            locationUtil.getAddressFromLatLng(location)
                .collectLatest {
                    if (it is Resource.Success) {
                        sendEvent(MessagePageEvent.UpdateSelectedLocationAddress(it.data ?: "", LoadState.SUCCESS))
                    } else {
                        sendEvent(MessagePageEvent.UpdateSelectedLocationAddress("", LoadState.ERROR))
                    }
                }
        }
    }

    private fun refreshMemeList(): List<Uri> {
        val dir = context.getExternalFilesDir(FileUtil.EXTERNAL_FILES_DIR_MEME) ?: return emptyList()
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        val supportedExts = setOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif", "avif")
        return dir.listFiles()
            ?.filter { it.isFile && it.extension.lowercase() in supportedExts }
            ?.sortedByDescending { it.lastModified() }
            ?.map { it.toUri() }
            .orEmpty()
    }

    private val selectedSubChatByCompiledChat = mutableMapOf<Long, Long>()
    private var subChatsLoadJob: Job? = null

    private fun loadSubChatsForCompiledChat(chat: Chat) {
        subChatsLoadJob?.cancel()
        if (chat.subChatIds.isEmpty()) {
            sendEvent(MessagePageEvent.UpdateAvailableSubChats(emptyList(), emptyMap(), null))
            return
        }
        subChatsLoadJob = viewModelScope.launch(Dispatchers.IO) {
            val loaded = runCatching { getChat.byIds(chat.subChatIds) }.getOrDefault(emptyList())
            val byId = loaded.associateBy { it.chatId }
            val ordered = chat.subChatIds.mapNotNull { byId[it] }
            val connById = extensionManager.connectionFlow.value.associateBy { it.connectionId }
            val extensionNames = ordered.associate { sub ->
                val extId = sub.extensionId
                val label = extId?.let { id ->
                    connById[id]?.let { conn -> conn.alias.ifBlank { conn.name } } ?: context.getString(R.string.msg_extension_fallback_label, id)
                } ?: ""
                sub.chatId to label
            }
            val savedId = selectedSubChatByCompiledChat[chat.chatId]
            val defaultSelected = savedId?.let { id -> ordered.firstOrNull { it.chatId == id } }
            sendEvent(
                MessagePageEvent.UpdateAvailableSubChats(
                    subChats = ordered,
                    extensionNames = extensionNames,
                    defaultSelected = defaultSelected,
                )
            )
        }
    }

    private fun resolveSendTargetChat(state: MessagePageState): Chat? {
        val currentChat = state.chatDetail.chat ?: return null
        if (currentChat.subChatIds.isEmpty()) return currentChat
        return state.chatDetail.editAreaState.selectedSubChat
    }

    private var realTimeChatCollectionJob: Job? = null
    private fun beginRealTimeChatCollection(chatId: Long) {
        realTimeChatCollectionJob?.cancel()
        realTimeChatCollectionJob = viewModelScope.launch(Dispatchers.IO) {
            getChat.byId(chatId).collectLatest {
                if (it is Resource.Success) {
                    sendEvent(MessagePageEvent.UpdateInfoAreaRealTimeChat(it.data, LoadState.SUCCESS))
                } else if (it is Resource.Error) {
                    sendEvent(
                        MessagePageEvent.UpdateInfoAreaRealTimeChat(
                            uiState.value.chatDetail.infoAreaState.realTimeChat,
                            LoadState.ERROR
                        )
                    )
                }
            }
        }
    }

    private fun cancelRealTimeChatCollection() {
        realTimeChatCollectionJob?.cancel()
    }

    fun buildParaboxSendMessage(targetChat: Chat): SendMessage? {
        val editState = uiState.value.chatDetail.editAreaState
        val contents = when (editState.mode) {
            EditAreaMode.LOCATION_PICKER -> {
                val pickerState = editState.locationPickerState
                val loc = pickerState.selectedLocation
                if (loc.latitude == 0.0 && loc.longitude == 0.0 && !pickerState.firstLocationGotten) {
                    return null
                }
                val placeName = pickerState.selectedLocationName.trim()
                val placeAddress = pickerState.selectedLocationAddress.trim()
                val resolvedName = placeName.ifBlank { placeAddress.ifBlank { null } }
                val resolvedDescription = if (placeName.isNotBlank() && placeAddress.isNotBlank() && placeAddress != placeName) {
                    placeAddress
                } else {
                    null
                }
                listOf(
                    ParaboxLocation(
                        latitude = loc.latitude,
                        longitude = loc.longitude,
                        name = resolvedName,
                        description = resolvedDescription,
                    )
                )
            }
            EditAreaMode.AUDIO_RECORDER -> {
                val audioFile = editState.recordedAudioFile ?: return null
                val uri = fileUtil.getUriForFile(audioFile) ?: return null
                if (!audioFile.exists() || audioFile.length() <= 0L) return null
                val waveform = com.ojhdtapp.parabox.core.util.audio.AudioRecorder.consumeFinalWaveform()
                if (waveform.isNotEmpty()) {
                    com.ojhdtapp.parabox.core.util.audio.AudioWaveformCache.put(uri.toString(), waveform)
                }
                com.ojhdtapp.parabox.core.util.audio.AudioRecorder.resetState()
                val durationSec = ((editState.recordedAudioDurationMs + 500L) / 1000L).coerceAtLeast(1L)
                listOf(
                    ParaboxAudio(
                        length = durationSec,
                        fileName = audioFile.name,
                        fileSize = audioFile.length(),
                        resourceInfo = ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo(uri),
                    )
                )
            }
            EditAreaMode.NORMAL -> buildList<ParaboxMessageElement> {
                editState.chosenQuoteReply?.let { quote ->
                    add(
                        ParaboxQuoteReply(
                            sender = ParaboxContact(
                                basicInfo = ParaboxBasicInfo(
                                    name = quote.sender.name,
                                    avatar = quote.sender.avatar,
                                ),
                                uid = quote.sender.uid,
                            ),
                            timestamp = quote.message.timestamp,
                            id = quote.message.uid,
                            messages = quote.message.contents,
                        )
                    )
                }
                if (editState.input.text.isNotEmpty()) {
                    addAll(
                        com.ojhdtapp.parabox.ui.message.chat.MentionTextParser.parse(
                            text = editState.input.text.toString(),
                            pendingMentions = editState.pendingAtMentions,
                        )
                    )
                }
                editState.chosenImageList.forEach { uri ->
                    val mimeType = runCatching { context.contentResolver.getType(uri) }.getOrNull().orEmpty()
                    val fileName = fileUtil.getFileName(uri)
                    if (mimeType.startsWith("video/")) {
                        add(
                            ParaboxVideo(
                                fileName = fileName ?: "video.mp4",
                                resourceInfo = ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo(uri),
                            )
                        )
                    } else {
                        add(
                            ParaboxImage(
                                fileName = fileName,
                                resourceInfo = ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo(uri),
                            )
                        )
                    }
                }
            }
        }
        return buildSendMessageWithElements(contents, targetChat)
    }

    private fun buildSendMessageWithElements(
        contents: List<ParaboxMessageElement>,
        targetChat: Chat,
        uuid: String = UUID.randomUUID().toString(),
    ): SendMessage? {
        if (contents.isEmpty()) return null
        return SendMessage(
            contents = contents,
            chat = ParaboxChat(
                basicInfo = ParaboxBasicInfo(
                    name = targetChat.name,
                    avatar = targetChat.avatar
                ),
                type = targetChat.type,
                uid = targetChat.uid
            ),
            timestamp = System.currentTimeMillis(),
            uuid = uuid,
        )
    }

    private fun buildSendMessageForTarget(
        contents: List<ParaboxMessageElement>,
        targetChat: Chat,
    ): SendMessage = SendMessage(
        contents = contents,
        chat = ParaboxChat(
            basicInfo = ParaboxBasicInfo(
                name = targetChat.name,
                avatar = targetChat.avatar,
            ),
            type = targetChat.type,
            uid = targetChat.uid,
        ),
        timestamp = System.currentTimeMillis(),
        uuid = UUID.randomUUID().toString(),
    )

    private suspend fun executeForwardToChat(
        pendingMessages: List<Message>,
        mode: MessagePageState.ForwardMode,
        sourceChat: Chat?,
        targetChat: Chat,
    ) {
        val jumpCallback: () -> Unit = {
            sendEvent(MessagePageEvent.LoadMessage(targetChat))
        }
        val targetExtensionId = targetChat.extensionId
        if (targetExtensionId == null) {
            sendEffect(
                MessagePageEffect.ShowSnackBar(
                    message = context.getString(R.string.msg_forward_failed_no_ext),
                    label = context.getString(R.string.msg_go_to_chat),
                    callback = jumpCallback,
                )
            )
            return
        }

        val targetConnection = extensionManager.connectionFlow.value
            .firstOrNull { it.connectionId == targetExtensionId } as? Connection.ConnectionSuccess
        if (targetConnection == null) {
            sendEffect(
                MessagePageEffect.ShowSnackBar(
                    message = context.getString(R.string.msg_forward_failed_ext_disconnected),
                    label = context.getString(R.string.msg_go_to_chat),
                    callback = jumpCallback,
                )
            )
            return
        }

        val sorted = pendingMessages.sortedWith(compareBy<Message> { it.timestamp }.thenBy { it.messageId })

        if (mode == MessagePageState.ForwardMode.MERGED) {
            val sourceExtensionId = sourceChat?.extensionId ?: sorted.firstOrNull()?.extensionId
            val isCrossExtension = sorted.any { it.extensionId != targetExtensionId }
            val mergedForward = runCatching {
                messageForwardHelper.buildMergedForwardForMessages(
                    messages = sorted,
                    sourceChatName = sourceChat?.name.orEmpty(),
                    sourceConnectionId = sourceExtensionId,
                    isCrossExtension = isCrossExtension,
                )
            }.getOrNull()

            if (mergedForward == null) {
                sendEffect(
                    MessagePageEffect.ShowSnackBar(
                        message = context.getString(R.string.msg_merge_forward_failed_build),
                        label = context.getString(R.string.msg_go_to_chat),
                        callback = jumpCallback,
                    )
                )
                return
            }

            val sendMsg = buildSendMessageForTarget(listOf(mergedForward), targetChat)
            val result = sendForwardMessageAndAwaitResult(sendMsg, targetChat)
            if (result.code == ParaboxResult.SUCCESS) {
                sendEffect(
                    MessagePageEffect.ShowSnackBar(
                        message = context.getString(R.string.msg_merge_forwarded_to, targetChat.name),
                        label = context.getString(R.string.msg_go_to_chat),
                        callback = jumpCallback,
                    )
                )
            } else {
                val reason = result.message.ifBlank { context.getString(R.string.msg_unknown_error_code, result.code) }
                sendEffect(
                    MessagePageEffect.ShowSnackBar(
                        message = context.getString(R.string.msg_merge_forward_failed_reason, reason),
                        label = context.getString(R.string.msg_go_to_chat),
                        callback = jumpCallback,
                    )
                )
            }
            return
        }

        // Individual forwarding: try native ID forwarding first if all messages are from the same extension & chat.
        val distinctChatIds = sorted.map { it.chatId }.distinct()
        val allSameExtension = sorted.all { it.extensionId == targetExtensionId && it.uid.isNotBlank() }
        if (allSameExtension && distinctChatIds.size == 1) {
            val singleSourceChatId = distinctChatIds.first()
            val sourceChatUid = if (sourceChat != null && sourceChat.chatId == singleSourceChatId) {
                sourceChat.uid
            } else {
                withContext(Dispatchers.IO) {
                    getChat.byIds(listOf(singleSourceChatId)).firstOrNull()?.uid
                }
            }
            if (!sourceChatUid.isNullOrBlank()) {
                val nativeResult = runCatching {
                    targetConnection.forwardMessages(
                        targetChat = ParaboxChat(
                            basicInfo = ParaboxBasicInfo(
                                name = targetChat.name,
                                avatar = targetChat.avatar,
                            ),
                            type = targetChat.type,
                            uid = targetChat.uid,
                        ),
                        sourceChatUid = sourceChatUid,
                        messageUids = sorted.map { it.uid },
                        asMergedForward = false,
                    )
                }.getOrElse { e ->
                    Log.w("parabox", "Native forwardMessages threw, falling back to re-upload", e)
                    ParaboxResult(ParaboxResult.ERROR_UNKNOWN, e.message ?: "native forward failed")
                }
                if (nativeResult.code == ParaboxResult.SUCCESS) {
                    sendEffect(
                        MessagePageEffect.ShowSnackBar(
                            message = context.getString(R.string.msg_forwarded_to, targetChat.name),
                            label = context.getString(R.string.msg_go_to_chat),
                            callback = jumpCallback,
                        )
                    )
                    return
                }
                Log.d("parabox", "Native forwardMessages returned code=${nativeResult.code}, falling back to re-upload")
            }
        }

        // Fallback (same-extension native forward unsupported/failed) or cross-extension: download/stage & re-send.
        var successCount = 0
        var lastError = ""
        for (msg in sorted) {
            val isCrossExtension = msg.extensionId != targetExtensionId
            val preparedElements = runCatching {
                messageForwardHelper.prepareElementsForForward(
                    elements = msg.contents,
                    sourceConnectionId = msg.extensionId,
                    isCrossExtension = isCrossExtension,
                )
            }.getOrElse { e ->
                Log.e("parabox", "prepareElementsForForward failed for msg=${msg.messageId}", e)
                emptyList()
            }
            if (preparedElements.isEmpty()) {
                lastError = context.getString(R.string.msg_forward_resource_failed)
                continue
            }
            val sendMsg = buildSendMessageForTarget(preparedElements, targetChat)
            val result = sendForwardMessageAndAwaitResult(sendMsg, targetChat)
            if (result.code == ParaboxResult.SUCCESS) {
                successCount++
            } else {
                lastError = result.message.ifBlank { context.getString(R.string.msg_unknown_error_code, result.code) }
            }
        }

        val snackMessage = when {
            successCount == sorted.size -> context.getString(R.string.msg_forwarded_to, targetChat.name)
            successCount > 0 -> context.getString(R.string.msg_forward_partial_failed, successCount, sorted.size)
            else -> context.getString(R.string.msg_forward_failed_reason, lastError.ifBlank { context.getString(R.string.unknown_error) })
        }
        sendEffect(
            MessagePageEffect.ShowSnackBar(
                message = snackMessage,
                label = context.getString(R.string.msg_go_to_chat),
                callback = jumpCallback,
            )
        )
    }

    private suspend fun sendForwardMessageAndAwaitResult(
        sendMessage: SendMessage,
        targetChat: Chat,
    ): ParaboxResult {
        val extensionId = targetChat.extensionId
            ?: return ParaboxResult(ParaboxResult.ERROR_UNKNOWN, context.getString(R.string.msg_target_chat_no_ext))

        val enrichedContents = withContext(Dispatchers.IO) {
            sendMessage.contents.map { element ->
                when (element) {
                    is ParaboxVideo -> {
                        val localUri = (element.resourceInfo as? ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo)?.uri
                        if (localUri != null) {
                            val (effectiveUri, stagedSize) = if (
                                localUri.scheme == "content" &&
                                !localUri.authority.orEmpty().endsWith(".provider")
                            ) {
                                val staged = fileUtil.stageUriForPersistentUpload(
                                    localUri,
                                    element.fileName ?: "video.mp4",
                                )
                                val stagedUri = staged?.let { fileUtil.getUriForFile(it) }
                                if (staged != null && stagedUri != null) {
                                    stagedUri to staged.length()
                                } else {
                                    localUri to 0L
                                }
                            } else {
                                localUri to 0L
                            }
                            val needsProbe = element.length <= 0L || element.width <= 0 || element.height <= 0
                            val probed = if (needsProbe) {
                                com.ojhdtapp.parabox.core.util.video.VideoMetadataUtil.probeLocalVideo(context, effectiveUri)
                            } else {
                                null
                            }
                            element.copy(
                                length = element.length.takeIf { it > 0L } ?: probed?.durationMs ?: 0L,
                                fileName = element.fileName ?: probed?.fileName ?: "video.mp4",
                                fileSize = element.fileSize.takeIf { it > 0L }
                                    ?: stagedSize.takeIf { it > 0L }
                                    ?: probed?.fileSize
                                    ?: 0L,
                                width = element.width.takeIf { it > 0 } ?: probed?.width ?: 0,
                                height = element.height.takeIf { it > 0 } ?: probed?.height ?: 0,
                                mimeType = element.mimeType ?: probed?.mimeType ?: "video/mp4",
                                resourceInfo = ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo(effectiveUri),
                            )
                        } else {
                            element
                        }
                    }
                    is ParaboxFile -> {
                        val localUri = (element.resourceInfo as? ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo)?.uri
                        if (localUri != null && localUri.scheme == "content" && !localUri.authority.orEmpty().endsWith(".provider")) {
                            val staged = fileUtil.stageUriForPersistentUpload(localUri, element.name)
                            val stagedUri = staged?.let { fileUtil.getUriForFile(it) }
                            if (staged != null && stagedUri != null) {
                                element.copy(
                                    size = element.size.takeIf { it > 0L } ?: staged.length(),
                                    resourceInfo = ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo(stagedUri),
                                )
                            } else {
                                element
                            }
                        } else {
                            element
                        }
                    }
                    else -> element
                }
            }
        }
        val effectiveSendMessage = if (enrichedContents != sendMessage.contents) {
            sendMessage.copy(contents = enrichedContents)
        } else {
            sendMessage
        }

        val localMessageId = mainRepository.insertOutgoingMessage(
            msg = effectiveSendMessage,
            pkg = targetChat.pkg,
            extensionId = extensionId,
            chatId = targetChat.chatId,
        )
        if (localMessageId <= 0L) {
            return ParaboxResult(ParaboxResult.ERROR_UNKNOWN, context.getString(R.string.msg_local_message_write_error))
        }

        sendEvent(
            MessagePageEvent.UpdateMessageSendStatus(
                messageId = localMessageId,
                status = MessagePageState.MessageSendStatus.Sending,
            )
        )

        val connection = extensionManager.connectionFlow.value
            .firstOrNull { it.connectionId == targetChat.extensionId }

        val result: ParaboxResult = when (connection) {
            is Connection.ConnectionSuccess -> {
                try {
                    connection.sendMessage(effectiveSendMessage)
                } catch (e: Exception) {
                    Log.e("parabox", "forward sendMessage threw exception", e)
                    ParaboxResult(ParaboxResult.ERROR_UNKNOWN, e.message ?: context.getString(R.string.msg_send_exception))
                }
            }
            is Connection.ConnectionFail -> {
                val detail = connection.reason.ifBlank { context.getString(R.string.notification_extension_disconnect_unknown_reason) }
                ParaboxResult(ParaboxResult.ERROR_DISCONNECTED, context.getString(R.string.msg_ext_connection_error_detail, detail))
            }
            is Connection.ConnectionPending -> {
                ParaboxResult(ParaboxResult.ERROR_DISCONNECTED, context.getString(R.string.msg_ext_connecting_retry))
            }
            null -> {
                ParaboxResult(ParaboxResult.ERROR_DISCONNECTED, context.getString(R.string.msg_ext_connection_not_found))
            }
        }

        if (result.code == ParaboxResult.SUCCESS) {
            mainRepository.markMessageSendSuccess(localMessageId, result.messageUuid)
            sendEvent(
                MessagePageEvent.UpdateMessageSendStatus(
                    messageId = localMessageId,
                    status = MessagePageState.MessageSendStatus.Sent,
                )
            )
        } else {
            val reason = result.message.ifBlank { context.getString(R.string.msg_unknown_error_code, result.code) }
            sendEvent(
                MessagePageEvent.UpdateMessageSendStatus(
                    messageId = localMessageId,
                    status = MessagePageState.MessageSendStatus.Failed(reason),
                )
            )
        }
        return result
    }

    private fun dispatchSendMessage(
        sendMessage: SendMessage,
        targetChat: Chat,
        existingMessageId: Long?,
    ) {
        val extensionId = targetChat.extensionId ?: run {
            sendEffect(MessagePageEffect.ShowSnackBar(context.getString(R.string.msg_send_failed_no_ext)))
            return
        }
        viewModelScope.launch {
            val enrichedContents = withContext(Dispatchers.IO) {
                sendMessage.contents.map { element ->
                    when {
                        element is ParaboxVideo -> {
                            val localUri = (element.resourceInfo as? ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo)?.uri
                            if (localUri != null) {
                                val (effectiveUri, stagedSize) = if (
                                    localUri.scheme == "content" &&
                                    !localUri.authority.orEmpty().endsWith(".provider")
                                ) {
                                    val staged = fileUtil.stageUriForPersistentUpload(
                                        localUri,
                                        element.fileName ?: "video.mp4",
                                    )
                                    val stagedUri = staged?.let { fileUtil.getUriForFile(it) }
                                    if (staged != null && stagedUri != null) {
                                        stagedUri to staged.length()
                                    } else {
                                        localUri to 0L
                                    }
                                } else {
                                    localUri to 0L
                                }
                                val needsProbe = element.length <= 0L || element.width <= 0 || element.height <= 0
                                val probed = if (needsProbe) {
                                    com.ojhdtapp.parabox.core.util.video.VideoMetadataUtil.probeLocalVideo(context, effectiveUri)
                                } else {
                                    null
                                }
                                element.copy(
                                    length = element.length.takeIf { it > 0L } ?: probed?.durationMs ?: 0L,
                                    fileName = element.fileName ?: probed?.fileName ?: "video.mp4",
                                    fileSize = element.fileSize.takeIf { it > 0L }
                                        ?: stagedSize.takeIf { it > 0L }
                                        ?: probed?.fileSize
                                        ?: 0L,
                                    width = element.width.takeIf { it > 0 } ?: probed?.width ?: 0,
                                    height = element.height.takeIf { it > 0 } ?: probed?.height ?: 0,
                                    mimeType = element.mimeType ?: probed?.mimeType ?: "video/mp4",
                                    resourceInfo = ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo(effectiveUri),
                                )
                            } else {
                                element
                            }
                        }
                        element is ParaboxFile -> {
                            val localUri = (element.resourceInfo as? ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo)?.uri
                            if (localUri != null && localUri.scheme == "content" && !localUri.authority.orEmpty().endsWith(".provider")) {
                                val staged = fileUtil.stageUriForPersistentUpload(localUri, element.name)
                                val stagedUri = staged?.let { fileUtil.getUriForFile(it) }
                                if (staged != null && stagedUri != null) {
                                    element.copy(
                                        size = element.size.takeIf { it > 0L } ?: staged.length(),
                                        resourceInfo = ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo(stagedUri),
                                    )
                                } else {
                                    element
                                }
                            } else {
                                element
                            }
                        }
                        else -> element
                    }
                }
            }
            val effectiveSendMessage = if (enrichedContents != sendMessage.contents) {
                sendMessage.copy(contents = enrichedContents)
            } else {
                sendMessage
            }

            val localMessageId = if (existingMessageId != null) {
                mainRepository.resetMessageForRetry(existingMessageId, effectiveSendMessage.timestamp)
                existingMessageId
            } else {
                mainRepository.insertOutgoingMessage(
                    msg = effectiveSendMessage,
                    pkg = targetChat.pkg,
                    extensionId = extensionId,
                    chatId = targetChat.chatId,
                )
            }

            if (localMessageId <= 0L) {
                sendEffect(MessagePageEffect.ShowSnackBar(context.getString(R.string.msg_send_failed_local_write)))
                return@launch
            }

            sendEvent(
                MessagePageEvent.UpdateMessageSendStatus(
                    messageId = localMessageId,
                    status = MessagePageState.MessageSendStatus.Sending,
                )
            )

            val connection = extensionManager.connectionFlow.value
                .firstOrNull { it.connectionId == targetChat.extensionId }

            val result: ParaboxResult = when (connection) {
                is Connection.ConnectionSuccess -> {
                    try {
                        connection.sendMessage(effectiveSendMessage)
                    } catch (e: Exception) {
                        Log.e("parabox", "sendMessage threw exception", e)
                        ParaboxResult(ParaboxResult.ERROR_UNKNOWN, e.message ?: context.getString(R.string.msg_send_exception))
                    }
                }
                is Connection.ConnectionFail -> {
                    val detail = connection.reason.ifBlank { context.getString(R.string.notification_extension_disconnect_unknown_reason) }
                    ParaboxResult(ParaboxResult.ERROR_DISCONNECTED, context.getString(R.string.msg_ext_connection_error_detail, detail))
                }
                is Connection.ConnectionPending -> {
                    ParaboxResult(ParaboxResult.ERROR_DISCONNECTED, context.getString(R.string.msg_ext_connecting_retry))
                }
                null -> {
                    ParaboxResult(ParaboxResult.ERROR_DISCONNECTED, context.getString(R.string.msg_ext_connection_not_found))
                }
            }

            if (result.code == ParaboxResult.SUCCESS) {
                mainRepository.markMessageSendSuccess(localMessageId, result.messageUuid)
                sendEvent(
                    MessagePageEvent.UpdateMessageSendStatus(
                        messageId = localMessageId,
                        status = MessagePageState.MessageSendStatus.Sent,
                    )
                )
            } else {
                val reason = result.message.ifBlank { context.getString(R.string.msg_unknown_error_code, result.code) }
                sendEvent(
                    MessagePageEvent.UpdateMessageSendStatus(
                        messageId = localMessageId,
                        status = MessagePageState.MessageSendStatus.Failed(reason),
                    )
                )
                val retryMessage = Message(
                    contents = sendMessage.contents,
                    contentTypes = 0,
                    contentString = sendMessage.contents.joinToString(" ") { it.contentToString() },
                    senderId = 0L,
                    chatId = targetChat.chatId,
                    timestamp = sendMessage.timestamp,
                    sentByMe = true,
                    verified = false,
                    pkg = targetChat.pkg,
                    uid = sendMessage.uuid,
                    extensionId = extensionId,
                    messageId = localMessageId,
                )
                sendEffect(
                    MessagePageEffect.ShowSnackBar(
                        message = context.getString(R.string.msg_send_failed_reason, reason),
                        label = context.getString(R.string.msg_retry),
                        callback = {
                            sendEvent(MessagePageEvent.RetrySendMessage(retryMessage))
                        },
                    )
                )
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeTranslationsForChat(chat: Chat) {
        chatTranslationsJob?.cancel()
        val chatIds = buildList {
            add(chat.chatId)
            addAll(chat.subChatIds)
        }.distinct()
        chatTranslationsJob = viewModelScope.launch {
            context.dataStore.data
                .map { prefs ->
                    val override = prefs[DataStoreKeys.SETTINGS_TRANSLATION_TARGET_LANG] ?: ""
                    val raw = override.trim().ifBlank { java.util.Locale.getDefault().language }
                    com.ojhdtapp.parabox.domain.service.translation.MessageTextPreprocessor.normalizeLanguageTag(raw) ?: "en"
                }
                .distinctUntilChanged()
                .flatMapLatest { targetLang ->
                    translationOrchestrator.observeChatTranslations(chatIds, targetLang)
                }
                .collect { map ->
                    sendEvent(MessagePageEvent.UpdateTranslationsMap(map))
                }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val messagePagingDataFlow: Flow<PagingData<ChatPageUiModel>> =
        uiState.distinctUntilChanged { old, new -> old.chatDetail.chat == new.chatDetail.chat || new.chatDetail.chat == null }
            .flatMapLatest {
                it.chatDetail.chat?.let {
                    getMessage(buildList {
                        add(it.chatId)
                        addAll(it.subChatIds)
                    }.distinct(), emptyList())
                } ?: emptyFlow()
            }.cachedIn(viewModelScope)

    @OptIn(ExperimentalCoroutinesApi::class)
    val contactPagingDataFlow: Flow<PagingData<ContactWithExtensionInfo>> =
        uiState.distinctUntilChanged { old, new -> old.chatDetail.chat == new.chatDetail.chat || new.chatDetail.chat == null }
            .flatMapLatest {
                it.chatDetail.chat?.let {
                    getContact.inChatPagingSource(buildList {
                        add(it.chatId)
                        addAll(it.subChatIds)
                    }.distinct())
                } ?: emptyFlow()
            }.cachedIn(viewModelScope)

    @OptIn(ExperimentalCoroutinesApi::class)
    val chatMemberListData: StateFlow<ContactListData> =
        uiState
            .map { state ->
                state.chatDetail.chat?.let { chat ->
                    buildList {
                        add(chat.chatId)
                        addAll(chat.subChatIds)
                    }.distinct()
                }
            }
            .distinctUntilChanged()
            .flatMapLatest { chatIds ->
                if (chatIds.isNullOrEmpty()) {
                    flowOf(ContactListData())
                } else {
                    getContact.observeInChatWithExtensionInfo(chatIds)
                        .map { members ->
                            ContactListBuilder.build(
                                allContacts = members,
                                friendOnly = false,
                                selectedConnectionId = null,
                            )
                        }
                        .flowOn(Dispatchers.Default)
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = ContactListData(),
            )

    @OptIn(ExperimentalCoroutinesApi::class)
    val chatPagingDataFlow: Flow<PagingData<ChatWithLatestMessage>> =
        uiState.distinctUntilChangedBy { it.selectedChatFilterLists }
            .flatMapLatest { getChat(it.selectedChatFilterLists) }.cachedIn(viewModelScope)
    val pinnedChatPagingDataFlow: Flow<PagingData<Chat>> =
        getChat.pinned().cachedIn(viewModelScope)

    private fun persistChatAvatar(chatId: Long, sourceUri: Uri): Uri? {
        return runCatching {
            val dir = java.io.File(context.filesDir, "chat_avatars").apply { mkdirs() }
            val destFile = java.io.File(dir, "chat_avatar_${chatId}_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            if (destFile.length() <= 0L) {
                destFile.delete()
                return null
            }
            destFile.toUri()
        }.onFailure {
            Log.e("parabox", "Failed to persist chat avatar for chatId=$chatId", it)
        }.getOrNull()
    }
}
