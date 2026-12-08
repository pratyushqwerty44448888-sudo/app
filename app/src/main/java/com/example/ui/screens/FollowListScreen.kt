package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.FollowListTab
import com.example.ui.components.UserAvatar
import com.example.ui.viewmodel.SocialUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FollowListScreen(
  targetUserId: String,
  currentUserId: String,
  initialTab: FollowListTab,
  uiState: SocialUiState,
  onLoadTab: (FollowListTab) -> Unit,
  onBack: () -> Unit,
  onOpenUserProfile: (String) -> Unit,
  onToggleFollow: (String) -> Unit,
) {
  var activeTab by remember(targetUserId, initialTab) { mutableStateOf(initialTab) }

  LaunchedEffect(targetUserId, activeTab) {
    onLoadTab(activeTab)
  }

  Column(modifier = Modifier.fillMaxSize()) {
    TopAppBar(
      title = {
        Text(
          text = uiState.activeProfile?.takeIf { it.id == targetUserId }?.username ?: "Friends",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )
      },
      navigationIcon = {
        IconButton(
          onClick = onBack,
          modifier = Modifier.testTag("follow_list_back_button"),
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
    )

    TabRow(
      selectedTabIndex = if (activeTab == FollowListTab.FOLLOWERS) 0 else 1,
      containerColor = MaterialTheme.colorScheme.background,
      contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
      Tab(
        selected = activeTab == FollowListTab.FOLLOWERS,
        onClick = { activeTab = FollowListTab.FOLLOWERS },
        text = { Text("Followers", fontWeight = FontWeight.SemiBold) },
        modifier = Modifier.testTag("tab_followers"),
      )
      Tab(
        selected = activeTab == FollowListTab.FOLLOWING,
        onClick = { activeTab = FollowListTab.FOLLOWING },
        text = { Text("Following", fontWeight = FontWeight.SemiBold) },
        modifier = Modifier.testTag("tab_following"),
      )
    }

    when {
      uiState.isFollowListLoading -> {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator()
        }
      }
      uiState.followListUsers.isEmpty() -> {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = if (activeTab == FollowListTab.FOLLOWERS) {
              "No followers yet"
            } else {
              "Not following anyone yet"
            },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      else -> {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(uiState.followListUsers, key = { it.id }) { user ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable { onOpenUserProfile(user.id) }
                .padding(vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              UserAvatar(
                avatarUrl = user.avatarUrl,
                username = user.username,
                size = 46.dp,
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = user.username,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = user.fullName,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              if (user.id != currentUserId) {
                Spacer(modifier = Modifier.width(8.dp))
                if (user.isFollowing) {
                  OutlinedButton(
                    onClick = { onToggleFollow(user.id) },
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("follow_list_toggle_${user.id}"),
                  ) {
                    Text("Following", style = MaterialTheme.typography.labelMedium)
                  }
                } else {
                  Button(
                    onClick = { onToggleFollow(user.id) },
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("follow_list_toggle_${user.id}"),
                  ) {
                    Text("Follow", style = MaterialTheme.typography.labelMedium)
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
