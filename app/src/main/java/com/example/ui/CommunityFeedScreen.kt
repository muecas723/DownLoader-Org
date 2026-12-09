package com.example.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.auth.signOutUser
import com.example.auth.upgradeAnonymousWithGoogle
import com.example.data.AppCategory
import com.example.data.AppRemoteConfig
import com.example.data.AvatarPreset
import com.example.data.CodePost
import com.example.data.CodePostValidator
import com.example.data.FeedSortMode
import com.example.data.FeedUiState
import com.example.data.PublicProfile
import com.example.notifications.CommunityNotifications
import com.example.telemetry.CommunityTelemetry
import com.example.ui.components.AdminControlSheet
import com.example.ui.components.BannedAccountBanner
import com.example.ui.components.CodePostCard
import com.example.ui.components.EditProfileSheet
import com.example.ui.components.ForceUpdateBlockingScreen
import com.example.ui.components.HelpGuideSheet
import com.example.ui.components.LiveAnnouncementBanner
import com.example.ui.components.MaintenanceBlockingScreen
import com.example.ui.components.ProfileAvatar
import com.example.ui.components.PublicProfileDialog
import com.example.ui.components.PublishCodeSheet
import com.example.ui.components.VerifiedCreatorCheckmark
import com.example.ui.components.VerifiedCreatorsSheet
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerRedContainer
import com.example.ui.theme.DownloaderOrange
import com.example.ui.theme.DownloaderOrangeBright
import com.example.ui.theme.DownloaderOrangeDeep
import com.example.ui.theme.DownloaderOrangeMuted
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.VerifiedSky
import com.example.ui.theme.VerifiedSkyContainer
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer
import kotlinx.coroutines.launch

@Composable
fun CommunityFeedScreen(
    viewModel: CommunityFeedViewModel,
    userDisplayName: String?,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val sortMode by viewModel.sortMode.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val onlyVerified by viewModel.onlyVerified.collectAsStateWithLifecycle()
    val selectedAuthorFilter by viewModel.selectedAuthorFilter.collectAsStateWithLifecycle()
    val canLoadMore by viewModel.canLoadMore.collectAsStateWithLifecycle()
    val pendingHeartIds by viewModel.pendingHeartIds.collectAsStateWithLifecycle()
    val pendingBookmarkIds by viewModel.pendingBookmarkIds.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
    val bannedUsers by viewModel.bannedUsers.collectAsStateWithLifecycle()

    var showPublishSheet by remember { mutableStateOf(false) }
    var showGuestPublishDialog by remember { mutableStateOf(false) }
    var isUpgradingToGoogle by remember { mutableStateOf(false) }
    var showAdminSheet by remember { mutableStateOf(false) }
    var showProfileSheet by remember { mutableStateOf(false) }
    var showCreatorsSheet by remember { mutableStateOf(false) }
    var showHelpSheet by remember { mutableStateOf(false) }
    var notificationsEnabled by remember {
        mutableStateOf(CommunityNotifications.hasNotificationPermission(context))
    }
    var viewingProfileTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var editingPost by remember { mutableStateOf<CodePost?>(null) }
    var postPendingDelete by remember { mutableStateOf<CodePost?>(null) }
    var postPendingReport by remember { mutableStateOf<CodePost?>(null) }
    var postPendingBan by remember { mutableStateOf<CodePost?>(null) }

    val googleLinkedMsg = stringResource(R.string.snackbar_google_linked)
    val notificationsEnabledMsg = stringResource(R.string.snackbar_notifications_enabled)
    val notificationsDeniedMsg = stringResource(R.string.snackbar_notifications_denied)

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        notificationsEnabled = granted
        CommunityTelemetry.logNotificationsEnabled(granted)
        if (granted) {
            CommunityNotifications.ensureChannel(context)
            CommunityNotifications.subscribeToCommunityTopic()
            scope.launch { snackbarHostState.showSnackbar(notificationsEnabledMsg) }
        } else {
            scope.launch { snackbarHostState.showSnackbar(notificationsDeniedMsg) }
        }
    }

    fun requestPushNotifications() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !CommunityNotifications.hasNotificationPermission(context)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            notificationsEnabled = true
            CommunityNotifications.ensureChannel(context)
            CommunityNotifications.subscribeToCommunityTopic()
            CommunityTelemetry.logNotificationsEnabled(true)
            scope.launch { snackbarHostState.showSnackbar(notificationsEnabledMsg) }
        }
    }

    val publishedMsg = stringResource(R.string.snackbar_post_published)
    val updatedMsg = stringResource(R.string.snackbar_post_updated)
    val deletedMsg = stringResource(R.string.snackbar_post_deleted)
    val bookmarkAddedMsg = stringResource(R.string.snackbar_bookmark_added)
    val bookmarkRemovedMsg = stringResource(R.string.snackbar_bookmark_removed)
    val reportSentMsg = stringResource(R.string.snackbar_report_sent)
    val configSavedMsg = stringResource(R.string.snackbar_config_saved)
    val moderationSavedMsg = stringResource(R.string.snackbar_moderation_saved)
    val userBannedMsg = stringResource(R.string.snackbar_user_banned)
    val userUnbannedMsg = stringResource(R.string.snackbar_user_unbanned)
    val profileSavedMsg = stringResource(R.string.snackbar_profile_saved)
    val creatorVerifiedMsg = stringResource(R.string.snackbar_creator_verified)
    val creatorUnverifiedMsg = stringResource(R.string.snackbar_creator_unverified)
    val errorMsg = stringResource(R.string.snackbar_action_error)

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            val msg = when (event) {
                FeedEvent.PUBLISHED -> publishedMsg
                FeedEvent.UPDATED -> updatedMsg
                FeedEvent.DELETED -> deletedMsg
                FeedEvent.BOOKMARK_ADDED -> bookmarkAddedMsg
                FeedEvent.BOOKMARK_REMOVED -> bookmarkRemovedMsg
                FeedEvent.REPORT_SENT -> reportSentMsg
                FeedEvent.CONFIG_SAVED -> configSavedMsg
                FeedEvent.MODERATION_SAVED -> moderationSavedMsg
                FeedEvent.USER_BANNED -> userBannedMsg
                FeedEvent.USER_UNBANNED -> userUnbannedMsg
                FeedEvent.PROFILE_SAVED -> profileSavedMsg
                FeedEvent.CREATOR_VERIFIED -> creatorVerifiedMsg
                FeedEvent.CREATOR_UNVERIFIED -> creatorUnverifiedMsg
                FeedEvent.ACTION_ERROR -> errorMsg
            }
            snackbarHostState.showSnackbar(msg)
        }
    }

    fun copyRawCode(label: String, code: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, code))
        scope.launch {
            snackbarHostState.showSnackbar(
                context.getString(R.string.snackbar_code_copied, code)
            )
        }
    }

    fun copyDownloaderCode(post: CodePost, isBanned: Boolean) {
        copyRawCode(post.appName, post.downloaderCode)
        if (!isBanned) {
            viewModel.recordCopy(post)
        }
    }

    fun shareDownloaderCode(post: CodePost) {
        CommunityTelemetry.logCodeShared(post.parsedCategory.name)
        val shareText = context.getString(
            R.string.share_text_template,
            post.appName,
            post.downloaderCode,
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, shareText)
            type = "text/plain"
        }
        context.startActivity(Intent.createChooser(sendIntent, null))
    }

    fun openHttpsUrl(url: String) {
        if (!url.startsWith("https://")) return
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            scope.launch { snackbarHostState.showSnackbar(errorMsg) }
        }
    }

    fun openTelegramUrl(url: String) {
        if (url.isBlank() || !CodePostValidator.isValidOptionalTelegramUrl(url)) return
        CommunityTelemetry.logTelegramOpened()
        openHttpsUrl(url)
    }

    fun openCreatorsDirectory() {
        CommunityTelemetry.logCreatorsDirectoryOpened()
        showCreatorsSheet = true
    }

    fun triggerGoogleUpgrade() {
        if (isUpgradingToGoogle) return
        isUpgradingToGoogle = true
        upgradeAnonymousWithGoogle(
            context = context,
            credentialManager = credentialManager,
            onUpgradeSuccess = {
                isUpgradingToGoogle = false
                showGuestPublishDialog = false
                scope.launch { snackbarHostState.showSnackbar(googleLinkedMsg) }
            },
            onUpgradeError = { msg ->
                isUpgradingToGoogle = false
                scope.launch { snackbarHostState.showSnackbar(msg) }
            },
            scope = scope,
            onUpgradeCancelled = {
                isUpgradingToGoogle = false
            },
        )
    }

    fun handlePublishClick() {
        if (viewModel.isAnonymous) {
            showGuestPublishDialog = true
        } else {
            editingPost = null
            showPublishSheet = true
        }
    }

    // Remote Kill Switch & Force Update Gates (Admin always bypasses so they never lock themselves out)
    val successState = uiState as? FeedUiState.Success
    val remoteConfig = successState?.remoteConfig ?: AppRemoteConfig()
    val userBan = if (viewModel.isAdmin) null else successState?.userBan
    val isUserBanned = userBan != null
    val forceUpdateTriggered = remoteConfig.minVersionCode > BuildConfig.VERSION_CODE.toLong()
    val currentUserProfile = successState?.publicProfiles?.get(viewModel.currentUserId)
    val fallbackUserName = userDisplayName?.trim()?.takeIf { it.isNotEmpty() }
        ?: stringResource(R.string.label_community_user)
    val effectiveDisplayName = currentUserProfile?.displayName?.ifBlank { fallbackUserName }
        ?: fallbackUserName
    val effectivePhotoUrl = currentUserProfile?.photoUrl?.takeIf { it.isNotBlank() }
        ?: viewModel.currentUserPhotoUrl

    if (!viewModel.isAdmin && successState != null) {
        if (remoteConfig.maintenanceEnabled) {
            MaintenanceBlockingScreen(
                config = remoteConfig,
                onSignOut = { signOutUser(credentialManager, scope) },
            )
            return
        }
        if (forceUpdateTriggered) {
            ForceUpdateBlockingScreen(
                config = remoteConfig,
                onCopyUpdateCode = { code -> copyRawCode("Downloader Comunitario", code) },
                onOpenUpdateUrl = ::openHttpsUrl,
                onSignOut = { signOutUser(credentialManager, scope) },
            )
            return
        }
    }

    val totalPostCount = successState?.posts?.size

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val isExpanded = maxWidth >= 680.dp

        if (isExpanded) {
            Row(modifier = Modifier.fillMaxSize()) {
                DownloaderNavigationRail(
                    selectedMode = sortMode,
                    isAdmin = viewModel.isAdmin,
                    isAnonymous = viewModel.isAnonymous,
                    isUserBanned = isUserBanned,
                    onSelectMode = viewModel::setSortMode,
                    onPublishClick = ::handlePublishClick,
                    onOpenCreators = ::openCreatorsDirectory,
                    onOpenProfile = { showProfileSheet = true },
                    onOpenHelp = { showHelpSheet = true },
                    onUpgradeGoogle = ::triggerGoogleUpgrade,
                    onOpenAdmin = { showAdminSheet = true },
                    onSignOut = { signOutUser(credentialManager, scope) },
                )

                Scaffold(
                    modifier = Modifier.weight(1f),
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .padding(horizontal = 24.dp),
                    ) {
                        Spacer(modifier = Modifier.height(14.dp))
                        DownloaderTopBar(
                            postCount = totalPostCount,
                            userDisplayName = effectiveDisplayName,
                            userPhotoUrl = effectivePhotoUrl,
                            userAvatarPreset = currentUserProfile?.parsedAvatarPreset ?: AvatarPreset.DOWNLOAD,
                            isAdmin = viewModel.isAdmin,
                            isAnonymous = viewModel.isAnonymous,
                            isUserBanned = isUserBanned,
                            notificationsEnabled = notificationsEnabled,
                            showCompactActions = false,
                            onOpenCreators = ::openCreatorsDirectory,
                            onOpenProfile = { showProfileSheet = true },
                            onRequestNotifications = ::requestPushNotifications,
                            onOpenHelp = { showHelpSheet = true },
                            onUpgradeGoogle = ::triggerGoogleUpgrade,
                            onOpenAdmin = { showAdminSheet = true },
                            onSignOut = { signOutUser(credentialManager, scope) },
                        )
                        StatusBannersStack(
                            isAdmin = viewModel.isAdmin,
                            isAnonymous = viewModel.isAnonymous,
                            isUpgradingToGoogle = isUpgradingToGoogle,
                            remoteConfig = remoteConfig,
                            forceUpdateTriggered = forceUpdateTriggered,
                            userBan = userBan,
                            onUpgradeGoogle = ::triggerGoogleUpgrade,
                            onOpenAdmin = { showAdminSheet = true },
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        DownloaderSearchField(
                            query = searchQuery,
                            onQueryChange = viewModel::setSearchQuery,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            VerifiedFilterChip(
                                selected = onlyVerified,
                                onClick = viewModel::toggleOnlyVerified,
                            )
                            Box(modifier = Modifier.weight(1f)) {
                                CategoryFilterRow(
                                    selectedCategory = selectedCategory,
                                    onSelectCategory = viewModel::setSelectedCategory,
                                )
                            }
                        }
                        val activeAuthor = selectedAuthorFilter
                        if (activeAuthor != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            AuthorFilterBanner(
                                authorName = activeAuthor.second,
                                authorProfile = successState?.publicProfiles?.get(activeAuthor.first),
                                authorVerification = successState?.verifiedCreators?.get(activeAuthor.first),
                                onClear = viewModel::clearAuthorFilter,
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        FeedBody(
                            uiState = uiState,
                            sortMode = sortMode,
                            selectedCategory = selectedCategory,
                            searchQuery = searchQuery,
                            hasExtraFilter = onlyVerified || selectedAuthorFilter != null,
                            canLoadMore = canLoadMore,
                            onLoadMore = viewModel::loadMorePosts,
                            currentUserId = viewModel.currentUserId,
                            isAdmin = viewModel.isAdmin,
                            isAnonymous = viewModel.isAnonymous,
                            isUserBanned = isUserBanned,
                            pendingHeartIds = pendingHeartIds,
                            pendingBookmarkIds = pendingBookmarkIds,
                            useGrid = true,
                            onAuthorClick = { authorId, fallbackName ->
                                viewingProfileTarget = authorId to fallbackName
                            },
                            onCopyCode = { post -> copyDownloaderCode(post, isUserBanned) },
                            onToggleHeart = { post, hearted -> viewModel.toggleHeart(post, hearted) },
                            onToggleBookmark = { post, bookmarked -> viewModel.toggleBookmark(post, bookmarked) },
                            onReportBroken = { post -> postPendingReport = post },
                            onShare = ::shareDownloaderCode,
                            onEdit = { post ->
                                editingPost = post
                                showPublishSheet = true
                            },
                            onDelete = { post -> postPendingDelete = post },
                            onAdminToggleVerify = viewModel::toggleVerified,
                            onAdminTogglePin = viewModel::togglePinned,
                            onAdminClearReports = viewModel::clearPostReports,
                            onAdminBanAuthor = { post -> postPendingBan = post },
                            onPublishFirst = ::handlePublishClick,
                            onRetry = viewModel::retry,
                        )
                    }
                }
            }
        } else {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                floatingActionButton = {
                    if (!isUserBanned) {
                        ExtendedFloatingActionButton(
                            onClick = ::handlePublishClick,
                            containerColor = DownloaderOrange,
                            contentColor = Color.White,
                            shape = MaterialTheme.shapes.large,
                            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                            text = {
                                Text(
                                    text = stringResource(R.string.action_publish_code),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                            },
                            modifier = Modifier.testTag("publish_code_fab"),
                        )
                    }
                },
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(horizontal = 16.dp),
                ) {
                    Spacer(modifier = Modifier.height(6.dp))
                    DownloaderTopBar(
                        postCount = totalPostCount,
                        userDisplayName = effectiveDisplayName,
                        userPhotoUrl = effectivePhotoUrl,
                        userAvatarPreset = currentUserProfile?.parsedAvatarPreset ?: AvatarPreset.DOWNLOAD,
                        isAdmin = viewModel.isAdmin,
                        isAnonymous = viewModel.isAnonymous,
                        isUserBanned = isUserBanned,
                        notificationsEnabled = notificationsEnabled,
                        showCompactActions = true,
                        onOpenCreators = ::openCreatorsDirectory,
                        onOpenProfile = { showProfileSheet = true },
                        onRequestNotifications = ::requestPushNotifications,
                        onOpenHelp = { showHelpSheet = true },
                        onUpgradeGoogle = ::triggerGoogleUpgrade,
                        onOpenAdmin = { showAdminSheet = true },
                        onSignOut = { signOutUser(credentialManager, scope) },
                    )
                    StatusBannersStack(
                        isAdmin = viewModel.isAdmin,
                        isAnonymous = viewModel.isAnonymous,
                        isUpgradingToGoogle = isUpgradingToGoogle,
                        remoteConfig = remoteConfig,
                        forceUpdateTriggered = forceUpdateTriggered,
                        userBan = userBan,
                        onUpgradeGoogle = ::triggerGoogleUpgrade,
                        onOpenAdmin = { showAdminSheet = true },
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    DownloaderSearchField(
                        query = searchQuery,
                        onQueryChange = viewModel::setSearchQuery,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SortChipsRow(
                        selectedMode = sortMode,
                        onlyVerified = onlyVerified,
                        onSelectMode = viewModel::setSortMode,
                        onToggleOnlyVerified = viewModel::toggleOnlyVerified,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    CategoryFilterRow(
                        selectedCategory = selectedCategory,
                        onSelectCategory = viewModel::setSelectedCategory,
                    )
                    val activeAuthor = selectedAuthorFilter
                    if (activeAuthor != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        AuthorFilterBanner(
                            authorName = activeAuthor.second,
                            authorProfile = successState?.publicProfiles?.get(activeAuthor.first),
                            authorVerification = successState?.verifiedCreators?.get(activeAuthor.first),
                            onClear = viewModel::clearAuthorFilter,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    FeedBody(
                        uiState = uiState,
                        sortMode = sortMode,
                        selectedCategory = selectedCategory,
                        searchQuery = searchQuery,
                        hasExtraFilter = onlyVerified || selectedAuthorFilter != null,
                        canLoadMore = canLoadMore,
                        onLoadMore = viewModel::loadMorePosts,
                        currentUserId = viewModel.currentUserId,
                        isAdmin = viewModel.isAdmin,
                        isAnonymous = viewModel.isAnonymous,
                        isUserBanned = isUserBanned,
                        pendingHeartIds = pendingHeartIds,
                        pendingBookmarkIds = pendingBookmarkIds,
                        useGrid = false,
                        onAuthorClick = { authorId, fallbackName ->
                            viewingProfileTarget = authorId to fallbackName
                        },
                        onCopyCode = { post -> copyDownloaderCode(post, isUserBanned) },
                        onToggleHeart = { post, hearted -> viewModel.toggleHeart(post, hearted) },
                        onToggleBookmark = { post, bookmarked -> viewModel.toggleBookmark(post, bookmarked) },
                        onReportBroken = { post -> postPendingReport = post },
                        onShare = ::shareDownloaderCode,
                        onEdit = { post ->
                            editingPost = post
                            showPublishSheet = true
                        },
                        onDelete = { post -> postPendingDelete = post },
                        onAdminToggleVerify = viewModel::toggleVerified,
                        onAdminTogglePin = viewModel::togglePinned,
                        onAdminClearReports = viewModel::clearPostReports,
                        onAdminBanAuthor = { post -> postPendingBan = post },
                        onPublishFirst = ::handlePublishClick,
                        onRetry = viewModel::retry,
                    )
                }
            }
        }
    }

    if (showPublishSheet && !isUserBanned && !viewModel.isAnonymous) {
        PublishCodeSheet(
            editingPost = editingPost,
            existingPosts = viewModel.getAllRawPosts(),
            isSubmitting = isSubmitting,
            onViewDuplicate = { duplicate ->
                showPublishSheet = false
                editingPost = null
                viewModel.clearAuthorFilter()
                viewModel.setSelectedCategory(null)
                if (onlyVerified) viewModel.toggleOnlyVerified()
                viewModel.setSearchQuery(duplicate.downloaderCode)
            },
            onDismiss = {
                showPublishSheet = false
                editingPost = null
            },
            onSubmit = { appName, code, category, appVersion, deviceTarget, notes ->
                val target = editingPost
                if (target == null) {
                    viewModel.publishPost(
                        appName = appName,
                        downloaderCode = code,
                        category = category,
                        appVersion = appVersion,
                        deviceTarget = deviceTarget,
                        notes = notes,
                    ) { success ->
                        if (success) showPublishSheet = false
                    }
                } else {
                    viewModel.updatePost(
                        postId = target.id,
                        appName = appName,
                        downloaderCode = code,
                        category = category,
                        appVersion = appVersion,
                        deviceTarget = deviceTarget,
                        notes = notes,
                    ) { success ->
                        if (success) {
                            showPublishSheet = false
                            editingPost = null
                        }
                    }
                }
            },
        )
    }

    if (showGuestPublishDialog && viewModel.isAnonymous) {
        AlertDialog(
            onDismissRequest = { if (!isUpgradingToGoogle) showGuestPublishDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = stringResource(R.string.guest_publish_dialog_title),
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.guest_publish_dialog_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                Button(
                    onClick = ::triggerGoogleUpgrade,
                    enabled = !isUpgradingToGoogle,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DownloaderOrange,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier.testTag("guest_dialog_register_google_button"),
                ) {
                    if (isUpgradingToGoogle) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.auth_sign_in_google),
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showGuestPublishDialog = false },
                    enabled = !isUpgradingToGoogle,
                ) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            modifier = Modifier.testTag("guest_publish_dialog"),
        )
    }

    if (showProfileSheet && !isUserBanned) {
        EditProfileSheet(
            currentProfile = currentUserProfile,
            currentVerification = successState?.verifiedCreators?.get(viewModel.currentUserId),
            fallbackDisplayName = fallbackUserName,
            googlePhotoUrl = viewModel.currentUserPhotoUrl,
            isSubmitting = isSubmitting,
            onDismiss = { showProfileSheet = false },
            onSave = { name, photo, preset, telegram ->
                viewModel.saveProfile(
                    displayName = name,
                    photoUrl = photo,
                    avatarPreset = preset,
                    telegramUrl = telegram,
                ) { success ->
                    if (success) showProfileSheet = false
                }
            },
        )
    }

    if (showCreatorsSheet) {
        VerifiedCreatorsSheet(
            verifiedCreators = successState?.verifiedCreators?.values?.toList().orEmpty(),
            publicProfiles = successState?.publicProfiles.orEmpty(),
            allPosts = viewModel.getAllRawPosts(),
            onViewAuthorPosts = { authorId, authorName ->
                showCreatorsSheet = false
                viewModel.filterByAuthor(authorId, authorName)
            },
            onOpenTelegram = ::openTelegramUrl,
            onDismiss = { showCreatorsSheet = false },
        )
    }

    if (showHelpSheet) {
        HelpGuideSheet(
            notificationsEnabled = notificationsEnabled,
            onRequestNotifications = ::requestPushNotifications,
            onDismiss = { showHelpSheet = false },
        )
    }

    val viewingTarget = viewingProfileTarget
    if (viewingTarget != null) {
        val (authorId, fallbackName) = viewingTarget
        val targetProfile = successState?.publicProfiles?.get(authorId)
        val targetVerification = successState?.verifiedCreators?.get(authorId)
        val resolvedTargetName = targetProfile?.displayName?.ifBlank { fallbackName } ?: fallbackName
        val (postsCount, totalHearts) = viewModel.getAuthorStats(authorId)
        PublicProfileDialog(
            profile = targetProfile,
            verification = targetVerification,
            fallbackName = fallbackName,
            postsCount = postsCount,
            totalHearts = totalHearts,
            isOwnProfile = authorId == viewModel.currentUserId && !isUserBanned,
            isAdmin = viewModel.isAdmin,
            onViewAuthorPosts = {
                viewingProfileTarget = null
                viewModel.filterByAuthor(authorId, resolvedTargetName)
            },
            onOpenTelegram = ::openTelegramUrl,
            onEditOwnProfile = {
                viewingProfileTarget = null
                showProfileSheet = true
            },
            onAdminVerifyCreator = { badgeType ->
                viewModel.verifyCreator(
                    targetUserId = authorId,
                    targetDisplayName = resolvedTargetName,
                    badgeType = badgeType,
                )
            },
            onAdminRevokeCreator = {
                viewModel.revokeCreatorVerification(authorId)
            },
            onDismiss = { viewingProfileTarget = null },
        )
    }

    if (showAdminSheet && viewModel.isAdmin) {
        AdminControlSheet(
            currentConfig = remoteConfig,
            bannedUsers = bannedUsers,
            verifiedCreators = successState?.verifiedCreators?.values
                ?.sortedBy { it.displayName.lowercase() }
                .orEmpty(),
            publicProfiles = successState?.publicProfiles.orEmpty(),
            isSubmitting = isSubmitting,
            onDismiss = { showAdminSheet = false },
            onSaveConfig = { maintOn, maintMsg, minVer, updMsg, updCode, updUrl, banOn, banMsg ->
                viewModel.saveRemoteConfig(
                    maintenanceEnabled = maintOn,
                    maintenanceMessage = maintMsg,
                    minVersionCode = minVer,
                    forceUpdateMessage = updMsg,
                    updateDownloaderCode = updCode,
                    updateUrl = updUrl,
                    bannerEnabled = banOn,
                    bannerMessage = banMsg,
                ) { success ->
                    if (success) showAdminSheet = false
                }
            },
            onRevokeCreatorVerification = viewModel::revokeCreatorVerification,
            onUnbanUser = viewModel::unbanUser,
        )
    }

    val deleteTarget = postPendingDelete
    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = { postPendingDelete = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(stringResource(R.string.delete_dialog_title), style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    text = stringResource(
                        R.string.delete_dialog_message,
                        deleteTarget.appName,
                        deleteTarget.downloaderCode,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deletePost(deleteTarget.id)
                        postPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier.testTag("confirm_delete_button"),
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { postPendingDelete = null },
                    modifier = Modifier.testTag("cancel_delete_button"),
                ) {
                    Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
        )
    }

    val reportTarget = postPendingReport
    if (reportTarget != null) {
        AlertDialog(
            onDismissRequest = { postPendingReport = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(stringResource(R.string.report_dialog_title), style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    text = stringResource(
                        R.string.report_dialog_message,
                        reportTarget.downloaderCode,
                        reportTarget.appName,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.reportBrokenCode(reportTarget)
                        postPendingReport = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WarningAmber,
                        contentColor = Color.Black,
                    ),
                    modifier = Modifier.testTag("confirm_report_button"),
                ) {
                    Text(stringResource(R.string.report_dialog_confirm), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { postPendingReport = null }) {
                    Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
        )
    }

    val banTarget = postPendingBan
    if (banTarget != null && viewModel.isAdmin) {
        val defaultReason = stringResource(R.string.ban_dialog_reason_default)
        var reason by remember(banTarget) { mutableStateOf(defaultReason) }

        AlertDialog(
            onDismissRequest = { postPendingBan = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = stringResource(R.string.ban_dialog_title, banTarget.authorName),
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { if (it.length <= CodePostValidator.MAX_BAN_REASON_LENGTH) reason = it },
                    label = { Text(stringResource(R.string.ban_dialog_reason_label)) },
                    minLines = 2,
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DangerRed,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedContainerColor = ObsidianBackground,
                        unfocusedContainerColor = ObsidianBackground,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.banUser(banTarget.authorId, banTarget.authorName, reason)
                        postPendingBan = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DangerRed,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier.testTag("confirm_ban_button"),
                ) {
                    Text(stringResource(R.string.ban_dialog_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { postPendingBan = null }) {
                    Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
        )
    }
}

@Composable
private fun StatusBannersStack(
    isAdmin: Boolean,
    isAnonymous: Boolean,
    isUpgradingToGoogle: Boolean,
    remoteConfig: AppRemoteConfig,
    forceUpdateTriggered: Boolean,
    userBan: com.example.data.BannedUser?,
    onUpgradeGoogle: () -> Unit,
    onOpenAdmin: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (isAnonymous && userBan == null) {
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = VerifiedSkyContainer,
                border = BorderStroke(1.dp, VerifiedSky.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("guest_mode_banner"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PersonOutline,
                        contentDescription = null,
                        tint = VerifiedSky,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.guest_banner_compact),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = onUpgradeGoogle,
                        enabled = !isUpgradingToGoogle,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DownloaderOrange,
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(30.dp)
                            .testTag("upgrade_google_banner_button"),
                    ) {
                        if (isUpgradingToGoogle) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(13.dp),
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.guest_action_connect_short),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }

        if (isAdmin && (remoteConfig.maintenanceEnabled || forceUpdateTriggered)) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (remoteConfig.maintenanceEnabled) {
                    Surface(
                        onClick = onOpenAdmin,
                        shape = RoundedCornerShape(8.dp),
                        color = DangerRedContainer,
                        border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.6f)),
                    ) {
                        Text(
                            text = stringResource(R.string.admin_active_maintenance_pill),
                            style = MaterialTheme.typography.labelMedium,
                            color = DangerRed,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
                if (forceUpdateTriggered) {
                    Surface(
                        onClick = onOpenAdmin,
                        shape = RoundedCornerShape(8.dp),
                        color = WarningAmberContainer,
                        border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.6f)),
                    ) {
                        Text(
                            text = stringResource(
                                R.string.admin_active_update_pill,
                                remoteConfig.minVersionCode,
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = WarningAmber,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }

        if (userBan != null) {
            Spacer(modifier = Modifier.height(6.dp))
            BannedAccountBanner(ban = userBan)
        }

        if (remoteConfig.bannerEnabled && remoteConfig.bannerMessage.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            LiveAnnouncementBanner(message = remoteConfig.bannerMessage)
        }
    }
}

@Composable
private fun DownloaderTopBar(
    postCount: Int?,
    userDisplayName: String,
    userPhotoUrl: String?,
    userAvatarPreset: AvatarPreset,
    isAdmin: Boolean,
    isAnonymous: Boolean,
    isUserBanned: Boolean,
    notificationsEnabled: Boolean,
    showCompactActions: Boolean,
    onOpenCreators: () -> Unit,
    onOpenProfile: () -> Unit,
    onRequestNotifications: () -> Unit,
    onOpenHelp: () -> Unit,
    onUpgradeGoogle: () -> Unit,
    onOpenAdmin: () -> Unit,
    onSignOut: () -> Unit,
) {
    var profileMenuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(DownloaderOrangeBright, DownloaderOrange, DownloaderOrangeDeep)
                        )
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = stringResource(R.string.app_name),
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (postCount != null) {
                        val countLabel = if (postCount == 1) {
                            stringResource(R.string.label_posts_count_one)
                        } else {
                            stringResource(R.string.label_posts_count, postCount)
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = DownloaderOrangeMuted,
                        ) {
                            Text(
                                text = countLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = DownloaderOrangeBright,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
                            )
                        }
                    }
                    if (isAdmin) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = DownloaderOrange,
                        ) {
                            Text(
                                text = stringResource(R.string.admin_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
                            )
                        }
                    } else if (isAnonymous) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = VerifiedSkyContainer,
                            border = BorderStroke(1.dp, VerifiedSky.copy(alpha = 0.45f)),
                        ) {
                            Text(
                                text = stringResource(R.string.guest_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = VerifiedSky,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
                            )
                        }
                    }
                }
            }
        }

        if (showCompactActions) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onOpenCreators,
                    modifier = Modifier.testTag("open_creators_directory_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = stringResource(R.string.action_creators_directory_cd),
                        tint = VerifiedSky,
                        modifier = Modifier.size(24.dp),
                    )
                }
                if (isAdmin) {
                    IconButton(
                        onClick = onOpenAdmin,
                        modifier = Modifier.testTag("open_admin_panel_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = stringResource(R.string.admin_panel_cd),
                            tint = DownloaderOrange,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
                Box {
                    IconButton(
                        onClick = { profileMenuExpanded = true },
                        modifier = Modifier.testTag("profile_menu_button"),
                    ) {
                        ProfileAvatar(
                            photoUrl = userPhotoUrl,
                            avatarPreset = userAvatarPreset,
                            displayName = userDisplayName,
                            size = 36.dp,
                            highlightBorder = true,
                        )
                    }
                    DropdownMenu(
                        expanded = profileMenuExpanded,
                        onDismissRequest = { profileMenuExpanded = false },
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        if (userDisplayName.isNotBlank()) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = userDisplayName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold,
                                    )
                                },
                                enabled = false,
                                onClick = {},
                            )
                        }
                        if (!isUserBanned) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_my_profile)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountCircle,
                                        contentDescription = null,
                                        tint = DownloaderOrange,
                                    )
                                },
                                onClick = {
                                    profileMenuExpanded = false
                                    onOpenProfile()
                                },
                                modifier = Modifier.testTag("menu_open_profile_item"),
                            )
                        }
                        if (isAnonymous) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(R.string.guest_menu_link_google),
                                        color = DownloaderOrangeBright,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Groups,
                                        contentDescription = null,
                                        tint = DownloaderOrangeBright,
                                    )
                                },
                                onClick = {
                                    profileMenuExpanded = false
                                    onUpgradeGoogle()
                                },
                                modifier = Modifier.testTag("menu_link_google_item"),
                            )
                        }
                        if (isAdmin) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.admin_panel_title)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.AdminPanelSettings,
                                        contentDescription = null,
                                        tint = DownloaderOrange,
                                    )
                                },
                                onClick = {
                                    profileMenuExpanded = false
                                    onOpenAdmin()
                                },
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_creators_directory)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Verified,
                                    contentDescription = null,
                                    tint = VerifiedSky,
                                )
                            },
                            onClick = {
                                profileMenuExpanded = false
                                onOpenCreators()
                            },
                            modifier = Modifier.testTag("menu_open_creators_item"),
                        )
                        if (!notificationsEnabled) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_enable_notifications)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsActive,
                                        contentDescription = null,
                                        tint = DownloaderOrange,
                                    )
                                },
                                onClick = {
                                    profileMenuExpanded = false
                                    onRequestNotifications()
                                },
                                modifier = Modifier.testTag("menu_enable_notifications_item"),
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_help_guide)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                                    contentDescription = null,
                                    tint = VerifiedSky,
                                )
                            },
                            onClick = {
                                profileMenuExpanded = false
                                onOpenHelp()
                            },
                            modifier = Modifier.testTag("menu_open_help_item"),
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_sign_out)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = null,
                                    tint = DownloaderOrange,
                                )
                            },
                            onClick = {
                                profileMenuExpanded = false
                                onSignOut()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloaderSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (query.isNotEmpty()) DownloaderOrange.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = DownloaderOrange,
                modifier = Modifier.size(19.dp),
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = stringResource(R.string.search_placeholder),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(DownloaderOrange),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_codes_input"),
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("clear_search_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.clear_search_cd),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SortChipsRow(
    selectedMode: FeedSortMode,
    onlyVerified: Boolean,
    onSelectMode: (FeedSortMode) -> Unit,
    onToggleOnlyVerified: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        SortModeChip(
            selected = selectedMode == FeedSortMode.HEARTS,
            label = stringResource(R.string.sort_by_hearts),
            icon = Icons.Rounded.Favorite,
            testTag = "sort_hearts_chip",
            onClick = { onSelectMode(FeedSortMode.HEARTS) },
        )
        SortModeChip(
            selected = selectedMode == FeedSortMode.DATE,
            label = stringResource(R.string.sort_by_date),
            icon = Icons.Rounded.Schedule,
            testTag = "sort_date_chip",
            onClick = { onSelectMode(FeedSortMode.DATE) },
        )
        VerifiedFilterChip(
            selected = onlyVerified,
            onClick = onToggleOnlyVerified,
        )
        SortModeChip(
            selected = selectedMode == FeedSortMode.BOOKMARKS,
            label = stringResource(R.string.filter_bookmarks),
            icon = Icons.Rounded.Bookmark,
            testTag = "filter_bookmarks_chip",
            onClick = { onSelectMode(FeedSortMode.BOOKMARKS) },
        )
        SortModeChip(
            selected = selectedMode == FeedSortMode.MY_POSTS,
            label = stringResource(R.string.filter_my_posts),
            icon = Icons.Rounded.Person,
            testTag = "filter_mine_chip",
            onClick = { onSelectMode(FeedSortMode.MY_POSTS) },
        )
    }
}

@Composable
private fun VerifiedFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) VerifiedSkyContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) VerifiedSky else MaterialTheme.colorScheme.outline,
        ),
        modifier = Modifier
            .height(34.dp)
            .testTag("filter_verified_chip"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 11.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Verified,
                contentDescription = null,
                tint = if (selected) VerifiedSky else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = stringResource(R.string.filter_only_verified),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) VerifiedSky else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun AuthorFilterBanner(
    authorName: String,
    authorProfile: PublicProfile?,
    authorVerification: com.example.data.VerifiedCreator?,
    onClear: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = DownloaderOrangeMuted,
        border = BorderStroke(1.dp, DownloaderOrange.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("author_filter_banner"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ProfileAvatar(
                    photoUrl = authorProfile?.photoUrl,
                    avatarPreset = authorProfile?.parsedAvatarPreset ?: AvatarPreset.DOWNLOAD,
                    displayName = authorName,
                    size = 24.dp,
                    highlightBorder = authorVerification != null,
                )
                Text(
                    text = stringResource(R.string.filter_author_showing, authorName),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = DownloaderOrangeBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (authorVerification != null) {
                    VerifiedCreatorCheckmark(
                        badgeType = authorVerification.parsedBadgeType,
                        size = 16.dp,
                    )
                }
            }
            Surface(
                onClick = onClear,
                shape = RoundedCornerShape(8.dp),
                color = ObsidianBackground,
                border = BorderStroke(1.dp, DownloaderOrange.copy(alpha = 0.5f)),
                modifier = Modifier
                    .height(28.dp)
                    .testTag("clear_author_filter_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = DownloaderOrangeBright,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = stringResource(R.string.filter_author_clear),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = DownloaderOrangeBright,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryFilterRow(
    selectedCategory: AppCategory?,
    onSelectCategory: (AppCategory?) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        CategoryChip(
            selected = selectedCategory == null,
            label = stringResource(R.string.cat_all),
            testTag = "category_filter_all",
            onClick = { onSelectCategory(null) },
        )
        AppCategory.entries.forEach { category ->
            CategoryChip(
                selected = selectedCategory == category,
                label = stringResource(category.labelRes),
                testTag = "category_filter_${category.name.lowercase()}",
                onClick = { onSelectCategory(category) },
            )
        }
    }
}

@Composable
private fun CategoryChip(
    selected: Boolean,
    label: String,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) DownloaderOrangeMuted else ObsidianBackground,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) DownloaderOrange else MaterialTheme.colorScheme.outline,
        ),
        modifier = Modifier
            .height(30.dp)
            .testTag(testTag),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) DownloaderOrangeBright else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun SortModeChip(
    selected: Boolean,
    label: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) DownloaderOrange else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) DownloaderOrange else MaterialTheme.colorScheme.outline,
        ),
        modifier = Modifier
            .height(34.dp)
            .testTag(testTag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 11.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun DownloaderNavigationRail(
    selectedMode: FeedSortMode,
    isAdmin: Boolean,
    isAnonymous: Boolean,
    isUserBanned: Boolean,
    onSelectMode: (FeedSortMode) -> Unit,
    onPublishClick: () -> Unit,
    onOpenCreators: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenHelp: () -> Unit,
    onUpgradeGoogle: () -> Unit,
    onOpenAdmin: () -> Unit,
    onSignOut: () -> Unit,
) {
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxHeight()
            .statusBarsPadding()
            .navigationBarsPadding(),
        header = {
            if (!isUserBanned) {
                FloatingActionButton(
                    onClick = onPublishClick,
                    containerColor = DownloaderOrange,
                    contentColor = Color.White,
                    modifier = Modifier
                        .padding(top = 8.dp, bottom = 12.dp)
                        .testTag("publish_code_fab"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.action_publish_code),
                    )
                }
            }
        },
    ) {
        val railColors = NavigationRailItemDefaults.colors(
            selectedIconColor = Color.White,
            selectedTextColor = DownloaderOrangeBright,
            indicatorColor = DownloaderOrange,
            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        NavigationRailItem(
            selected = selectedMode == FeedSortMode.HEARTS,
            onClick = { onSelectMode(FeedSortMode.HEARTS) },
            icon = { Icon(Icons.Rounded.Favorite, contentDescription = null) },
            label = { Text(stringResource(R.string.sort_by_hearts), maxLines = 1) },
            colors = railColors,
            modifier = Modifier.testTag("sort_hearts_chip"),
        )
        NavigationRailItem(
            selected = selectedMode == FeedSortMode.DATE,
            onClick = { onSelectMode(FeedSortMode.DATE) },
            icon = { Icon(Icons.Rounded.Schedule, contentDescription = null) },
            label = { Text(stringResource(R.string.sort_by_date), maxLines = 1) },
            colors = railColors,
            modifier = Modifier.testTag("sort_date_chip"),
        )
        NavigationRailItem(
            selected = selectedMode == FeedSortMode.BOOKMARKS,
            onClick = { onSelectMode(FeedSortMode.BOOKMARKS) },
            icon = { Icon(Icons.Rounded.Bookmark, contentDescription = null) },
            label = { Text(stringResource(R.string.filter_bookmarks), maxLines = 1) },
            colors = railColors,
            modifier = Modifier.testTag("filter_bookmarks_chip"),
        )
        NavigationRailItem(
            selected = selectedMode == FeedSortMode.MY_POSTS,
            onClick = { onSelectMode(FeedSortMode.MY_POSTS) },
            icon = { Icon(Icons.Rounded.Person, contentDescription = null) },
            label = { Text(stringResource(R.string.filter_my_posts), maxLines = 1) },
            colors = railColors,
            modifier = Modifier.testTag("filter_mine_chip"),
        )
        Spacer(modifier = Modifier.weight(1f))
        NavigationRailItem(
            selected = false,
            onClick = onOpenCreators,
            icon = { Icon(Icons.Rounded.Verified, contentDescription = null, tint = VerifiedSky) },
            label = { Text(stringResource(R.string.filter_only_verified), maxLines = 1) },
            colors = railColors,
            modifier = Modifier.testTag("rail_open_creators_button"),
        )
        if (!isUserBanned) {
            NavigationRailItem(
                selected = false,
                onClick = onOpenProfile,
                icon = { Icon(Icons.Rounded.AccountCircle, contentDescription = null) },
                label = { Text(stringResource(R.string.action_my_profile), maxLines = 1) },
                colors = railColors,
                modifier = Modifier.testTag("rail_open_profile_button"),
            )
        }
        if (isAnonymous) {
            NavigationRailItem(
                selected = false,
                onClick = onUpgradeGoogle,
                icon = { Icon(Icons.Rounded.Groups, contentDescription = null) },
                label = { Text(stringResource(R.string.guest_action_register_google), maxLines = 1) },
                colors = railColors,
                modifier = Modifier.testTag("rail_link_google_button"),
            )
        }
        if (isAdmin) {
            NavigationRailItem(
                selected = false,
                onClick = onOpenAdmin,
                icon = { Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null) },
                label = { Text(stringResource(R.string.admin_badge), maxLines = 1) },
                colors = railColors,
                modifier = Modifier.testTag("open_admin_panel_button"),
            )
        }
        NavigationRailItem(
            selected = false,
            onClick = onOpenHelp,
            icon = { Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null) },
            label = { Text(stringResource(R.string.action_help_guide), maxLines = 1) },
            colors = railColors,
            modifier = Modifier.testTag("rail_open_help_button"),
        )
        NavigationRailItem(
            selected = false,
            onClick = onSignOut,
            icon = { Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null) },
            label = { Text(stringResource(R.string.action_sign_out), maxLines = 1) },
            colors = railColors,
            modifier = Modifier.testTag("rail_sign_out_button"),
        )
    }
}

@Composable
private fun FeedBody(
    uiState: FeedUiState,
    sortMode: FeedSortMode,
    selectedCategory: AppCategory?,
    searchQuery: String,
    hasExtraFilter: Boolean,
    canLoadMore: Boolean,
    onLoadMore: () -> Unit,
    currentUserId: String,
    isAdmin: Boolean,
    isAnonymous: Boolean,
    isUserBanned: Boolean,
    pendingHeartIds: Set<String>,
    pendingBookmarkIds: Set<String>,
    useGrid: Boolean,
    onAuthorClick: (authorId: String, fallbackName: String) -> Unit,
    onCopyCode: (CodePost) -> Unit,
    onToggleHeart: (CodePost, Boolean) -> Unit,
    onToggleBookmark: (CodePost, Boolean) -> Unit,
    onReportBroken: (CodePost) -> Unit,
    onShare: (CodePost) -> Unit,
    onEdit: (CodePost) -> Unit,
    onDelete: (CodePost) -> Unit,
    onAdminToggleVerify: (CodePost) -> Unit,
    onAdminTogglePin: (CodePost) -> Unit,
    onAdminClearReports: (CodePost) -> Unit,
    onAdminBanAuthor: (CodePost) -> Unit,
    onPublishFirst: () -> Unit,
    onRetry: () -> Unit,
) {
    when (uiState) {
        is FeedUiState.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = DownloaderOrange)
            }
        }

        is FeedUiState.Error -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.widthIn(max = 380.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(44.dp),
                        )
                        Text(
                            text = stringResource(R.string.error_loading_title),
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = uiState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Button(
                            onClick = onRetry,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DownloaderOrange,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier.testTag("retry_feed_button"),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.action_retry))
                        }
                    }
                }
            }
        }

        is FeedUiState.Success -> {
            if (uiState.posts.isEmpty()) {
                EmptyFeedState(
                    sortMode = sortMode,
                    hasFilter = searchQuery.isNotBlank() || selectedCategory != null || hasExtraFilter,
                    isAnonymous = isAnonymous,
                    isUserBanned = isUserBanned,
                    onPublishFirst = onPublishFirst,
                )
            } else if (useGrid) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 320.dp),
                    contentPadding = PaddingValues(bottom = 28.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    itemsIndexed(
                        items = uiState.posts,
                        key = { _, item -> item.id },
                    ) { index, post ->
                        val hearted = post.id in uiState.heartedPostIds
                        val bookmarked = post.id in uiState.bookmarkedPostIds
                        val reported = post.id in uiState.reportedPostIds
                        val rank = if (sortMode == FeedSortMode.HEARTS && searchQuery.isBlank() && selectedCategory == null && !hasExtraFilter && index < 3) {
                            index + 1
                        } else {
                            null
                        }
                        CodePostCard(
                            post = post,
                            authorProfile = uiState.publicProfiles[post.authorId],
                            authorVerification = uiState.verifiedCreators[post.authorId],
                            hearted = hearted,
                            heartPending = post.id in pendingHeartIds,
                            bookmarked = bookmarked,
                            bookmarkPending = post.id in pendingBookmarkIds,
                            reported = reported,
                            isAuthor = post.authorId == currentUserId,
                            isAdmin = isAdmin,
                            isUserBanned = isUserBanned,
                            topRank = rank,
                            onAuthorClick = onAuthorClick,
                            onCopyCode = onCopyCode,
                            onToggleHeart = { onToggleHeart(post, hearted) },
                            onToggleBookmark = { onToggleBookmark(post, bookmarked) },
                            onReportBroken = onReportBroken,
                            onShare = onShare,
                            onEdit = onEdit,
                            onDelete = onDelete,
                            onAdminToggleVerify = onAdminToggleVerify,
                            onAdminTogglePin = onAdminTogglePin,
                            onAdminClearReports = onAdminClearReports,
                            onAdminBanAuthor = onAdminBanAuthor,
                        )
                    }
                    if (canLoadMore) {
                        item(
                            key = "load_more_grid_footer",
                            span = { GridItemSpan(maxLineSpan) },
                        ) {
                            LoadMorePostsFooter(
                                loadedCount = uiState.posts.size,
                                onLoadMore = onLoadMore,
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    itemsIndexed(
                        items = uiState.posts,
                        key = { _, item -> item.id },
                    ) { index, post ->
                        val hearted = post.id in uiState.heartedPostIds
                        val bookmarked = post.id in uiState.bookmarkedPostIds
                        val reported = post.id in uiState.reportedPostIds
                        val rank = if (sortMode == FeedSortMode.HEARTS && searchQuery.isBlank() && selectedCategory == null && !hasExtraFilter && index < 3) {
                            index + 1
                        } else {
                            null
                        }
                        CodePostCard(
                            post = post,
                            authorProfile = uiState.publicProfiles[post.authorId],
                            authorVerification = uiState.verifiedCreators[post.authorId],
                            hearted = hearted,
                            heartPending = post.id in pendingHeartIds,
                            bookmarked = bookmarked,
                            bookmarkPending = post.id in pendingBookmarkIds,
                            reported = reported,
                            isAuthor = post.authorId == currentUserId,
                            isAdmin = isAdmin,
                            isUserBanned = isUserBanned,
                            topRank = rank,
                            onAuthorClick = onAuthorClick,
                            onCopyCode = onCopyCode,
                            onToggleHeart = { onToggleHeart(post, hearted) },
                            onToggleBookmark = { onToggleBookmark(post, bookmarked) },
                            onReportBroken = onReportBroken,
                            onShare = onShare,
                            onEdit = onEdit,
                            onDelete = onDelete,
                            onAdminToggleVerify = onAdminToggleVerify,
                            onAdminTogglePin = onAdminTogglePin,
                            onAdminClearReports = onAdminClearReports,
                            onAdminBanAuthor = onAdminBanAuthor,
                        )
                    }
                    if (canLoadMore) {
                        item(key = "load_more_list_footer") {
                            LoadMorePostsFooter(
                                loadedCount = uiState.posts.size,
                                onLoadMore = onLoadMore,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadMorePostsFooter(
    loadedCount: Int,
    onLoadMore: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = stringResource(R.string.label_showing_codes_count, loadedCount),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(
            onClick = onLoadMore,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, DownloaderOrange.copy(alpha = 0.65f)),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = DownloaderOrangeBright,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("load_more_posts_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.ExpandMore,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.action_load_more_codes),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun EmptyFeedState(
    sortMode: FeedSortMode,
    hasFilter: Boolean,
    isAnonymous: Boolean,
    isUserBanned: Boolean,
    onPublishFirst: () -> Unit,
) {
    val isGuestMyPosts = isAnonymous && sortMode == FeedSortMode.MY_POSTS && !hasFilter
    val titleRes = when {
        hasFilter -> R.string.empty_search_title
        isGuestMyPosts -> R.string.guest_empty_mine_title
        sortMode == FeedSortMode.BOOKMARKS -> R.string.empty_bookmarks_title
        sortMode == FeedSortMode.MY_POSTS -> R.string.empty_mine_title
        else -> R.string.empty_feed_title
    }
    val bodyRes = when {
        hasFilter -> R.string.empty_search_body
        isGuestMyPosts -> R.string.guest_empty_mine_body
        sortMode == FeedSortMode.BOOKMARKS -> R.string.empty_bookmarks_body
        sortMode == FeedSortMode.MY_POSTS -> R.string.empty_mine_body
        else -> R.string.empty_feed_body
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 72.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.widthIn(max = 380.dp),
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(ObsidianBackground)
                        .border(1.dp, DownloaderOrange.copy(alpha = 0.4f), RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = when {
                            hasFilter -> Icons.Rounded.Search
                            isGuestMyPosts -> Icons.Rounded.Groups
                            sortMode == FeedSortMode.BOOKMARKS -> Icons.Rounded.Bookmark
                            else -> Icons.Rounded.Download
                        },
                        contentDescription = null,
                        tint = DownloaderOrange,
                        modifier = Modifier.size(32.dp),
                    )
                }
                Text(
                    text = stringResource(titleRes),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(bodyRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                if (!hasFilter && !isUserBanned && sortMode != FeedSortMode.BOOKMARKS) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = onPublishFirst,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DownloaderOrange,
                            contentColor = Color.White,
                        ),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.testTag("empty_state_publish_button"),
                    ) {
                        Icon(
                            imageVector = if (isGuestMyPosts) Icons.Rounded.Groups else Icons.Rounded.Add,
                            contentDescription = null,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(
                                if (isGuestMyPosts) R.string.guest_action_register_google
                                else R.string.action_publish_code
                            ),
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}
