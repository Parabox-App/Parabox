package com.ojhdtapp.parabox.ui

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.ojhdtapp.parabox.R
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
import com.ojhdtapp.parabox.ui.theme.AppFont
import com.ojhdtapp.parabox.ui.theme.AvatarShape
import com.ojhdtapp.parabox.ui.theme.ChineseFont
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
    val getContact: GetContact,
    val chatRepository: com.ojhdtapp.parabox.domain.repository.ChatRepository,
    val appDatabase: com.ojhdtapp.parabox.data.local.AppDatabase,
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

            is MainSharedEvent.OpenNewChatSheet -> {
                viewModelScope.launch(Dispatchers.IO) {
                    val contacts = appDatabase.contactDao.getContactWithLimit(500)
                        .map { it.toContact() }
                        .filter { it.uid != "__parabox_self__" }
                        .sortedBy { it.name.lowercase() }
                    val chats = chatRepository.getAllChatsSnapshot()
                    val extMap = extensionManager.connectionFlow.value.associate { conn ->
                        conn.connectionId to conn.alias.ifBlank { conn.name }
                    }
                    sendEvent(MainSharedEvent.UpdateNewChatSheetData(contacts, chats, extMap))
                }
                return state.copy(
                    newChatSheet = state.newChatSheet.copy(
                        visible = true,
                        initialTab = if (event.editingChat != null) {
                            MainSharedState.NewChatSheetTab.COMPILE_CHAT
                        } else {
                            event.initialTab
                        },
                        editingChat = event.editingChat,
                        isSubmitting = false,
                        errorMessage = null,
                    )
                )
            }

            is MainSharedEvent.DismissNewChatSheet -> {
                return state.copy(
                    newChatSheet = state.newChatSheet.copy(
                        visible = false,
                        editingChat = null,
                        contacts = emptyList(),
                        chats = emptyList(),
                        extensionNameMap = emptyMap(),
                        isSubmitting = false,
                        errorMessage = null,
                    )
                )
            }

            is MainSharedEvent.UpdateNewChatSheetData -> {
                return state.copy(
                    newChatSheet = state.newChatSheet.copy(
                        contacts = event.contacts,
                        chats = event.chats,
                        extensionNameMap = event.extensionNameMap,
                    )
                )
            }

            is MainSharedEvent.UpdateNewChatSheetSubmission -> {
                return state.copy(
                    newChatSheet = state.newChatSheet.copy(
                        visible = if (event.dismiss) false else state.newChatSheet.visible,
                        editingChat = if (event.dismiss) null else state.newChatSheet.editingChat,
                        contacts = if (event.dismiss) emptyList() else state.newChatSheet.contacts,
                        chats = if (event.dismiss) emptyList() else state.newChatSheet.chats,
                        extensionNameMap = if (event.dismiss) emptyMap() else state.newChatSheet.extensionNameMap,
                        isSubmitting = event.isSubmitting,
                        errorMessage = event.errorMessage,
                    )
                )
            }

            is MainSharedEvent.SubmitStartChat -> {
                val distinctExts = event.contacts.map { it.pkg to it.connectionId }.distinct()
                if (event.contacts.isEmpty()) {
                    val errMsg = context.getString(R.string.msg_error_select_at_least_one_contact)
                    event.onError?.let { cb -> viewModelScope.launch(Dispatchers.Main) { cb(errMsg) } }
                    return state.copy(newChatSheet = state.newChatSheet.copy(errorMessage = errMsg))
                }
                if (distinctExts.size > 1) {
                    val errMsg = context.getString(R.string.msg_error_contacts_same_connection)
                    event.onError?.let { cb -> viewModelScope.launch(Dispatchers.Main) { cb(errMsg) } }
                    return state.copy(newChatSheet = state.newChatSheet.copy(errorMessage = errMsg))
                }
                val (pkg, connectionId) = distinctExts.first()
                viewModelScope.launch(Dispatchers.IO) {
                    val conn = extensionManager.connectionFlow.value
                        .filterIsInstance<Connection.ConnectionSuccess>()
                        .firstOrNull { it.connectionId == connectionId }
                    if (conn == null) {
                        val errMsg = context.getString(R.string.msg_error_connection_offline)
                        sendEvent(
                            MainSharedEvent.UpdateNewChatSheetSubmission(
                                isSubmitting = false,
                                errorMessage = errMsg,
                            )
                        )
                        withContext(Dispatchers.Main) {
                            event.onError?.invoke(errMsg)
                        }
                        return@launch
                    }
                    val (result, createdParaboxChat) = conn.createChat(
                        memberUids = event.contacts.map { it.uid },
                        groupName = event.groupName,
                    )
                    if (result.code != com.ojhdtapp.paraboxdevelopmentkit.model.ParaboxResult.SUCCESS || createdParaboxChat == null) {
                        val errMsg = when (result.code) {
                            com.ojhdtapp.paraboxdevelopmentkit.model.ParaboxResult.ERROR_UNSUPPORTED ->
                                result.message.ifBlank { context.getString(R.string.msg_error_extension_no_create_chat) }
                            else -> result.message.ifBlank { context.getString(R.string.msg_error_create_chat_failed, result.code) }
                        }
                        sendEvent(
                            MainSharedEvent.UpdateNewChatSheetSubmission(
                                isSubmitting = false,
                                errorMessage = errMsg,
                            )
                        )
                        withContext(Dispatchers.Main) {
                            event.onError?.invoke(errMsg)
                        }
                        return@launch
                    }
                    val localChat = chatRepository.createOrGetChatFromExtension(
                        paraboxChat = createdParaboxChat,
                        pkg = pkg,
                        extensionId = connectionId,
                    )
                    if (localChat != null) {
                        sendEvent(
                            MainSharedEvent.UpdateNewChatSheetSubmission(
                                isSubmitting = false,
                                errorMessage = null,
                                dismiss = true,
                            )
                        )
                        withContext(Dispatchers.Main) {
                            event.onSuccess(localChat)
                        }
                    } else {
                        val errMsg = context.getString(R.string.msg_error_local_save_chat_failed)
                        sendEvent(
                            MainSharedEvent.UpdateNewChatSheetSubmission(
                                isSubmitting = false,
                                errorMessage = errMsg,
                            )
                        )
                        withContext(Dispatchers.Main) {
                            event.onError?.invoke(errMsg)
                        }
                    }
                }
                return state.copy(
                    newChatSheet = state.newChatSheet.copy(
                        isSubmitting = true,
                        errorMessage = null,
                    )
                )
            }

            is MainSharedEvent.SubmitCompiledChat -> {
                if (event.subChatIds.isEmpty()) {
                    return state.copy(newChatSheet = state.newChatSheet.copy(errorMessage = context.getString(R.string.msg_error_select_at_least_one_sub_chat)))
                }
                viewModelScope.launch(Dispatchers.IO) {
                    val avatarInfo = when {
                        event.customAvatarSourceUri != null -> {
                            val persisted = persistCompiledChatAvatar(event.customAvatarSourceUri)
                            if (persisted != null) {
                                com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo(persisted)
                            } else {
                                event.existingAvatar ?: com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo.ParaboxEmptyInfo
                            }
                        }
                        event.existingAvatar != null -> event.existingAvatar
                        else -> com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo.ParaboxEmptyInfo
                    }
                    val savedChat = chatRepository.saveCompiledChat(
                        name = event.name,
                        avatar = avatarInfo,
                        subChatIds = event.subChatIds,
                        editingChatId = event.editingChatId,
                    )
                    if (savedChat != null) {
                        sendEvent(
                            MainSharedEvent.UpdateNewChatSheetSubmission(
                                isSubmitting = false,
                                errorMessage = null,
                                dismiss = true,
                            )
                        )
                        withContext(Dispatchers.Main) {
                            event.onSuccess(savedChat)
                        }
                    } else {
                        sendEvent(
                            MainSharedEvent.UpdateNewChatSheetSubmission(
                                isSubmitting = false,
                                errorMessage = context.getString(R.string.msg_error_save_compiled_chat_failed),
                            )
                        )
                    }
                }
                return state.copy(
                    newChatSheet = state.newChatSheet.copy(
                        isSubmitting = true,
                        errorMessage = null,
                    )
                )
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
                if (event.filter in state.datastore.enabledChatFilterList) return state
                val newFilterList = state.datastore.enabledChatFilterList.toMutableList().apply {
                    add(event.filter)
                }
                val jsonString = gson.toJson(newFilterList.map { it.key })
                editDataStore(
                    DataStoreKeys.CHAT_FILTERS,
                    jsonString
                )
                return state.copy(
                    datastore = state.datastore.copy(
                        enabledChatFilterList = newFilterList
                    )
                )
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
                return state.copy(
                    datastore = state.datastore.copy(
                        enabledChatFilterList = newFilterList
                    )
                )
            }

            is MainSharedEvent.OnChatFilterListReordered -> {
                val currentList = state.datastore.enabledChatFilterList
                if (event.fromIndex !in currentList.indices ||
                    event.toIndex !in currentList.indices ||
                    event.fromIndex == event.toIndex
                ) {
                    return state
                }
                val newList = currentList.toMutableList().apply {
                    val item = removeAt(event.fromIndex)
                    add(event.toIndex, item)
                }
                val jsonString = gson.toJson(newList.map { it.key })
                editDataStore(
                    DataStoreKeys.CHAT_FILTERS,
                    jsonString
                )
                return state.copy(
                    datastore = state.datastore.copy(
                        enabledChatFilterList = newList
                    )
                )
            }

            is MainSharedEvent.UpdateSettingSwitch -> {
                editDataStore(event.key, event.value)
                return state
            }

            is MainSharedEvent.UpdateSettingMenu -> {
                editDataStore(event.key, event.value)
                return state
            }

            is MainSharedEvent.UpdateSettingString -> {
                editDataStore(event.key, event.value)
                return state
            }

            is MainSharedEvent.UpdateSettingStringSet -> {
                editDataStore(event.key, event.value)
                return state
            }

            is MainSharedEvent.SaveChatBackground -> {
                viewModelScope.launch(Dispatchers.IO) {
                    val savedUri = persistChatBackground(event.sourceUri)
                    if (savedUri != null) {
                        val analysis = com.ojhdtapp.parabox.ui.theme.MonetThemeGenerator.analyzeBackground(
                            context = context,
                            uri = savedUri,
                        )
                        context.dataStore.edit { prefs ->
                            prefs[DataStoreKeys.SETTINGS_CHAT_BACKGROUND_URI] = savedUri.toString()
                            if (analysis?.seedColor != null) {
                                prefs[DataStoreKeys.SETTINGS_CHAT_BACKGROUND_SEED_COLOR] = analysis.seedColor
                            } else {
                                prefs.remove(DataStoreKeys.SETTINGS_CHAT_BACKGROUND_SEED_COLOR)
                            }
                            if (analysis != null) {
                                prefs[DataStoreKeys.SETTINGS_CHAT_BACKGROUND_TOP_LUMINANCE] = analysis.topLuminance
                                prefs[DataStoreKeys.SETTINGS_CHAT_BACKGROUND_BOTTOM_LUMINANCE] = analysis.bottomLuminance
                            } else {
                                prefs.remove(DataStoreKeys.SETTINGS_CHAT_BACKGROUND_TOP_LUMINANCE)
                                prefs.remove(DataStoreKeys.SETTINGS_CHAT_BACKGROUND_BOTTOM_LUMINANCE)
                            }
                        }
                    }
                }
                return state
            }

            is MainSharedEvent.ClearChatBackground -> {
                viewModelScope.launch(Dispatchers.IO) {
                    clearChatBackgroundFiles()
                    context.dataStore.edit { prefs ->
                        prefs.remove(DataStoreKeys.SETTINGS_CHAT_BACKGROUND_URI)
                        prefs.remove(DataStoreKeys.SETTINGS_CHAT_BACKGROUND_SEED_COLOR)
                        prefs.remove(DataStoreKeys.SETTINGS_CHAT_BACKGROUND_TOP_LUMINANCE)
                        prefs.remove(DataStoreKeys.SETTINGS_CHAT_BACKGROUND_BOTTOM_LUMINANCE)
                    }
                }
                return state
            }

            is MainSharedEvent.UpdateChatViewportAspectRatio -> {
                val ratio = event.aspectRatio
                if (ratio <= 0f) return state
                val prev = state.chatViewportAspectRatio
                if (prev != null && kotlin.math.abs(prev - ratio) < 0.005f) return state
                return state.copy(chatViewportAspectRatio = ratio)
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

            is MainSharedEvent.LoadContactDetailDialogByPlatformInfo -> {
                viewModelScope.launch {
                    var resolved = false
                    getContact.byPlatformInfo(
                        pkg = event.pkg,
                        uid = event.uid,
                        fallbackName = event.fallbackName,
                        chatId = event.chatId,
                    ).collect { res ->
                        if (resolved) return@collect
                        when (res) {
                            is Resource.Success -> {
                                val contactId = res.data?.contactId
                                if (contactId != null) {
                                    resolved = true
                                    sendEvent(MainSharedEvent.LoadContactDetailDialog(contactId))
                                } else {
                                    resolved = true
                                    event.onNotFound()
                                }
                            }
                            is Resource.Error -> {
                                resolved = true
                                event.onNotFound()
                            }
                            is Resource.Loading -> Unit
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
                val sheet = state.changeLogBottomSheetState
                val load = event.show && sheet.loadState != LoadState.SUCCESS &&
                    changeLogJob?.isActive != true
                if (load) {
                    changeLogJob = viewModelScope.launch {
                        val result = try {
                            MainSharedEvent.GetChangeLogDone(FirebaseUtil.getChangeLogFromFireStore(), true)
                        } catch (cancel: CancellationException) {
                            throw cancel
                        } catch (error: Exception) {
                            android.util.Log.w("parabox", "Failed to load changelog", error)
                            MainSharedEvent.GetChangeLogDone(emptyList(), false)
                        }
                        sendEvent(result)
                    }
                }
                return state.copy(
                    changeLogBottomSheetState = sheet.copy(
                        showBottomSheet = event.show,
                        loadState = if (load) LoadState.LOADING else sheet.loadState,
                    )
                )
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

    private var changeLogJob: Job? = null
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
                is ParaboxConnectionStatus.Active -> MainSharedState.ConnectionStatusKind.ACTIVE to context.getString(R.string.msg_connection_status_connected)
                is ParaboxConnectionStatus.Standby -> MainSharedState.ConnectionStatusKind.STANDBY to
                    (s.message.ifBlank { context.getString(R.string.notification_service_state_status_standby) })
                is ParaboxConnectionStatus.Initializing -> MainSharedState.ConnectionStatusKind.CONNECTING to context.getString(R.string.msg_connection_status_initializing)
                is ParaboxConnectionStatus.Pending -> MainSharedState.ConnectionStatusKind.CONNECTING to context.getString(R.string.notification_service_state_status_connecting)
                is ParaboxConnectionStatus.Reconnecting -> MainSharedState.ConnectionStatusKind.RECONNECTING to
                    (s.message.ifBlank { context.getString(R.string.msg_connection_status_reconnecting, s.attempt) })
                is ParaboxConnectionStatus.Error -> MainSharedState.ConnectionStatusKind.ERROR to
                    (s.message.ifBlank { context.getString(R.string.msg_connection_status_error) })
            }
            is Connection.ConnectionPending -> MainSharedState.ConnectionStatusKind.CONNECTING to context.getString(R.string.notification_service_state_status_connecting)
            is Connection.ConnectionFail -> MainSharedState.ConnectionStatusKind.ERROR to
                conn.reason.ifBlank { context.getString(R.string.msg_connection_status_failed) }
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

    private fun persistCompiledChatAvatar(sourceUri: Uri): Uri? {
        return runCatching {
            val dir = File(context.filesDir, "chat_avatars").apply { mkdirs() }
            val destFile = File(dir, "compiled_avatar_${System.currentTimeMillis()}.jpg")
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
            Log.e("parabox", "Failed to persist compiled chat avatar", it)
        }.getOrNull()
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

    private fun persistChatBackground(sourceUri: Uri): Uri? {
        return runCatching {
            val bgDir = File(context.filesDir, "chat_background").apply { mkdirs() }
            val destFile = File(bgDir, "chat_bg_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            if (destFile.length() <= 0L) {
                destFile.delete()
                return null
            }
            bgDir.listFiles()?.forEach { old ->
                if (old.absolutePath != destFile.absolutePath) {
                    runCatching { old.delete() }
                }
            }
            destFile.toUri()
        }.onFailure {
            Log.e("parabox", "Failed to persist chat background", it)
        }.getOrNull()
    }

    private fun clearChatBackgroundFiles() {
        runCatching {
            val bgDir = File(context.filesDir, "chat_background")
            bgDir.listFiles()?.forEach { old -> runCatching { old.delete() } }
        }.onFailure {
            Log.e("parabox", "Failed to clear chat background files", it)
        }
    }

    private fun <T> editDataStore(key: Preferences.Key<T>, value: T) {
        viewModelScope.launch(Dispatchers.IO) {
            context.dataStore.edit {
                it[key] = value
            }
        }
    }

    val favoriteCount: StateFlow<Int> = appDatabase.favoriteDao.observeTotalCount()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0,
        )

    val messageBadgeNum: StateFlow<Int> = context.dataStore.data
        .map { it[DataStoreKeys.MESSAGE_BADGE_NUM] ?: 0 }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = 0,
        )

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
            var lastChatFiltersJson: String? = null
            var lastConnectionSignature: List<Triple<Long, String, String>> = emptyList()
            var cachedChatFilters: List<ChatFilter> = emptyList()

            kotlinx.coroutines.flow.combine(
                context.dataStore.data,
                extensionManager.connectionFlow,
            ) { it, connections ->
                val rawChatFiltersJson = it[DataStoreKeys.CHAT_FILTERS]
                val connectionSignature = connections.map { conn ->
                    Triple(conn.connectionId, conn.alias, conn.name)
                }
                val parsedChatFilters = if (
                    rawChatFiltersJson == lastChatFiltersJson &&
                    connectionSignature == lastConnectionSignature
                ) {
                    cachedChatFilters
                } else {
                    val connectionMap = connections.associateBy { conn -> conn.connectionId }
                    val parsed = gson.fromJson(
                        rawChatFiltersJson,
                        Array<String>::class.java
                    )
                        ?.mapNotNull { key ->
                            ChatFilter.fromKey(
                                key = key,
                                fallbackLabel = { connId ->
                                    context.getString(R.string.msg_connection_fallback_label, connId)
                                },
                            ) { connId ->
                                connectionMap[connId]?.let { conn ->
                                    conn.alias.ifBlank { conn.name } to conn.name
                                }
                            }
                        } ?: emptyList()
                    lastChatFiltersJson = rawChatFiltersJson
                    lastConnectionSignature = connectionSignature
                    cachedChatFilters = parsed
                    parsed
                }

                MainSharedState.DataStore(
                    messageBadgeNum = 0,
                    localName = it[DataStoreKeys.USER_NAME] ?: "User",
                    localAvatarUri = it[DataStoreKeys.USER_AVATAR]?.takeIf { uri -> uri.isNotBlank() }
                        ?.let { uri -> Uri.parse(uri) }
                        ?: Uri.EMPTY,
                    enabledChatFilterList = parsedChatFilters,
                    enableMarqueeEffectOnChatName = it[DataStoreKeys.SETTINGS_ENABLE_MARQUEE_EFFECT_ON_CHAT_NAME]
                        ?: false,
                    enableSwipeToDismiss = it[DataStoreKeys.SETTINGS_ENABLE_SWIPE_TO_DISMISS] ?: true,
                    displayAvatarOnTopAppBar = it[DataStoreKeys.SETTINGS_DISPLAY_AVATAR_ON_TOP_APPBAR] ?: true,
                    displayTimeOnEachMsg = it[DataStoreKeys.SETTINGS_DISPLAY_TIME_ON_EACH_MSG] ?: false,
                    enableInnerBrowser = it[DataStoreKeys.SETTINGS_ENABLE_INNER_BROWSER] ?: true,
                    enableEntityExtraction = it[DataStoreKeys.SETTINGS_ML_KIT_ENTITY_EXTRACTION] ?: true,
                    enableTranslation = it[DataStoreKeys.SETTINGS_ML_KIT_TRANSLATION] ?: false,
                    autoTranslateIncoming = it[DataStoreKeys.SETTINGS_TRANSLATION_AUTO_TRIGGER] ?: false,
                    translationDisplayMode = it[DataStoreKeys.SETTINGS_TRANSLATION_DISPLAY_MODE]
                        ?.let { ord -> DataStoreKeys.TranslationDisplayMode.fromOrdinal(ord) }
                        ?: DataStoreKeys.TranslationDisplayMode.INLINE_BILINGUAL,
                    translationEngineMode = it[DataStoreKeys.SETTINGS_TRANSLATION_ENGINE]
                        ?.let { ord -> DataStoreKeys.TranslationEngineMode.fromOrdinal(ord) }
                        ?: DataStoreKeys.TranslationEngineMode.HYBRID_ON_DEVICE_FIRST,
                    translationTargetLang = it[DataStoreKeys.SETTINGS_TRANSLATION_TARGET_LANG] ?: "",
                    translationIgnoredLangs = it[DataStoreKeys.SETTINGS_TRANSLATION_IGNORED_LANGS] ?: emptySet(),
                    translationWifiOnlyDownload = it[DataStoreKeys.SETTINGS_TRANSLATION_WIFI_ONLY_DOWNLOAD] ?: true,
                    sendViaEnter = it[DataStoreKeys.SETTINGS_SEND_VIA_ENTER] ?: false,
                    enableHistoryGapHeal = it[DataStoreKeys.SETTINGS_ENABLE_HISTORY_GAP_HEAL] ?: true,
                    enableImageStack = it[DataStoreKeys.SETTINGS_ENABLE_IMAGE_STACK] ?: true,
                    displayVideoFileAsVideo = it[DataStoreKeys.SETTINGS_DISPLAY_VIDEO_FILE_AS_VIDEO] ?: true,
                    enableDynamicColor = it[DataStoreKeys.SETTINGS_ENABLE_DYNAMIC_COLOR] ?: true,
                    useFloatingNavigation = it[DataStoreKeys.SETTINGS_USE_FLOATING_NAVIGATION] ?: true,
                    disableCompactDrawer = it[DataStoreKeys.SETTINGS_DISABLE_COMPACT_DRAWER] ?: false,
                    enableStatusBarBlur = it[DataStoreKeys.SETTINGS_ENABLE_STATUS_BAR_BLUR] ?: true,
                    chatBackgroundUri = it[DataStoreKeys.SETTINGS_CHAT_BACKGROUND_URI] ?: "",
                    chatBackgroundSeedColor = it[DataStoreKeys.SETTINGS_CHAT_BACKGROUND_SEED_COLOR],
                    chatBackgroundTopLuminance = it[DataStoreKeys.SETTINGS_CHAT_BACKGROUND_TOP_LUMINANCE],
                    chatBackgroundBottomLuminance = it[DataStoreKeys.SETTINGS_CHAT_BACKGROUND_BOTTOM_LUMINANCE],
                    enableChatBackgroundMonet = it[DataStoreKeys.SETTINGS_CHAT_BACKGROUND_ENABLE_MONET] ?: false,
                    enableChatBackgroundBlur = it[DataStoreKeys.SETTINGS_CHAT_BACKGROUND_ENABLE_BLUR] ?: true,
                    enableForegroundNotification = it[DataStoreKeys.SETTINGS_ALLOW_FOREGROUND_NOTIFICATION]
                        ?: false,
                    theme = it[DataStoreKeys.SETTINGS_THEME]?.let { ord -> Theme.fromOrdinal(ord) }
                        ?: Theme.WILLOW,
                    darkMode = it[DataStoreKeys.SETTINGS_DARK_MODE]?.let { ord -> DataStoreKeys.DarkMode.fromOrdinal(ord) }
                        ?: DataStoreKeys.DarkMode.FOLLOW_SYSTEM,
                    appFont = AppFont.fromKey(it[DataStoreKeys.SETTINGS_FONT_FAMILY]),
                    chineseFont = ChineseFont.fromKey(it[DataStoreKeys.SETTINGS_CHINESE_FONT_FAMILY]),
                    avatarShape = AvatarShape.fromKey(it[DataStoreKeys.SETTINGS_AVATAR_SHAPE]),
                )
            }
                .distinctUntilChanged()
                .collectLatest { snapshot ->
                    sendEvent(MainSharedEvent.UpdateDataStore(snapshot))
                    if (snapshot.chatBackgroundUri.isNotBlank() &&
                        (snapshot.chatBackgroundTopLuminance == null || snapshot.chatBackgroundBottomLuminance == null)
                    ) {
                        viewModelScope.launch(Dispatchers.IO) {
                            val analysis = com.ojhdtapp.parabox.ui.theme.MonetThemeGenerator.analyzeBackground(
                                context = context,
                                uri = Uri.parse(snapshot.chatBackgroundUri),
                            )
                            if (analysis != null) {
                                context.dataStore.edit { prefs ->
                                    prefs[DataStoreKeys.SETTINGS_CHAT_BACKGROUND_TOP_LUMINANCE] = analysis.topLuminance
                                    prefs[DataStoreKeys.SETTINGS_CHAT_BACKGROUND_BOTTOM_LUMINANCE] = analysis.bottomLuminance
                                }
                            }
                        }
                    }
                }
        }
    }
}
