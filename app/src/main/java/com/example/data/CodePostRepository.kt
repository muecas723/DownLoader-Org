package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CodePostRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) {
            "User must be signed in with Google before accessing Firestore."
        }
        return uid
    }

    fun observePublicPosts(limit: Long = DEFAULT_FEED_LIMIT): Flow<List<CodePost>> = flow {
        val uid = requireUserId()
        val boundedLimit = limit.coerceIn(1L, MAX_FEED_LIMIT)
        emitAll(
            db.collection(COLLECTION_CODE_POSTS)
                .whereEqualTo("visibility", CodePost.VISIBILITY_PUBLIC)
                .limit(boundedLimit)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CodePost::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, uid, OperationType.LIST, COLLECTION_CODE_POSTS)
                    throw error
                }
        )
    }

    fun observeRemoteConfig(): Flow<AppRemoteConfig> = flow {
        val uid = requireUserId()
        val path = "$COLLECTION_APP_CONFIG/$DOC_GLOBAL_CONFIG"
        emitAll(
            db.collection(COLLECTION_APP_CONFIG)
                .document(DOC_GLOBAL_CONFIG)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            AppRemoteConfig::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        ) ?: AppRemoteConfig()
                    } else {
                        AppRemoteConfig()
                    }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, uid, OperationType.GET, path)
                    emit(AppRemoteConfig())
                }
        )
    }

    fun observeUserBan(userId: String): Flow<BannedUser?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch while observing ban state." }
        val path = "$COLLECTION_BANNED_USERS/$userId"
        emitAll(
            db.collection(COLLECTION_BANNED_USERS)
                .document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            BannedUser::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, uid, OperationType.GET, path)
                    emit(null)
                }
        )
    }

    fun observePublicProfiles(): Flow<Map<String, PublicProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection(COLLECTION_PUBLIC_PROFILES)
                .whereEqualTo("visibility", CodePost.VISIBILITY_PUBLIC)
                .limit(PROFILES_LIMIT)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PublicProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).associateBy { profile -> profile.userId.ifBlank { profile.id } }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, uid, OperationType.LIST, COLLECTION_PUBLIC_PROFILES)
                    emit(emptyMap())
                }
        )
    }

    fun observeVerifiedCreators(): Flow<Map<String, VerifiedCreator>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection(COLLECTION_VERIFIED_CREATORS)
                .whereEqualTo("visibility", CodePost.VISIBILITY_PUBLIC)
                .limit(PROFILES_LIMIT)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        VerifiedCreator::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).associateBy { creator -> creator.userId.ifBlank { creator.id } }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, uid, OperationType.LIST, COLLECTION_VERIFIED_CREATORS)
                    emit(emptyMap())
                }
        )
    }

    fun observeBannedUsers(): Flow<List<BannedUser>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection(COLLECTION_BANNED_USERS)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BannedUser::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, uid, OperationType.LIST, COLLECTION_BANNED_USERS)
                    emit(emptyList())
                }
        )
    }

    fun observeUserHeartedPostIds(userId: String): Flow<Set<String>> =
        observeUserInteractionIds(userId, SUBCOLLECTION_HEARTS)

    fun observeUserBookmarkedPostIds(userId: String): Flow<Set<String>> =
        observeUserInteractionIds(userId, SUBCOLLECTION_BOOKMARKS)

    fun observeUserReportedPostIds(userId: String): Flow<Set<String>> =
        observeUserInteractionIds(userId, SUBCOLLECTION_REPORTS)

    private fun observeUserInteractionIds(userId: String, subcollection: String): Flow<Set<String>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch while observing $subcollection." }
        val path = "$COLLECTION_USERS/$userId/$subcollection"
        emitAll(
            db.collection(COLLECTION_USERS)
                .document(userId)
                .collection(subcollection)
                .snapshots()
                .map { snapshot -> snapshot.documents.map { it.id }.toSet() }
                .catch { error ->
                    logStreamErrorIfActive(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun publishPost(
        appName: String,
        downloaderCode: String,
        category: AppCategory,
        appVersion: String,
        deviceTarget: DeviceTarget,
        notes: String,
        authorDisplayName: String?,
    ): Result<Unit> {
        var docPath = COLLECTION_CODE_POSTS
        return try {
            val uid = requireUserId()
            val cleanAppName = CodePostValidator.sanitizeAppName(appName)
            val cleanCode = CodePostValidator.sanitizeCode(downloaderCode)
            val cleanVersion = CodePostValidator.sanitizeAppVersion(appVersion)
            val cleanNotes = CodePostValidator.sanitizeNotes(notes)
            val cleanAuthor = CodePostValidator.sanitizeAuthorName(authorDisplayName)

            require(CodePostValidator.isValidAppName(cleanAppName)) { "Invalid application name" }
            require(CodePostValidator.isValidDownloaderCode(cleanCode)) { "Invalid downloader code" }

            val docRef = db.collection(COLLECTION_CODE_POSTS).document()
            docPath = docRef.path
            val payload = mapOf(
                "authorId" to uid,
                "authorName" to cleanAuthor,
                "appName" to cleanAppName,
                "downloaderCode" to cleanCode,
                "category" to category.name,
                "appVersion" to cleanVersion,
                "deviceTarget" to deviceTarget.name,
                "notes" to cleanNotes,
                "heartsCount" to 0L,
                "copiesCount" to 0L,
                "reportsCount" to 0L,
                "verified" to false,
                "pinned" to false,
                "visibility" to CodePost.VISIBILITY_PUBLIC,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePost(
        postId: String,
        appName: String,
        downloaderCode: String,
        category: AppCategory,
        appVersion: String,
        deviceTarget: DeviceTarget,
        notes: String,
    ): Result<Unit> {
        val docPath = "$COLLECTION_CODE_POSTS/$postId"
        return try {
            requireUserId()
            require(postId.isNotBlank()) { "Post ID must not be blank" }
            val cleanAppName = CodePostValidator.sanitizeAppName(appName)
            val cleanCode = CodePostValidator.sanitizeCode(downloaderCode)
            val cleanVersion = CodePostValidator.sanitizeAppVersion(appVersion)
            val cleanNotes = CodePostValidator.sanitizeNotes(notes)
            require(CodePostValidator.isValidAppName(cleanAppName)) { "Invalid application name" }
            require(CodePostValidator.isValidDownloaderCode(cleanCode)) { "Invalid downloader code" }

            db.collection(COLLECTION_CODE_POSTS)
                .document(postId)
                .update(
                    mapOf(
                        "appName" to cleanAppName,
                        "downloaderCode" to cleanCode,
                        "category" to category.name,
                        "appVersion" to cleanVersion,
                        "deviceTarget" to deviceTarget.name,
                        "notes" to cleanNotes,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePost(postId: String): Result<Unit> {
        val docPath = "$COLLECTION_CODE_POSTS/$postId"
        return try {
            requireUserId()
            require(postId.isNotBlank()) { "Post ID must not be blank" }
            db.collection(COLLECTION_CODE_POSTS)
                .document(postId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleHeart(
        postId: String,
        currentlyHearted: Boolean,
    ): Result<Unit> {
        val docPath = "$COLLECTION_CODE_POSTS/$postId"
        return try {
            val uid = requireUserId()
            require(postId.isNotBlank()) { "Post ID must not be blank" }

            val postRef = db.collection(COLLECTION_CODE_POSTS).document(postId)
            val heartRef = db.collection(COLLECTION_USERS)
                .document(uid)
                .collection(SUBCOLLECTION_HEARTS)
                .document(postId)

            val batch = db.batch()
            if (currentlyHearted) {
                batch.delete(heartRef)
                batch.update(
                    postRef,
                    mapOf(
                        "heartsCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            } else {
                batch.set(
                    heartRef,
                    mapOf(
                        "postId" to postId,
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                )
                batch.update(
                    postRef,
                    mapOf(
                        "heartsCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleBookmark(
        postId: String,
        currentlyBookmarked: Boolean,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val docPath = "$COLLECTION_USERS/${uid ?: "unauthenticated"}/$SUBCOLLECTION_BOOKMARKS/$postId"
        return try {
            val activeUid = requireUserId()
            require(postId.isNotBlank()) { "Post ID must not be blank" }
            val bookmarkRef = db.collection(COLLECTION_USERS)
                .document(activeUid)
                .collection(SUBCOLLECTION_BOOKMARKS)
                .document(postId)
            if (currentlyBookmarked) {
                bookmarkRef.delete().await()
            } else {
                bookmarkRef.set(
                    mapOf(
                        "postId" to postId,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun reportBrokenCode(postId: String): Result<Unit> {
        val docPath = "$COLLECTION_CODE_POSTS/$postId"
        return try {
            val uid = requireUserId()
            require(postId.isNotBlank()) { "Post ID must not be blank" }
            val postRef = db.collection(COLLECTION_CODE_POSTS).document(postId)
            val reportRef = db.collection(COLLECTION_USERS)
                .document(uid)
                .collection(SUBCOLLECTION_REPORTS)
                .document(postId)
            val batch = db.batch()
            batch.set(
                reportRef,
                mapOf(
                    "postId" to postId,
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.update(
                postRef,
                mapOf(
                    "reportsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun incrementCopyCount(postId: String): Result<Unit> {
        val docPath = "$COLLECTION_CODE_POSTS/$postId"
        return try {
            requireUserId()
            require(postId.isNotBlank()) { "Post ID must not be blank" }
            db.collection(COLLECTION_CODE_POSTS)
                .document(postId)
                .update(
                    mapOf(
                        "copiesCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun moderatePost(
        postId: String,
        verified: Boolean? = null,
        pinned: Boolean? = null,
        resetReports: Boolean = false,
    ): Result<Unit> {
        val docPath = "$COLLECTION_CODE_POSTS/$postId"
        return try {
            requireUserId()
            require(postId.isNotBlank()) { "Post ID must not be blank" }
            val updates = buildMap<String, Any> {
                if (verified != null) put("verified", verified)
                if (pinned != null) put("pinned", pinned)
                if (resetReports) put("reportsCount", 0L)
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection(COLLECTION_CODE_POSTS)
                .document(postId)
                .update(updates)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveRemoteConfig(
        maintenanceEnabled: Boolean,
        maintenanceMessage: String,
        minVersionCode: Long,
        forceUpdateMessage: String,
        updateDownloaderCode: String,
        updateUrl: String,
        bannerEnabled: Boolean,
        bannerMessage: String,
    ): Result<Unit> {
        val docPath = "$COLLECTION_APP_CONFIG/$DOC_GLOBAL_CONFIG"
        return try {
            requireUserId()
            val cleanCode = CodePostValidator.sanitizeCode(updateDownloaderCode)
            val cleanUrl = updateUrl.trim()
            require(minVersionCode in 1L..CodePostValidator.MAX_VERSION_CODE) { "Invalid minVersionCode" }
            require(CodePostValidator.isValidOptionalCode(cleanCode)) { "Invalid update downloader code" }
            require(CodePostValidator.isValidOptionalHttpsUrl(cleanUrl)) { "Invalid update URL" }

            val payload = mapOf(
                "maintenanceEnabled" to maintenanceEnabled,
                "maintenanceMessage" to maintenanceMessage.trim().take(CodePostValidator.MAX_MESSAGE_LENGTH),
                "minVersionCode" to minVersionCode,
                "forceUpdateMessage" to forceUpdateMessage.trim().take(CodePostValidator.MAX_MESSAGE_LENGTH),
                "updateDownloaderCode" to cleanCode,
                "updateUrl" to cleanUrl,
                "bannerEnabled" to bannerEnabled,
                "bannerMessage" to bannerMessage.trim().take(CodePostValidator.MAX_BANNER_LENGTH),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection(COLLECTION_APP_CONFIG)
                .document(DOC_GLOBAL_CONFIG)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun banUser(
        targetUserId: String,
        targetUserName: String,
        reason: String,
    ): Result<Unit> {
        val docPath = "$COLLECTION_BANNED_USERS/$targetUserId"
        return try {
            val uid = requireUserId()
            require(targetUserId.isNotBlank() && targetUserId != uid) { "Invalid ban target" }
            val cleanName = CodePostValidator.sanitizeAuthorName(targetUserName)
            val cleanReason = reason.trim().ifEmpty { "Incumplimiento de normas" }
                .take(CodePostValidator.MAX_BAN_REASON_LENGTH)

            db.collection(COLLECTION_BANNED_USERS)
                .document(targetUserId)
                .set(
                    mapOf(
                        "userId" to targetUserId,
                        "userName" to cleanName,
                        "reason" to cleanReason,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun unbanUser(targetUserId: String): Result<Unit> {
        val docPath = "$COLLECTION_BANNED_USERS/$targetUserId"
        return try {
            requireUserId()
            require(targetUserId.isNotBlank()) { "Target user ID must not be blank" }
            db.collection(COLLECTION_BANNED_USERS)
                .document(targetUserId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun savePublicProfile(
        displayName: String,
        photoUrl: String,
        avatarPreset: AvatarPreset,
        telegramUrl: String,
    ): Result<Unit> {
        var docPath = COLLECTION_PUBLIC_PROFILES
        return try {
            val uid = requireUserId()
            docPath = "$COLLECTION_PUBLIC_PROFILES/$uid"
            val cleanName = displayName.trim()
            val cleanPhoto = photoUrl.trim()
            val cleanTelegram = CodePostValidator.normalizeTelegramUrl(telegramUrl)

            require(cleanName.isNotEmpty() && cleanName.length <= CodePostValidator.MAX_AUTHOR_NAME_LENGTH) {
                "Invalid display name"
            }
            require(CodePostValidator.isValidOptionalPhotoUrl(cleanPhoto)) {
                "Invalid photo URL"
            }
            require(CodePostValidator.isValidOptionalTelegramUrl(cleanTelegram)) {
                "Invalid Telegram URL"
            }

            val payload = mapOf(
                "userId" to uid,
                "displayName" to cleanName,
                "photoUrl" to cleanPhoto,
                "avatarPreset" to avatarPreset.name,
                "telegramUrl" to cleanTelegram,
                "visibility" to CodePost.VISIBILITY_PUBLIC,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection(COLLECTION_PUBLIC_PROFILES)
                .document(uid)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setCreatorVerification(
        targetUserId: String,
        targetDisplayName: String,
        badgeType: CreatorBadgeType,
    ): Result<Unit> {
        val docPath = "$COLLECTION_VERIFIED_CREATORS/$targetUserId"
        return try {
            requireUserId()
            require(targetUserId.isNotBlank()) { "Target user ID must not be blank" }
            val cleanName = CodePostValidator.sanitizeAuthorName(targetDisplayName)
            val payload = mapOf(
                "userId" to targetUserId,
                "displayName" to cleanName,
                "badgeType" to badgeType.name,
                "visibility" to CodePost.VISIBILITY_PUBLIC,
                "verifiedAt" to FieldValue.serverTimestamp(),
            )
            db.collection(COLLECTION_VERIFIED_CREATORS)
                .document(targetUserId)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun revokeCreatorVerification(targetUserId: String): Result<Unit> {
        val docPath = "$COLLECTION_VERIFIED_CREATORS/$targetUserId"
        return try {
            requireUserId()
            require(targetUserId.isNotBlank()) { "Target user ID must not be blank" }
            db.collection(COLLECTION_VERIFIED_CREATORS)
                .document(targetUserId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun logStreamErrorIfActive(
        error: Throwable,
        expectedUid: String,
        op: OperationType,
        path: String,
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    private companion object {
        const val COLLECTION_CODE_POSTS = "code_posts"
        const val COLLECTION_USERS = "users"
        const val COLLECTION_APP_CONFIG = "app_config"
        const val COLLECTION_BANNED_USERS = "banned_users"
        const val COLLECTION_PUBLIC_PROFILES = "public_profiles"
        const val COLLECTION_VERIFIED_CREATORS = "verified_creators"
        const val DOC_GLOBAL_CONFIG = "global"
        const val SUBCOLLECTION_HEARTS = "hearts"
        const val SUBCOLLECTION_BOOKMARKS = "bookmarks"
        const val SUBCOLLECTION_REPORTS = "reports"
        const val DEFAULT_FEED_LIMIT = 50L
        const val MAX_FEED_LIMIT = 300L
        const val PROFILES_LIMIT = 300L
    }
}
