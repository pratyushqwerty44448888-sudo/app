package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.model.AccentPalette
import com.example.data.model.FollowListTab
import com.example.data.model.PostItem
import com.example.data.model.ThemeMode
import com.example.data.model.UserSession
import com.example.data.model.UserSummary
import com.example.ui.components.CommentsBottomSheet
import com.example.ui.components.PostCard
import com.example.ui.components.SharePostBottomSheet
import com.example.ui.screens.ActivityScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatThreadScreen
import com.example.ui.screens.CreatePostScreen
import com.example.ui.screens.ExploreSearchScreen
import com.example.ui.screens.FollowListScreen
import com.example.ui.screens.HomeFeedScreen
import com.example.ui.screens.InboxScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.StoryViewerScreen
import com.example.ui.theme.CircleTheme
import com.example.ui.viewmodel.AppContainer
import com.example.ui.viewmodel.AppViewModelFactory
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.ChatViewModel
import com.example.ui.viewmodel.SocialViewModel
import kotlinx.coroutines.flow.merge

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      CircleAppRoot()
    }
  }
}

private object Routes {
  const val HOME = "home"
  const val EXPLORE = "explore"
  const val CREATE = "create"
  const val ACTIVITY = "activity"
  const val MY_PROFILE = "my_profile"
  const val USER_PROFILE = "user_profile/{userId}"
  const val FOLLOW_LIST = "follow_list/{userId}/{tab}"
  const val STORY_VIEWER = "story_viewer/{groupIndex}"
  const val POST_DETAIL = "post_detail/{postId}"
  const val INBOX = "inbox"
  const val CHAT = "chat/{conversationId}/{otherUserId}"

  fun userProfile(userId: String) = "user_profile/$userId"
  fun followList(userId: String, tab: FollowListTab) = "follow_list/$userId/${tab.name}"
  fun storyViewer(groupIndex: Int) = "story_viewer/$groupIndex"
  fun postDetail(postId: String) = "post_detail/$postId"
  fun chat(conversationId: String, otherUserId: String) = "chat/$conversationId/$otherUserId"
}

private data class BottomTab(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

private val bottomTabs = listOf(
  BottomTab(Routes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
  BottomTab(Routes.EXPLORE, "Search", Icons.Filled.Search, Icons.Outlined.Search, "nav_explore"),
  BottomTab(Routes.CREATE, "Create", Icons.Filled.AddBox, Icons.Outlined.AddBox, "nav_create"),
  BottomTab(Routes.INBOX, "Messages", Icons.AutoMirrored.Filled.Chat, Icons.AutoMirrored.Outlined.Chat, "nav_messages"),
  BottomTab(Routes.MY_PROFILE, "Profile", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile"),
)

@Composable
fun CircleAppRoot() {
  val context = LocalContext.current
  val factory = remember(context) {
    AppViewModelFactory(AppContainer.getRepository(context))
  }
  val authViewModel: AuthViewModel = viewModel(factory = factory)
  val socialViewModel: SocialViewModel = viewModel(factory = factory)
  val chatViewModel: ChatViewModel = viewModel(factory = factory)

  val session by authViewModel.session.collectAsStateWithLifecycle()
  val authUiState by authViewModel.uiState.collectAsStateWithLifecycle()
  val themeMode by authViewModel.themeMode.collectAsStateWithLifecycle()
  val accentPalette by authViewModel.accentPalette.collectAsStateWithLifecycle()

  val isDark = when (themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
  }

  CircleTheme(darkTheme = isDark, accentPalette = accentPalette) {
    val activeSession = session
    if (activeSession == null) {
      AuthScreen(
        uiState = authUiState,
        onLogin = authViewModel::login,
        onSignUp = authViewModel::signUp,
        onClearError = authViewModel::clearError,
      )
    } else {
      CircleMainShell(
        session = activeSession,
        themeMode = themeMode,
        accentPalette = accentPalette,
        socialViewModel = socialViewModel,
        chatViewModel = chatViewModel,
        onThemeChange = authViewModel::setThemeMode,
        onAccentPaletteChange = authViewModel::setAccentPalette,
        onLogout = authViewModel::logout,
      )
    }
  }
}

@Composable
private fun CircleMainShell(
  session: UserSession,
  themeMode: ThemeMode,
  accentPalette: AccentPalette,
  socialViewModel: SocialViewModel,
  chatViewModel: ChatViewModel,
  onThemeChange: (ThemeMode) -> Unit,
  onAccentPaletteChange: (AccentPalette) -> Unit,
  onLogout: () -> Unit,
) {
  val navController = rememberNavController()
  val socialState by socialViewModel.uiState.collectAsStateWithLifecycle()
  val chatState by chatViewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(session.id) {
    socialViewModel.refreshHome(session.id)
  }

  LaunchedEffect(Unit) {
    merge(socialViewModel.toastEvents, chatViewModel.toastEvents).collect { message ->
      snackbarHostState.showSnackbar(message)
    }
  }

  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination = navBackStackEntry?.destination
  val currentRoute = currentDestination?.route
  val showChrome = currentRoute in setOf(
    Routes.HOME,
    Routes.EXPLORE,
    Routes.CREATE,
    Routes.INBOX,
    Routes.MY_PROFILE,
  )

  fun navigateToTab(route: String) {
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) {
        saveState = true
      }
      launchSingleTop = true
      restoreState = true
    }
  }

  fun openUserProfile(userId: String) {
    if (userId == session.id) {
      navigateToTab(Routes.MY_PROFILE)
    } else {
      navController.navigate(Routes.userProfile(userId))
    }
  }

  fun openMentionedUser(username: String) {
    socialViewModel.resolveUsernameAndNavigate(username) { userId ->
      openUserProfile(userId)
    }
  }

  fun openChatWith(otherUser: UserSummary) {
    chatViewModel.openChatWithUser(session.id, otherUser) { convId ->
      navController.navigate(Routes.chat(convId, otherUser.id))
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavigationRail = maxWidth >= 600.dp

    Scaffold(
      containerColor = MaterialTheme.colorScheme.background,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      bottomBar = {
        if (showChrome && !useNavigationRail) {
          Column {
            HorizontalDivider(
              thickness = 0.5.dp,
              color = MaterialTheme.colorScheme.outlineVariant,
            )
            NavigationBar(
              containerColor = MaterialTheme.colorScheme.background,
              tonalElevation = 0.dp,
            ) {
              bottomTabs.forEach { tab ->
                val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                NavigationBarItem(
                  selected = selected,
                  onClick = { navigateToTab(tab.route) },
                  icon = {
                    TabIconWithBadge(
                      tab = tab,
                      selected = selected,
                      unreadDmCount = socialState.unreadDmCount,
                    )
                  },
                  label = {
                    Text(
                      text = tab.label,
                      style = MaterialTheme.typography.labelSmall,
                      maxLines = 1,
                    )
                  },
                  alwaysShowLabel = true,
                  colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    indicatorColor = MaterialTheme.colorScheme.surfaceVariant,
                  ),
                  modifier = Modifier.testTag(tab.testTag),
                )
              }
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding)
      ) {
        if (showChrome && useNavigationRail) {
          NavigationRail(
            containerColor = MaterialTheme.colorScheme.background,
          ) {
            bottomTabs.forEach { tab ->
              val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
              NavigationRailItem(
                selected = selected,
                onClick = { navigateToTab(tab.route) },
                icon = {
                  TabIconWithBadge(
                    tab = tab,
                    selected = selected,
                    unreadDmCount = socialState.unreadDmCount,
                  )
                },
                label = { Text(tab.label) },
                modifier = Modifier.testTag("${tab.testTag}_rail"),
              )
            }
          }
        }

        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight(),
          contentAlignment = Alignment.TopCenter,
        ) {
          NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier
              .fillMaxSize()
              .then(
                if (currentRoute == Routes.STORY_VIEWER) Modifier else Modifier.widthIn(max = 680.dp)
              ),
          ) {
            composable(Routes.HOME) {
              HomeFeedScreen(
                session = session,
                uiState = socialState,
                onRefresh = { socialViewModel.refreshHome(session.id) },
                onFilterChange = { filter -> socialViewModel.setFeedFilter(session.id, filter) },
                onUploadStory = { uri -> socialViewModel.uploadStory(session.id, uri) },
                onOpenStoryGroup = { idx -> navController.navigate(Routes.storyViewer(idx)) },
                onOpenActivity = { navController.navigate(Routes.ACTIVITY) },
                onOpenCreatePost = { navigateToTab(Routes.CREATE) },
                onUserClick = ::openUserProfile,
                onMentionClick = ::openMentionedUser,
                onLikeToggle = { postId -> socialViewModel.toggleLike(session.id, postId) },
                onDoubleTapLike = { postId ->
                  socialViewModel.toggleLike(session.id, postId, forceLikeOnly = true)
                },
                onOpenComments = { postId -> socialViewModel.openComments(postId) },
                onSharePost = { post -> socialViewModel.openShareSheet(post, session.id) },
                onSaveToggle = { postId -> socialViewModel.toggleSavePost(session.id, postId) },
                onDeletePost = { postId -> socialViewModel.deletePost(session.id, postId) },
              )
            }

            composable(Routes.EXPLORE) {
              ExploreSearchScreen(
                currentUserId = session.id,
                uiState = socialState,
                onSearchQueryChange = { q -> socialViewModel.updateSearchQuery(session.id, q) },
                onToggleFollow = { targetId -> socialViewModel.toggleFollowUser(session.id, targetId) },
                onOpenUserProfile = ::openUserProfile,
                onOpenPostDetail = { post -> navController.navigate(Routes.postDetail(post.id)) },
              )
            }

            composable(Routes.CREATE) {
              CreatePostScreen(
                isUploading = socialState.isCreatingPost,
                onPublishPost = { uris, caption, location ->
                  socialViewModel.createPost(session.id, uris, caption, location) {
                    navigateToTab(Routes.HOME)
                  }
                },
              )
            }

            composable(Routes.ACTIVITY) {
              ActivityScreen(
                currentUserId = session.id,
                uiState = socialState,
                onBack = { navController.popBackStack() },
                onRefresh = { socialViewModel.loadActivity(session.id) },
                onOpenUserProfile = ::openUserProfile,
                onOpenPost = { postId -> navController.navigate(Routes.postDetail(postId)) },
              )
            }

            composable(Routes.MY_PROFILE) {
              ProfileScreen(
                targetUserId = session.id,
                currentUserId = session.id,
                uiState = socialState,
                themeMode = themeMode,
                accentPalette = accentPalette,
                showBackArrow = false,
                onBack = {},
                onLoadProfile = { socialViewModel.loadProfile(session.id, session.id) },
                onToggleFollow = {},
                onOpenMessage = {},
                onOpenFollowList = { tab ->
                  navController.navigate(Routes.followList(session.id, tab))
                },
                onUpdateProfile = { fullName, username, bio, newUri, currentAvatar, onDone ->
                  socialViewModel.updateProfile(
                    userId = session.id,
                    fullName = fullName,
                    username = username,
                    bio = bio,
                    newAvatarUri = newUri,
                    currentAvatarUrl = currentAvatar,
                    onSuccess = onDone,
                  )
                },
                onOpenPostDetail = { post -> navController.navigate(Routes.postDetail(post.id)) },
                onThemeChange = onThemeChange,
                onAccentPaletteChange = onAccentPaletteChange,
                onLogout = onLogout,
              )
            }

            composable(
              route = Routes.USER_PROFILE,
              arguments = listOf(navArgument("userId") { type = NavType.StringType }),
            ) { backStackEntry ->
              val targetUserId = backStackEntry.arguments?.getString("userId").orEmpty()
              ProfileScreen(
                targetUserId = targetUserId,
                currentUserId = session.id,
                uiState = socialState,
                themeMode = themeMode,
                accentPalette = accentPalette,
                showBackArrow = true,
                onBack = { navController.popBackStack() },
                onLoadProfile = { socialViewModel.loadProfile(targetUserId, session.id) },
                onToggleFollow = { socialViewModel.toggleFollowUser(session.id, targetUserId) },
                onOpenMessage = ::openChatWith,
                onOpenFollowList = { tab ->
                  navController.navigate(Routes.followList(targetUserId, tab))
                },
                onUpdateProfile = { _, _, _, _, _, _ -> },
                onOpenPostDetail = { post -> navController.navigate(Routes.postDetail(post.id)) },
                onThemeChange = onThemeChange,
                onAccentPaletteChange = onAccentPaletteChange,
                onLogout = onLogout,
              )
            }

            composable(
              route = Routes.FOLLOW_LIST,
              arguments = listOf(
                navArgument("userId") { type = NavType.StringType },
                navArgument("tab") { type = NavType.StringType },
              ),
            ) { backStackEntry ->
              val targetUserId = backStackEntry.arguments?.getString("userId").orEmpty()
              val tabName = backStackEntry.arguments?.getString("tab").orEmpty()
              val initialTab = runCatching { FollowListTab.valueOf(tabName) }
                .getOrDefault(FollowListTab.FOLLOWERS)

              FollowListScreen(
                targetUserId = targetUserId,
                currentUserId = session.id,
                initialTab = initialTab,
                uiState = socialState,
                onLoadTab = { tab -> socialViewModel.loadFollowList(targetUserId, session.id, tab) },
                onBack = { navController.popBackStack() },
                onOpenUserProfile = ::openUserProfile,
                onToggleFollow = { userId -> socialViewModel.toggleFollowUser(session.id, userId) },
              )
            }

            composable(
              route = Routes.STORY_VIEWER,
              arguments = listOf(navArgument("groupIndex") { type = NavType.IntType }),
            ) { backStackEntry ->
              val idx = backStackEntry.arguments?.getInt("groupIndex") ?: 0
              StoryViewerScreen(
                storyGroups = socialState.storyGroups,
                initialGroupIndex = idx,
                onClose = { navController.popBackStack() },
              )
            }

            composable(
              route = Routes.POST_DETAIL,
              arguments = listOf(navArgument("postId") { type = NavType.StringType }),
            ) { backStackEntry ->
              val postId = backStackEntry.arguments?.getString("postId").orEmpty()
              LaunchedEffect(postId) {
                socialViewModel.loadPostDetail(postId, session.id)
              }
              val post = socialState.activePostDetail?.takeIf { it.id == postId }
                ?: socialState.feedPosts.find { it.id == postId }
                ?: socialState.activeProfile?.posts?.find { it.id == postId }
                ?: socialState.activeProfile?.savedPosts?.find { it.id == postId }

              PostDetailScreen(
                post = post,
                isLoading = socialState.isPostDetailLoading && post == null,
                currentUserId = session.id,
                onBack = { navController.popBackStack() },
                onUserClick = ::openUserProfile,
                onMentionClick = ::openMentionedUser,
                onLikeToggle = { socialViewModel.toggleLike(session.id, postId) },
                onDoubleTapLike = {
                  socialViewModel.toggleLike(session.id, postId, forceLikeOnly = true)
                },
                onOpenComments = { socialViewModel.openComments(postId) },
                onSharePost = { targetPost -> socialViewModel.openShareSheet(targetPost, session.id) },
                onSaveToggle = { socialViewModel.toggleSavePost(session.id, postId) },
                onDeletePost = {
                  socialViewModel.deletePost(session.id, postId) {
                    navController.popBackStack()
                  }
                },
              )
            }

            composable(Routes.INBOX) {
              InboxScreen(
                currentUserId = session.id,
                currentUsername = session.username,
                uiState = chatState,
                showBackArrow = false,
                onBack = {},
                onRefresh = {
                  chatViewModel.refreshInbox(session.id)
                  socialViewModel.refreshUnreadCount(session.id)
                },
                onSearchFriends = { q -> chatViewModel.searchFriendsForChat(session.id, q) },
                onOpenConversation = { conv ->
                  val other = UserSummary(
                    id = conv.otherUserId,
                    username = conv.otherUsername,
                    fullName = conv.otherFullName,
                    avatarUrl = conv.otherAvatarUrl,
                    lastActiveAt = conv.otherLastActiveAt,
                  )
                  chatViewModel.openChatWithUser(session.id, other) { convId ->
                    navController.navigate(Routes.chat(convId, other.id))
                  }
                },
                onStartNewChatWithUser = ::openChatWith,
              )
            }

            composable(
              route = Routes.CHAT,
              arguments = listOf(
                navArgument("conversationId") { type = NavType.StringType },
                navArgument("otherUserId") { type = NavType.StringType },
              ),
            ) { backStackEntry ->
              val convId = backStackEntry.arguments?.getString("conversationId").orEmpty()
              val otherId = backStackEntry.arguments?.getString("otherUserId").orEmpty()
              val fallbackOther = chatState.conversations
                .find { it.conversationId == convId }
                ?.let {
                  UserSummary(
                    id = it.otherUserId,
                    username = it.otherUsername,
                    fullName = it.otherFullName,
                    avatarUrl = it.otherAvatarUrl,
                    lastActiveAt = it.otherLastActiveAt,
                  )
                }

              ChatThreadScreen(
                conversationId = convId,
                currentUserId = session.id,
                otherUser = chatState.otherUser?.takeIf { it.id == otherId } ?: fallbackOther,
                uiState = chatState,
                onStartPolling = {
                  chatViewModel.startPollingThread(
                    conversationId = convId,
                    currentUserId = session.id,
                    otherUser = chatState.otherUser?.takeIf { it.id == otherId } ?: fallbackOther,
                  )
                },
                onStopPolling = {
                  chatViewModel.stopPollingThread()
                  socialViewModel.refreshUnreadCount(session.id)
                },
                onBack = { navController.popBackStack() },
                onOpenOtherProfile = ::openUserProfile,
                onOpenSharedPost = { sharedPostId ->
                  navController.navigate(Routes.postDetail(sharedPostId))
                },
                onSendText = { text ->
                  chatViewModel.sendTextMessage(convId, session.id, text)
                },
                onSendImage = { uri ->
                  chatViewModel.sendImageMessage(convId, session.id, uri)
                },
              )
            }
          }
        }
      }
    }
  }

  if (socialState.activeCommentsPostId != null) {
    CommentsBottomSheet(
      comments = socialState.comments,
      isLoading = socialState.isCommentsLoading,
      isSending = socialState.isSendingComment,
      onDismiss = socialViewModel::closeComments,
      onSendComment = { text -> socialViewModel.addComment(session.id, text) },
      onUserClick = { userId ->
        socialViewModel.closeComments()
        openUserProfile(userId)
      },
      onMentionClick = { username ->
        socialViewModel.closeComments()
        openMentionedUser(username)
      },
    )
  }

  socialState.shareSheetPost?.let { postToShare ->
    SharePostBottomSheet(
      post = postToShare,
      friends = socialState.shareFriends,
      isLoadingFriends = socialState.isShareFriendsLoading,
      isSharing = socialState.isSharingPost,
      onDismiss = socialViewModel::closeShareSheet,
      onSendToFriend = { friend, note ->
        socialViewModel.sharePostToFriend(session.id, friend, note)
      },
    )
  }
}

@Composable
private fun TabIconWithBadge(
  tab: BottomTab,
  selected: Boolean,
  unreadDmCount: Int,
) {
  val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
  if (tab.route == Routes.INBOX && unreadDmCount > 0) {
    BadgedBox(
      badge = {
        Badge(containerColor = MaterialTheme.colorScheme.error) {
          Text(
            text = if (unreadDmCount > 9) "9+" else unreadDmCount.toString(),
            color = MaterialTheme.colorScheme.onError,
          )
        }
      }
    ) {
      Icon(
        imageVector = icon,
        contentDescription = tab.label,
      )
    }
  } else {
    Icon(
      imageVector = icon,
      contentDescription = tab.label,
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PostDetailScreen(
  post: PostItem?,
  isLoading: Boolean,
  currentUserId: String,
  onBack: () -> Unit,
  onUserClick: (String) -> Unit,
  onMentionClick: (String) -> Unit,
  onLikeToggle: () -> Unit,
  onDoubleTapLike: () -> Unit,
  onOpenComments: () -> Unit,
  onSharePost: (PostItem) -> Unit,
  onSaveToggle: () -> Unit,
  onDeletePost: () -> Unit,
) {
  Column(modifier = Modifier.fillMaxSize()) {
    TopAppBar(
      title = {
        Text(
          text = "Post",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )
      },
      navigationIcon = {
        IconButton(
          onClick = onBack,
          modifier = Modifier.testTag("post_detail_back_button"),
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

    when {
      isLoading -> {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator()
        }
      }
      post == null -> {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Text(
            text = "Post is no longer available.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      else -> {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        ) {
          PostCard(
            post = post,
            isOwnPost = post.userId == currentUserId,
            onUserClick = onUserClick,
            onMentionClick = onMentionClick,
            onLikeToggle = onLikeToggle,
            onDoubleTapLike = onDoubleTapLike,
            onCommentClick = onOpenComments,
            onShareClick = { onSharePost(post) },
            onSaveToggle = onSaveToggle,
            onDeletePost = if (post.userId == currentUserId) onDeletePost else null,
          )
        }
      }
    }
  }
}
