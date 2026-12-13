package com.example.auth

import android.content.Context
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

object GoogleAuthHelper {

    private const val TAG = "GoogleAuthHelper"
    const val ANON_AUTH_TIMEOUT_MS = 8_000L
    private const val FAILURE_COOLDOWN_MS = 5_000L

    private val anonymousAuthMutex = Mutex()
    @Volatile
    private var lastFailureAtMs: Long = 0L
    @Volatile
    private var lastFailureError: Throwable? = null

    fun resetAuthBackoff() {
        lastFailureAtMs = 0L
        lastFailureError = null
    }

    private fun isFirebaseReady(context: Context): Boolean {
        return runCatching {
            if (FirebaseApp.getApps(context.applicationContext).isEmpty()) {
                FirebaseApp.initializeApp(context.applicationContext)
            }
            FirebaseApp.getApps(context.applicationContext).isNotEmpty()
        }.getOrDefault(false)
    }

    internal suspend fun resolveAnonymousUid(
        currentUidProvider: () -> String?,
        signInAnonymouslyAction: suspend () -> String?,
        nowMsProvider: () -> Long = { System.currentTimeMillis() },
        forceRetry: Boolean = false
    ): Result<String> {
        val existingUid = currentUidProvider()?.takeIf { it.isNotBlank() }
        if (existingUid != null) {
            return Result.success(existingUid)
        }
        return anonymousAuthMutex.withLock {
            val lockedUid = currentUidProvider()?.takeIf { it.isNotBlank() }
            if (lockedUid != null) {
                return@withLock Result.success(lockedUid)
            }
            val now = nowMsProvider()
            val recentFailure = lastFailureError
            if (!forceRetry && recentFailure != null && (now - lastFailureAtMs) < FAILURE_COOLDOWN_MS) {
                return@withLock Result.failure(recentFailure)
            }
            try {
                val uid = withTimeout(ANON_AUTH_TIMEOUT_MS) {
                    signInAnonymouslyAction()
                }?.takeIf { it.isNotBlank() }
                    ?: throw IllegalStateException("Firebase devolvió un usuario anónimo vacío.")
                lastFailureAtMs = 0L
                lastFailureError = null
                Log.i(TAG, "Sesión anónima iniciada automáticamente: uid=$uid")
                Result.success(uid)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastFailureAtMs = nowMsProvider()
                lastFailureError = e
                Log.e(TAG, "Error en signInAnonymously: ${e.message}", e)
                Result.failure(e)
            }
        }
    }

    suspend fun ensureAnonymousSession(
        context: Context,
        auth: FirebaseAuth = Firebase.auth,
        forceRetry: Boolean = false
    ): Result<String> {
        if (!isFirebaseReady(context)) {
            val error = IllegalStateException("Firebase no está inicializado en este proyecto.")
            Log.e(TAG, "ensureAnonymousSession: Firebase no inicializado", error)
            return Result.failure(error)
        }
        return resolveAnonymousUid(
            currentUidProvider = { auth.currentUser?.uid },
            signInAnonymouslyAction = { auth.signInAnonymously().await().user?.uid },
            forceRetry = forceRetry
        )
    }

    fun attemptAnonymousSignIn(
        context: Context,
        scope: CoroutineScope,
        forceRetry: Boolean = false,
        onAuthSuccess: (String) -> Unit = {},
        onAuthError: (String) -> Unit = {}
    ) {
        if (isFirebaseReady(context)) {
            val currentUid = Firebase.auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            if (currentUid != null) {
                onAuthSuccess(currentUid)
                return
            }
        }
        scope.launch {
            ensureAnonymousSession(context = context, forceRetry = forceRetry)
                .onSuccess { uid -> onAuthSuccess(uid) }
                .onFailure { err ->
                    onAuthError(err.localizedMessage ?: err.message ?: "Error al autenticar de forma anónima.")
                }
        }
    }
}
