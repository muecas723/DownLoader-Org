package com.example.data

import androidx.annotation.Keep
import androidx.annotation.StringRes
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val BOOTSTRAPPED_ADMIN_EMAIL = "jeregut222k@gmail.com"
const val BROKEN_REPORT_WARNING_THRESHOLD = 3L

enum class AppCategory(@StringRes val labelRes: Int) {
    STREAMING(R.string.cat_streaming),
    LIVE_TV(R.string.cat_live_tv),
    PLAYERS(R.string.cat_players),
    UTILITIES(R.string.cat_utilities),
    GAMES(R.string.cat_games),
    OTHER(R.string.cat_other);

    companion object {
        fun fromRaw(raw: String?): AppCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class DeviceTarget(
    @StringRes val labelRes: Int,
    @StringRes val shortLabelRes: Int,
) {
    ALL(R.string.device_all, R.string.device_all),
    TV(R.string.device_tv, R.string.device_short_tv),
    MOBILE(R.string.device_mobile, R.string.device_short_mobile);

    companion object {
        fun fromRaw(raw: String?): DeviceTarget =
            entries.firstOrNull { it.name == raw } ?: ALL
    }
}

@Keep
@IgnoreExtraProperties
data class CodePost(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val appName: String = "",
    val downloaderCode: String = "",
    val category: String = AppCategory.OTHER.name,
    val appVersion: String = "",
    val deviceTarget: String = DeviceTarget.ALL.name,
    val notes: String = "",
    val heartsCount: Long = 0L,
    val copiesCount: Long = 0L,
    val reportsCount: Long = 0L,
    val verified: Boolean = false,
    val pinned: Boolean = false,
    val visibility: String = VISIBILITY_PUBLIC,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedCategory: AppCategory
        get() = AppCategory.fromRaw(category)

    val parsedDeviceTarget: DeviceTarget
        get() = DeviceTarget.fromRaw(deviceTarget)

    companion object {
        const val VISIBILITY_PUBLIC = "public"
    }
}

@Keep
@IgnoreExtraProperties
data class AppRemoteConfig(
    @DocumentId val id: String = "",
    val maintenanceEnabled: Boolean = false,
    val maintenanceMessage: String = "",
    val minVersionCode: Long = 1L,
    val forceUpdateMessage: String = "",
    val updateDownloaderCode: String = "",
    val updateUrl: String = "",
    val bannerEnabled: Boolean = false,
    val bannerMessage: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class BannedUser(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val reason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

enum class AvatarPreset(val label: String) {
    DOWNLOAD("Descarga"),
    BOLT("Rayo"),
    TV("TV"),
    ROCKET("Cohete"),
    GAMEPAD("Gaming"),
    FIRE("Fuego"),
    STAR("Estrella"),
    SHIELD("Escudo");

    companion object {
        fun fromRaw(raw: String?): AvatarPreset =
            entries.firstOrNull { it.name == raw } ?: DOWNLOAD
    }
}

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val photoUrl: String = "",
    val avatarPreset: String = AvatarPreset.DOWNLOAD.name,
    val telegramUrl: String = "",
    val visibility: String = CodePost.VISIBILITY_PUBLIC,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedAvatarPreset: AvatarPreset
        get() = AvatarPreset.fromRaw(avatarPreset)
}

enum class CreatorBadgeType(
    @StringRes val labelRes: Int,
    @StringRes val shortLabelRes: Int,
) {
    CREATOR(R.string.creator_badge_creator, R.string.creator_badge_short_creator),
    MODDER(R.string.creator_badge_modder, R.string.creator_badge_short_modder),
    OFFICIAL(R.string.creator_badge_official, R.string.creator_badge_short_official);

    companion object {
        fun fromRaw(raw: String?): CreatorBadgeType =
            entries.firstOrNull { it.name == raw } ?: CREATOR
    }
}

@Keep
@IgnoreExtraProperties
data class VerifiedCreator(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val badgeType: String = CreatorBadgeType.CREATOR.name,
    val visibility: String = CodePost.VISIBILITY_PUBLIC,
    @ServerTimestamp val verifiedAt: Timestamp? = null,
) {
    val parsedBadgeType: CreatorBadgeType
        get() = CreatorBadgeType.fromRaw(badgeType)
}

enum class FeedSortMode {
    HEARTS,
    DATE,
    BOOKMARKS,
    MY_POSTS,
}

sealed interface FeedUiState {
    data object Loading : FeedUiState
    data class Success(
        val posts: List<CodePost>,
        val heartedPostIds: Set<String>,
        val bookmarkedPostIds: Set<String>,
        val reportedPostIds: Set<String>,
        val remoteConfig: AppRemoteConfig,
        val userBan: BannedUser?,
        val publicProfiles: Map<String, PublicProfile> = emptyMap(),
        val verifiedCreators: Map<String, VerifiedCreator> = emptyMap(),
    ) : FeedUiState
    data class Error(val message: String) : FeedUiState
}

object CodePostValidator {
    const val MAX_APP_NAME_LENGTH = 60
    const val MAX_CODE_LENGTH = 20
    const val MAX_APP_VERSION_LENGTH = 20
    const val MAX_NOTES_LENGTH = 140
    const val MAX_AUTHOR_NAME_LENGTH = 50
    const val MAX_MESSAGE_LENGTH = 300
    const val MAX_BANNER_LENGTH = 200
    const val MAX_BAN_REASON_LENGTH = 200
    const val MAX_PHOTO_URL_LENGTH = 500
    const val MAX_TELEGRAM_URL_LENGTH = 120
    const val MAX_VERSION_CODE = 999999L
    val CODE_REGEX = Regex("^[a-zA-Z0-9._\\-]+$")
    val TELEGRAM_URL_REGEX = Regex("^https://(t\\.me|telegram\\.me)/[a-zA-Z0-9_+/\\-]+$")

    fun sanitizeAppName(raw: String): String = raw.trim()

    fun sanitizeCode(raw: String): String = raw.trim()

    fun sanitizeAppVersion(raw: String): String = raw.trim().take(MAX_APP_VERSION_LENGTH)

    fun sanitizeNotes(raw: String): String = raw.trim().take(MAX_NOTES_LENGTH)

    fun sanitizeAuthorName(raw: String?): String {
        val cleaned = raw?.trim().orEmpty()
        return when {
            cleaned.isEmpty() -> "Usuario"
            cleaned.length > MAX_AUTHOR_NAME_LENGTH -> cleaned.take(MAX_AUTHOR_NAME_LENGTH)
            else -> cleaned
        }
    }

    fun normalizeTelegramUrl(raw: String): String {
        val trimmed = raw.trim().trimEnd('/')
        if (trimmed.isEmpty()) return ""
        return when {
            trimmed.startsWith("@") -> "https://t.me/${trimmed.removePrefix("@")}"
            trimmed.startsWith("t.me/", ignoreCase = true) ->
                "https://t.me/${trimmed.substring(5)}"
            trimmed.startsWith("telegram.me/", ignoreCase = true) ->
                "https://telegram.me/${trimmed.substring(12)}"
            trimmed.startsWith("http://t.me/", ignoreCase = true) ->
                "https://t.me/${trimmed.substring(12)}"
            trimmed.startsWith("http://telegram.me/", ignoreCase = true) ->
                "https://telegram.me/${trimmed.substring(19)}"
            trimmed.startsWith("https://t.me/", ignoreCase = true) ->
                "https://t.me/${trimmed.substring(13)}"
            trimmed.startsWith("https://telegram.me/", ignoreCase = true) ->
                "https://telegram.me/${trimmed.substring(20)}"
            else -> trimmed
        }
    }

    fun isValidAppName(appName: String): Boolean =
        appName.isNotEmpty() && appName.length <= MAX_APP_NAME_LENGTH

    fun isValidDownloaderCode(code: String): Boolean =
        code.isNotEmpty() && code.length <= MAX_CODE_LENGTH && CODE_REGEX.matches(code)

    fun isValidOptionalCode(code: String): Boolean =
        code.isEmpty() || isValidDownloaderCode(code)

    fun isValidOptionalHttpsUrl(url: String): Boolean =
        url.isEmpty() || (url.length <= MAX_MESSAGE_LENGTH && url.startsWith("https://"))

    fun isValidOptionalPhotoUrl(url: String): Boolean =
        url.isEmpty() || (url.length <= MAX_PHOTO_URL_LENGTH && url.startsWith("https://"))

    fun isValidOptionalTelegramUrl(url: String): Boolean =
        url.isEmpty() || (url.length <= MAX_TELEGRAM_URL_LENGTH && TELEGRAM_URL_REGEX.matches(url))
}
