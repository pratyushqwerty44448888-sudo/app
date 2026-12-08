package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.data.model.PostItem
import com.example.data.model.UserSummary
import com.example.ui.components.UserAvatar
import com.example.ui.viewmodel.SocialUiState

@Composable
fun ExploreSearchScreen(
  currentUserId: String,
  uiState: SocialUiState,
  onSearchQueryChange: (String) -> Unit,
  onToggleFollow: (String) -> Unit,
  onOpenUserProfile: (String) -> Unit,
  onOpenPostDetail: (PostItem) -> Unit,
) {
  LaunchedEffect(currentUserId) {
    if (uiState.searchResults.isEmpty()) {
      onSearchQueryChange(uiState.searchQuery)
    }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    // Search Bar
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
      OutlinedTextField(
        value = uiState.searchQuery,
        onValueChange = onSearchQueryChange,
        placeholder = { Text("Search friends by @username or name") },
        leadingIcon = {
          Icon(imageVector = Icons.Default.Search, contentDescription = null)
        },
        trailingIcon = {
          if (uiState.searchQuery.isNotEmpty()) {
            IconButton(onClick = { onSearchQueryChange("") }) {
              Icon(imageVector = Icons.Default.Close, contentDescription = "Clear search")
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("explore_search_input"),
      )
    }

    if (uiState.searchQuery.isNotBlank()) {
      // Search Results Mode
      if (uiState.isSearching) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator()
        }
      } else if (uiState.searchResults.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Text(
            text = "No friends found for \"${uiState.searchQuery}\"",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(uiState.searchResults, key = { it.id }) { user ->
            UserSearchRow(
              user = user,
              onUserClick = { onOpenUserProfile(user.id) },
              onToggleFollow = { onToggleFollow(user.id) },
            )
          }
        }
      }
    } else {
      // Explore Grid + Suggested Friends
      LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        if (uiState.searchResults.isNotEmpty()) {
          item(span = { GridItemSpan(3) }) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(
                text = "Friends on Circle",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
              )
              uiState.searchResults.take(5).forEach { user ->
                UserSearchRow(
                  user = user,
                  onUserClick = { onOpenUserProfile(user.id) },
                  onToggleFollow = { onToggleFollow(user.id) },
                )
              }
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = "Explore Photos",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
              )
              Spacer(modifier = Modifier.height(2.dp))
            }
          }
        }

        items(uiState.feedPosts, key = { it.id }) { post ->
          Box(
            modifier = Modifier
              .aspectRatio(1f)
              .background(MaterialTheme.colorScheme.surfaceVariant)
              .clickable { onOpenPostDetail(post) }
              .testTag("explore_grid_post_${post.id}"),
          ) {
            AsyncImage(
              model = post.imageUrl,
              contentDescription = post.caption.ifBlank { "Photo by ${post.username}" },
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
            if (post.imageUrls.size > 1) {
              Icon(
                imageVector = Icons.Default.Collections,
                contentDescription = "Carousel post",
                tint = Color.White,
                modifier = Modifier
                  .align(Alignment.TopEnd)
                  .padding(6.dp)
                  .size(18.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun UserSearchRow(
  user: UserSummary,
  onUserClick: () -> Unit,
  onToggleFollow: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(10.dp))
      .clickable { onUserClick() }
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
        color = MaterialTheme.colorScheme.onBackground,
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
    Spacer(modifier = Modifier.width(8.dp))
    if (user.isFollowing) {
      OutlinedButton(
        onClick = onToggleFollow,
        shape = RoundedCornerShape(8.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        modifier = Modifier.testTag("follow_toggle_${user.id}"),
      ) {
        Text("Following", style = MaterialTheme.typography.labelMedium)
      }
    } else {
      Button(
        onClick = onToggleFollow,
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
        modifier = Modifier.testTag("follow_toggle_${user.id}"),
      ) {
        Text("Follow", style = MaterialTheme.typography.labelMedium)
      }
    }
  }
}
