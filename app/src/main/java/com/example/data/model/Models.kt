package com.example.data.model

data class UserSession(
  val id: String,
  val username: String,
  val fullName: String,
  val avatarUrl: String,
)

enum class ThemeMode {
  SYSTEM,
  LIGHT,
  DARK,
}

enum class AccentPalette(val label: String) {
  BLUE("Ocean Blue"),
  ROSE("Sunset Rose"),
  VIOLET("Royal Violet"),
  EMERALD("Mint Emerald"),
  AMBER("Warm Amber"),
}

enum class FeedFilter {
  ALL_FRIENDS,
  FOLLOWING,
}

enum class FollowListTab {
  FOLLOWERS,
  FOLLOWING,
}

data class UserSummary(
  val id: String,
  val username: String,
  val fullName: String,
  val bio: String = "",
  val avatarUrl: String = "",
  val isFollowing: Boolean = false,
  val lastActiveAt: String = "",
)

data class PostItem(
  val id: String,
  val userId: String,
  val username: String,
  val fullName: String,
  val userAvatarUrl: String,
  val imageUrl: String,
  val imageUrls: List<String> = listOf(imageUrl),
  val caption: String,
  val location: String,
  val createdAt: String,
  val likeCount: Int,
  val commentCount: Int,
  val isLiked: Boolean,
  val isSaved: Boolean = false,
)

data class SharedPostPreview(
  val postId: String,
  val authorUsername: String,
  val authorAvatarUrl: String,
  val imageUrl: String,
  val caption: String,
  val photoCount: Int = 1,
)

data class CommentItem(
  val id: String,
  val postId: String,
  val userId: String,
  val username: String,
  val userAvatarUrl: String,
  val content: String,
  val createdAt: String,
)

data class StoryItem(
  val id: String,
  val userId: String,
  val mediaUrl: String,
  val createdAt: String,
  val expiresAt: String,
)

data class UserStoryGroup(
  val userId: String,
  val username: String,
  val fullName: String,
  val userAvatarUrl: String,
  val stories: List<StoryItem>,
)

enum class ActivityType {
  LIKE,
  COMMENT,
  FOLLOW,
}

data class ActivityNotification(
  val id: String,
  val type: ActivityType,
  val actorId: String,
  val actorUsername: String,
  val actorAvatarUrl: String,
  val postId: String? = null,
  val postImageUrl: String? = null,
  val commentText: String? = null,
  val createdAt: String,
)

data class UserProfile(
  val id: String,
  val username: String,
  val fullName: String,
  val email: String,
  val bio: String,
  val avatarUrl: String,
  val postCount: Int,
  val followerCount: Int,
  val followingCount: Int,
  val isFollowing: Boolean,
  val posts: List<PostItem>,
  val savedPosts: List<PostItem> = emptyList(),
)

data class ConversationPreview(
  val conversationId: String,
  val otherUserId: String,
  val otherUsername: String,
  val otherFullName: String,
  val otherAvatarUrl: String,
  val otherLastActiveAt: String,
  val lastMessageText: String?,
  val lastMessageImageUrl: String?,
  val lastMessageSharedPostId: String?,
  val lastMessageSenderId: String?,
  val lastMessageTime: String?,
  val updatedAt: String,
  val unreadCount: Int,
)

data class ChatMessage(
  val id: String,
  val conversationId: String,
  val senderId: String,
  val textContent: String?,
  val imageUrl: String?,
  val sharedPost: SharedPostPreview? = null,
  val isRead: Boolean,
  val createdAt: String,
)
