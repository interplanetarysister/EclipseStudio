package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.credentials.CredentialManager
import com.example.data.firebase.configureAppCheck
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.navigation.AppShell
import com.example.ui.theme.EclipseStudioTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must initialize App Check before any Firebase AI or Firestore calls.
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            EclipseStudioTheme {
                val auth = remember { Firebase.auth }
                val credentialManager = remember { CredentialManager.create(this) }
                val scope = rememberCoroutineScope()
                var currentUser by remember { mutableStateOf(auth.currentUser) }

                DisposableEffect(auth) {
                    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                        currentUser = firebaseAuth.currentUser
                    }
                    auth.addAuthStateListener(listener)
                    onDispose { auth.removeAuthStateListener(listener) }
                }

                val user = currentUser
                if (user == null) {
                    AuthScreen(
                        onAuthSuccess = { currentUser = auth.currentUser },
                    )
                } else {
                    key(user.uid) {
                        val displayName = user.displayName?.takeIf { it.isNotBlank() }
                            ?: user.email?.substringBefore('@')
                            ?: "Creator"
                        AppShell(
                            currentUserId = user.uid,
                            userDisplayName = displayName,
                            onSignOut = {
                                signOutUser(
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onSignOutComplete = { currentUser = null },
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}
