package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.attemptAutoSignIn
import com.example.auth.authStateFlow
import com.example.auth.onGoogleSignInClicked
import com.example.data.repo.ProfileRepository
import com.example.ui.auth.LoginScreen
import com.example.ui.auth.SplashScreen
import com.example.ui.navigation.AuthenticatedApp
import com.example.ui.theme.JejakListrikTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            JejakListrikTheme {
                val context = this@MainActivity
                val credentialManager = remember { CredentialManager.create(context) }
                val db = remember {
                    FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
                }
                val profileRepository = remember(db) { ProfileRepository(db) }
                val scope = rememberCoroutineScope()

                val authStateFlow = remember { Firebase.auth.authStateFlow() }
                val currentUser by authStateFlow.collectAsStateWithLifecycle(
                    initialValue = Firebase.auth.currentUser
                )

                var showSplash by remember { mutableStateOf(true) }
                var signInLoading by remember { mutableStateOf(false) }
                val loginSnackbarHostState = remember { SnackbarHostState() }

                LaunchedEffect(Unit) {
                    val startMs = System.currentTimeMillis()
                    attemptAutoSignIn(context, credentialManager, profileRepository)
                    val elapsed = System.currentTimeMillis() - startMs
                    if (elapsed < 900L) {
                        delay(900L - elapsed)
                    }
                    showSplash = false
                }

                when {
                    showSplash -> {
                        SplashScreen()
                    }
                    currentUser == null -> {
                        LoginScreen(
                            isLoading = signInLoading,
                            snackbarHostState = loginSnackbarHostState,
                            onGoogleSignInClick = {
                                if (signInLoading) return@LoginScreen
                                signInLoading = true
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    profileRepository = profileRepository,
                                    scope = scope,
                                    onAuthSuccess = { queued ->
                                        signInLoading = false
                                        if (queued) {
                                            scope.launch {
                                                loginSnackbarHostState.showSnackbar(
                                                    context.getString(R.string.msg_saved_offline)
                                                )
                                            }
                                        }
                                    },
                                    onAuthError = { errRes ->
                                        signInLoading = false
                                        scope.launch {
                                            loginSnackbarHostState.showSnackbar(
                                                context.getString(errRes)
                                            )
                                        }
                                    },
                                    onAuthCancelled = {
                                        signInLoading = false
                                        scope.launch {
                                            loginSnackbarHostState.showSnackbar(
                                                context.getString(R.string.auth_cancelled)
                                            )
                                        }
                                    }
                                )
                            }
                        )
                    }
                    else -> {
                        val user = currentUser!!
                        key(user.uid) {
                            AuthenticatedApp(
                                user = user,
                                credentialManager = credentialManager
                            )
                        }
                    }
                }
            }
        }
    }
}
