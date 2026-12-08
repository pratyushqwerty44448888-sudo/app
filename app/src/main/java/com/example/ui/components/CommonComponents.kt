package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.model.CommentItem
import com.example.data.model.PostItem
import com.example.data.model.UserSummary
import com.example.ui.theme.CircleEmerald
import com.example.ui.theme.CircleHeartRed
import com.example.ui.theme.StoryRingBrush
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.delay

@Composable
fun UserAvatar(
  avatarUrl: String,
  username: String,
  size: Dp = 40.dp,
  hasStoryRing: Boolean = false,
  showOnlineDot: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val ringPadding = if (hasStoryRing) 3.dp else 0.dp
  val innerSize = size - (ringPadding * 2)
  val initial = username.trim().removePrefix("@").firstOrNull()?.uppercaseChar()?.toString() ?: "?"

  Box(
    modifier = modifier.size(size),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier = Modifier
        .size(size)
        .then(
          if (hasStoryRing) {
            Modifier
              .border(width = 2.2.dp, brush = StoryRingBrush, shape = CircleShape)
              .padding(ringPadding)
          } else {
            Modifier
          }
        )
        .clip(CircleShape)
        .background(MaterialTheme.colorScheme.surfaceVariant),
      contentAlignment = Alignment.Center,
    ) {
      if (avatarUrl.isNotBlank()) {
        AsyncImage(
          model = avatarUrl,
          contentDescription = "$username avatar",
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .size(innerSize)
            .clip(CircleShape),
        )
      } else {
        Text(
          text = initial,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }

    if (showOnlineDot) {
      Box(
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .size((size * 0.28f).coerceIn(10.dp, 16.dp))
          .clip(CircleShape)
          .background(CircleEmerald)
          .border(2.dp, MaterialTheme.colorScheme.background, CircleShape),
      )
    }
  }
}

private val MENTION_REGEX = Regex("@([A-Za-z0-9._]+)")

@Composable
fun MentionText(
  prefixUsername: String? = null,
  text: String,
  style: TextStyle = MaterialTheme.typography.bodyMedium,
  color: Color = MaterialTheme.colorScheme.onBackground,
  onPrefixClick: (() -> Unit)? = null,
  onMentionClick: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val primaryColor = MaterialTheme.colorScheme.primary
  val annotated = remember(prefixUsername, text, primaryColor, color) {
    buildAnnotatedString {
      if (!prefixUsername.isNullOrBlank()) {
        val prefixLink = LinkAnnotation.Clickable(
          tag = "author",
          styles = TextLinkStyles(
            style = SpanStyle(fontWeight = FontWeight.SemiBold, color = color)
          ),
          linkInteractionListener = { onPrefixClick?.invoke() },
        )
        withLink(prefixLink) {
          append(prefixUsername)
        }
        append(" ")
      }

      var lastIndex = 0
      for (match in MENTION_REGEX.findAll(text)) {
        if (match.range.first > lastIndex) {
          withStyle(SpanStyle(color = color)) {
            append(text.substring(lastIndex, match.range.first))
          }
        }
        val mentionedUsername = match.groupValues[1]
        val mentionLink = LinkAnnotation.Clickable(
          tag = "mention_$mentionedUsername",
          styles = TextLinkStyles(
            style = SpanStyle(fontWeight = FontWeight.SemiBold, color = primaryColor)
          ),
          linkInteractionListener = { onMentionClick(mentionedUsername) },
        )
        withLink(mentionLink) {
          append(match.value)
        }
        lastIndex = match.range.last + 1
      }
      if (lastIndex < text.length) {
        withStyle(SpanStyle(color = color)) {
          append(text.substring(lastIndex))
        }
      }
    }
  }

  Text(
    text = annotated,
    style = style,
    modifier = modifier,
  )
}

@Composable
fun PostCard(
  post: PostItem,
  isOwnPost: Boolean,
  onUserClick: (String) -> Unit,
  onMentionClick: (String) -> Unit,
  onLikeToggle: () -> Unit,
  onDoubleTapLike: () -> Unit,
  onCommentClick: () -> Unit,
  onShareClick: () -> Unit,
  onSaveToggle: () -> Unit,
  onDeletePost: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  var showHeartOverlay by remember { mutableStateOf(false) }
  var showMenu by remember { mutableStateOf(false) }

  LaunchedEffect(showHeartOverlay) {
    if (showHeartOverlay) {
      delay(700)
      showHeartOverlay = false
    }
  }

  val likeScale by animateFloatAsState(
    targetValue = if (post.isLiked) 1.15f else 1.0f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMedium,
    ),
    label = "like_scale",
  )

  val images = remember(post.id, post.imageUrls, post.imageUrl) {
    post.imageUrls.ifEmpty { listOf(post.imageUrl) }
  }
  val pagerState = rememberPagerState(pageCount = { images.size })

  Column(
    modifier = modifier
      .fillMaxWidth()
      .background(MaterialTheme.colorScheme.background)
  ) {
    // Post Header
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        modifier = Modifier
          .weight(1f)
          .clip(RoundedCornerShape(8.dp))
          .clickable { onUserClick(post.userId) }
          .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        UserAvatar(
          avatarUrl = post.userAvatarUrl,
          username = post.username,
          size = 36.dp,
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column {
          Text(
            text = post.username,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (post.location.isNotBlank()) {
            Text(
              text = post.location,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      if (isOwnPost && onDeletePost != null) {
        Box {
          IconButton(
            onClick = { showMenu = true },
            modifier = Modifier.testTag("post_more_button_${post.id}"),
          ) {
            Icon(
              imageVector = Icons.Default.MoreVert,
              contentDescription = "Post options",
              tint = MaterialTheme.colorScheme.onBackground,
            )
          }
          DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false },
          ) {
            DropdownMenuItem(
              text = { Text("Delete Post", color = CircleHeartRed) },
              leadingIcon = {
                Icon(
                  imageVector = Icons.Default.DeleteOutline,
                  contentDescription = null,
                  tint = CircleHeartRed,
                )
              },
              onClick = {
                showMenu = false
                onDeletePost()
              },
            )
          }
        }
      }
    }

    // Post Photo / Carousel with Double-Tap Heart Animation
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .aspectRatio(1f)
        .background(MaterialTheme.colorScheme.surfaceVariant)
        .pointerInput(post.id) {
          detectTapGestures(
            onDoubleTap = {
              showHeartOverlay = true
              onDoubleTapLike()
            }
          )
        },
      contentAlignment = Alignment.Center,
    ) {
      if (images.size == 1) {
        AsyncImage(
          model = images.first(),
          contentDescription = post.caption.ifBlank { "Photo by ${post.username}" },
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      } else {
        HorizontalPager(
          state = pagerState,
          modifier = Modifier
            .fillMaxSize()
            .testTag("post_carousel_${post.id}"),
        ) { page ->
          AsyncImage(
            model = images[page],
            contentDescription = "Photo ${page + 1} of ${images.size} by ${post.username}",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        }

        // Top-right 1/N pill
        Surface(
          color = Color.Black.copy(alpha = 0.65f),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(12.dp),
        ) {
          Text(
            text = "${pagerState.currentPage + 1}/${images.size}",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
          )
        }
      }

      androidx.compose.animation.AnimatedVisibility(
        visible = showHeartOverlay,
        enter = scaleIn(
          initialScale = 0.4f,
          animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        ) + fadeIn(),
        exit = scaleOut(targetScale = 1.2f) + fadeOut(),
      ) {
        Icon(
          imageVector = Icons.Filled.Favorite,
          contentDescription = null,
          tint = Color.White.copy(alpha = 0.94f),
          modifier = Modifier.size(96.dp),
        )
      }
    }

    // Action Bar + Carousel Dots + Bookmark
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 6.dp, vertical = 4.dp),
    ) {
      Row(
        modifier = Modifier.align(Alignment.CenterStart),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = onLikeToggle,
          modifier = Modifier.testTag("like_button_${post.id}"),
        ) {
          Icon(
            imageVector = if (post.isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
            contentDescription = if (post.isLiked) "Unlike post" else "Like post",
            tint = if (post.isLiked) CircleHeartRed else MaterialTheme.colorScheme.onBackground,
            modifier = Modifier
              .size(26.dp)
              .scale(if (post.isLiked) likeScale else 1f),
          )
        }

        IconButton(
          onClick = onCommentClick,
          modifier = Modifier.testTag("comment_button_${post.id}"),
        ) {
          Icon(
            imageVector = Icons.Outlined.ChatBubbleOutline,
            contentDescription = "Comments",
            tint = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.size(24.dp),
          )
        }

        IconButton(
          onClick = onShareClick,
          modifier = Modifier.testTag("dm_share_button_${post.id}"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Outlined.Send,
            contentDescription = "Share post in DM",
            tint = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.size(23.dp),
          )
        }
      }

      if (images.size > 1) {
        Row(
          modifier = Modifier.align(Alignment.Center),
          horizontalArrangement = Arrangement.spacedBy(5.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          repeat(images.size) { index ->
            val selected = pagerState.currentPage == index
            Box(
              modifier = Modifier
                .size(if (selected) 7.dp else 5.dp)
                .clip(CircleShape)
                .background(
                  if (selected) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                )
            )
          }
        }
      }

      IconButton(
        onClick = onSaveToggle,
        modifier = Modifier
          .align(Alignment.CenterEnd)
          .testTag("save_post_button_${post.id}"),
      ) {
        Icon(
          imageVector = if (post.isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
          contentDescription = if (post.isSaved) "Remove from saved" else "Save post",
          tint = MaterialTheme.colorScheme.onBackground,
          modifier = Modifier.size(25.dp),
        )
      }
    }

    // Likes, Caption with @Mentions, Comments Summary, Timestamp
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp)
        .padding(bottom = 14.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      if (post.likeCount > 0) {
        Text(
          text = if (post.likeCount == 1) "1 like" else "${post.likeCount} likes",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onBackground,
        )
      }

      if (post.caption.isNotBlank()) {
        MentionText(
          prefixUsername = post.username,
          text = post.caption,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onBackground,
          onPrefixClick = { onUserClick(post.userId) },
          onMentionClick = onMentionClick,
        )
      }

      if (post.commentCount > 0) {
        Text(
          text = if (post.commentCount == 1) "View 1 comment" else "View all ${post.commentCount} comments",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .clickable { onCommentClick() }
            .padding(vertical = 2.dp),
        )
      }

      Text(
        text = formatRelativeTime(post.createdAt),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    HorizontalDivider(
      thickness = 0.5.dp,
      color = MaterialTheme.colorScheme.outlineVariant,
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsBottomSheet(
  comments: List<CommentItem>,
  isLoading: Boolean,
  isSending: Boolean,
  onDismiss: () -> Unit,
  onSendComment: (String) -> Unit,
  onUserClick: (String) -> Unit,
  onMentionClick: (String) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var draft by remember { mutableStateOf("") }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 320.dp, max = 560.dp)
        .navigationBarsPadding()
        .imePadding()
    ) {
      Text(
        text = "Comments",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
          .align(Alignment.CenterHorizontally)
          .padding(bottom = 12.dp),
      )
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
      ) {
        when {
          isLoading -> {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
          }
          comments.isEmpty() -> {
            Column(
              modifier = Modifier
                .align(Alignment.Center)
                .padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Text(
                text = "No comments yet",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "Start the conversation or @mention a friend.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          else -> {
            LazyColumn(
              modifier = Modifier.fillMaxSize(),
              contentPadding = PaddingValues(16.dp),
              verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              items(comments, key = { it.id }) { item ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.Top,
                ) {
                  UserAvatar(
                    avatarUrl = item.userAvatarUrl,
                    username = item.username,
                    size = 34.dp,
                    modifier = Modifier.clickable { onUserClick(item.userId) },
                  )
                  Spacer(modifier = Modifier.width(10.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    MentionText(
                      prefixUsername = item.username,
                      text = item.content,
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onBackground,
                      onPrefixClick = { onUserClick(item.userId) },
                      onMentionClick = onMentionClick,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                      text = formatRelativeTime(item.createdAt),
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

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OutlinedTextField(
          value = draft,
          onValueChange = { draft = it },
          placeholder = { Text("Add a comment (tip: @username)...") },
          modifier = Modifier
            .weight(1f)
            .testTag("comment_input_field"),
          shape = RoundedCornerShape(24.dp),
          maxLines = 3,
        )
        Spacer(modifier = Modifier.width(8.dp))
        IconButton(
          onClick = {
            if (draft.isNotBlank()) {
              onSendComment(draft)
              draft = ""
            }
          },
          enabled = draft.isNotBlank() && !isSending,
          modifier = Modifier.testTag("send_comment_button"),
        ) {
          if (isSending) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
          } else {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Send,
              contentDescription = "Post comment",
              tint = if (draft.isNotBlank()) {
                MaterialTheme.colorScheme.primary
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant
              },
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SharePostBottomSheet(
  post: PostItem,
  friends: List<UserSummary>,
  isLoadingFriends: Boolean,
  isSharing: Boolean,
  onDismiss: () -> Unit,
  onSendToFriend: (UserSummary, String) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var filterQuery by remember { mutableStateOf("") }
  var note by remember { mutableStateOf("") }

  val filteredFriends = remember(friends, filterQuery) {
    val q = filterQuery.trim().removePrefix("@")
    if (q.isBlank()) friends
    else friends.filter {
      it.username.contains(q, ignoreCase = true) || it.fullName.contains(q, ignoreCase = true)
    }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 360.dp, max = 580.dp)
        .navigationBarsPadding()
        .imePadding()
        .padding(horizontal = 16.dp),
    ) {
      Text(
        text = "Share Post to Friend",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.align(Alignment.CenterHorizontally),
      )
      Spacer(modifier = Modifier.height(12.dp))

      // Mini Post Preview + Optional Note
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
          .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        AsyncImage(
          model = post.imageUrl,
          contentDescription = "Post preview",
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .size(52.dp)
            .clip(RoundedCornerShape(8.dp)),
        )
        Spacer(modifier = Modifier.width(10.dp))
        OutlinedTextField(
          value = note,
          onValueChange = { note = it },
          placeholder = { Text("Write a message...") },
          singleLine = true,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .weight(1f)
            .testTag("share_post_note_input"),
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      OutlinedTextField(
        value = filterQuery,
        onValueChange = { filterQuery = it },
        placeholder = { Text("Search friends...") },
        leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null) },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("share_post_search_input"),
      )

      Spacer(modifier = Modifier.height(10.dp))
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      if (isLoadingFriends) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
          contentAlignment = Alignment.Center,
        ) {
          CircularProgressIndicator()
        }
      } else if (filteredFriends.isEmpty()) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "No friends found",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else {
        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
          contentPadding = PaddingValues(vertical = 10.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(filteredFriends, key = { it.id }) { friend ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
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
              Button(
                onClick = { onSendToFriend(friend, note) },
                enabled = !isSharing,
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                modifier = Modifier.testTag("share_send_${friend.id}"),
              ) {
                Text("Send", style = MaterialTheme.typography.labelMedium)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun FullScreenImageDialog(
  imageUrl: String,
  onDismiss: () -> Unit,
) {
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier
        .fillMaxSize()
        .clickable { onDismiss() },
      color = Color.Black,
    ) {
      Box(modifier = Modifier.fillMaxSize()) {
        AsyncImage(
          model = imageUrl,
          contentDescription = "Full screen image",
          contentScale = ContentScale.Fit,
          modifier = Modifier.fillMaxSize(),
        )
        IconButton(
          onClick = onDismiss,
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(16.dp)
            .background(Color.Black.copy(alpha = 0.5f), CircleShape)
            .testTag("close_fullscreen_image"),
        ) {
          Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Close image",
            tint = Color.White,
          )
        }
      }
    }
  }
}

fun isUserOnline(lastActiveAt: String): Boolean {
  val millis = parseIsoTimestampMillis(lastActiveAt) ?: return false
  val diff = System.currentTimeMillis() - millis
  return diff in -30_000L..120_000L
}

fun formatActiveStatus(lastActiveAt: String): String {
  if (lastActiveAt.isBlank()) return ""
  if (isUserOnline(lastActiveAt)) return "Active now"
  val relative = formatRelativeTime(lastActiveAt)
  return if (relative.isNotBlank()) "Active $relative" else ""
}

fun formatRelativeTime(isoTimestamp: String): String {
  if (isoTimestamp.isBlank()) return ""
  val millis = parseIsoTimestampMillis(isoTimestamp) ?: return ""
  val diff = (System.currentTimeMillis() - millis).coerceAtLeast(0L)
  val seconds = TimeUnit.MILLISECONDS.toSeconds(diff)
  val minutes = TimeUnit.MILLISECONDS.toMinutes(diff)
  val hours = TimeUnit.MILLISECONDS.toHours(diff)
  val days = TimeUnit.MILLISECONDS.toDays(diff)

  return when {
    seconds < 45 -> "Just now"
    minutes < 60 -> "${minutes}m ago"
    hours < 24 -> "${hours}h ago"
    days < 7 -> "${days}d ago"
    else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(millis))
  }
}

fun parseIsoTimestampMillis(raw: String): Long? {
  val trimmed = raw.trim()
  if (trimmed.isBlank()) return null

  val normalized = trimmed
    .replace(" ", "T")
    .replace(Regex("\\.\\d+"), "")
    .replace(Regex("([+-]\\d{2}):(\\d{2})$"), "$1$2")
    .replace(Regex("([+-]\\d{2})$"), "${'$'}100")
    .let { if (it.endsWith("Z")) it.dropLast(1) + "+0000" else it }

  val patterns = listOf(
    "yyyy-MM-dd'T'HH:mm:ssZ",
    "yyyy-MM-dd'T'HH:mm:ss",
  )
  for (pattern in patterns) {
    runCatching {
      val sdf = SimpleDateFormat(pattern, Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
      }
      return sdf.parse(normalized)?.time
    }
  }
  return null
}
