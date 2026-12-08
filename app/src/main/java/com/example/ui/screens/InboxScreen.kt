package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ConversationPreview
import com.example.data.model.UserSummary
import com.example.ui.components.UserAvatar
import com.example.ui.components.formatRelativeTime
import com.example.ui.components.isUserOnline
import com.example.ui.viewmodel.ChatUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InboxScreen(
  currentUserId: String,
  currentUsername: String,
  uiState: ChatUiState,
  showBackArrow: Boolean = false,
  onBack: () -> Unit,
  onRefresh: () -> Unit,
  onSearchFriends: (String) -> Unit,
  onOpenConversation: (ConversationPreview) -> Unit,
  onStartNewChatWithUser: (UserSummary) -> Unit,
) {
  var showNewChatSheet by remember { mutableStateOf(false) }

  LaunchedEffect(currentUserId) {
    onRefresh()
  }

  Column(modifier = Modifier.fillMaxSize()) {
    TopAppBar(
      title = {
        Column {
          Text(
            text = "Messages",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "@$currentUsername",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      },
      navigationIcon = {
        if (showBackArrow) {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("inbox_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Back",
            )
          }
        }
      },
      colors = TopAppBarDefaults.topAppBarColors(
        containerColor = MaterialTheme.colorScheme.background,
      ),
      actions = {
        IconButton(
          onClick = onRefresh,
          modifier = Modifier.testTag("refresh_inbox_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Refresh,
            contentDescription = "Refresh messages",
          )
        }
        IconButton(
          onClick = {
            onSearchFriends("")
            showNewChatSheet = true
          },
          modifier = Modifier.testTag("new_chat_button"),
        ) {
          Icon(
            imageVector = Icons.Default.Edit,
            contentDescription = "New message",
          )
        }
      },
    )

    PullToRefreshBox(
      isRefreshing = uiState.isInboxLoading,
      onRefresh = onRefresh,
      modifier = Modifier.fillMaxSize(),
    ) {
      if (uiState.conversations.isEmpty() && !uiState.isInboxLoading) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
          contentAlignment = Alignment.Center,
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
              imageVector = Icons.AutoMirrored.Outlined.Chat,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(54.dp),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
              text = "No messages yet",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "Tap the compose icon above to start a real-time chat with a friend.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(vertical = 6.dp),
        ) {
          items(uiState.conversations, key = { it.conversationId }) { conv ->
            ConversationRow(
              conv = conv,
              currentUserId = currentUserId,
              onClick = { onOpenConversation(conv) },
            )
          }
        }
      }
    }
  }

  if (showNewChatSheet) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = { showNewChatSheet = false },
      sheetState = sheetState,
      containerColor = MaterialTheme.colorScheme.surface,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 320.dp, max = 560.dp)
          .navigationBarsPadding()
          .imePadding()
          .padding(horizontal = 16.dp),
      ) {
        Text(
          text = "New Message",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
          value = uiState.friendSearchQuery,
          onValueChange = onSearchFriends,
          placeholder = { Text("Search friend by @username...") },
          leadingIcon = {
            Icon(imageVector = Icons.Default.Search, contentDescription = null)
          },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("new_chat_search_input"),
        )
        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        if (uiState.isSearchingFriends) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .weight(1f),
            contentAlignment = Alignment.Center,
          ) {
            CircularProgressIndicator()
          }
        } else {
          LazyColumn(
            modifier = Modifier
              .fillMaxWidth()
              .weight(1f),
            contentPadding = PaddingValues(vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            items(uiState.friendSearchResults, key = { it.id }) { friend ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .clickable {
                    showNewChatSheet = false
                    onStartNewChatWithUser(friend)
                  }
                  .padding(vertical = 6.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                UserAvatar(
                  avatarUrl = friend.avatarUrl,
                  username = friend.username,
                  size = 44.dp,
                  showOnlineDot = isUserOnline(friend.lastActiveAt),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = friend.username,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                  )
                  Text(
                    text = friend.fullName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ConversationRow(
  conv: ConversationPreview,
  currentUserId: String,
  onClick: () -> Unit,
) {
  val hasUnread = conv.unreadCount > 0
  val previewText = when {
    !conv.lastMessageSharedPostId.isNullOrBlank() ->
      if (conv.lastMessageSenderId == currentUserId) "You shared a post" else "Shared a post"
    !conv.lastMessageImageUrl.isNullOrBlank() ->
      if (conv.lastMessageSenderId == currentUserId) "You sent a photo" else "Sent a photo"
    !conv.lastMessageText.isNullOrBlank() ->
      if (conv.lastMessageSenderId == currentUserId) "You: ${conv.lastMessageText}" else conv.lastMessageText
    else -> "Tap to start chatting"
  }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable { onClick() }
      .padding(horizontal = 16.dp, vertical = 10.dp)
      .testTag("conversation_row_${conv.conversationId}"),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    UserAvatar(
      avatarUrl = conv.otherAvatarUrl,
      username = conv.otherUsername,
      size = 54.dp,
      showOnlineDot = isUserOnline(conv.otherLastActiveAt),
    )
    Spacer(modifier = Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = conv.otherUsername,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = if (hasUnread) FontWeight.Bold else FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onBackground,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = previewText,
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = if (hasUnread) FontWeight.SemiBold else FontWeight.Normal,
          color = if (hasUnread) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f, fill = false),
        )
        val timeStr = formatRelativeTime(conv.lastMessageTime ?: conv.updatedAt)
        if (timeStr.isNotBlank()) {
          Text(
            text = " · $timeStr",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
    if (hasUnread) {
      Spacer(modifier = Modifier.width(10.dp))
      Box(
        modifier = Modifier
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.primary)
          .padding(horizontal = 7.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = conv.unreadCount.toString(),
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onPrimary,
        )
      }
    }
  }
}
