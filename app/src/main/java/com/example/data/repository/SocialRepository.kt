package com.example.data.repository

import android.net.Uri
import com.example.data.local.SessionManager
import com.example.data.model.AccentPalette
import com.example.data.model.ActivityNotification
import com.example.data.model.ActivityType
import com.example.data.model.ChatMessage
import com.example.data.model.CommentItem
import com.example.data.model.ConversationPreview
import com.example.data.model.FeedFilter
import com.example.data.model.FollowListTab
import com.example.data.model.PostItem
import com.example.data.model.SharedPostPreview
import com.example.data.model.StoryItem
import com.example.data.model.ThemeMode
import com.example.data.model.UserProfile
import com.example.data.model.UserSession
import com.example.data.model.UserStoryGroup
import com.example.data.model.UserSummary
import com.example.data.network.CloudinaryUploader
import com.example.data.network.NeonSqlClient
import com.example.data.network.safeBool
import com.example.data.network.safeInt
import com.example.data.network.safeNullableString
import com.example.data.network.safeString
import com.example.data.network.safeStringList
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import org.json.JSONObject

class SocialRepository(
  private val sql: NeonSqlClient,
  private val uploader: CloudinaryUploader,
  private val sessionManager: SessionManager,
) {
  val sessionFlow: Flow<UserSession?> = sessionManager.sessionFlow
  val themeModeFlow: Flow<ThemeMode> = sessionManager.themeModeFlow
  val accentPaletteFlow: Flow<AccentPalette> = sessionManager.accentPaletteFlow

  suspend fun initializeDatabase() {
    sql.ensureSchemaInitialized()
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    sessionManager.setThemeMode(mode)
  }

  suspend fun setAccentPalette(palette: AccentPalette) {
    sessionManager.setAccentPalette(palette)
  }

  suspend fun updateHeartbeat(userId: String) {
    runCatching {
      sql.query(
        "UPDATE circle.users SET last_active_at = NOW() WHERE id = $1::uuid",
        listOf(userId)
      )
    }
  }

  suspend fun signUp(
    fullName: String,
    usernameRaw: String,
    emailRaw: String,
    password: String,
    avatarUri: Uri?,
  ): UserSession {
    val cleanUsername = usernameRaw.trim().removePrefix("@").lowercase()
    val cleanEmail = emailRaw.trim().lowercase()
    val cleanFullName = fullName.trim()

    require(cleanFullName.isNotBlank()) { "Full name is required" }
    require(cleanUsername.length in 3..30) { "Username must be 3–30 characters" }
    require(cleanUsername.matches(Regex("^[a-z0-9._]+$"))) {
      "Username can only contain letters, numbers, dots, and underscores"
    }
    require(cleanEmail.contains("@") && cleanEmail.contains(".")) {
      "Please enter a valid email address"
    }
    require(password.length >= 4) { "Password must be at least 4 characters" }

    val existing = sql.query(
      """
      SELECT username, email FROM circle.users
      WHERE LOWER(username) = $1 OR LOWER(email) = $2
      LIMIT 1
      """.trimIndent(),
      listOf(cleanUsername, cleanEmail)
    )
    if (existing.isNotEmpty()) {
      val row = existing.first()
      if (row.safeString("username").equals(cleanUsername, ignoreCase = true)) {
        throw IllegalArgumentException("Username @$cleanUsername is already taken")
      }
      throw IllegalArgumentException("An account with that email already exists")
    }

    val avatarUrl = if (avatarUri != null) uploader.uploadImage(avatarUri) else ""

    val inserted = sql.query(
      """
      INSERT INTO circle.users (username, full_name, email, password, bio, avatar_url, last_active_at)
      VALUES ($1, $2, $3, $4, '', $5, NOW())
      RETURNING id, username, full_name, avatar_url
      """.trimIndent(),
      listOf(cleanUsername, cleanFullName, cleanEmail, password, avatarUrl)
    )
    val row = inserted.firstOrNull() ?: throw IllegalStateException("Failed to create user")
    val session = UserSession(
      id = row.safeString("id"),
      username = row.safeString("username"),
      fullName = row.safeString("full_name"),
      avatarUrl = row.safeString("avatar_url"),
    )
    sessionManager.saveSession(session)
    return session
  }

  suspend fun login(identifierRaw: String, password: String): UserSession {
    val cleanIdentifier = identifierRaw.trim().removePrefix("@").lowercase()
    require(cleanIdentifier.isNotBlank()) { "Enter your username or email" }
    require(password.isNotBlank()) { "Enter your password" }

    val rows = sql.query(
      """
      SELECT id, username, full_name, avatar_url, password
      FROM circle.users
      WHERE LOWER(username) = $1 OR LOWER(email) = $1
      LIMIT 1
      """.trimIndent(),
      listOf(cleanIdentifier)
    )
    val row = rows.firstOrNull()
      ?: throw IllegalArgumentException("No account found for \"$identifierRaw\"")

    if (row.safeString("password") != password) {
      throw IllegalArgumentException("Incorrect password")
    }

    val userId = row.safeString("id")
    updateHeartbeat(userId)

    val session = UserSession(
      id = userId,
      username = row.safeString("username"),
      fullName = row.safeString("full_name"),
      avatarUrl = row.safeString("avatar_url"),
    )
    sessionManager.saveSession(session)
    return session
  }

  suspend fun logout() {
    sessionManager.clearSession()
  }

  suspend fun fetchActiveStories(): List<UserStoryGroup> {
    val rows = sql.query(
      """
      SELECT
        s.id,
        s.user_id,
        s.media_url,
        s.created_at,
        s.expires_at,
        u.username,
        u.full_name,
        u.avatar_url
      FROM circle.stories s
      JOIN circle.users u ON s.user_id = u.id
      WHERE s.expires_at > NOW()
      ORDER BY s.created_at ASC
      """.trimIndent()
    )

    val grouped = LinkedHashMap<String, UserStoryGroup>()
    for (row in rows) {
      val userId = row.safeString("user_id")
      val story = StoryItem(
        id = row.safeString("id"),
        userId = userId,
        mediaUrl = row.safeString("media_url"),
        createdAt = row.safeString("created_at"),
        expiresAt = row.safeString("expires_at"),
      )
      val existing = grouped[userId]
      if (existing == null) {
        grouped[userId] = UserStoryGroup(
          userId = userId,
          username = row.safeString("username"),
          fullName = row.safeString("full_name"),
          userAvatarUrl = row.safeString("avatar_url"),
          stories = listOf(story),
        )
      } else {
        grouped[userId] = existing.copy(stories = existing.stories + story)
      }
    }
    return grouped.values.toList()
  }

  suspend fun uploadStory(userId: String, imageUri: Uri) {
    val mediaUrl = uploader.uploadImage(imageUri)
    sql.query(
      """
      INSERT INTO circle.stories (user_id, media_url)
      VALUES ($1::uuid, $2)
      """.trimIndent(),
      listOf(userId, mediaUrl)
    )
  }

  private fun mapPostRow(row: JSONObject): PostItem {
    val primaryUrl = row.safeString("image_url")
    val parsedUrls = row.safeStringList("image_urls").ifEmpty { listOf(primaryUrl) }
    return PostItem(
      id = row.safeString("id"),
      userId = row.safeString("user_id"),
      username = row.safeString("username"),
      fullName = row.safeString("full_name"),
      userAvatarUrl = row.safeString("avatar_url"),
      imageUrl = parsedUrls.firstOrNull().orEmpty(),
      imageUrls = parsedUrls,
      caption = row.safeString("caption"),
      location = row.safeString("location"),
      createdAt = row.safeString("created_at"),
      likeCount = row.safeInt("like_count"),
      commentCount = row.safeInt("comment_count"),
      isLiked = row.safeBool("is_liked"),
      isSaved = row.safeBool("is_saved"),
    )
  }

  suspend fun fetchFeedPosts(
    currentUserId: String,
    filter: FeedFilter = FeedFilter.ALL_FRIENDS,
  ): List<PostItem> {
    val whereClause = if (filter == FeedFilter.FOLLOWING) {
      """
      WHERE p.user_id = $1::uuid
         OR p.user_id IN (SELECT following_id FROM circle.follows WHERE follower_id = $1::uuid)
      """.trimIndent()
    } else {
      ""
    }

    val rows = sql.query(
      """
      SELECT
        p.id,
        p.user_id,
        p.image_url,
        COALESCE(
          (SELECT json_agg(pi.image_url ORDER BY pi.sort_order ASC) FROM circle.post_images pi WHERE pi.post_id = p.id),
          json_build_array(p.image_url)
        ) AS image_urls,
        p.caption,
        p.location,
        p.created_at,
        u.username,
        u.full_name,
        u.avatar_url,
        (SELECT COUNT(*) FROM circle.likes l WHERE l.post_id = p.id) AS like_count,
        (SELECT COUNT(*) FROM circle.comments c WHERE c.post_id = p.id) AS comment_count,
        EXISTS(
          SELECT 1 FROM circle.likes l2 WHERE l2.post_id = p.id AND l2.user_id = $1::uuid
        ) AS is_liked,
        EXISTS(
          SELECT 1 FROM circle.saved_posts sp WHERE sp.post_id = p.id AND sp.user_id = $1::uuid
        ) AS is_saved
      FROM circle.posts p
      JOIN circle.users u ON p.user_id = u.id
      $whereClause
      ORDER BY p.created_at DESC
      LIMIT 60
      """.trimIndent(),
      listOf(currentUserId)
    )
    return rows.map(::mapPostRow)
  }

  suspend fun fetchPostById(postId: String, currentUserId: String): PostItem? {
    val rows = sql.query(
      """
      SELECT
        p.id,
        p.user_id,
        p.image_url,
        COALESCE(
          (SELECT json_agg(pi.image_url ORDER BY pi.sort_order ASC) FROM circle.post_images pi WHERE pi.post_id = p.id),
          json_build_array(p.image_url)
        ) AS image_urls,
        p.caption,
        p.location,
        p.created_at,
        u.username,
        u.full_name,
        u.avatar_url,
        (SELECT COUNT(*) FROM circle.likes l WHERE l.post_id = p.id) AS like_count,
        (SELECT COUNT(*) FROM circle.comments c WHERE c.post_id = p.id) AS comment_count,
        EXISTS(
          SELECT 1 FROM circle.likes l2 WHERE l2.post_id = p.id AND l2.user_id = $2::uuid
        ) AS is_liked,
        EXISTS(
          SELECT 1 FROM circle.saved_posts sp WHERE sp.post_id = p.id AND sp.user_id = $2::uuid
        ) AS is_saved
      FROM circle.posts p
      JOIN circle.users u ON p.user_id = u.id
      WHERE p.id = $1::uuid
      LIMIT 1
      """.trimIndent(),
      listOf(postId, currentUserId)
    )
    return rows.firstOrNull()?.let(::mapPostRow)
  }

  suspend fun createPost(
    userId: String,
    imageUris: List<Uri>,
    caption: String,
    location: String,
  ) {
    require(imageUris.isNotEmpty()) { "Select at least one photo" }
    val uploadedUrls = coroutineScope {
      imageUris.map { uri -> async { uploader.uploadImage(uri) } }.awaitAll()
    }
    val primaryUrl = uploadedUrls.first()

    val inserted = sql.query(
      """
      INSERT INTO circle.posts (user_id, image_url, caption, location)
      VALUES ($1::uuid, $2, $3, $4)
      RETURNING id
      """.trimIndent(),
      listOf(userId, primaryUrl, caption.trim(), location.trim())
    )
    val postId = inserted.firstOrNull()?.safeString("id").orEmpty()
    if (postId.isNotBlank()) {
      uploadedUrls.forEachIndexed { index, url ->
        sql.query(
          """
          INSERT INTO circle.post_images (post_id, image_url, sort_order)
          VALUES ($1::uuid, $2, $3)
          """.trimIndent(),
          listOf(postId, url, index)
        )
      }
    }
  }

  suspend fun deletePost(postId: String, userId: String) {
    sql.query(
      "DELETE FROM circle.posts WHERE id = $1::uuid AND user_id = $2::uuid",
      listOf(postId, userId)
    )
  }

  suspend fun toggleLike(userId: String, postId: String, currentlyLiked: Boolean) {
    if (currentlyLiked) {
      sql.query(
        "DELETE FROM circle.likes WHERE user_id = $1::uuid AND post_id = $2::uuid",
        listOf(userId, postId)
      )
    } else {
      sql.query(
        """
        INSERT INTO circle.likes (user_id, post_id)
        VALUES ($1::uuid, $2::uuid)
        ON CONFLICT (user_id, post_id) DO NOTHING
        """.trimIndent(),
        listOf(userId, postId)
      )
    }
  }

  suspend fun toggleSavePost(userId: String, postId: String, currentlySaved: Boolean) {
    if (currentlySaved) {
      sql.query(
        "DELETE FROM circle.saved_posts WHERE user_id = $1::uuid AND post_id = $2::uuid",
        listOf(userId, postId)
      )
    } else {
      sql.query(
        """
        INSERT INTO circle.saved_posts (user_id, post_id)
        VALUES ($1::uuid, $2::uuid)
        ON CONFLICT (user_id, post_id) DO NOTHING
        """.trimIndent(),
        listOf(userId, postId)
      )
    }
  }

  suspend fun fetchComments(postId: String): List<CommentItem> {
    val rows = sql.query(
      """
      SELECT
        c.id,
        c.post_id,
        c.user_id,
        c.content,
        c.created_at,
        u.username,
        u.avatar_url
      FROM circle.comments c
      JOIN circle.users u ON c.user_id = u.id
      WHERE c.post_id = $1::uuid
      ORDER BY c.created_at ASC
      """.trimIndent(),
      listOf(postId)
    )
    return rows.map { row ->
      CommentItem(
        id = row.safeString("id"),
        postId = row.safeString("post_id"),
        userId = row.safeString("user_id"),
        username = row.safeString("username"),
        userAvatarUrl = row.safeString("avatar_url"),
        content = row.safeString("content"),
        createdAt = row.safeString("created_at"),
      )
    }
  }

  suspend fun addComment(userId: String, postId: String, content: String): CommentItem {
    val clean = content.trim()
    require(clean.isNotBlank()) { "Comment cannot be empty" }
    val rows = sql.query(
      """
      WITH inserted AS (
        INSERT INTO circle.comments (post_id, user_id, content)
        VALUES ($1::uuid, $2::uuid, $3)
        RETURNING id, post_id, user_id, content, created_at
      )
      SELECT i.id, i.post_id, i.user_id, i.content, i.created_at, u.username, u.avatar_url
      FROM inserted i
      JOIN circle.users u ON i.user_id = u.id
      """.trimIndent(),
      listOf(postId, userId, clean)
    )
    val row = rows.first()
    return CommentItem(
      id = row.safeString("id"),
      postId = row.safeString("post_id"),
      userId = row.safeString("user_id"),
      username = row.safeString("username"),
      userAvatarUrl = row.safeString("avatar_url"),
      content = row.safeString("content"),
      createdAt = row.safeString("created_at"),
    )
  }

  suspend fun searchUsers(query: String, currentUserId: String): List<UserSummary> {
    val clean = query.trim().removePrefix("@")
    val pattern = "%$clean%"
    val rows = sql.query(
      """
      SELECT
        u.id,
        u.username,
        u.full_name,
        u.bio,
        u.avatar_url,
        COALESCE(u.last_active_at::text, '') AS last_active_at,
        EXISTS(
          SELECT 1 FROM circle.follows f WHERE f.follower_id = $1::uuid AND f.following_id = u.id
        ) AS is_following
      FROM circle.users u
      WHERE u.id != $1::uuid
        AND (u.username ILIKE $2 OR u.full_name ILIKE $2)
      ORDER BY u.username ASC
      LIMIT 40
      """.trimIndent(),
      listOf(currentUserId, pattern)
    )
    return rows.map { row ->
      UserSummary(
        id = row.safeString("id"),
        username = row.safeString("username"),
        fullName = row.safeString("full_name"),
        bio = row.safeString("bio"),
        avatarUrl = row.safeString("avatar_url"),
        isFollowing = row.safeBool("is_following"),
        lastActiveAt = row.safeString("last_active_at"),
      )
    }
  }

  suspend fun resolveUserIdByUsername(usernameRaw: String): String? {
    val clean = usernameRaw.trim().removePrefix("@").lowercase()
    if (clean.isBlank()) return null
    val rows = sql.query(
      "SELECT id FROM circle.users WHERE LOWER(username) = $1 LIMIT 1",
      listOf(clean)
    )
    return rows.firstOrNull()?.safeString("id")?.ifBlank { null }
  }

  suspend fun fetchFollowList(
    targetUserId: String,
    currentUserId: String,
    tab: FollowListTab,
  ): List<UserSummary> {
    val joinCondition = if (tab == FollowListTab.FOLLOWERS) {
      "JOIN circle.follows f ON u.id = f.follower_id WHERE f.following_id = $1::uuid"
    } else {
      "JOIN circle.follows f ON u.id = f.following_id WHERE f.follower_id = $1::uuid"
    }

    val rows = sql.query(
      """
      SELECT
        u.id,
        u.username,
        u.full_name,
        u.bio,
        u.avatar_url,
        COALESCE(u.last_active_at::text, '') AS last_active_at,
        EXISTS(
          SELECT 1 FROM circle.follows f2 WHERE f2.follower_id = $2::uuid AND f2.following_id = u.id
        ) AS is_following
      FROM circle.users u
      $joinCondition
      ORDER BY f.created_at DESC
      """.trimIndent(),
      listOf(targetUserId, currentUserId)
    )

    return rows.map { row ->
      UserSummary(
        id = row.safeString("id"),
        username = row.safeString("username"),
        fullName = row.safeString("full_name"),
        bio = row.safeString("bio"),
        avatarUrl = row.safeString("avatar_url"),
        isFollowing = row.safeBool("is_following"),
        lastActiveAt = row.safeString("last_active_at"),
      )
    }
  }

  suspend fun toggleFollow(followerId: String, followingId: String, currentlyFollowing: Boolean) {
    if (followerId == followingId) return
    if (currentlyFollowing) {
      sql.query(
        "DELETE FROM circle.follows WHERE follower_id = $1::uuid AND following_id = $2::uuid",
        listOf(followerId, followingId)
      )
    } else {
      sql.query(
        """
        INSERT INTO circle.follows (follower_id, following_id)
        VALUES ($1::uuid, $2::uuid)
        ON CONFLICT (follower_id, following_id) DO NOTHING
        """.trimIndent(),
        listOf(followerId, followingId)
      )
    }
  }

  suspend fun fetchActivity(currentUserId: String): List<ActivityNotification> {
    val rows = sql.query(
      """
      SELECT * FROM (
        SELECT
          'like_' || l.user_id::text || '_' || l.post_id::text AS id,
          'LIKE' AS type,
          u.id AS actor_id,
          u.username AS actor_username,
          u.avatar_url AS actor_avatar_url,
          p.id AS post_id,
          p.image_url AS post_image_url,
          NULL::TEXT AS comment_text,
          l.created_at AS created_at
        FROM circle.likes l
        JOIN circle.posts p ON l.post_id = p.id
        JOIN circle.users u ON l.user_id = u.id
        WHERE p.user_id = $1::uuid AND l.user_id != $1::uuid

        UNION ALL

        SELECT
          'comment_' || c.id::text AS id,
          'COMMENT' AS type,
          u.id AS actor_id,
          u.username AS actor_username,
          u.avatar_url AS actor_avatar_url,
          p.id AS post_id,
          p.image_url AS post_image_url,
          c.content AS comment_text,
          c.created_at AS created_at
        FROM circle.comments c
        JOIN circle.posts p ON c.post_id = p.id
        JOIN circle.users u ON c.user_id = u.id
        WHERE p.user_id = $1::uuid AND c.user_id != $1::uuid

        UNION ALL

        SELECT
          'follow_' || f.follower_id::text AS id,
          'FOLLOW' AS type,
          u.id AS actor_id,
          u.username AS actor_username,
          u.avatar_url AS actor_avatar_url,
          NULL::UUID AS post_id,
          NULL::TEXT AS post_image_url,
          NULL::TEXT AS comment_text,
          f.created_at AS created_at
        FROM circle.follows f
        JOIN circle.users u ON f.follower_id = u.id
        WHERE f.following_id = $1::uuid
      ) activity
      ORDER BY created_at DESC
      LIMIT 50
      """.trimIndent(),
      listOf(currentUserId)
    )

    return rows.map { row ->
      val type = when (row.safeString("type")) {
        "COMMENT" -> ActivityType.COMMENT
        "FOLLOW" -> ActivityType.FOLLOW
        else -> ActivityType.LIKE
      }
      ActivityNotification(
        id = row.safeString("id"),
        type = type,
        actorId = row.safeString("actor_id"),
        actorUsername = row.safeString("actor_username"),
        actorAvatarUrl = row.safeString("actor_avatar_url"),
        postId = row.safeNullableString("post_id"),
        postImageUrl = row.safeNullableString("post_image_url"),
        commentText = row.safeNullableString("comment_text"),
        createdAt = row.safeString("created_at"),
      )
    }
  }

  suspend fun fetchUserProfile(targetUserId: String, currentUserId: String): UserProfile {
    val userRows = sql.query(
      """
      SELECT
        u.id,
        u.username,
        u.full_name,
        u.email,
        u.bio,
        u.avatar_url,
        (SELECT COUNT(*) FROM circle.posts p WHERE p.user_id = u.id) AS post_count,
        (SELECT COUNT(*) FROM circle.follows f WHERE f.following_id = u.id) AS follower_count,
        (SELECT COUNT(*) FROM circle.follows f WHERE f.follower_id = u.id) AS following_count,
        EXISTS(
          SELECT 1 FROM circle.follows f WHERE f.follower_id = $2::uuid AND f.following_id = u.id
        ) AS is_following
      FROM circle.users u
      WHERE u.id = $1::uuid
      LIMIT 1
      """.trimIndent(),
      listOf(targetUserId, currentUserId)
    )
    val userRow = userRows.firstOrNull()
      ?: throw IllegalStateException("User not found")

    val postRows = sql.query(
      """
      SELECT
        p.id,
        p.user_id,
        p.image_url,
        COALESCE(
          (SELECT json_agg(pi.image_url ORDER BY pi.sort_order ASC) FROM circle.post_images pi WHERE pi.post_id = p.id),
          json_build_array(p.image_url)
        ) AS image_urls,
        p.caption,
        p.location,
        p.created_at,
        u.username,
        u.full_name,
        u.avatar_url,
        (SELECT COUNT(*) FROM circle.likes l WHERE l.post_id = p.id) AS like_count,
        (SELECT COUNT(*) FROM circle.comments c WHERE c.post_id = p.id) AS comment_count,
        EXISTS(
          SELECT 1 FROM circle.likes l2 WHERE l2.post_id = p.id AND l2.user_id = $2::uuid
        ) AS is_liked,
        EXISTS(
          SELECT 1 FROM circle.saved_posts sp WHERE sp.post_id = p.id AND sp.user_id = $2::uuid
        ) AS is_saved
      FROM circle.posts p
      JOIN circle.users u ON p.user_id = u.id
      WHERE p.user_id = $1::uuid
      ORDER BY p.created_at DESC
      """.trimIndent(),
      listOf(targetUserId, currentUserId)
    )

    val savedRows = if (targetUserId == currentUserId) {
      sql.query(
        """
        SELECT
          p.id,
          p.user_id,
          p.image_url,
          COALESCE(
            (SELECT json_agg(pi.image_url ORDER BY pi.sort_order ASC) FROM circle.post_images pi WHERE pi.post_id = p.id),
            json_build_array(p.image_url)
          ) AS image_urls,
          p.caption,
          p.location,
          p.created_at,
          u.username,
          u.full_name,
          u.avatar_url,
          (SELECT COUNT(*) FROM circle.likes l WHERE l.post_id = p.id) AS like_count,
          (SELECT COUNT(*) FROM circle.comments c WHERE c.post_id = p.id) AS comment_count,
          EXISTS(
            SELECT 1 FROM circle.likes l2 WHERE l2.post_id = p.id AND l2.user_id = $1::uuid
          ) AS is_liked,
          TRUE AS is_saved
        FROM circle.saved_posts sp
        JOIN circle.posts p ON sp.post_id = p.id
        JOIN circle.users u ON p.user_id = u.id
        WHERE sp.user_id = $1::uuid
        ORDER BY sp.created_at DESC
        """.trimIndent(),
        listOf(currentUserId)
      )
    } else {
      emptyList()
    }

    return UserProfile(
      id = userRow.safeString("id"),
      username = userRow.safeString("username"),
      fullName = userRow.safeString("full_name"),
      email = userRow.safeString("email"),
      bio = userRow.safeString("bio"),
      avatarUrl = userRow.safeString("avatar_url"),
      postCount = userRow.safeInt("post_count"),
      followerCount = userRow.safeInt("follower_count"),
      followingCount = userRow.safeInt("following_count"),
      isFollowing = userRow.safeBool("is_following"),
      posts = postRows.map(::mapPostRow),
      savedPosts = savedRows.map(::mapPostRow),
    )
  }

  suspend fun updateProfile(
    userId: String,
    fullName: String,
    usernameRaw: String,
    bio: String,
    newAvatarUri: Uri?,
    currentAvatarUrl: String,
  ): UserSession {
    val cleanUsername = usernameRaw.trim().removePrefix("@").lowercase()
    val cleanFullName = fullName.trim()
    require(cleanFullName.isNotBlank()) { "Full name cannot be empty" }
    require(cleanUsername.length in 3..30) { "Username must be 3–30 characters" }
    require(cleanUsername.matches(Regex("^[a-z0-9._]+$"))) {
      "Username can only contain letters, numbers, dots, and underscores"
    }

    val dupRows = sql.query(
      "SELECT id FROM circle.users WHERE LOWER(username) = $1 AND id != $2::uuid LIMIT 1",
      listOf(cleanUsername, userId)
    )
    if (dupRows.isNotEmpty()) {
      throw IllegalArgumentException("Username @$cleanUsername is already taken")
    }

    val finalAvatarUrl = if (newAvatarUri != null) {
      uploader.uploadImage(newAvatarUri)
    } else {
      currentAvatarUrl
    }

    val updated = sql.query(
      """
      UPDATE circle.users
      SET full_name = $1, username = $2, bio = $3, avatar_url = $4
      WHERE id = $5::uuid
      RETURNING id, username, full_name, avatar_url
      """.trimIndent(),
      listOf(cleanFullName, cleanUsername, bio.trim(), finalAvatarUrl, userId)
    )
    val row = updated.first()
    val session = UserSession(
      id = row.safeString("id"),
      username = row.safeString("username"),
      fullName = row.safeString("full_name"),
      avatarUrl = row.safeString("avatar_url"),
    )
    sessionManager.saveSession(session)
    return session
  }

  suspend fun fetchConversations(currentUserId: String): List<ConversationPreview> {
    updateHeartbeat(currentUserId)
    val rows = sql.query(
      """
      SELECT
        c.id AS conversation_id,
        c.updated_at,
        other_u.id AS other_user_id,
        other_u.username AS other_username,
        other_u.full_name AS other_full_name,
        other_u.avatar_url AS other_avatar_url,
        COALESCE(other_u.last_active_at::text, '') AS other_last_active_at,
        last_m.text_content AS last_message_text,
        last_m.image_url AS last_message_image_url,
        last_m.shared_post_id AS last_message_shared_post_id,
        last_m.sender_id AS last_message_sender_id,
        last_m.created_at AS last_message_time,
        (
          SELECT COUNT(*) FROM circle.messages um
          WHERE um.conversation_id = c.id
            AND um.sender_id != $1::uuid
            AND um.is_read = FALSE
        ) AS unread_count
      FROM circle.conversations c
      JOIN circle.conversation_participants self_cp
        ON c.id = self_cp.conversation_id AND self_cp.user_id = $1::uuid
      JOIN circle.conversation_participants other_cp
        ON c.id = other_cp.conversation_id AND other_cp.user_id != $1::uuid
      JOIN circle.users other_u ON other_cp.user_id = other_u.id
      LEFT JOIN LATERAL (
        SELECT m.text_content, m.image_url, m.shared_post_id, m.sender_id, m.created_at
        FROM circle.messages m
        WHERE m.conversation_id = c.id
        ORDER BY m.created_at DESC
        LIMIT 1
      ) last_m ON TRUE
      ORDER BY c.updated_at DESC
      """.trimIndent(),
      listOf(currentUserId)
    )
    return rows.map { row ->
      ConversationPreview(
        conversationId = row.safeString("conversation_id"),
        otherUserId = row.safeString("other_user_id"),
        otherUsername = row.safeString("other_username"),
        otherFullName = row.safeString("other_full_name"),
        otherAvatarUrl = row.safeString("other_avatar_url"),
        otherLastActiveAt = row.safeString("other_last_active_at"),
        lastMessageText = row.safeNullableString("last_message_text"),
        lastMessageImageUrl = row.safeNullableString("last_message_image_url"),
        lastMessageSharedPostId = row.safeNullableString("last_message_shared_post_id"),
        lastMessageSenderId = row.safeNullableString("last_message_sender_id"),
        lastMessageTime = row.safeNullableString("last_message_time"),
        updatedAt = row.safeString("updated_at"),
        unreadCount = row.safeInt("unread_count"),
      )
    }
  }

  suspend fun fetchUnreadMessageCount(currentUserId: String): Int {
    val rows = sql.query(
      """
      SELECT COUNT(*) AS cnt
      FROM circle.messages m
      JOIN circle.conversation_participants cp
        ON m.conversation_id = cp.conversation_id
      WHERE cp.user_id = $1::uuid
        AND m.sender_id != $1::uuid
        AND m.is_read = FALSE
      """.trimIndent(),
      listOf(currentUserId)
    )
    return rows.firstOrNull()?.safeInt("cnt") ?: 0
  }

  suspend fun fetchUserLastActive(userId: String): String {
    val rows = sql.query(
      "SELECT COALESCE(last_active_at::text, '') AS last_active_at FROM circle.users WHERE id = $1::uuid LIMIT 1",
      listOf(userId)
    )
    return rows.firstOrNull()?.safeString("last_active_at").orEmpty()
  }

  suspend fun getOrCreateConversation(currentUserId: String, otherUserId: String): String {
    val existing = sql.query(
      """
      SELECT cp1.conversation_id
      FROM circle.conversation_participants cp1
      JOIN circle.conversation_participants cp2
        ON cp1.conversation_id = cp2.conversation_id
      WHERE cp1.user_id = $1::uuid AND cp2.user_id = $2::uuid
      LIMIT 1
      """.trimIndent(),
      listOf(currentUserId, otherUserId)
    )
    if (existing.isNotEmpty()) {
      return existing.first().safeString("conversation_id")
    }

    val created = sql.query("INSERT INTO circle.conversations DEFAULT VALUES RETURNING id")
    val convId = created.first().safeString("id")
    sql.query(
      """
      INSERT INTO circle.conversation_participants (conversation_id, user_id)
      VALUES ($1::uuid, $2::uuid), ($1::uuid, $3::uuid)
      ON CONFLICT DO NOTHING
      """.trimIndent(),
      listOf(convId, currentUserId, otherUserId)
    )
    return convId
  }

  suspend fun fetchMessages(conversationId: String): List<ChatMessage> {
    val rows = sql.query(
      """
      SELECT
        m.id,
        m.conversation_id,
        m.sender_id,
        m.text_content,
        m.image_url,
        m.shared_post_id,
        m.is_read,
        m.created_at,
        sp.image_url AS shared_post_image_url,
        sp.caption AS shared_post_caption,
        spu.username AS shared_post_author_username,
        spu.avatar_url AS shared_post_author_avatar_url,
        (SELECT COUNT(*) FROM circle.post_images pi WHERE pi.post_id = sp.id) AS shared_post_photo_count
      FROM circle.messages m
      LEFT JOIN circle.posts sp ON m.shared_post_id = sp.id
      LEFT JOIN circle.users spu ON sp.user_id = spu.id
      WHERE m.conversation_id = $1::uuid
      ORDER BY m.created_at ASC
      """.trimIndent(),
      listOf(conversationId)
    )
    return rows.map { row ->
      val sharedPostId = row.safeNullableString("shared_post_id")
      val sharedPost = if (!sharedPostId.isNullOrBlank()) {
        SharedPostPreview(
          postId = sharedPostId,
          authorUsername = row.safeString("shared_post_author_username", "friend"),
          authorAvatarUrl = row.safeString("shared_post_author_avatar_url"),
          imageUrl = row.safeString("shared_post_image_url"),
          caption = row.safeString("shared_post_caption"),
          photoCount = row.safeInt("shared_post_photo_count", 1).coerceAtLeast(1),
        )
      } else {
        null
      }

      ChatMessage(
        id = row.safeString("id"),
        conversationId = row.safeString("conversation_id"),
        senderId = row.safeString("sender_id"),
        textContent = row.safeNullableString("text_content"),
        imageUrl = row.safeNullableString("image_url"),
        sharedPost = sharedPost,
        isRead = row.safeBool("is_read"),
        createdAt = row.safeString("created_at"),
      )
    }
  }

  suspend fun markMessagesRead(conversationId: String, currentUserId: String) {
    sql.query(
      """
      UPDATE circle.messages
      SET is_read = TRUE
      WHERE conversation_id = $1::uuid
        AND sender_id != $2::uuid
        AND is_read = FALSE
      """.trimIndent(),
      listOf(conversationId, currentUserId)
    )
  }

  suspend fun sendTextMessage(conversationId: String, senderId: String, text: String) {
    val clean = text.trim()
    require(clean.isNotBlank()) { "Message cannot be empty" }
    sql.query(
      """
      INSERT INTO circle.messages (conversation_id, sender_id, text_content, image_url)
      VALUES ($1::uuid, $2::uuid, $3, NULL)
      """.trimIndent(),
      listOf(conversationId, senderId, clean)
    )
    sql.query(
      "UPDATE circle.conversations SET updated_at = NOW() WHERE id = $1::uuid",
      listOf(conversationId)
    )
  }

  suspend fun sendImageMessage(conversationId: String, senderId: String, imageUri: Uri) {
    val imageUrl = uploader.uploadImage(imageUri)
    sql.query(
      """
      INSERT INTO circle.messages (conversation_id, sender_id, text_content, image_url)
      VALUES ($1::uuid, $2::uuid, NULL, $3)
      """.trimIndent(),
      listOf(conversationId, senderId, imageUrl)
    )
    sql.query(
      "UPDATE circle.conversations SET updated_at = NOW() WHERE id = $1::uuid",
      listOf(conversationId)
    )
  }

  suspend fun sharePostToDm(
    currentUserId: String,
    targetUserId: String,
    postId: String,
    note: String = "",
  ): String {
    val convId = getOrCreateConversation(currentUserId, targetUserId)
    val cleanNote = note.trim().ifBlank { null }
    sql.query(
      """
      INSERT INTO circle.messages (conversation_id, sender_id, text_content, image_url, shared_post_id)
      VALUES ($1::uuid, $2::uuid, $3, NULL, $4::uuid)
      """.trimIndent(),
      listOf(convId, currentUserId, cleanNote, postId)
    )
    sql.query(
      "UPDATE circle.conversations SET updated_at = NOW() WHERE id = $1::uuid",
      listOf(convId)
    )
    return convId
  }
}
