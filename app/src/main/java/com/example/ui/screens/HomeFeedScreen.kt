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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.FeedFilter
import com.example.data.model.PostItem
import com.example.data.model.UserSession
import com.example.data.model.UserStoryGroup
import com.example.ui.components.PostCard
import com.example.ui.components.UserAvatar
import com.example.ui.viewmodel.SocialUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeFeedScreen(
  session: UserSession,
  uiState: SocialUiState,
  onRefresh: () -> Unit,
  onFilterChange: (FeedFilter) -> Unit,
  onUploadStory: (Uri) -> Unit,
  onOpenStoryGroup: (Int) -> Unit,
  onOpenActivity: () -> Unit,
  onOpenCreatePost: () -> Unit,
  onUserClick: (String) -> Unit,
  onMentionClick: (String) -> Unit,
  onLikeToggle: (String) -> Unit,
  onDoubleTapLike: (String) -> Unit,
  onOpenComments: (String) -> Unit,
  onSharePost: (PostItem) -> Unit,
  onSaveToggle: (String) -> Unit,
  onDeletePost: (String) -> Unit,
) {
  val storyPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
    onResult = { uri -> if (uri != null) onUploadStory(uri) }
  )

  Column(modifier = Modifier.fillMaxSize()) {
    TopAppBar(
      title = {
        Text(
          text = "Circle",
          style = MaterialTheme.typography.displaySmall,
          color = MaterialTheme.colorScheme.onBackground,
        )
      },
      colors = TopAppBarDefaults.topAppBarColors(
        containerColor = MaterialTheme.colorScheme.background,
      ),
      actions = {
        IconButton(
          onClick = onRefresh,
          modifier = Modifier.testTag("refresh_feed_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Refresh,
            contentDescription = "Refresh feed",
            tint = MaterialTheme.colorScheme.onBackground,
          )
        }
        IconButton(
          onClick = onOpenActivity,
          modifier = Modifier.testTag("open_activity_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.FavoriteBorder,
            contentDescription = "Activity notifications",
            tint = MaterialTheme.colorScheme.onBackground,
          )
        }
      },
    )

    PullToRefreshBox(
      isRefreshing = uiState.isHomeLoading,
      onRefresh = onRefresh,
      modifier = Modifier.fillMaxSize(),
    ) {
      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .testTag("home_feed_list"),
      ) {
        item(key = "stories_tray") {
          StoriesTray(
            session = session,
            storyGroups = uiState.storyGroups,
            isUploadingStory = uiState.isUploadingStory,
            onAddStory = {
              storyPicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
              )
            },
            onOpenStoryGroup = onOpenStoryGroup,
          )
          HorizontalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant,
          )
        }

        item(key = "feed_filter_bar") {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            FilterChip(
              selected = uiState.feedFilter == FeedFilter.ALL_FRIENDS,
              onClick = { onFilterChange(FeedFilter.ALL_FRIENDS) },
              label = {
                Text(
                  text = "All Friends",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.SemiBold,
                )
              },
              shape = RoundedCornerShape(20.dp),
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.onBackground,
                selectedLabelColor = MaterialTheme.colorScheme.background,
              ),
              modifier = Modifier.testTag("filter_all_friends"),
            )
            FilterChip(
              selected = uiState.feedFilter == FeedFilter.FOLLOWING,
              onClick = { onFilterChange(FeedFilter.FOLLOWING) },
              label = {
                Text(
                  text = "Following",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.SemiBold,
                )
              },
              shape = RoundedCornerShape(20.dp),
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.onBackground,
                selectedLabelColor = MaterialTheme.colorScheme.background,
              ),
              modifier = Modifier.testTag("filter_following"),
            )
          }
          HorizontalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant,
          )
        }

        if (uiState.feedPosts.isEmpty() && !uiState.isHomeLoading) {
          item(key = "empty_feed") {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp, vertical = 64.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Icon(
                imageVector = Icons.Outlined.PhotoCamera,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(56.dp),
              )
              Spacer(modifier = Modifier.height(14.dp))
              Text(
                text = if (uiState.feedFilter == FeedFilter.FOLLOWING) {
                  "No posts from followed friends"
                } else {
                  "Your circle is quiet"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = if (uiState.feedFilter == FeedFilter.FOLLOWING) {
                  "Follow friends in Search or switch to All Friends to see everyone's posts."
                } else {
                  "Share the first photo with your friends or pull down to refresh."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )
              Spacer(modifier = Modifier.height(18.dp))
              Button(
                onClick = onOpenCreatePost,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.testTag("empty_feed_create_post_button"),
              ) {
                Text("Share a Photo")
              }
            }
          }
        } else {
          items(uiState.feedPosts, key = { it.id }) { post ->
            PostCard(
              post = post,
              isOwnPost = post.userId == session.id,
              onUserClick = onUserClick,
              onMentionClick = onMentionClick,
              onLikeToggle = { onLikeToggle(post.id) },
              onDoubleTapLike = { onDoubleTapLike(post.id) },
              onCommentClick = { onOpenComments(post.id) },
              onShareClick = { onSharePost(post) },
              onSaveToggle = { onSaveToggle(post.id) },
              onDeletePost = if (post.userId == session.id) {
                { onDeletePost(post.id) }
              } else null,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun StoriesTray(
  session: UserSession,
  storyGroups: List<UserStoryGroup>,
  isUploadingStory: Boolean,
  onAddStory: () -> Unit,
  onOpenStoryGroup: (Int) -> Unit,
) {
  val ownStoryIndex = storyGroups.indexOfFirst { it.userId == session.id }
  val otherGroups = storyGroups.withIndex().filter { it.value.userId != session.id }

  LazyRow(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 12.dp),
    contentPadding = PaddingValues(horizontal = 14.dp),
    horizontalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item(key = "your_story_slot") {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
          .width(72.dp)
          .clickable {
            if (ownStoryIndex >= 0) {
              onOpenStoryGroup(ownStoryIndex)
            } else {
              onAddStory()
            }
          }
          .testTag("your_story_button"),
      ) {
        Box(contentAlignment = Alignment.BottomEnd) {
          UserAvatar(
            avatarUrl = session.avatarUrl,
            username = session.username,
            size = 66.dp,
            hasStoryRing = ownStoryIndex >= 0,
          )
          Box(
            modifier = Modifier
              .size(22.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primary)
              .border(2.dp, MaterialTheme.colorScheme.background, CircleShape)
              .clickable { onAddStory() }
              .testTag("add_story_plus_button"),
            contentAlignment = Alignment.Center,
          ) {
            if (isUploadingStory) {
              CircularProgressIndicator(
                modifier = Modifier.size(12.dp),
                strokeWidth = 1.8.dp,
                color = MaterialTheme.colorScheme.onPrimary,
              )
            } else {
              Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Add story",
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(14.dp),
              )
            }
          }
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
          text = "Your story",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onBackground,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    items(otherGroups, key = { it.value.userId }) { indexedGroup ->
      val group = indexedGroup.value
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
          .width(72.dp)
          .clickable { onOpenStoryGroup(indexedGroup.index) }
          .testTag("story_item_${group.userId}"),
      ) {
        UserAvatar(
          avatarUrl = group.userAvatarUrl,
          username = group.username,
          size = 66.dp,
          hasStoryRing = true,
        )
        Spacer(modifier = Modifier.height(5.dp))
        Text(
          text = group.username,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onBackground,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
