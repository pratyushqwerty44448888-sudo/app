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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AccentPalette
import com.example.data.model.FollowListTab
import com.example.data.model.PostItem
import com.example.data.model.ThemeMode
import com.example.data.model.UserProfile
import com.example.data.model.UserSummary
import com.example.ui.components.UserAvatar
import com.example.ui.theme.CircleHeartRed
import com.example.ui.theme.primaryColor
import com.example.ui.viewmodel.SocialUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
  targetUserId: String,
  currentUserId: String,
  uiState: SocialUiState,
  themeMode: ThemeMode,
  accentPalette: AccentPalette,
  showBackArrow: Boolean,
  onBack: () -> Unit,
  onLoadProfile: () -> Unit,
  onToggleFollow: () -> Unit,
  onOpenMessage: (UserSummary) -> Unit,
  onOpenFollowList: (FollowListTab) -> Unit,
  onUpdateProfile: (fullName: String, username: String, bio: String, newAvatarUri: Uri?, currentAvatarUrl: String, onDone: () -> Unit) -> Unit,
  onOpenPostDetail: (PostItem) -> Unit,
  onThemeChange: (ThemeMode) -> Unit,
  onAccentPaletteChange: (AccentPalette) -> Unit,
  onLogout: () -> Unit,
) {
  val isOwnProfile = targetUserId == currentUserId
  var showEditDialog by remember { mutableStateOf(false) }
  var showSettingsMenu by remember { mutableStateOf(false) }
  var showThemeDialog by remember { mutableStateOf(false) }
  var selectedTab by remember(targetUserId) { mutableIntStateOf(0) } // 0 = Posts, 1 = Saved

  LaunchedEffect(targetUserId) {
    onLoadProfile()
  }

  val profile = uiState.activeProfile?.takeIf { it.id == targetUserId }

  Column(modifier = Modifier.fillMaxSize()) {
    TopAppBar(
      title = {
        Text(
          text = profile?.username ?: "Profile",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )
      },
      navigationIcon = {
        if (showBackArrow) {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("profile_back_button"),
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
        if (isOwnProfile) {
          IconButton(
            onClick = { showThemeDialog = true },
            modifier = Modifier.testTag("profile_top_colors_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Palette,
              contentDescription = "Theme and colors",
            )
          }
          Box {
            IconButton(
              onClick = { showSettingsMenu = true },
              modifier = Modifier.testTag("profile_settings_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.Settings,
                contentDescription = "Profile settings",
              )
            }
            DropdownMenu(
              expanded = showSettingsMenu,
              onDismissRequest = { showSettingsMenu = false },
            ) {
              DropdownMenuItem(
                text = { Text("Theme & Colors (${accentPalette.label})") },
                leadingIcon = {
                  Icon(imageVector = Icons.Outlined.DarkMode, contentDescription = null)
                },
                onClick = {
                  showSettingsMenu = false
                  showThemeDialog = true
                },
              )
              DropdownMenuItem(
                text = { Text("Edit Name & Profile") },
                leadingIcon = {
                  Icon(imageVector = Icons.Outlined.Edit, contentDescription = null)
                },
                onClick = {
                  showSettingsMenu = false
                  showEditDialog = true
                },
              )
              DropdownMenuItem(
                text = { Text("Log Out", color = CircleHeartRed) },
                leadingIcon = {
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = null,
                    tint = CircleHeartRed,
                  )
                },
                onClick = {
                  showSettingsMenu = false
                  onLogout()
                },
                modifier = Modifier.testTag("logout_menu_item"),
              )
            }
          }
        }
      },
    )

    if (uiState.isProfileLoading && profile == null) {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
      }
    } else if (profile != null) {
      val displayedPosts = if (isOwnProfile && selectedTab == 1) profile.savedPosts else profile.posts

      LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        item(span = { GridItemSpan(3) }) {
          Column {
            ProfileHeader(
              profile = profile,
              isOwnProfile = isOwnProfile,
              onEditProfile = { showEditDialog = true },
              onOpenThemeColors = { showThemeDialog = true },
              onToggleFollow = onToggleFollow,
              onOpenFollowers = { onOpenFollowList(FollowListTab.FOLLOWERS) },
              onOpenFollowing = { onOpenFollowList(FollowListTab.FOLLOWING) },
              onMessageUser = {
                onOpenMessage(
                  UserSummary(
                    id = profile.id,
                    username = profile.username,
                    fullName = profile.fullName,
                    bio = profile.bio,
                    avatarUrl = profile.avatarUrl,
                    isFollowing = profile.isFollowing,
                  )
                )
              },
            )

            if (isOwnProfile) {
              TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.onBackground,
              ) {
                Tab(
                  selected = selectedTab == 0,
                  onClick = { selectedTab = 0 },
                  icon = {
                    Icon(
                      imageVector = Icons.Outlined.GridOn,
                      contentDescription = "Your Posts",
                    )
                  },
                  text = { Text("Posts", style = MaterialTheme.typography.labelMedium) },
                  modifier = Modifier.testTag("profile_posts_tab"),
                )
                Tab(
                  selected = selectedTab == 1,
                  onClick = { selectedTab = 1 },
                  icon = {
                    Icon(
                      imageVector = Icons.Outlined.BookmarkBorder,
                      contentDescription = "Saved Posts",
                    )
                  },
                  text = { Text("Saved", style = MaterialTheme.typography.labelMedium) },
                  modifier = Modifier.testTag("profile_saved_tab"),
                )
              }
            }
          }
        }

        if (displayedPosts.isEmpty()) {
          item(span = { GridItemSpan(3) }) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 48.dp, horizontal = 24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Icon(
                imageVector = if (isOwnProfile && selectedTab == 1) {
                  Icons.Outlined.BookmarkBorder
                } else {
                  Icons.Outlined.GridOn
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(44.dp),
              )
              Spacer(modifier = Modifier.height(10.dp))
              Text(
                text = if (isOwnProfile && selectedTab == 1) "No saved posts yet" else "No posts yet",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
              )
              if (isOwnProfile && selectedTab == 1) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "Tap the bookmark icon on any post to keep it here privately.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  textAlign = TextAlign.Center,
                )
              }
            }
          }
        } else {
          items(displayedPosts, key = { "${selectedTab}_${it.id}" }) { post ->
            Box(
              modifier = Modifier
                .aspectRatio(1f)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable { onOpenPostDetail(post) }
                .testTag("profile_post_${post.id}"),
            ) {
              AsyncImage(
                model = post.imageUrl,
                contentDescription = post.caption.ifBlank { "Post photo" },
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

  if (showEditDialog && profile != null) {
    EditProfileDialog(
      profile = profile,
      isUpdating = uiState.isUpdatingProfile,
      onDismiss = { showEditDialog = false },
      onSave = { newName, newUsername, newBio, newUri ->
        onUpdateProfile(newName, newUsername, newBio, newUri, profile.avatarUrl) {
          showEditDialog = false
        }
      },
    )
  }

  if (showThemeDialog) {
    AlertDialog(
      onDismissRequest = { showThemeDialog = false },
      title = {
        Text(
          text = "Theme & Colors",
          fontWeight = FontWeight.Bold,
        )
      },
      text = {
        Column(
          modifier = Modifier.verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = "Appearance",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          ThemeMode.entries.forEach { mode ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable { onThemeChange(mode) }
                .padding(vertical = 4.dp)
                .testTag("theme_mode_${mode.name.lowercase()}"),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              RadioButton(
                selected = themeMode == mode,
                onClick = { onThemeChange(mode) },
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = when (mode) {
                  ThemeMode.SYSTEM -> "Match System"
                  ThemeMode.LIGHT -> "Light Mode"
                  ThemeMode.DARK -> "Dark Mode"
                },
                style = MaterialTheme.typography.bodyLarge,
              )
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

          Text(
            text = "Accent Color · ${accentPalette.label}",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            AccentPalette.entries.forEach { palette ->
              val isSelected = accentPalette == palette
              val swatchColor = palette.primaryColor()
              Box(
                modifier = Modifier
                  .size(48.dp)
                  .clip(CircleShape)
                  .clickable { onAccentPaletteChange(palette) }
                  .testTag("accent_swatch_${palette.name.lowercase()}"),
                contentAlignment = Alignment.Center,
              ) {
                Box(
                  modifier = Modifier
                    .size(if (isSelected) 38.dp else 32.dp)
                    .clip(CircleShape)
                    .background(swatchColor)
                    .then(
                      if (isSelected) {
                        Modifier.border(2.5.dp, MaterialTheme.colorScheme.onBackground, CircleShape)
                      } else {
                        Modifier
                      }
                    ),
                  contentAlignment = Alignment.Center,
                ) {
                  if (isSelected) {
                    Icon(
                      imageVector = Icons.Default.Check,
                      contentDescription = "${palette.label} selected",
                      tint = Color.White,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }
            }
          }
        }
      },
      confirmButton = {
        Button(
          onClick = { showThemeDialog = false },
          modifier = Modifier.testTag("theme_dialog_done_button"),
        ) {
          Text("Done")
        }
      },
    )
  }
}

@Composable
private fun ProfileHeader(
  profile: UserProfile,
  isOwnProfile: Boolean,
  onEditProfile: () -> Unit,
  onOpenThemeColors: () -> Unit,
  onToggleFollow: () -> Unit,
  onOpenFollowers: () -> Unit,
  onOpenFollowing: () -> Unit,
  onMessageUser: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      UserAvatar(
        avatarUrl = profile.avatarUrl,
        username = profile.username,
        size = 86.dp,
      )
      Spacer(modifier = Modifier.width(24.dp))
      Row(
        modifier = Modifier.weight(1f),
        horizontalArrangement = Arrangement.SpaceEvenly,
      ) {
        ProfileStat(count = profile.postCount, label = "Posts")
        ProfileStat(
          count = profile.followerCount,
          label = "Followers",
          onClick = onOpenFollowers,
          testTag = "followers_count_button",
        )
        ProfileStat(
          count = profile.followingCount,
          label = "Following",
          onClick = onOpenFollowing,
          testTag = "following_count_button",
        )
      }
    }

    Spacer(modifier = Modifier.height(12.dp))

    Text(
      text = profile.fullName,
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onBackground,
    )
    if (profile.bio.isNotBlank()) {
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = profile.bio,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onBackground,
      )
    }

    Spacer(modifier = Modifier.height(14.dp))

    if (isOwnProfile) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = onEditProfile,
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
          modifier = Modifier
            .weight(1f)
            .testTag("edit_profile_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Edit,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("Edit Profile", fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
        OutlinedButton(
          onClick = onOpenThemeColors,
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
          modifier = Modifier
            .weight(1f)
            .testTag("profile_colors_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Palette,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("Colors", fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
      }
    } else {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (profile.isFollowing) {
          OutlinedButton(
            onClick = onToggleFollow,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .weight(1f)
              .testTag("profile_follow_button"),
          ) {
            Text("Following", fontWeight = FontWeight.SemiBold)
          }
        } else {
          Button(
            onClick = onToggleFollow,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier
              .weight(1f)
              .testTag("profile_follow_button"),
          ) {
            Text("Follow", fontWeight = FontWeight.SemiBold)
          }
        }
        OutlinedButton(
          onClick = onMessageUser,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .weight(1f)
            .testTag("profile_message_button"),
        ) {
          Text("Message", fontWeight = FontWeight.SemiBold)
        }
      }
    }

    Spacer(modifier = Modifier.height(12.dp))
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
  }
}

@Composable
private fun ProfileStat(
  count: Int,
  label: String,
  onClick: (() -> Unit)? = null,
  testTag: String? = null,
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = Modifier
      .clip(RoundedCornerShape(8.dp))
      .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
      .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
      .padding(horizontal = 8.dp, vertical = 4.dp),
  ) {
    Text(
      text = count.toString(),
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onBackground,
    )
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )
  }
}

@Composable
private fun EditProfileDialog(
  profile: UserProfile,
  isUpdating: Boolean,
  onDismiss: () -> Unit,
  onSave: (fullName: String, username: String, bio: String, newAvatarUri: Uri?) -> Unit,
) {
  var fullName by remember(profile.id) { mutableStateOf(profile.fullName) }
  var username by remember(profile.id) { mutableStateOf(profile.username) }
  var bio by remember(profile.id) { mutableStateOf(profile.bio) }
  var newAvatarUri by remember { mutableStateOf<Uri?>(null) }

  val avatarPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
    onResult = { uri -> if (uri != null) newAvatarUri = uri }
  )

  AlertDialog(
    onDismissRequest = { if (!isUpdating) onDismiss() },
    title = { Text("Edit Profile", fontWeight = FontWeight.Bold) },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier = Modifier
            .size(88.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
            .clickable(enabled = !isUpdating) {
              avatarPicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
              )
            }
            .testTag("edit_profile_avatar_picker"),
          contentAlignment = Alignment.Center,
        ) {
          when {
            newAvatarUri != null -> {
              AsyncImage(
                model = newAvatarUri,
                contentDescription = "New profile photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
              )
            }
            profile.avatarUrl.isNotBlank() -> {
              AsyncImage(
                model = profile.avatarUrl,
                contentDescription = "Current profile photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
              )
            }
            else -> {
              Icon(
                imageVector = Icons.Outlined.AddAPhoto,
                contentDescription = "Change photo",
                tint = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }
        Text(
          text = "Tap photo to change",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
        )

        OutlinedTextField(
          value = fullName,
          onValueChange = { fullName = it },
          label = { Text("Full Name") },
          singleLine = true,
          enabled = !isUpdating,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("edit_fullname_input"),
        )
        OutlinedTextField(
          value = username,
          onValueChange = { username = it.replace(" ", "") },
          label = { Text("Username") },
          prefix = { Text("@") },
          singleLine = true,
          enabled = !isUpdating,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("edit_username_input"),
        )
        OutlinedTextField(
          value = bio,
          onValueChange = { bio = it },
          label = { Text("Bio") },
          minLines = 2,
          maxLines = 4,
          enabled = !isUpdating,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("edit_bio_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(fullName, username, bio, newAvatarUri) },
        enabled = !isUpdating,
        modifier = Modifier.testTag("save_profile_button"),
      ) {
        if (isUpdating) {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.onPrimary,
          )
        } else {
          Text("Save")
        }
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, enabled = !isUpdating) {
        Text("Cancel")
      }
    },
  )
}
