package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.ActivityNotification
import com.example.data.model.CommentItem
import com.example.data.model.FeedFilter
import com.example.data.model.FollowListTab
import com.example.data.model.PostItem
import com.example.data.model.UserProfile
import com.example.data.model.UserStoryGroup
import com.example.data.model.UserSummary
import com.example.data.repository.SocialRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SocialUiState(
  val feedPosts: List<PostItem> = emptyList(),
  val feedFilter: FeedFilter = FeedFilter.ALL_FRIENDS,
  val storyGroups: List<UserStoryGroup> = emptyList(),
  val isHomeLoading: Boolean = false,
  val isUploadingStory: Boolean = false,
  val isCreatingPost: Boolean = false,
  val searchQuery: String = "",
  val searchResults: List<UserSummary> = emptyList(),
  val isSearching: Boolean = false,
  val activities: List<ActivityNotification> = emptyList(),
  val isActivityLoading: Boolean = false,
  val activeProfile: UserProfile? = null,
  val isProfileLoading: Boolean = false,
  val isUpdatingProfile: Boolean = false,
  val followListUsers: List<UserSummary> = emptyList(),
  val isFollowListLoading: Boolean = false,
  val activePostDetail: PostItem? = null,
  val isPostDetailLoading: Boolean = false,
  val activeCommentsPostId: String? = null,
  val comments: List<CommentItem> = emptyList(),
  val isCommentsLoading: Boolean = false,
  val isSendingComment: Boolean = false,
  val shareSheetPost: PostItem? = null,
  val shareFriends: List<UserSummary> = emptyList(),
  val isShareFriendsLoading: Boolean = false,
  val isSharingPost: Boolean = false,
  val unreadDmCount: Int = 0,
)

class SocialViewModel(private val repository: SocialRepository) : ViewModel() {

  private val _uiState = MutableStateFlow(SocialUiState())
  val uiState: StateFlow<SocialUiState> = _uiState.asStateFlow()

  private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

  private var searchJob: Job? = null

  fun refreshHome(userId: String, filter: FeedFilter = _uiState.value.feedFilter) {
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(isHomeLoading = true, feedFilter = filter)
      runCatching {
        repository.updateHeartbeat(userId)
        val postsDeferred = async { repository.fetchFeedPosts(userId, filter) }
        val storiesDeferred = async { repository.fetchActiveStories() }
        val unreadDeferred = async { repository.fetchUnreadMessageCount(userId) }
        Triple(postsDeferred.await(), storiesDeferred.await(), unreadDeferred.await())
      }.onSuccess { (posts, stories, unread) ->
        _uiState.value = _uiState.value.copy(
          feedPosts = posts,
          storyGroups = stories,
          unreadDmCount = unread,
          isHomeLoading = false,
        )
      }.onFailure { err ->
        _uiState.value = _uiState.value.copy(isHomeLoading = false)
        _toastEvents.tryEmit(err.message ?: "Failed to refresh feed")
      }
    }
  }

  fun setFeedFilter(userId: String, filter: FeedFilter) {
    if (_uiState.value.feedFilter == filter) return
    refreshHome(userId, filter)
  }

  fun refreshUnreadCount(userId: String) {
    viewModelScope.launch {
      runCatching { repository.fetchUnreadMessageCount(userId) }
        .onSuccess { count ->
          _uiState.value = _uiState.value.copy(unreadDmCount = count)
        }
    }
  }

  fun uploadStory(userId: String, imageUri: Uri) {
    if (_uiState.value.isUploadingStory) return
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(isUploadingStory = true)
      runCatching {
        repository.uploadStory(userId, imageUri)
        repository.fetchActiveStories()
      }.onSuccess { stories ->
        _uiState.value = _uiState.value.copy(
          storyGroups = stories,
          isUploadingStory = false,
        )
        _toastEvents.tryEmit("Story shared for 24 hours")
      }.onFailure { err ->
        _uiState.value = _uiState.value.copy(isUploadingStory = false)
        _toastEvents.tryEmit(err.message ?: "Failed to upload story")
      }
    }
  }

  fun createPost(
    userId: String,
    imageUris: List<Uri>,
    caption: String,
    location: String,
    onSuccess: () -> Unit,
  ) {
    if (_uiState.value.isCreatingPost) return
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(isCreatingPost = true)
      runCatching {
        repository.createPost(userId, imageUris, caption, location)
        repository.fetchFeedPosts(userId, _uiState.value.feedFilter)
      }.onSuccess { updatedFeed ->
        _uiState.value = _uiState.value.copy(
          feedPosts = updatedFeed,
          isCreatingPost = false,
        )
        _toastEvents.tryEmit(
          if (imageUris.size > 1) "Carousel post shared!" else "Post shared!"
        )
        onSuccess()
      }.onFailure { err ->
        _uiState.value = _uiState.value.copy(isCreatingPost = false)
        _toastEvents.tryEmit(err.message ?: "Failed to create post")
      }
    }
  }

  private fun mapPostMutation(transform: (PostItem) -> PostItem) {
    _uiState.value = _uiState.value.copy(
      feedPosts = _uiState.value.feedPosts.map(transform),
      activeProfile = _uiState.value.activeProfile?.let { prof ->
        prof.copy(
          posts = prof.posts.map(transform),
          savedPosts = prof.savedPosts.map(transform),
        )
      },
      activePostDetail = _uiState.value.activePostDetail?.let(transform),
    )
  }

  fun toggleLike(userId: String, postId: String, forceLikeOnly: Boolean = false) {
    val target = _uiState.value.feedPosts.find { it.id == postId }
      ?: _uiState.value.activeProfile?.posts?.find { it.id == postId }
      ?: _uiState.value.activeProfile?.savedPosts?.find { it.id == postId }
      ?: _uiState.value.activePostDetail?.takeIf { it.id == postId }
      ?: return

    if (forceLikeOnly && target.isLiked) return

    val currentlyLiked = target.isLiked
    val newLiked = !currentlyLiked
    val delta = if (newLiked) 1 else -1

    mapPostMutation { p ->
      if (p.id == postId) {
        p.copy(isLiked = newLiked, likeCount = (p.likeCount + delta).coerceAtLeast(0))
      } else {
        p
      }
    }

    viewModelScope.launch {
      runCatching {
        repository.toggleLike(userId, postId, currentlyLiked)
      }.onFailure { err ->
        mapPostMutation { p ->
          if (p.id == postId) target else p
        }
        _toastEvents.tryEmit(err.message ?: "Could not update like")
      }
    }
  }

  fun toggleSavePost(userId: String, postId: String) {
    val target = _uiState.value.feedPosts.find { it.id == postId }
      ?: _uiState.value.activeProfile?.posts?.find { it.id == postId }
      ?: _uiState.value.activeProfile?.savedPosts?.find { it.id == postId }
      ?: _uiState.value.activePostDetail?.takeIf { it.id == postId }
      ?: return

    val currentlySaved = target.isSaved
    val newSaved = !currentlySaved

    mapPostMutation { p ->
      if (p.id == postId) p.copy(isSaved = newSaved) else p
    }
    // Update savedPosts list on own profile if loaded
    _uiState.value.activeProfile?.let { prof ->
      if (prof.id == userId) {
        val updatedSaved = if (newSaved) {
          listOf(target.copy(isSaved = true)) + prof.savedPosts.filterNot { it.id == postId }
        } else {
          prof.savedPosts.filterNot { it.id == postId }
        }
        _uiState.value = _uiState.value.copy(
          activeProfile = prof.copy(savedPosts = updatedSaved)
        )
      }
    }

    viewModelScope.launch {
      runCatching {
        repository.toggleSavePost(userId, postId, currentlySaved)
      }.onSuccess {
        _toastEvents.tryEmit(if (newSaved) "Saved to your profile" else "Removed from saved")
      }.onFailure { err ->
        mapPostMutation { p -> if (p.id == postId) target else p }
        _toastEvents.tryEmit(err.message ?: "Could not update bookmark")
      }
    }
  }

  fun deletePost(userId: String, postId: String, onDeleted: () -> Unit = {}) {
    viewModelScope.launch {
      runCatching {
        repository.deletePost(postId, userId)
      }.onSuccess {
        _uiState.value = _uiState.value.copy(
          feedPosts = _uiState.value.feedPosts.filterNot { it.id == postId },
          activeProfile = _uiState.value.activeProfile?.let { prof ->
            prof.copy(
              posts = prof.posts.filterNot { it.id == postId },
              savedPosts = prof.savedPosts.filterNot { it.id == postId },
              postCount = (prof.postCount - 1).coerceAtLeast(0),
            )
          },
          activePostDetail = _uiState.value.activePostDetail?.takeIf { it.id != postId },
        )
        _toastEvents.tryEmit("Post deleted")
        onDeleted()
      }.onFailure { err ->
        _toastEvents.tryEmit(err.message ?: "Could not delete post")
      }
    }
  }

  fun loadPostDetail(postId: String, currentUserId: String) {
    val cached = _uiState.value.feedPosts.find { it.id == postId }
      ?: _uiState.value.activeProfile?.posts?.find { it.id == postId }
      ?: _uiState.value.activeProfile?.savedPosts?.find { it.id == postId }

    _uiState.value = _uiState.value.copy(
      activePostDetail = cached,
      isPostDetailLoading = cached == null,
    )

    viewModelScope.launch {
      runCatching { repository.fetchPostById(postId, currentUserId) }
        .onSuccess { fetched ->
          _uiState.value = _uiState.value.copy(
            activePostDetail = fetched ?: cached,
            isPostDetailLoading = false,
          )
        }.onFailure { err ->
          _uiState.value = _uiState.value.copy(isPostDetailLoading = false)
          if (cached == null) {
            _toastEvents.tryEmit(err.message ?: "Failed to load post")
          }
        }
    }
  }

  fun openComments(postId: String) {
    _uiState.value = _uiState.value.copy(
      activeCommentsPostId = postId,
      comments = emptyList(),
      isCommentsLoading = true,
    )
    viewModelScope.launch {
      runCatching { repository.fetchComments(postId) }
        .onSuccess { items ->
          _uiState.value = _uiState.value.copy(
            comments = items,
            isCommentsLoading = false,
          )
        }.onFailure { err ->
          _uiState.value = _uiState.value.copy(isCommentsLoading = false)
          _toastEvents.tryEmit(err.message ?: "Failed to load comments")
        }
    }
  }

  fun closeComments() {
    _uiState.value = _uiState.value.copy(
      activeCommentsPostId = null,
      comments = emptyList(),
    )
  }

  fun addComment(userId: String, content: String) {
    val postId = _uiState.value.activeCommentsPostId ?: return
    if (content.isBlank() || _uiState.value.isSendingComment) return
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(isSendingComment = true)
      runCatching { repository.addComment(userId, postId, content) }
        .onSuccess { newComment ->
          mapPostMutation { p ->
            if (p.id == postId) p.copy(commentCount = p.commentCount + 1) else p
          }
          _uiState.value = _uiState.value.copy(
            comments = _uiState.value.comments + newComment,
            isSendingComment = false,
          )
        }.onFailure { err ->
          _uiState.value = _uiState.value.copy(isSendingComment = false)
          _toastEvents.tryEmit(err.message ?: "Failed to add comment")
        }
    }
  }

  fun openShareSheet(post: PostItem, currentUserId: String) {
    _uiState.value = _uiState.value.copy(
      shareSheetPost = post,
      isShareFriendsLoading = true,
    )
    viewModelScope.launch {
      runCatching { repository.searchUsers("", currentUserId) }
        .onSuccess { users ->
          _uiState.value = _uiState.value.copy(
            shareFriends = users,
            isShareFriendsLoading = false,
          )
        }.onFailure {
          _uiState.value = _uiState.value.copy(isShareFriendsLoading = false)
        }
    }
  }

  fun closeShareSheet() {
    _uiState.value = _uiState.value.copy(shareSheetPost = null)
  }

  fun sharePostToFriend(currentUserId: String, targetUser: UserSummary, note: String) {
    val post = _uiState.value.shareSheetPost ?: return
    if (_uiState.value.isSharingPost) return
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(isSharingPost = true)
      runCatching {
        repository.sharePostToDm(currentUserId, targetUser.id, post.id, note)
      }.onSuccess {
        _uiState.value = _uiState.value.copy(
          isSharingPost = false,
          shareSheetPost = null,
        )
        _toastEvents.tryEmit("Sent to @${targetUser.username}")
      }.onFailure { err ->
        _uiState.value = _uiState.value.copy(isSharingPost = false)
        _toastEvents.tryEmit(err.message ?: "Failed to share post")
      }
    }
  }

  fun resolveUsernameAndNavigate(username: String, onFound: (String) -> Unit) {
    viewModelScope.launch {
      runCatching { repository.resolveUserIdByUsername(username) }
        .onSuccess { userId ->
          if (!userId.isNullOrBlank()) {
            onFound(userId)
          } else {
            _toastEvents.tryEmit("User @$username not found")
          }
        }.onFailure {
          _toastEvents.tryEmit("Could not open @$username")
        }
    }
  }

  fun updateSearchQuery(currentUserId: String, query: String) {
    _uiState.value = _uiState.value.copy(searchQuery = query)
    searchJob?.cancel()
    searchJob = viewModelScope.launch {
      delay(250)
      _uiState.value = _uiState.value.copy(isSearching = true)
      runCatching { repository.searchUsers(query, currentUserId) }
        .onSuccess { users ->
          _uiState.value = _uiState.value.copy(
            searchResults = users,
            isSearching = false,
          )
        }.onFailure { err ->
          _uiState.value = _uiState.value.copy(isSearching = false)
          _toastEvents.tryEmit(err.message ?: "Search failed")
        }
    }
  }

  fun loadFollowList(targetUserId: String, currentUserId: String, tab: FollowListTab) {
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(isFollowListLoading = true, followListUsers = emptyList())
      runCatching { repository.fetchFollowList(targetUserId, currentUserId, tab) }
        .onSuccess { users ->
          _uiState.value = _uiState.value.copy(
            followListUsers = users,
            isFollowListLoading = false,
          )
        }.onFailure { err ->
          _uiState.value = _uiState.value.copy(isFollowListLoading = false)
          _toastEvents.tryEmit(err.message ?: "Failed to load list")
        }
    }
  }

  fun toggleFollowUser(currentUserId: String, targetUserId: String) {
    val currentUserRow = _uiState.value.searchResults.find { it.id == targetUserId }
      ?: _uiState.value.followListUsers.find { it.id == targetUserId }
    val currentProfile = _uiState.value.activeProfile?.takeIf { it.id == targetUserId }
    val currentlyFollowing = currentUserRow?.isFollowing ?: currentProfile?.isFollowing ?: false
    val newFollowing = !currentlyFollowing

    _uiState.value = _uiState.value.copy(
      searchResults = _uiState.value.searchResults.map { u ->
        if (u.id == targetUserId) u.copy(isFollowing = newFollowing) else u
      },
      followListUsers = _uiState.value.followListUsers.map { u ->
        if (u.id == targetUserId) u.copy(isFollowing = newFollowing) else u
      },
      activeProfile = _uiState.value.activeProfile?.let { prof ->
        if (prof.id == targetUserId) {
          prof.copy(
            isFollowing = newFollowing,
            followerCount = (prof.followerCount + if (newFollowing) 1 else -1).coerceAtLeast(0),
          )
        } else prof
      }
    )

    viewModelScope.launch {
      runCatching {
        repository.toggleFollow(currentUserId, targetUserId, currentlyFollowing)
      }.onFailure { err ->
        _toastEvents.tryEmit(err.message ?: "Failed to update follow status")
      }
    }
  }

  fun loadActivity(userId: String) {
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(isActivityLoading = true)
      runCatching { repository.fetchActivity(userId) }
        .onSuccess { items ->
          _uiState.value = _uiState.value.copy(
            activities = items,
            isActivityLoading = false,
          )
        }.onFailure { err ->
          _uiState.value = _uiState.value.copy(isActivityLoading = false)
          _toastEvents.tryEmit(err.message ?: "Failed to load activity")
        }
    }
  }

  fun loadProfile(targetUserId: String, currentUserId: String) {
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(isProfileLoading = true)
      runCatching { repository.fetchUserProfile(targetUserId, currentUserId) }
        .onSuccess { profile ->
          _uiState.value = _uiState.value.copy(
            activeProfile = profile,
            isProfileLoading = false,
          )
        }.onFailure { err ->
          _uiState.value = _uiState.value.copy(isProfileLoading = false)
          _toastEvents.tryEmit(err.message ?: "Failed to load profile")
        }
    }
  }

  fun updateProfile(
    userId: String,
    fullName: String,
    username: String,
    bio: String,
    newAvatarUri: Uri?,
    currentAvatarUrl: String,
    onSuccess: () -> Unit,
  ) {
    if (_uiState.value.isUpdatingProfile) return
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(isUpdatingProfile = true)
      runCatching {
        repository.updateProfile(
          userId = userId,
          fullName = fullName,
          usernameRaw = username,
          bio = bio,
          newAvatarUri = newAvatarUri,
          currentAvatarUrl = currentAvatarUrl,
        )
        repository.fetchUserProfile(userId, userId)
      }.onSuccess { updatedProfile ->
        _uiState.value = _uiState.value.copy(
          activeProfile = updatedProfile,
          isUpdatingProfile = false,
        )
        _toastEvents.tryEmit("Profile updated")
        onSuccess()
      }.onFailure { err ->
        _uiState.value = _uiState.value.copy(isUpdatingProfile = false)
        _toastEvents.tryEmit(err.message ?: "Failed to update profile")
      }
    }
  }
}
