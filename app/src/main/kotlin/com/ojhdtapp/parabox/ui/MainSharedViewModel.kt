package com.ojhdtapp.parabox.ui

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.ojhdtapp.parabox.core.util.DataStoreKeys
import com.ojhdtapp.parabox.core.util.FirebaseUtil
import com.ojhdtapp.parabox.core.util.LoadState
import com.ojhdtapp.parabox.core.util.Resource
import com.ojhdtapp.parabox.core.util.dataStore
import com.ojhdtapp.parabox.domain.model.Chat
import com.ojhdtapp.parabox.domain.model.Connection
import com.ojhdtapp.parabox.domain.model.Contact
import com.ojhdtapp.parabox.domain.model.ExternalConnection
import com.ojhdtapp.parabox.domain.model.filter.ChatFilter
import com.ojhdtapp.parabox.domain.model.filter.MessageFilter
import com.ojhdtapp.parabox.domain.service.extension.ExtensionManager
import com.ojhdtapp.parabox.domain.use_case.GetChat
import com.ojhdtapp.parabox.domain.use_case.GetContact
import com.ojhdtapp.parabox.domain.use_case.Query
import com.ojhdtapp.parabox.ui.base.BaseViewModel
import com.ojhdtapp.parabox.ui.base.UiEffect
import com.ojhdtapp.parabox.ui.theme.Theme
import com.ojhdtapp.paraboxdevelopmentkit.model.ParaboxBasicInfo
import com.ojhdtapp.paraboxdevelopmentkit.v2.ParaboxConnectionStatus
import com.ojhdtapp.paraboxdevelopmentkit.v2.ParaboxSession
import androidx.core.net.toUri
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap

import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import javax.inject.Inject

@HiltViewModel
class MainSharedViewModel @Inject constructor(
    @ApplicationContext val context: Context,
    val query: Query,
    val extensionManager: ExtensionManager,
    val gson: Gson,
    val getChat: GetChat,
    val getContact: GetContact
) : BaseViewModel<MainSharedState, MainSharedEvent, UiEffect>() {

    override fun initialState(): MainSharedState {
        return MainSharedState()
    }

    override suspend fun handleEvent(
        event: MainSharedEvent,
        state: MainSharedState
    ): MainSharedState? {
        when (event) {
            is MainSharedEvent.UpdateDataStore -> {
                return state.copy(
                    datastore = event.value
                )
            }

            is MainSharedEvent.QueryInput -> {
                realSearchJob?.cancel()
                realSearchJob = null
                if (event.input.isNotBlank()) {
                    realSearchJob = viewModelScope.launch(Dispatchers.IO) {
                        delay(1000)
                        realSearch(event.input, true)
                    }
                }
                if (event.input.isEmpty()) {
                    viewModelScope.launch(Dispatchers.IO) {
                        delay(200)
                        getRecentSearch()
                    }
                }

                return state.copy(
                    search = state.search.copy(
                        query = event.input,
                        showRecent = true,
                        message = state.search.message.copy(
                            loadState = LoadState.LOADING,
                            result = emptyList(),
                            filterResult = emptyList(),
                        ),
                        chat = state.search.chat.copy(
                            loadState = LoadState.LOADING,
                            result = emptyList(),
                            filterResult = emptyList(),
                        ),
                        contact = MainSharedState.Search.ContactSearch()
                    )
                )
            }

            is MainSharedEvent.SearchConfirm -> {
                realSearchJob?.cancel()
                realSearchJob = null
                realSearchJob = viewModelScope.launch(Dispatchers.IO) {
                    query.submitRecentQuery(event.input)
                    realSearch(event.input, false)
                }
                return state.copy(
                    search = MainSharedState.Search(
                        query = event.input,
                        isActive = true,
                        showRecent = false
                    )
                )
            }

            is MainSharedEvent.TriggerSearchBar -> {
                Log.d("parabox", "trigger search bar to:${event.isActive}")
                if (event.isActive) {
                    viewModelScope.launch(Dispatchers.IO) {
                        delay(200)
                        sendEvent(MainSharedEvent.GetRecentQuery)
                        getRecentQuery()
                        getRecentSearch()
                    }
                    return state.copy(
                        search = MainSharedState.Search(
                            isActive = true
                        )
                    )
                } else {
                    return state.copy(
                        search = state.search.copy(
                            query = "",
                            isActive = false
                        )
                    )
                }
            }

            is MainSharedEvent.GetRecentQuery -> {
                Log.d("parabox", "recent query loading")
                return state.copy(
                    search = state.search.copy(
                        recentQueryState = LoadState.LOADING
                    )
                )
            }

            is MainSharedEvent.GetRecentQueryDone -> {
                Log.d("parabox", "recent query success")
                return state.copy(
                    search = state.search.copy(
                        recentQueryState = if (event.isSuccess) LoadState.SUCCESS else LoadState.ERROR,
                        recentQuery = if (event.isSuccess) event.res else emptyList()
                    )
                )
            }

            is MainSharedEvent.DeleteRecentQuery -> {
                coroutineScope {
                    launch(Dispatchers.IO) {
                        query.deleteRecentQuery(event.id)
                    }
                }
                return state.copy(
                    search = state.search.copy(
                        recentQuery = state.search.recentQuery.toMutableList().apply {
                            removeAll { it.id == event.id }
                        }
                    )
                )
            }

            is MainSharedEvent.MessageSearchDone -> {
                return state.copy(
                    search = state.search.copy(
                        message = MainSharedState.Search.MessageSearch(
                            loadState = if (event.isSuccess) LoadState.SUCCESS else LoadState.ERROR,
                            result = event.res,
                            filterResult = event.res
                        )
                    )
                )
            }

            is MainSharedEvent.ContactSearchDone -> {
                return state.copy(
                    search = state.search.copy(
                        contact = MainSharedState.Search.ContactSearch(
                            loadState = if (event.isSuccess) LoadState.SUCCESS else LoadState.ERROR,
                            result = event.res
                        )
                    )
                )
            }

            is MainSharedEvent.ChatSearchDone -> {
                return state.copy(
                    search = state.search.copy(
                        chat = MainSharedState.Search.ChatSearch(
                            loadState = if (event.isSuccess) LoadState.SUCCESS else LoadState.ERROR,
                            result = event.res,
                            filterResult = event.res
                        )
                    )
                )
            }

            is MainSharedEvent.OpenDrawer -> {
                return state.copy(
                    openDrawer = MainSharedState.OpenDrawer(
                        open = event.open,
                        snap = event.snap
                    )
                )
            }

            is MainSharedEvent.OpenBottomSheet -> {
                return state.copy(
                    openBottomSheet = MainSharedState.OpenBottomSheet(
                        open = event.open,
                        snap = event.snap
                    )
                )
            }

            is MainSharedEvent.SearchAvatarClicked -> {
                val nextOpen = !state.openMainDialog
                if (nextOpen) {
                    refreshConnectionSelfProfiles(force = false)
                }
                return state.copy(
                    openMainDialog = nextOpen
                )
            }

            is MainSharedEvent.DismissAccountPanel -> {
                return state.copy(
                    openMainDialog = false
                )
            }

            is MainSharedEvent.RefreshAccountPanel -> {
                refreshConnectionSelfProfiles(force = true)
                return state
            }

            is MainSharedEvent.UpdateAccountPanelConnections -> {
                return state.copy(
                    accountPanel = state.accountPanel.copy(
                        connections = event.connections
                    )
                )
            }

            is MainSharedEvent.SelectAvatarUri -> {
                editDataStore(DataStoreKeys.USER_AVATAR, event.uriString)
                return state
            }

            is MainSharedEvent.ApplyConnectionProfile -> {
                viewModelScope.launch(Dispatchers.IO) {
                    context.dataStore.edit { prefs ->
                        val trimmedName = event.name?.trim().orEmpty()
                        if (trimmedName.isNotEmpty()) {
                            prefs[DataStoreKeys.USER_NAME] = trimmedName
                        }
                        if (event.avatarUri != null) {
                            prefs[DataStoreKeys.USER_AVATAR] = event.avatarUri
                        }
                    }
                }
                return state
            }

            is MainSharedEvent.PickCustomAvatar -> {
                viewModelScope.launch(Dispatchers.IO) {
                    val savedUri = persistCustomAvatar(event.sourceUri)
                    if (savedUri != null) {
                        context.dataStore.edit { prefs ->
                            prefs[DataStoreKeys.USER_AVATAR] = savedUri.toString()
                        }
                    }
                }
                return state
            }

            is MainSharedEvent.UpdateLocalName -> {
                val trimmed = event.name.trim()
                if (trimmed.isNotEmpty()) {
                    editDataStore(DataStoreKeys.USER_NAME, trimmed)
                }
                return state
            }

            is MainSharedEvent.UpdateSearchDoneChatFilter -> {
                val newEnabledFilterList = if (state.search.chat.enabledFilterList.contains(event.filter)) {
                    state.search.chat.enabledFilterList.toMutableList().apply {
                        remove(event.filter)
                    }
                } else {
                    state.search.chat.enabledFilterList.toMutableList().apply {
                        add(event.filter)
                    }
                }
                return state.copy(
                    search = state.search.copy(
                        chat = state.search.chat.copy(
                            enabledFilterList = newEnabledFilterList,
                            filterResult = state.search.chat.result.filter { chat ->
                                newEnabledFilterList.all { it.check(chat) }
                            }
                        )
                    )
                )
            }

            is MainSharedEvent.UpdateSearchDoneMessageFilter -> {
                val newFilterList = state.search.message.filterList.toMutableList().apply {
                    when (event.filter) {
                        is MessageFilter.SenderFilter -> {
                            set(0, event.filter)
                        }

                        is MessageFilter.ChatFilter -> {
                            set(1, event.filter)
                        }

                        is MessageFilter.DateFilter -> {
                            set(2, event.filter)
                        }

                        else -> {

                        }
                    }
                }
                return state.copy(
                    search = state.search.copy(
                        message = state.search.message.copy(
                            filterList = newFilterList,
                            filterResult = state.search.message.result.filter { queryMessage ->
                                newFilterList.all { it.check(queryMessage.message) }
                            }
                        )
                    )
                )
            }

            is MainSharedEvent.PickChat -> {
                onPickChatDone = event.onDone
                viewModelScope.launch(Dispatchers.IO) {
                    chatPickerQuery("")
                }
                return state.copy(
                    chatPicker = MainSharedState.ChatPicker(
                        showDialog = true,
                        loadState = LoadState.LOADING,
                        query = "",
                        result = emptyList(),
                    )
                )
            }

            is MainSharedEvent.PickChatQueryInput -> {
                chatPickerQueryJob?.cancel()
                chatPickerQueryJob = null
                chatPickerQueryJob = viewModelScope.launch(Dispatchers.IO) {
                    delay(1000)
                    chatPickerQuery(event.input)
                }
                return state.copy(
                    chatPicker = state.chatPicker.copy(
                        query = event.input,
                        loadState = LoadState.LOADING,
                    )
                )
            }

            is MainSharedEvent.GetPickChatDone -> {
                return state.copy(
                    chatPicker = state.chatPicker.copy(
                        loadState = if (event.isSuccess) LoadState.SUCCESS else LoadState.ERROR,
                        result = event.res
                    )
                )
            }

            is MainSharedEvent.PickChatDone -> {
                viewModelScope.launch(Dispatchers.IO) {
                    onPickChatDone?.invoke(event.res)
                }
                return state.copy(
                    chatPicker = MainSharedState.ChatPicker()
                )
            }

            is MainSharedEvent.PickContact -> {
                viewModelScope.launch(Dispatchers.IO) {
                    contactPickerQuery("")
                }
                onPickContactDone = event.onDone
                return state.copy(
                    contactPicker = MainSharedState.ContactPicker(
                        showDialog = true,
                        loadState = LoadState.LOADING,
                        query = "",
                        result = emptyList(),
                    )
                )
            }

            is MainSharedEvent.PickContactQueryInput -> {
                contactPickerJob?.cancel()
                contactPickerJob = null
                if (event.input.isNotBlank()) {
                    contactPickerJob = viewModelScope.launch(Dispatchers.IO) {
                        delay(1000)
                        contactPickerQuery(event.input)
                    }
                }
                return state.copy(
                    contactPicker = state.contactPicker.copy(
                        query = event.input,
                        loadState = LoadState.LOADING,
                    )
                )
            }

            is MainSharedEvent.GetPickContactDone -> {
                return state.copy(
                    contactPicker = state.contactPicker.copy(
                        loadState = if (event.isSuccess) LoadState.SUCCESS else LoadState.ERROR,
                        result = event.res
                    )
                )
            }

            is MainSharedEvent.PickContactDone -> {
                viewModelScope.launch(Dispatchers.IO) {
                    onPickContactDone?.invoke(event.res)
                }
                return state.copy(
                    contactPicker = MainSharedState.ContactPicker()
                )
            }

            is MainSharedEvent.PickDateRange -> {
                onPickDateRangeDone = event.onDone
                return state.copy(
                    openDateRangePicker = true
                )
            }

            is MainSharedEvent.PickDateRangeDone -> {
                viewModelScope.launch(Dispatchers.IO) {
                    onPickDateRangeDone?.invoke(event.res)
                }
                return state.copy(
                    openDateRangePicker = false
                )
            }

            is MainSharedEvent.PageListScrollBy -> {
                viewModelScope.launch {
                    sendEffect(MainSharedEffect.PageListScrollBy)
                }
                return state
            }

            is MainSharedEvent.UpdateEnabledChatFilterList -> {
                val jsonString = gson.toJson(event.list.map { it.key })
                editDataStore(
                    DataStoreKeys.CHAT_FILTERS,
                    jsonString
                )
                return state
            }

            is MainSharedEvent.OnChatFilterAdded -> {
                val newFilterList = state.datastore.enabledChatFilterList.toMutableList().apply {
                    add(event.filter)
                }
                val jsonString = gson.toJson(newFilterList.map { it.key })
                editDataStore(
                    DataStoreKeys.CHAT_FILTERS,
                    jsonString
                )
                return state
            }

            is MainSharedEvent.OnChatFilterRemoved -> {
                val newFilterList = state.datastore.enabledChatFilterList.toMutableList().apply {
                    remove(event.filter)
                }
                val jsonString = gson.toJson(newFilterList.map { it.key })
                editDataStore(
                    DataStoreKeys.CHAT_FILTERS,
                    jsonString
                )
                return state
            }

            is MainSharedEvent.OnChatFilterListReordered -> {
                val newList = state.datastore.enabledChatFilterList.toMutableList().apply {
                    val item = removeAt(event.fromIndex)
                    add(event.toIndex, item)
                }
                val jsonString = gson.toJson(newList.map { it.key })
                editDataStore(
                    DataStoreKeys.CHAT_FILTERS,
                    jsonString
                )
                return state
            }

            is MainSharedEvent.UpdateSettingSwitch -> {
                editDataStore(event.key, event.value)
                return state
            }

            is MainSharedEvent.UpdateSettingMenu -> {
                editDataStore(event.key, event.value)
                return state
            }

            is MainSharedEvent.LoadContactDetailDialog -> {
                viewModelScope.launch {
                    getContact.withExtensionInfoById(event.contactId).collectLatest {
                        if (it is Resource.Success) {
                            sendEvent(MainSharedEvent.ShowContactDetailDialog(it.data!!))
                        }
                    }
                }
                return state
            }

            is MainSharedEvent.ShowContactDetailDialog -> {
                loadRelativeChatList(event.contactWithExtensionInfo.contact.contactId)
                return state.copy(
                    contactDetailDialogState = MainSharedState.ContactDetailDialogState(
                        contactWithExtensionInfo = event.contactWithExtensionInfo
                    )
                )
            }

            is MainSharedEvent.DismissContactDetailDialog -> {
                return state.copy(
                    contactDetailDialogState = MainSharedState.ContactDetailDialogState()
                )
            }

            is MainSharedEvent.UpdateContactRelativeChatList -> {
                return state.copy(
                    contactDetailDialogState = state.contactDetailDialogState.copy(
                        relativeChatList = event.list,
                        loadState = event.loadState
                    )
                )
            }

            is MainSharedEvent.LoadMessage -> {
                viewModelScope.launch {
                    sendEffect(MainSharedEffect.LoadMessage(event.chat, event.scrollToMessageId))
                }
                return state
            }

            is MainSharedEvent.MenuNavigate -> {
                viewModelScope.launch {
                    sendEffect(MainSharedEffect.MenuNavigate(event.target))
                }
                return state
            }

            is MainSharedEvent.SettingNavigate -> {
                viewModelScope.launch {
                    sendEffect(MainSharedEffect.SettingNavigate(event.target))
                }
                return state
            }

            is MainSharedEvent.RootNavigate -> {
                viewModelScope.launch {
                    sendEffect(MainSharedEffect.RootNavigate(event.target))
                }
                return state
            }

            is MainSharedEvent.ShowChangeLog -> {
                if (event.show) {
                    if (state.changeLogBottomSheetState.loadState in listOf(LoadState.LOADING, LoadState.ERROR)) {
                        viewModelScope.launch {
                            try {
                                val res = FirebaseUtil.getChangeLogFromFireStore()
                                sendEvent(
                                    MainSharedEvent.GetChangeLogDone(
                                        res = res,
                                        isSuccess = true
                                    )
                                )
                            } catch (e: Exception) {
                                e.printStackTrace()
                                sendEvent(
                                    MainSharedEvent.GetChangeLogDone(
                                        res = emptyList(),
                                        isSuccess = false
                                    )
                                )
                            }
                        }
                    }
                    return state.copy(
                        changeLogBottomSheetState = state.changeLogBottomSheetState.copy(
                            showBottomSheet = true
                        )
                    )
                } else {
                    return state.copy(
                        changeLogBottomSheetState = state.changeLogBottomSheetState.copy(
                            showBottomSheet = false
                        )
                    )
                }
            }

            is MainSharedEvent.GetChangeLogDone -> {
                return state.copy(
                    changeLogBottomSheetState = state.changeLogBottomSheetState.copy(
                        loadState = if (event.isSuccess) LoadState.SUCCESS else LoadState.ERROR,
                        data = event.res
                    )
                )
            }
        }
    }

    private suspend fun getRecentQuery() {
        coroutineScope {
            launch(Dispatchers.IO) {
                query.recentQuery().collectLatest {
                    when (it) {
                        is Resource.Success -> {
                            sendEvent(MainSharedEvent.GetRecentQueryDone(it.data!!, true))
                        }

                        is Resource.Error -> {
                            sendEvent(MainSharedEvent.GetRecentQueryDone(emptyList(), false))
                        }

                        else -> {}
                    }
                }
            }
        }
    }

    private suspend fun getRecentSearch() {
        coroutineScope {
            launch(Dispatchers.IO) {
                query.recentMessage().collectLatest {
                    when (it) {
                        is Resource.Success -> {
                            sendEvent(
                                MainSharedEvent.MessageSearchDone(
                                    res = it.data!!,
                                    isSuccess = true
                                )
                            )
                        }

                        is Resource.Error -> {
                            sendEvent(
                                MainSharedEvent.MessageSearchDone(
                                    res = it.data ?: emptyList(), isSuccess = false
                                )
                            )
                        }

                        else -> {

                        }
                    }
                }
            }
            launch(Dispatchers.IO) {
                query.recentContact().collectLatest {
                    when (it) {
                        is Resource.Success -> {
                            sendEvent(
                                MainSharedEvent.ContactSearchDone(
                                    res = it.data!!,
                                    isSuccess = true
                                )
                            )
                        }

                        is Resource.Error -> {
                            sendEvent(
                                MainSharedEvent.ContactSearchDone(
                                    res = it.data ?: emptyList(), isSuccess = false
                                )
                            )
                        }

                        else -> {

                        }
                    }
                }
            }
            launch(Dispatchers.IO) {
                query.recentChat().collectLatest {
                    when (it) {
                        is Resource.Success -> {
                            sendEvent(
                                MainSharedEvent.ChatSearchDone(
                                    res = it.data!!,
                                    isSuccess = true
                                )
                            )
                        }

                        is Resource.Error -> {
                            sendEvent(
                                MainSharedEvent.ChatSearchDone(
                                    res = it.data ?: emptyList(), isSuccess = false
                                )
                            )
                        }

                        else -> {

                        }
                    }
                }
            }
        }
    }

    private var realSearchJob: Job? = null

    private suspend fun realSearch(input: String, withLimit: Boolean) {
        coroutineScope {
            launch(Dispatchers.IO) {
                query.message(input, withLimit).collectLatest {
                    when (it) {
                        is Resource.Success -> {
                            sendEvent(
                                MainSharedEvent.MessageSearchDone(
                                    res = it.data!!,
                                    isSuccess = true
                                )
                            )
                        }

                        is Resource.Error -> {
                            sendEvent(
                                MainSharedEvent.MessageSearchDone(
                                    res = it.data ?: emptyList(), isSuccess = false
                                )
                            )
                        }

                        else -> {

                        }
                    }
                }
            }
            launch(Dispatchers.IO) {
                query.contact(input, withLimit).collectLatest {
                    when (it) {
                        is Resource.Success -> {
                            sendEvent(
                                MainSharedEvent.ContactSearchDone(
                                    res = it.data!!,
                                    isSuccess = true
                                )
                            )
                        }

                        is Resource.Error -> {
                            sendEvent(
                                MainSharedEvent.ContactSearchDone(
                                    res = it.data ?: emptyList(), isSuccess = false
                                )
                            )
                        }

                        else -> {

                        }
                    }
                }
            }
            launch(Dispatchers.IO) {
                query.chat(input, withLimit).collectLatest {
                    when (it) {
                        is Resource.Success -> {
                            sendEvent(
                                MainSharedEvent.ChatSearchDone(
                                    res = it.data!!,
                                    isSuccess = true
                                )
                            )
                        }

                        is Resource.Error -> {
                            sendEvent(
                                MainSharedEvent.ChatSearchDone(
                                    res = it.data ?: emptyList(), isSuccess = false
                                )
                            )
                        }

                        else -> {

                        }
                    }
                }
            }
        }

    }

    private var chatPickerQueryJob: Job? = null
    private var contactPickerJob: Job? = null
    private var onPickChatDone: ((Chat?) -> Unit)? = null
    private var onPickContactDone: ((Contact?) -> Unit)? = null
    private var onPickDateRangeDone: ((Pair<Long, Long>?) -> Unit)? = null
    private suspend fun chatPickerQuery(input: String) {
        coroutineScope {
            launch(Dispatchers.IO) {
                Log.d("parabox", "chat picker query: $input")
                query.chat(input, false).collectLatest {
                    Log.d("parabox", "chat picker res coming:${it}")
                    when (it) {
                        is Resource.Success -> {
                            sendEvent(
                                MainSharedEvent.GetPickChatDone(
                                    res = it.data!!,
                                    isSuccess = true
                                )
                            )
                        }

                        is Resource.Error -> {
                            sendEvent(
                                MainSharedEvent.GetPickChatDone(
                                    res = it.data ?: emptyList(), isSuccess = false
                                )
                            )
                        }

                        else -> {

                        }
                    }
                }
            }
        }
    }

    private suspend fun contactPickerQuery(input: String) {
        coroutineScope {
            launch(Dispatchers.IO) {
                query.contact(input, false).collectLatest {
                    when (it) {
                        is Resource.Success -> {
                            sendEvent(
                                MainSharedEvent.GetPickContactDone(
                                    res = it.data!!,
                                    isSuccess = true
                                )
                            )
                        }

                        is Resource.Error -> {
                            sendEvent(
                                MainSharedEvent.GetPickContactDone(
                                    res = it.data ?: emptyList(), isSuccess = false
                                )
                            )
                        }

                        else -> {

                        }
                    }
                }
            }
        }
    }

    private suspend fun loadRelativeChatList(contactId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            getChat.containsContact(contactId).collectLatest {
                if (it is Resource.Success) {
                    sendEvent(MainSharedEvent.UpdateContactRelativeChatList(it.data ?: emptyList(), LoadState.SUCCESS))
                } else if (it is Resource.Error) {
                    sendEvent(MainSharedEvent.UpdateContactRelativeChatList(emptyList(), LoadState.ERROR))
                }
            }
        }

    }

    private val selfProfileCache = ConcurrentHashMap<Long, ParaboxBasicInfo>()
    private val inFlightSelfProfileFetches = ConcurrentHashMap.newKeySet<Long>()

    private fun mapConnectionToAccountItem(conn: Connection): MainSharedState.ConnectionAccountItem {
        val (statusKind, statusMsg) = when (conn) {
            is Connection.ConnectionSuccess -> when (val s = conn.getStatus().value) {
                is ParaboxConnectionStatus.Active -> MainSharedState.ConnectionStatusKind.ACTIVE to "已连接"
                is ParaboxConnectionStatus.Standby -> MainSharedState.ConnectionStatusKind.STANDBY to
                    (s.message.ifBlank { "低功耗休眠" })
                is ParaboxConnectionStatus.Initializing -> MainSharedState.ConnectionStatusKind.CONNECTING to "初始化中"
                is ParaboxConnectionStatus.Pending -> MainSharedState.ConnectionStatusKind.CONNECTING to "连接中"
                is ParaboxConnectionStatus.Reconnecting -> MainSharedState.ConnectionStatusKind.RECONNECTING to
                    (s.message.ifBlank { "重连中 (#${s.attempt})" })
                is ParaboxConnectionStatus.Error -> MainSharedState.ConnectionStatusKind.ERROR to
                    (s.message.ifBlank { "连接异常" })
            }
            is Connection.ConnectionPending -> MainSharedState.ConnectionStatusKind.CONNECTING to "连接中"
            is Connection.ConnectionFail -> MainSharedState.ConnectionStatusKind.ERROR to
                conn.reason.ifBlank { "连接失败" }
        }
        val cached = selfProfileCache[conn.connectionId]
        val pkg = (conn as? ExternalConnection)?.pkg ?: context.packageName
        return MainSharedState.ConnectionAccountItem(
            connectionId = conn.connectionId,
            alias = conn.alias.ifBlank { conn.name },
            extensionName = conn.name,
            pkg = pkg,
            status = statusKind,
            statusMessage = statusMsg,
            accountName = cached?.name?.takeIf { it.isNotBlank() },
            accountAvatarUri = cached?.avatar?.getModel()?.toString()?.takeIf { it.isNotBlank() },
            isLoadingAccount = conn.connectionId in inFlightSelfProfileFetches,
        )
    }

    private fun publishAccountPanelSnapshot(connections: List<Connection> = extensionManager.connectionFlow.value) {
        val items = connections.map(::mapConnectionToAccountItem)
        sendEvent(MainSharedEvent.UpdateAccountPanelConnections(items))
    }

    private fun refreshConnectionSelfProfiles(force: Boolean) {
        val connections = extensionManager.connectionFlow.value
        publishAccountPanelSnapshot(connections)
        connections.filterIsInstance<Connection.ConnectionSuccess>().forEach { conn ->
            if (conn.getStatus().value !is ParaboxConnectionStatus.Active) return@forEach
            if (!force && selfProfileCache.containsKey(conn.connectionId)) return@forEach
            if (!inFlightSelfProfileFetches.add(conn.connectionId)) return@forEach
            publishAccountPanelSnapshot()
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    val info = runCatching {
                        conn.getUserBasicInfo(ParaboxSession.SELF_USER_ID)
                    }.getOrNull()
                    if (info != null) {
                        selfProfileCache[conn.connectionId] = info
                    }
                } finally {
                    inFlightSelfProfileFetches.remove(conn.connectionId)
                    publishAccountPanelSnapshot()
                }
            }
        }
    }

    private fun persistCustomAvatar(sourceUri: Uri): Uri? {
        return runCatching {
            val profileDir = File(context.filesDir, "profile").apply { mkdirs() }
            profileDir.listFiles()?.forEach { old -> runCatching { old.delete() } }
            val destFile = File(profileDir, "user_avatar_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            if (destFile.length() <= 0L) {
                destFile.delete()
                return null
            }
            destFile.toUri()
        }.onFailure {
            Log.e("parabox", "Failed to persist custom avatar", it)
        }.getOrNull()
    }

    private fun <T> editDataStore(key: Preferences.Key<T>, value: T) {
        viewModelScope.launch(Dispatchers.IO) {
            context.dataStore.edit {
                it[key] = value
            }
        }
    }

    init {
        viewModelScope.launch(Dispatchers.IO) {
            extensionManager.connectionFlow.collectLatest { connections ->
                val activeIds = connections.map { it.connectionId }.toSet()
                selfProfileCache.keys.retainAll(activeIds)
                publishAccountPanelSnapshot(connections)
                refreshConnectionSelfProfiles(force = false)

                val successConns = connections.filterIsInstance<Connection.ConnectionSuccess>()
                if (successConns.isNotEmpty()) {
                    combine(successConns.map { it.getStatus() }) { statuses -> statuses.toList() }
                        .collectLatest {
                            publishAccountPanelSnapshot(connections)
                            refreshConnectionSelfProfiles(force = false)
                        }
                }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            context.dataStore.data.collectLatest {
                sendEvent(MainSharedEvent.UpdateDataStore(
                    uiState.value.datastore.copy(
                        messageBadgeNum = it[DataStoreKeys.MESSAGE_BADGE_NUM] ?: 0,
                        localName = it[DataStoreKeys.USER_NAME] ?: "User",
                        localAvatarUri = it[DataStoreKeys.USER_AVATAR]?.takeIf { it.isNotBlank() }
                            ?.let { Uri.parse(it) }
                            ?: Uri.EMPTY,
                        enabledChatFilterList = gson.fromJson(
                            it[DataStoreKeys.CHAT_FILTERS],
                            Array<String>::class.java
                        )
                            ?.map { key -> ChatFilter.fromKey(key) }?.filterNotNull() ?: emptyList(),
                        enableMarqueeEffectOnChatName = it[DataStoreKeys.SETTINGS_ENABLE_MARQUEE_EFFECT_ON_CHAT_NAME]
                            ?: true,
                        enableSwipeToDismiss = it[DataStoreKeys.SETTINGS_ENABLE_SWIPE_TO_DISMISS] ?: true,
                        displayAvatarOnTopAppBar = it[DataStoreKeys.SETTINGS_DISPLAY_AVATAR_ON_TOP_APPBAR] ?: true,
                        displayTimeOnEachMsg = it[DataStoreKeys.SETTINGS_DISPLAY_TIME_ON_EACH_MSG] ?: false,
                        enableInnerBrowser = it[DataStoreKeys.SETTINGS_ENABLE_INNER_BROWSER] ?: true,
                        sendViaEnter = it[DataStoreKeys.SETTINGS_SEND_VIA_ENTER] ?: false,
                        enableHistoryGapHeal = it[DataStoreKeys.SETTINGS_ENABLE_HISTORY_GAP_HEAL] ?: true,
                        enableDynamicColor = it[DataStoreKeys.SETTINGS_ENABLE_DYNAMIC_COLOR] ?: true,
                        useFloatingNavigation = it[DataStoreKeys.SETTINGS_USE_FLOATING_NAVIGATION] ?: true,
                        enableForegroundNotification = it[DataStoreKeys.SETTINGS_ALLOW_FOREGROUND_NOTIFICATION]
                            ?: false,
                        theme = it[DataStoreKeys.SETTINGS_THEME]?.let { Theme.fromOrdinal(it) }
                            ?: Theme.WILLOW,
                        darkMode = it[DataStoreKeys.SETTINGS_DARK_MODE]?.let { DataStoreKeys.DarkMode.fromOrdinal(it) }
                            ?: DataStoreKeys.DarkMode.FOLLOW_SYSTEM,
                    )
                ))
            }
        }
    }
}
