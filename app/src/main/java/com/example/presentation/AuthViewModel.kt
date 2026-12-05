package com.example.presentation

import androidx.lifecycle.ViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface AuthGateState {
    data object CheckingSession : AuthGateState
    data class SignedOut(
        val isSigningIn: Boolean = false,
        val errorMessage: String? = null
    ) : AuthGateState
    data class Authenticated(val user: FirebaseUser) : AuthGateState
}

/**
 * Root authentication ViewModel observing FirebaseAuth state and coordinating
 * background silent sign-in and optional interactive Google Sign-In for Cloud Sync.
 */
class AuthViewModel : ViewModel() {

    private val auth: FirebaseAuth = Firebase.auth

    private val _gateState = MutableStateFlow<AuthGateState>(
        auth.currentUser?.let { AuthGateState.Authenticated(it) } ?: AuthGateState.SignedOut()
    )
    val gateState: StateFlow<AuthGateState> = _gateState.asStateFlow()

    private val authStateListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val user = firebaseAuth.currentUser
        if (user != null) {
            _gateState.value = AuthGateState.Authenticated(user)
        } else {
            val current = _gateState.value
            if (current is AuthGateState.Authenticated) {
                _gateState.value = AuthGateState.SignedOut()
            }
        }
    }

    init {
        auth.addAuthStateListener(authStateListener)
    }

    fun onSilentCheckCompletedUnauthenticated() {
        if (auth.currentUser == null) {
            _gateState.value = AuthGateState.SignedOut()
        } else {
            _gateState.value = AuthGateState.Authenticated(auth.currentUser!!)
        }
    }

    fun onInteractiveSignInStarted() {
        _gateState.value = AuthGateState.SignedOut(
            isSigningIn = true,
            errorMessage = null
        )
    }

    fun onInteractiveSignInSuccess() {
        val user = auth.currentUser
        if (user != null) {
            _gateState.value = AuthGateState.Authenticated(user)
        } else {
            _gateState.value = AuthGateState.SignedOut(
                isSigningIn = false,
                errorMessage = "Authentication completed, but no active session was found. Please try again."
            )
        }
    }

    fun onInteractiveSignInCancelled() {
        if (auth.currentUser == null) {
            _gateState.value = AuthGateState.SignedOut(
                isSigningIn = false,
                errorMessage = null
            )
        }
    }

    fun onInteractiveSignInError(message: String) {
        if (auth.currentUser == null) {
            _gateState.value = AuthGateState.SignedOut(
                isSigningIn = false,
                errorMessage = message
            )
        }
    }

    fun dismissError() {
        val current = _gateState.value
        if (current is AuthGateState.SignedOut && current.errorMessage != null) {
            _gateState.value = current.copy(errorMessage = null)
        }
    }

    fun onSignedOut() {
        _gateState.value = AuthGateState.SignedOut(
            isSigningIn = false,
            errorMessage = null
        )
    }

    override fun onCleared() {
        super.onCleared()
        auth.removeAuthStateListener(authStateListener)
    }
}
