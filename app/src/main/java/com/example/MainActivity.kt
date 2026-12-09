package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.compose.runtime.LaunchedEffect
import com.example.auth.AuthScreen
import com.example.auth.authSnapshotFlow
import com.example.auth.toAuthSnapshot
import com.example.data.BOOTSTRAPPED_ADMIN_EMAIL
import com.example.data.CodePostRepository
import com.example.notifications.CommunityNotifications
import com.example.telemetry.CommunityTelemetry
import com.example.ui.CommunityFeedScreen
import com.example.ui.CommunityFeedViewModel
import com.example.ui.theme.DownloaderComunitarioTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        CommunityNotifications.ensureChannel(this)
        CommunityNotifications.subscribeToCommunityTopic()
        setContent {
            DownloaderComunitarioTheme {
                DownloaderComunitarioApp()
            }
        }
    }
}

@Composable
fun DownloaderComunitarioApp(
    auth: FirebaseAuth = Firebase.auth,
) {
    val session by auth.authSnapshotFlow().collectAsStateWithLifecycle(
        initialValue = auth.currentUser?.toAuthSnapshot()
    )
    val current = session
    if (current == null) {
        AuthScreen(onAuthSuccess = { /* AuthSnapshot listener drives navigation */ })
    } else {
        val uid = current.uid
        val displayName = current.displayName ?: "Usuario"
        val isAnonymous = current.isAnonymous
        val isAdmin = !isAnonymous &&
            current.email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) &&
            current.isEmailVerified
        LaunchedEffect(isAnonymous, isAdmin) {
            CommunityTelemetry.setSessionContext(isAnonymous = isAnonymous, isAdmin = isAdmin)
        }
        val sessionKey = "${uid}_${isAnonymous}"

        key(sessionKey) {
            val viewModel: CommunityFeedViewModel = viewModel(
                key = sessionKey,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        CommunityFeedViewModel(
                            repository = CodePostRepository(db),
                            currentUserId = uid,
                            currentUserDisplayName = displayName,
                            currentUserPhotoUrl = current.photoUrl,
                            isAnonymous = isAnonymous,
                            isAdmin = isAdmin,
                        )
                    }
                },
            )
            CommunityFeedScreen(
                viewModel = viewModel,
                userDisplayName = displayName,
            )
        }
    }
}
