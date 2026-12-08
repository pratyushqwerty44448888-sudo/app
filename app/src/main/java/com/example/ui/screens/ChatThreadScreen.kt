package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.ChatMessage
import com.example.data.model.SharedPostPreview
import com.example.data.model.UserSummary
import com.example.ui.components.FullScreenImageDialog
import com.example.ui.components.UserAvatar
import com.example.ui.components.formatActiveStatus
import com.example.ui.components.formatRelativeTime
import com.example.ui.components.isUserOnline
import com.example.ui.theme.CircleEmerald
import com.example.ui.viewmodel.ChatUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatThreadScreen(
  conversationId: String,
  currentUserId: String,
  otherUser: UserSummary?,
  uiState: ChatUiState,
  onStartPolling: () -> Unit,
  onStopPolling: () -> Unit,
  onBack: () -> Unit,
  onOpenOtherProfile: (String) -> Unit,
  onOpenSharedPost: (String) -> Unit,
  onSendText: (String) -> Unit,
  onSendImage: (Uri) -> Unit,
) {
  var messageDraft by remember { mutableStateOf("") }
  var fullScreenImageUrl by remember { mutableStateOf<String?>(null) }
  val listState = rememberLazyListState()

  val imagePickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
    onResult = { uri -> if (uri != null) onSendImage(uri) }
  )

  DisposableEffect(conversationId, currentUserId) {
    onStartPolling()
    onDispose { onStopPolling() }
  }

  LaunchedEffect(uiState.messages.size) {
    if (uiState.messages.isNotEmpty()) {
      listState.animateScrollToItem(uiState.messages.lastIndex)
    }
  }

  val displayUser = uiState.otherUser ?: otherUser
  val online = isUserOnline(displayUser?.lastActiveAt.orEmpty())
  val activeSubtitle = formatActiveStatus(displayUser?.lastActiveAt.orEmpty())
    .ifBlank { displayUser?.fullName.orEmpty() }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .navigationBarsPadding()
      .imePadding(),
  ) {
    TopAppBar(
      title = {
        Row(
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = displayUser != null) {
              displayUser?.id?.let(onOpenOtherProfile)
            }
            .padding(vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          UserAvatar(
            avatarUrl = displayUser?.avatarUrl.orEmpty(),
            username = displayUser?.username ?: "Chat",
            size = 38.dp,
            showOnlineDot = online,
          )
          Spacer(modifier = Modifier.width(10.dp))
          Column {
            Text(
              text = displayUser?.username ?: "Friend",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            if (activeSubtitle.isNotBlank()) {
              Text(
                text = activeSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (online) CircleEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (online) FontWeight.SemiBold else FontWeight.Normal,
              )
            }
          }
        }
      },
      navigationIcon = {
        IconButton(
          onClick = onBack,
          modifier = Modifier.testTag("chat_back_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back to inbox",
          )
        }
      },
      colors = TopAppBarDefaults.topAppBarColors(
        containerColor = MaterialTheme.colorScheme.background,
      ),
    )

    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

    Box(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
    ) {
      when {
        uiState.isThreadLoading && uiState.messages.isEmpty() -> {
          CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        }
        uiState.messages.isEmpty() -> {
          Text(
            text = "Say hi to ${displayUser?.username ?: "your friend"}!",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.Center),
          )
        }
        else -> {
          val lastSentIndex = uiState.messages.indexOfLast { it.senderId == currentUserId }
          LazyColumn(
            state = listState,
            modifier = Modifier
              .fillMaxSize()
              .testTag("chat_messages_list"),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            itemsIndexed(uiState.messages, key = { _, msg -> msg.id }) { index, msg ->
              val isMine = msg.senderId == currentUserId
              val showSeen = isMine && index == lastSentIndex && msg.isRead
              ChatBubble(
                message = msg,
                isMine = isMine,
                showSeen = showSeen,
                onImageClick = { url -> fullScreenImageUrl = url },
                onSharedPostClick = onOpenSharedPost,
              )
            }
          }
        }
      }
    }

    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(
        onClick = {
          imagePickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
          )
        },
        enabled = !uiState.isSending,
        modifier = Modifier.testTag("chat_attach_image_button"),
      ) {
        Icon(
          imageVector = Icons.Outlined.Image,
          contentDescription = "Send photo",
          tint = MaterialTheme.colorScheme.primary,
        )
      }

      OutlinedTextField(
        value = messageDraft,
        onValueChange = { messageDraft = it },
        placeholder = { Text("Message...") },
        shape = RoundedCornerShape(24.dp),
        maxLines = 4,
        modifier = Modifier
          .weight(1f)
          .testTag("chat_message_input"),
      )

      Spacer(modifier = Modifier.width(6.dp))

      IconButton(
        onClick = {
          if (messageDraft.isNotBlank()) {
            onSendText(messageDraft)
            messageDraft = ""
          }
        },
        enabled = messageDraft.isNotBlank() && !uiState.isSending,
        modifier = Modifier.testTag("chat_send_button"),
      ) {
        if (uiState.isSending) {
          CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
        } else {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.Send,
            contentDescription = "Send message",
            tint = if (messageDraft.isNotBlank()) {
              MaterialTheme.colorScheme.primary
            } else {
              MaterialTheme.colorScheme.onSurfaceVariant
            },
          )
        }
      }
    }
  }

  fullScreenImageUrl?.let { url ->
    FullScreenImageDialog(
      imageUrl = url,
      onDismiss = { fullScreenImageUrl = null },
    )
  }
}

@Composable
private fun ChatBubble(
  message: ChatMessage,
  isMine: Boolean,
  showSeen: Boolean,
  onImageClick: (String) -> Unit,
  onSharedPostClick: (String) -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxWidth(),
    horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    message.sharedPost?.let { shared ->
      SharedPostBubbleCard(
        shared = shared,
        onClick = { onSharedPostClick(shared.postId) },
      )
    }

    if (!message.imageUrl.isNullOrBlank()) {
      Box(
        modifier = Modifier
          .widthIn(max = 240.dp)
          .clip(RoundedCornerShape(18.dp))
          .background(MaterialTheme.colorScheme.surfaceVariant)
          .clickable { onImageClick(message.imageUrl) }
          .testTag("chat_image_bubble_${message.id}"),
      ) {
        AsyncImage(
          model = message.imageUrl,
          contentDescription = "Shared photo",
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .fillMaxWidth()
            .height(220.dp),
        )
      }
    }

    if (!message.textContent.isNullOrBlank()) {
      Box(
        modifier = Modifier
          .widthIn(max = 280.dp)
          .clip(
            RoundedCornerShape(
              topStart = 20.dp,
              topEnd = 20.dp,
              bottomStart = if (isMine) 20.dp else 6.dp,
              bottomEnd = if (isMine) 6.dp else 20.dp,
            )
          )
          .background(
            if (isMine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
          )
          .padding(horizontal = 14.dp, vertical = 10.dp),
      ) {
        Text(
          text = message.textContent,
          style = MaterialTheme.typography.bodyLarge,
          color = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        )
      }
    }

    Row(
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      val timeLabel = formatRelativeTime(message.createdAt)
      if (timeLabel.isNotBlank()) {
        Text(
          text = timeLabel,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      if (showSeen) {
        Text(
          text = "Seen",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }
  }
}

@Composable
private fun SharedPostBubbleCard(
  shared: SharedPostPreview,
  onClick: () -> Unit,
) {
  Column(
    modifier = Modifier
      .width(236.dp)
      .clip(RoundedCornerShape(16.dp))
      .background(MaterialTheme.colorScheme.surfaceContainerLow)
      .border(0.75.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
      .clickable { onClick() }
      .testTag("shared_post_card_${shared.postId}"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      UserAvatar(
        avatarUrl = shared.authorAvatarUrl,
        username = shared.authorUsername,
        size = 26.dp,
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = shared.authorUsername,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(210.dp)
        .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
      AsyncImage(
        model = shared.imageUrl,
        contentDescription = "Shared post by ${shared.authorUsername}",
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
      if (shared.photoCount > 1) {
        Icon(
          imageVector = Icons.Default.Collections,
          contentDescription = "Carousel post",
          tint = Color.White,
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(8.dp)
            .size(18.dp),
        )
      }
    }

    if (shared.caption.isNotBlank()) {
      Text(
        text = shared.caption,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onBackground,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      )
    }
  }
}
