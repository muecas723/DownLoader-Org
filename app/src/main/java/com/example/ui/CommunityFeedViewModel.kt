package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppCategory
import com.example.data.AppRemoteConfig
import com.example.data.AvatarPreset
import com.example.data.BannedUser
import com.example.data.CodePost
import com.example.data.CodePostRepository
import com.example.data.CreatorBadgeType
import com.example.data.DeviceTarget
import com.example.data.FeedSortMode
import com.example.data.FeedUiState
import com.example.data.PublicProfile
import com.example.telemetry.CommunityTelemetry
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class FeedEvent {
    PUBLISHED,
    UPDATED,
    DELETED,
    BOOKMARK_ADDED,
    BOOKMARK_REMOVED,
    REPORT_SENT,
    CONFIG_SAVED,
    MODERATION_SAVED,
    USER_BANNED,
    USER_UNBANNED,
    PROFILE_SAVED,
    CREATOR_VERIFIED,
    CREATOR_UNVERIFIED,
    ACTION_ERROR,
}

@OptIn(ExperimentalCoroutinesApi::class)
class CommunityFeedViewModel(
    private val repository: CodePostRepository,
    val currentUserId: String,
    val currentUserDisplayName: String?,
    val currentUserPhotoUrl: String?,
    val isAnonymous: Boolean,
    val isAdmin: Boolean,
) : ViewModel() {

    private val retryTrigger = MutableStateFlow(0)
    private val _feedLimit = MutableStateFlow(INITIAL_FEED_LIMIT)

    private val _sortMode = MutableStateFlow(FeedSortMode.HEARTS)
    val sortMode: StateFlow<FeedSortMode> = _sortMode.asStateFlow()

    private val _selectedCategory = MutableStateFlow<AppCategory?>(null)
    val selectedCategory: StateFlow<AppCategory?> = _selectedCategory.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _onlyVerified = MutableStateFlow(false)
    val onlyVerified: StateFlow<Boolean> = _onlyVerified.asStateFlow()

    private val _selectedAuthorFilter = MutableStateFlow<Pair<String, String>?>(null)
    val selectedAuthorFilter: StateFlow<Pair<String, String>?> = _selectedAuthorFilter.asStateFlow()

    private val _pendingHeartIds = MutableStateFlow<Set<String>>(emptySet())
    val pendingHeartIds: StateFlow<Set<String>> = _pendingHeartIds.asStateFlow()

    private val _pendingBookmarkIds = MutableStateFlow<Set<String>>(emptySet())
    val pendingBookmarkIds: StateFlow<Set<String>> = _pendingBookmarkIds.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _events = MutableSharedFlow<FeedEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<FeedEvent> = _events.asSharedFlow()

    val bannedUsers: StateFlow<List<BannedUser>> = if (isAdmin) {
        repository.observeBannedUsers()
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing banned users", firestoreError ?: error)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList(),
            )
    } else {
        flowOf(emptyList<BannedUser>()).stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList(),
        )
    }

    private val rawFeedState: StateFlow<FeedUiState> = retryTrigger
        .flatMapLatest {
            val postsFlow = _feedLimit.flatMapLatest { limit ->
                repository.observePublicPosts(limit)
            }
            val interactionsFlow = combine(
                repository.observeUserHeartedPostIds(currentUserId),
                repository.observeUserBookmarkedPostIds(currentUserId),
                repository.observeUserReportedPostIds(currentUserId),
            ) { hearts, bookmarks, reports ->
                Triple(hearts, bookmarks, reports)
            }

            val profilesAndBadgesFlow = combine(
                repository.observePublicProfiles(),
                repository.observeVerifiedCreators(),
            ) { profiles, verifiedCreators ->
                profiles to verifiedCreators
            }

            combine(
                postsFlow,
                interactionsFlow,
                repository.observeRemoteConfig(),
                repository.observeUserBan(currentUserId),
                profilesAndBadgesFlow,
            ) { posts, (hearts, bookmarks, reports), config, ban, (profiles, verifiedCreators) ->
                FeedUiState.Success(
                    posts = posts,
                    heartedPostIds = hearts,
                    bookmarkedPostIds = bookmarks,
                    reportedPostIds = reports,
                    remoteConfig = config,
                    userBan = ban,
                    publicProfiles = profiles,
                    verifiedCreators = verifiedCreators,
                ) as FeedUiState
            }.catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing community feed", rootError)
                emit(
                    FeedUiState.Error(
                        rootError.localizedMessage ?: "No se pudo conectar con la comunidad."
                    )
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = FeedUiState.Loading,
        )

    val canLoadMore: StateFlow<Boolean> = combine(
        rawFeedState,
        _feedLimit,
    ) { state, limit ->
        state is FeedUiState.Success &&
            state.posts.size >= limit &&
            limit < MAX_FEED_LIMIT
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = false,
    )

    private val filterCriteriaFlow = combine(
        _sortMode,
        _selectedCategory,
        _searchQuery,
        _onlyVerified,
        _selectedAuthorFilter,
    ) { mode, category, query, verifiedOnly, authorFilter ->
        FeedFilterCriteria(
            sortMode = mode,
            category = category,
            query = query,
            onlyVerified = verifiedOnly,
            authorFilter = authorFilter,
        )
    }

    val uiState: StateFlow<FeedUiState> = combine(
        rawFeedState,
        filterCriteriaFlow,
    ) { state, criteria ->
        if (state !is FeedUiState.Success) {
            state
        } else {
            val trimmed = criteria.query.trim().lowercase()
            val filtered = state.posts.filter { post ->
                val matchesTab = when (criteria.sortMode) {
                    FeedSortMode.MY_POSTS -> post.authorId == currentUserId
                    FeedSortMode.BOOKMARKS -> post.id in state.bookmarkedPostIds
                    FeedSortMode.HEARTS, FeedSortMode.DATE -> true
                }
                val matchesCategory = criteria.category == null || post.parsedCategory == criteria.category
                val matchesVerified = !criteria.onlyVerified ||
                    post.verified ||
                    post.authorId in state.verifiedCreators
                val matchesAuthor = criteria.authorFilter == null ||
                    post.authorId == criteria.authorFilter.first
                val resolvedAuthor = state.publicProfiles[post.authorId]?.displayName
                    ?.ifBlank { post.authorName }
                    ?: post.authorName
                val matchesQuery = trimmed.isEmpty() ||
                    post.appName.lowercase().contains(trimmed) ||
                    post.downloaderCode.lowercase().contains(trimmed) ||
                    post.notes.lowercase().contains(trimmed) ||
                    post.appVersion.lowercase().contains(trimmed) ||
                    resolvedAuthor.lowercase().contains(trimmed)
                matchesTab && matchesCategory && matchesVerified && matchesAuthor && matchesQuery
            }
            val sorted = when (criteria.sortMode) {
                FeedSortMode.HEARTS -> filtered.sortedWith(
                    compareByDescending<CodePost> { it.pinned }
                        .thenByDescending { it.heartsCount }
                        .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                )
                FeedSortMode.DATE -> filtered.sortedWith(
                    compareByDescending<CodePost> { it.pinned }
                        .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                )
                FeedSortMode.BOOKMARKS,
                FeedSortMode.MY_POSTS -> filtered.sortedByDescending {
                    it.createdAt ?: Timestamp(0, 0)
                }
            }
            state.copy(posts = sorted)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = FeedUiState.Loading,
    )

    fun setSortMode(mode: FeedSortMode) {
        _sortMode.value = mode
    }

    fun setSelectedCategory(category: AppCategory?) {
        _selectedCategory.value = category
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleOnlyVerified() {
        val next = !_onlyVerified.value
        _onlyVerified.value = next
        CommunityTelemetry.logVerifiedFilterToggled(next)
    }

    fun filterByAuthor(authorId: String, authorName: String) {
        _selectedAuthorFilter.value = authorId to authorName
        if (_sortMode.value == FeedSortMode.BOOKMARKS || _sortMode.value == FeedSortMode.MY_POSTS) {
            _sortMode.value = FeedSortMode.HEARTS
        }
        _selectedCategory.value = null
        _searchQuery.value = ""
    }

    fun clearAuthorFilter() {
        _selectedAuthorFilter.value = null
    }

    fun loadMorePosts() {
        val next = (_feedLimit.value + FEED_PAGE_STEP).coerceAtMost(MAX_FEED_LIMIT)
        if (next > _feedLimit.value) {
            _feedLimit.value = next
            CommunityTelemetry.logLoadMorePosts(next)
        }
    }

    fun getAllRawPosts(): List<CodePost> =
        (rawFeedState.value as? FeedUiState.Success)?.posts.orEmpty()

    fun retry() {
        retryTrigger.update { it + 1 }
    }

    fun publishPost(
        appName: String,
        downloaderCode: String,
        category: AppCategory,
        appVersion: String,
        deviceTarget: DeviceTarget,
        notes: String,
        onComplete: (Boolean) -> Unit,
    ) {
        if (isAnonymous || _isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            val customProfileName = (rawFeedState.value as? FeedUiState.Success)
                ?.publicProfiles
                ?.get(currentUserId)
                ?.displayName
                ?.takeIf { it.isNotBlank() }
            val result = repository.publishPost(
                appName = appName,
                downloaderCode = downloaderCode,
                category = category,
                appVersion = appVersion,
                deviceTarget = deviceTarget,
                notes = notes,
                authorDisplayName = customProfileName ?: currentUserDisplayName,
            )
            _isSubmitting.value = false
            if (result.isSuccess) {
                CommunityTelemetry.logCodePublished(
                    category = category.name,
                    deviceTarget = deviceTarget.name,
                    hasNotes = notes.isNotBlank(),
                )
                _events.tryEmit(FeedEvent.PUBLISHED)
                onComplete(true)
            } else {
                _events.tryEmit(FeedEvent.ACTION_ERROR)
                onComplete(false)
            }
        }
    }

    fun updatePost(
        postId: String,
        appName: String,
        downloaderCode: String,
        category: AppCategory,
        appVersion: String,
        deviceTarget: DeviceTarget,
        notes: String,
        onComplete: (Boolean) -> Unit,
    ) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.updatePost(
                postId = postId,
                appName = appName,
                downloaderCode = downloaderCode,
                category = category,
                appVersion = appVersion,
                deviceTarget = deviceTarget,
                notes = notes,
            )
            _isSubmitting.value = false
            if (result.isSuccess) {
                _events.tryEmit(FeedEvent.UPDATED)
                onComplete(true)
            } else {
                _events.tryEmit(FeedEvent.ACTION_ERROR)
                onComplete(false)
            }
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            val result = repository.deletePost(postId)
            if (result.isSuccess) {
                _events.tryEmit(FeedEvent.DELETED)
            } else {
                _events.tryEmit(FeedEvent.ACTION_ERROR)
            }
        }
    }

    fun toggleHeart(post: CodePost, currentlyHearted: Boolean) {
        val postId = post.id
        if (postId.isBlank() || postId in _pendingHeartIds.value) return
        viewModelScope.launch {
            _pendingHeartIds.update { it + postId }
            val result = repository.toggleHeart(
                postId = postId,
                currentlyHearted = currentlyHearted,
            )
            _pendingHeartIds.update { it - postId }
            if (result.isSuccess) {
                CommunityTelemetry.logHeartToggled(added = !currentlyHearted)
            } else {
                _events.tryEmit(FeedEvent.ACTION_ERROR)
            }
        }
    }

    fun toggleBookmark(post: CodePost, currentlyBookmarked: Boolean) {
        val postId = post.id
        if (postId.isBlank() || postId in _pendingBookmarkIds.value) return
        viewModelScope.launch {
            _pendingBookmarkIds.update { it + postId }
            val result = repository.toggleBookmark(
                postId = postId,
                currentlyBookmarked = currentlyBookmarked,
            )
            _pendingBookmarkIds.update { it - postId }
            if (result.isSuccess) {
                CommunityTelemetry.logBookmarkToggled(added = !currentlyBookmarked)
                _events.tryEmit(
                    if (currentlyBookmarked) FeedEvent.BOOKMARK_REMOVED else FeedEvent.BOOKMARK_ADDED
                )
            } else {
                _events.tryEmit(FeedEvent.ACTION_ERROR)
            }
        }
    }

    fun reportBrokenCode(post: CodePost) {
        if (post.id.isBlank()) return
        viewModelScope.launch {
            val result = repository.reportBrokenCode(post.id)
            if (result.isSuccess) {
                _events.tryEmit(FeedEvent.REPORT_SENT)
            } else {
                _events.tryEmit(FeedEvent.ACTION_ERROR)
            }
        }
    }

    fun recordCopy(post: CodePost) {
        if (post.id.isBlank()) return
        CommunityTelemetry.logCodeCopied(
            category = post.parsedCategory.name,
            deviceTarget = post.parsedDeviceTarget.name,
            verifiedPost = post.verified,
        )
        viewModelScope.launch {
            repository.incrementCopyCount(post.id)
        }
    }

    fun toggleVerified(post: CodePost) {
        if (!isAdmin || post.id.isBlank()) return
        viewModelScope.launch {
            val result = repository.moderatePost(
                postId = post.id,
                verified = !post.verified,
            )
            _events.tryEmit(if (result.isSuccess) FeedEvent.MODERATION_SAVED else FeedEvent.ACTION_ERROR)
        }
    }

    fun togglePinned(post: CodePost) {
        if (!isAdmin || post.id.isBlank()) return
        viewModelScope.launch {
            val result = repository.moderatePost(
                postId = post.id,
                pinned = !post.pinned,
            )
            _events.tryEmit(if (result.isSuccess) FeedEvent.MODERATION_SAVED else FeedEvent.ACTION_ERROR)
        }
    }

    fun clearPostReports(post: CodePost) {
        if (!isAdmin || post.id.isBlank()) return
        viewModelScope.launch {
            val result = repository.moderatePost(
                postId = post.id,
                resetReports = true,
            )
            _events.tryEmit(if (result.isSuccess) FeedEvent.MODERATION_SAVED else FeedEvent.ACTION_ERROR)
        }
    }

    fun saveRemoteConfig(
        maintenanceEnabled: Boolean,
        maintenanceMessage: String,
        minVersionCode: Long,
        forceUpdateMessage: String,
        updateDownloaderCode: String,
        updateUrl: String,
        bannerEnabled: Boolean,
        bannerMessage: String,
        onComplete: (Boolean) -> Unit,
    ) {
        if (!isAdmin || _isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.saveRemoteConfig(
                maintenanceEnabled = maintenanceEnabled,
                maintenanceMessage = maintenanceMessage,
                minVersionCode = minVersionCode,
                forceUpdateMessage = forceUpdateMessage,
                updateDownloaderCode = updateDownloaderCode,
                updateUrl = updateUrl,
                bannerEnabled = bannerEnabled,
                bannerMessage = bannerMessage,
            )
            _isSubmitting.value = false
            if (result.isSuccess) {
                _events.tryEmit(FeedEvent.CONFIG_SAVED)
                onComplete(true)
            } else {
                _events.tryEmit(FeedEvent.ACTION_ERROR)
                onComplete(false)
            }
        }
    }

    fun banUser(targetUserId: String, targetUserName: String, reason: String) {
        if (!isAdmin || targetUserId == currentUserId) return
        viewModelScope.launch {
            val result = repository.banUser(targetUserId, targetUserName, reason)
            _events.tryEmit(if (result.isSuccess) FeedEvent.USER_BANNED else FeedEvent.ACTION_ERROR)
        }
    }

    fun unbanUser(targetUserId: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            val result = repository.unbanUser(targetUserId)
            _events.tryEmit(if (result.isSuccess) FeedEvent.USER_UNBANNED else FeedEvent.ACTION_ERROR)
        }
    }

    fun saveProfile(
        displayName: String,
        photoUrl: String,
        avatarPreset: AvatarPreset,
        telegramUrl: String,
        onComplete: (Boolean) -> Unit,
    ) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.savePublicProfile(
                displayName = displayName,
                photoUrl = photoUrl,
                avatarPreset = avatarPreset,
                telegramUrl = telegramUrl,
            )
            _isSubmitting.value = false
            if (result.isSuccess) {
                _events.tryEmit(FeedEvent.PROFILE_SAVED)
                onComplete(true)
            } else {
                _events.tryEmit(FeedEvent.ACTION_ERROR)
                onComplete(false)
            }
        }
    }

    fun verifyCreator(
        targetUserId: String,
        targetDisplayName: String,
        badgeType: CreatorBadgeType,
    ) {
        if (!isAdmin || targetUserId.isBlank()) return
        viewModelScope.launch {
            val result = repository.setCreatorVerification(
                targetUserId = targetUserId,
                targetDisplayName = targetDisplayName,
                badgeType = badgeType,
            )
            _events.tryEmit(
                if (result.isSuccess) FeedEvent.CREATOR_VERIFIED else FeedEvent.ACTION_ERROR
            )
        }
    }

    fun revokeCreatorVerification(targetUserId: String) {
        if (!isAdmin || targetUserId.isBlank()) return
        viewModelScope.launch {
            val result = repository.revokeCreatorVerification(targetUserId)
            _events.tryEmit(
                if (result.isSuccess) FeedEvent.CREATOR_UNVERIFIED else FeedEvent.ACTION_ERROR
            )
        }
    }

    fun getAuthorStats(authorId: String): Pair<Int, Long> {
        val posts = (rawFeedState.value as? FeedUiState.Success)?.posts.orEmpty()
        var count = 0
        var hearts = 0L
        for (post in posts) {
            if (post.authorId == authorId) {
                count++
                hearts += post.heartsCount
            }
        }
        return count to hearts
    }

    private companion object {
        const val TAG = "CommunityFeedVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
        const val INITIAL_FEED_LIMIT = 50L
        const val FEED_PAGE_STEP = 50L
        const val MAX_FEED_LIMIT = 300L
    }
}

private data class FeedFilterCriteria(
    val sortMode: FeedSortMode,
    val category: AppCategory?,
    val query: String,
    val onlyVerified: Boolean,
    val authorFilter: Pair<String, String>?,
)
