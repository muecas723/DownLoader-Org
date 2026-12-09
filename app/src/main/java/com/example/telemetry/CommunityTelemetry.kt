package com.example.telemetry

import android.os.Bundle
import com.google.firebase.Firebase
import com.google.firebase.analytics.analytics
import com.google.firebase.crashlytics.crashlytics

object CommunityTelemetry {

    fun setSessionContext(
        isAnonymous: Boolean,
        isAdmin: Boolean,
    ) {
        runCatching {
            val crashlytics = Firebase.crashlytics
            crashlytics.setCustomKey("is_anonymous", isAnonymous)
            crashlytics.setCustomKey("is_admin", isAdmin)
        }
    }

    fun recordNonFatal(
        operation: String,
        path: String?,
        throwable: Throwable,
    ) {
        runCatching {
            val crashlytics = Firebase.crashlytics
            crashlytics.setCustomKey("last_firestore_op", operation)
            if (!path.isNullOrBlank()) {
                crashlytics.setCustomKey("last_firestore_path", path.take(100))
            }
            crashlytics.recordException(throwable)
        }
    }

    fun logCodeCopied(category: String, deviceTarget: String, verifiedPost: Boolean) {
        logEvent("code_copied") {
            putString("category", category)
            putString("device_target", deviceTarget)
            putBoolean("verified_post", verifiedPost)
        }
    }

    fun logCodePublished(category: String, deviceTarget: String, hasNotes: Boolean) {
        logEvent("code_published") {
            putString("category", category)
            putString("device_target", deviceTarget)
            putBoolean("has_notes", hasNotes)
        }
    }

    fun logCodeShared(category: String) {
        logEvent("code_shared") {
            putString("category", category)
        }
    }

    fun logHeartToggled(added: Boolean) {
        logEvent("code_heart_toggled") {
            putBoolean("added", added)
        }
    }

    fun logBookmarkToggled(added: Boolean) {
        logEvent("code_bookmark_toggled") {
            putBoolean("added", added)
        }
    }

    fun logCreatorsDirectoryOpened() {
        logEvent("creators_directory_opened")
    }

    fun logVerifiedFilterToggled(enabled: Boolean) {
        logEvent("verified_filter_toggled") {
            putBoolean("enabled", enabled)
        }
    }

    fun logLoadMorePosts(newLimit: Long) {
        logEvent("feed_load_more") {
            putLong("new_limit", newLimit)
        }
    }

    fun logTelegramOpened() {
        logEvent("creator_telegram_opened")
    }

    fun logNotificationsEnabled(granted: Boolean) {
        logEvent("push_notifications_opt_in") {
            putBoolean("granted", granted)
        }
    }

    private inline fun logEvent(
        name: String,
        configure: Bundle.() -> Unit = {},
    ) {
        runCatching {
            val params = Bundle().apply(configure)
            Firebase.analytics.logEvent(name, params)
        }
    }
}
