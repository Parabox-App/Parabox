package com.ojhdtapp.parabox.ui.contact

import android.content.Context
import androidx.lifecycle.viewModelScope
import com.ojhdtapp.parabox.core.util.LoadState
import com.ojhdtapp.parabox.core.util.Resource
import com.ojhdtapp.parabox.domain.service.extension.ExtensionManager
import com.ojhdtapp.parabox.domain.use_case.GetChat
import com.ojhdtapp.parabox.domain.use_case.GetContact
import com.ojhdtapp.parabox.ui.base.BaseViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ContactPageViewModel @Inject constructor(
    @ApplicationContext val context: Context,
    val getContact: GetContact,
    val getChat: GetChat,
    private val extensionManager: ExtensionManager,
) : BaseViewModel<ContactPageState, ContactPageEvent, ContactPageEffect>() {

    private var relativeChatJob: Job? = null
    private var refreshJob: Job? = null

    override fun initialState(): ContactPageState {
        return ContactPageState()
    }

    override suspend fun handleEvent(event: ContactPageEvent, state: ContactPageState): ContactPageState {
        return when (event) {
            is ContactPageEvent.LoadContactDetail -> {
                loadRelativeChatList(event.contactWithExtensionInfo.contact.contactId)
                state.copy(
                    contactDetail = ContactPageState.ContactDetail(
                        contactWithExtensionInfo = event.contactWithExtensionInfo,
                    )
                )
            }

            is ContactPageEvent.ToggleFriendOnly -> {
                state.copy(friendOnly = !state.friendOnly)
            }

            is ContactPageEvent.SetFriendOnly -> {
                state.copy(friendOnly = event.friendOnly)
            }

            is ContactPageEvent.SelectConnectionFilter -> {
                val next = if (state.selectedConnectionId == event.connectionId) null else event.connectionId
                state.copy(selectedConnectionId = next)
            }

            is ContactPageEvent.ResetFilters -> {
                state.copy(friendOnly = false, selectedConnectionId = null)
            }

            is ContactPageEvent.RefreshContacts -> {
                if (refreshJob?.isActive != true) {
                    refreshJob = viewModelScope.launch(Dispatchers.IO) {
                        try {
                            extensionManager.syncAllActiveContacts(force = true)
                        } finally {
                            sendEvent(ContactPageEvent.SetRefreshing(false))
                        }
                    }
                    state.copy(isRefreshing = true)
                } else {
                    state
                }
            }

            is ContactPageEvent.SetRefreshing -> {
                state.copy(isRefreshing = event.isRefreshing)
            }

            is ContactPageEvent.UpdateContactRelativeChatList -> {
                state.copy(
                    contactDetail = state.contactDetail.copy(
                        relativeChatState = ContactPageState.ChatState(
                            chatList = event.chatList,
                            loadState = event.loadState,
                        )
                    )
                )
            }
        }
    }

    private fun loadRelativeChatList(contactId: Long) {
        relativeChatJob?.cancel()
        relativeChatJob = viewModelScope.launch(Dispatchers.IO) {
            getChat.containsContact(contactId).collectLatest {
                if (it is Resource.Success) {
                    sendEvent(ContactPageEvent.UpdateContactRelativeChatList(it.data ?: emptyList(), LoadState.SUCCESS))
                } else if (it is Resource.Error) {
                    sendEvent(ContactPageEvent.UpdateContactRelativeChatList(emptyList(), LoadState.ERROR))
                }
            }
        }
    }

    private val filterFlow = uiState
        .map { it.friendOnly to it.selectedConnectionId }
        .distinctUntilChanged()

    val contactListData: StateFlow<ContactListData> = combine(
        getContact.observeAllWithExtensionInfo(),
        filterFlow,
    ) { allContacts, (friendOnly, selectedConnectionId) ->
        ContactListBuilder.build(
            allContacts = allContacts,
            friendOnly = friendOnly,
            selectedConnectionId = selectedConnectionId,
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ContactListData(),
        )
}
