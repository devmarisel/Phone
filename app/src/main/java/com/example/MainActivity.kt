package com.example

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AppDatabase
import com.example.data.DreamXIRepository
import com.example.data.FirebaseGameRepository
import com.example.ui.DreamXIApp
import com.example.ui.auth.AuthScreen
import com.example.ui.screens.SplashIntroScreen
import com.example.ui.theme.DreamXITheme
import com.example.viewmodel.ClubViewModel
import com.example.viewmodel.MatchViewModel
import com.example.viewmodel.MultiplayerViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DreamXITheme {
                var showSplash by rememberSaveable { mutableStateOf(true) }
                if (showSplash) {
                    SplashIntroScreen(onFinished = { showSplash = false })
                } else {
                    MariselRootNavigation()
                }
            }
        }
    }
}

@Composable
private fun MariselRootNavigation(auth: FirebaseAuth = Firebase.auth) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("marisel_auth_prefs", Context.MODE_PRIVATE) }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var isGuest by rememberSaveable { mutableStateOf(prefs.getBoolean("guest_mode", false)) }

    val user = currentUser
    LaunchedEffect(user) {
        if (user != null && isGuest) {
            isGuest = false
            prefs.edit().putBoolean("guest_mode", false).apply()
        }
    }

    if (user == null && !isGuest) {
        AuthScreen(
            onAuthSuccess = {
                isGuest = false
                prefs.edit().putBoolean("guest_mode", false).apply()
            },
            onPlayAsGuest = {
                isGuest = true
                prefs.edit().putBoolean("guest_mode", true).apply()
            },
        )
    } else {
        val activeGuest = user == null && isGuest
        val uid = user?.uid ?: "guest_local"
        key(uid) {
            val clubViewModel: ClubViewModel = viewModel(
                key = "club_$uid",
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                        val localRepo = DreamXIRepository(AppDatabase.getInstance(app).dreamXIDao())
                        val firebaseRepo = FirebaseGameRepository(db)
                        ClubViewModel(localRepo, firebaseRepo, isGuestMode = activeGuest)
                    }
                },
            )
            val matchViewModel: MatchViewModel = viewModel(
                key = "match_$uid",
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val localRepo = DreamXIRepository(AppDatabase.getInstance(app).dreamXIDao())
                        MatchViewModel(localRepo)
                    }
                },
            )
            val multiplayerViewModel: MultiplayerViewModel = viewModel(
                key = "mp_$uid",
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                        val firebaseRepo = FirebaseGameRepository(db)
                        MultiplayerViewModel(firebaseRepo, uid, isGuestMode = activeGuest)
                    }
                },
            )
            DreamXIApp(
                currentUserId = uid,
                userDisplayName = if (activeGuest) "Guest Manager" else user?.displayName,
                isGuest = activeGuest,
                onExitGuest = {
                    isGuest = false
                    prefs.edit().putBoolean("guest_mode", false).apply()
                },
                clubViewModel = clubViewModel,
                matchViewModel = matchViewModel,
                multiplayerViewModel = multiplayerViewModel,
            )
        }
    }
}
