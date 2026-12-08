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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.ActivityNotification
import com.example.data.model.ActivityType
import com.example.ui.components.UserAvatar
import com.example.ui.components.formatRelativeTime
import com.example.ui.viewmodel.SocialUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityScreen(
  currentUserId: String,
  uiState: SocialUiState,
  onBack: () -> Unit,
  onRefresh: () -> Unit,
  onOpenUserProfile: (String) -> Unit,
  onOpenPost: (String) -> Unit,
) {
  LaunchedEffect(currentUserId) {
    onRefresh()
  }

  Column(modifier = Modifier.fillMaxSize()) {
    TopAppBar(
      title = {
        Text(
          text = "Activity",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )
      },
      navigationIcon = {
        IconButton(
          onClick = onBack,
          modifier = Modifier.testTag("activity_back_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back",
          )
        }
      },
      colors = TopAppBarDefaults.topAppBarColors(
        containerColor = MaterialTheme.colorScheme.background,
      ),
      actions = {
        IconButton(
          onClick = onRefresh,
          modifier = Modifier.testTag("refresh_activity_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Refresh,
            contentDescription = "Refresh activity",
          )
        }
      },
    )

    PullToRefreshBox(
      isRefreshing = uiState.isActivityLoading,
      onRefresh = onRefresh,
      modifier = Modifier.fillMaxSize(),
    ) {
      if (uiState.activities.isEmpty() && !uiState.isActivityLoading) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
          contentAlignment = Alignment.Center,
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
              imageVector = Icons.Outlined.FavoriteBorder,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(52.dp),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
              text = "No activity yet",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "Likes, comments, and new followers from your friends will appear here.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(vertical = 8.dp),
        ) {
          items(uiState.activities, key = { it.id }) { item ->
            ActivityRow(
              item = item,
              onUserClick = { onOpenUserProfile(item.actorId) },
              onPostClick = { item.postId?.let(onOpenPost) },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ActivityRow(
  item: ActivityNotification,
  onUserClick: () -> Unit,
  onPostClick: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable {
        if (item.postId != null) onPostClick() else onUserClick()
      }
      .padding(horizontal = 16.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    UserAvatar(
      avatarUrl = item.actorAvatarUrl,
      username = item.actorUsername,
      size = 44.dp,
      modifier = Modifier.clickable { onUserClick() },
    )

    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = buildAnnotatedString {
          withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
            append(item.actorUsername)
            append(" ")
          }
          when (item.type) {
            ActivityType.LIKE -> append("liked your photo.")
            ActivityType.COMMENT -> append("commented: \"${item.commentText.orEmpty()}\"")
            ActivityType.FOLLOW -> append("started following you.")
          }
        },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onBackground,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = formatRelativeTime(item.createdAt),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    if (!item.postImageUrl.isNullOrBlank()) {
      AsyncImage(
        model = item.postImageUrl,
        contentDescription = "Post thumbnail",
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .size(46.dp)
          .clip(RoundedCornerShape(6.dp))
          .background(MaterialTheme.colorScheme.surfaceVariant)
          .clickable { onPostClick() },
      )
    }
  }
}
