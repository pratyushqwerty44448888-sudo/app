package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.UserStoryGroup
import com.example.ui.components.UserAvatar
import com.example.ui.components.formatRelativeTime
import kotlinx.coroutines.delay

@Composable
fun StoryViewerScreen(
  storyGroups: List<UserStoryGroup>,
  initialGroupIndex: Int,
  onClose: () -> Unit,
) {
  BackHandler { onClose() }

  if (storyGroups.isEmpty() || initialGroupIndex !in storyGroups.indices) {
    LaunchedEffect(Unit) { onClose() }
    return
  }

  var groupIndex by remember(initialGroupIndex) { mutableIntStateOf(initialGroupIndex) }
  var storyIndex by remember(initialGroupIndex) { mutableIntStateOf(0) }

  val currentGroup = storyGroups.getOrNull(groupIndex) ?: run {
    onClose()
    return
  }
  val currentStory = currentGroup.stories.getOrNull(storyIndex) ?: run {
    onClose()
    return
  }

  fun goNext() {
    if (storyIndex + 1 < currentGroup.stories.size) {
      storyIndex += 1
    } else if (groupIndex + 1 < storyGroups.size) {
      groupIndex += 1
      storyIndex = 0
    } else {
      onClose()
    }
  }

  fun goPrev() {
    if (storyIndex > 0) {
      storyIndex -= 1
    } else if (groupIndex > 0) {
      groupIndex -= 1
      storyIndex = (storyGroups[groupIndex].stories.size - 1).coerceAtLeast(0)
    }
  }

  // Auto-advance every 5 seconds
  LaunchedEffect(groupIndex, storyIndex) {
    delay(5000)
    goNext()
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Black)
      .pointerInput(groupIndex, storyIndex) {
        detectTapGestures { offset ->
          if (offset.x < size.width * 0.33f) {
            goPrev()
          } else {
            goNext()
          }
        }
      },
  ) {
    AsyncImage(
      model = currentStory.mediaUrl,
      contentDescription = "Story by ${currentGroup.username}",
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize(),
    )

    // Top scrim for legibility
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(140.dp)
        .background(
          Brush.verticalGradient(
            colors = listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent)
          )
        )
    )

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .safeDrawingPadding()
        .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
      // Progress Bars
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        currentGroup.stories.forEachIndexed { idx, _ ->
          val progress = when {
            idx < storyIndex -> 1f
            idx == storyIndex -> 1f
            else -> 0.25f
          }
          LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
              .weight(1f)
              .height(3.dp)
              .clip(RoundedCornerShape(2.dp)),
            color = if (idx <= storyIndex) Color.White else Color.White.copy(alpha = 0.35f),
            trackColor = Color.White.copy(alpha = 0.3f),
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        UserAvatar(
          avatarUrl = currentGroup.userAvatarUrl,
          username = currentGroup.username,
          size = 36.dp,
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = currentGroup.username,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
          )
          Text(
            text = formatRelativeTime(currentStory.createdAt),
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.8f),
          )
        }
        IconButton(
          onClick = onClose,
          modifier = Modifier.testTag("close_story_button"),
        ) {
          Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Close story",
            tint = Color.White,
          )
        }
      }
    }
  }
}
