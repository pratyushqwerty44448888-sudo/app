package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.ChatMessage
import com.example.data.model.ConversationPreview
import com.example.data.model.UserSummary
import com.example.data.repository.SocialRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class ChatUiState(
  val conversations: List<ConversationPreview> = emptyList(),
  val isInboxLoading: Boolean = false,
  val friendSearchQuery: String = "",
  val friendSearchResults: List<UserSummary> = emptyList(),
  val isSearchingFriends: Boolean = false,
  val activeConversationId: String? = null,
  val otherUser: UserSummary? = null,
  val messages: List<ChatMessage> = emptyList(),
  val isThreadLoading: Boolean = false,
  val isSending: Boolean = false,
)

class ChatViewModel(private val repository: SocialRepository) : ViewModel() {

  private val _uiState = MutableStateFlow(ChatUiState())
  val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

  private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

  private var pollingJob: Job? = null
  private var searchJob: Job? = null

  fun refreshInbox(currentUserId: String) {
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(isInboxLoading = true)
      runCatching { repository.fetchConversations(currentUserId) }
        .onSuccess { convs ->
          _uiState.value = _uiState.value.copy(
            conversations = convs,
            isInboxLoading = false,
          )
        }.onFailure { err ->
          _uiState.value = _uiState.value.copy(isInboxLoading = false)
          _toastEvents.tryEmit(err.message ?: "Failed to load messages")
        }
    }
  }

  fun searchFriendsForChat(currentUserId: String, query: String) {
    _uiState.value = _uiState.value.copy(friendSearchQuery = query)
    searchJob?.cancel()
    searchJob = viewModelScope.launch {
      delay(200)
      _uiState.value = _uiState.value.copy(isSearchingFriends = true)
      runCatching { repository.searchUsers(query, currentUserId) }
        .onSuccess { users ->
          _uiState.value = _uiState.value.copy(
            friendSearchResults = users,
            isSearchingFriends = false,
          )
        }.onFailure {
          _uiState.value = _uiState.value.copy(isSearchingFriends = false)
        }
    }
  }

  fun openChatWithUser(
    currentUserId: String,
    otherUser: UserSummary,
    onReady: (String) -> Unit,
  ) {
    viewModelScope.launch {
      runCatching { repository.getOrCreateConversation(currentUserId, otherUser.id) }
        .onSuccess { convId ->
          _uiState.value = _uiState.value.copy(otherUser = otherUser)
          onReady(convId)
        }.onFailure { err ->
          _toastEvents.tryEmit(err.message ?: "Could not open chat")
        }
    }
  }

  fun startPollingThread(
    conversationId: String,
    currentUserId: String,
    otherUser: UserSummary?,
  ) {
    pollingJob?.cancel()
    _uiState.value = _uiState.value.copy(
      activeConversationId = conversationId,
      otherUser = otherUser ?: _uiState.value.otherUser,
      isThreadLoading = _uiState.value.messages.isEmpty() || _uiState.value.activeConversationId != conversationId,
      messages = if (_uiState.value.activeConversationId != conversationId) emptyList() else _uiState.value.messages,
    )

    pollingJob = viewModelScope.launch {
      while (isActive) {
        runCatching {
          repository.updateHeartbeat(currentUserId)
          repository.markMessagesRead(conversationId, currentUserId)
          val msgs = repository.fetchMessages(conversationId)
          val lastActive = otherUser?.id?.let { repository.fetchUserLastActive(it) }
          msgs to lastActive
        }.onSuccess { (msgs, lastActive) ->
          _uiState.value = _uiState.value.copy(
            messages = msgs,
            otherUser = _uiState.value.otherUser?.let { u ->
              if (!lastActive.isNullOrBlank()) u.copy(lastActiveAt = lastActive) else u
            },
            isThreadLoading = false,
          )
        }.onFailure { err ->
          if (_uiState.value.isThreadLoading) {
            _uiState.value = _uiState.value.copy(isThreadLoading = false)
            _toastEvents.tryEmit(err.message ?: "Failed to load chat")
          }
        }
        delay(2000)
      }
    }
  }

  fun stopPollingThread() {
    pollingJob?.cancel()
    pollingJob = null
  }

  fun sendTextMessage(conversationId: String, senderId: String, text: String) {
    if (text.isBlank() || _uiState.value.isSending) return
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(isSending = true)
      runCatching {
        repository.sendTextMessage(conversationId, senderId, text)
        repository.fetchMessages(conversationId)
      }.onSuccess { msgs ->
        _uiState.value = _uiState.value.copy(
          messages = msgs,
          isSending = false,
        )
      }.onFailure { err ->
        _uiState.value = _uiState.value.copy(isSending = false)
        _toastEvents.tryEmit(err.message ?: "Failed to send message")
      }
    }
  }

  fun sendImageMessage(conversationId: String, senderId: String, imageUri: Uri) {
    if (_uiState.value.isSending) return
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(isSending = true)
      runCatching {
        repository.sendImageMessage(conversationId, senderId, imageUri)
        repository.fetchMessages(conversationId)
      }.onSuccess { msgs ->
        _uiState.value = _uiState.value.copy(
          messages = msgs,
          isSending = false,
        )
      }.onFailure { err ->
        _uiState.value = _uiState.value.copy(isSending = false)
        _toastEvents.tryEmit(err.message ?: "Failed to send image")
      }
    }
  }

  override fun onCleared() {
    super.onCleared()
    pollingJob?.cancel()
  }
}
