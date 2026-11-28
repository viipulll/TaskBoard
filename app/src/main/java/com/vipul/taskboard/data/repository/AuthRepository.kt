package com.vipul.taskboard.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.vipul.taskboard.data.firebase.FirebaseProvider
import com.vipul.taskboard.data.model.User
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

class AuthRepository {

    private val auth: FirebaseAuth get() = FirebaseProvider.auth

    val currentUser: FirebaseUser?
        get() = auth.currentUser

    fun isUserLoggedIn(): Boolean = auth.currentUser != null

    fun observeAuthState(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        trySend(auth.currentUser)
        awaitClose {
            auth.removeAuthStateListener(listener)
        }
    }

    suspend fun register(fullName: String, email: String, password: String): Result<User> {
        return try {
            val authResult = withTimeout(15_000L) {
                auth.createUserWithEmailAndPassword(email, password).await()
            }
            val firebaseUser = authResult.user
                ?: return Result.failure(IllegalStateException("Account creation failed. Please try again."))

            val profileUpdate = UserProfileChangeRequest.Builder()
                .setDisplayName(fullName)
                .build()
            runCatching {
                withTimeout(10_000L) {
                    firebaseUser.updateProfile(profileUpdate).await()
                }
            }

            val uid = firebaseUser.uid
            val userMap = User.createDocumentMap(uid = uid, fullName = fullName, email = email)
            withTimeout(15_000L) {
                FirebaseProvider.userDocument(uid).set(userMap).await()
            }

            Result.success(
                User(
                    uid = uid,
                    fullName = fullName,
                    email = email
                )
            )
        } catch (e: Exception) {
            Result.failure(Exception(FirebaseProvider.mapErrorMessage(e, "Registration failed. Please try again.")))
        }
    }

    suspend fun login(email: String, password: String): Result<FirebaseUser> {
        return try {
            val authResult = withTimeout(15_000L) {
                auth.signInWithEmailAndPassword(email, password).await()
            }
            val firebaseUser = authResult.user
                ?: return Result.failure(IllegalStateException("Sign in failed. Please try again."))

            Result.success(firebaseUser)
        } catch (e: Exception) {
            Result.failure(Exception(FirebaseProvider.mapErrorMessage(e, "Sign in failed. Please check your credentials.")))
        }
    }

    suspend fun sendPasswordResetEmail(email: String): Result<Unit> {
        return try {
            withTimeout(15_000L) {
                auth.sendPasswordResetEmail(email).await()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(FirebaseProvider.mapErrorMessage(e, "Failed to send password reset email.")))
        }
    }

    suspend fun ensureOrRepairUserProfile(): Result<User> {
        val firebaseUser = auth.currentUser
            ?: return Result.failure(IllegalStateException("No authenticated user."))
        return try {
            val docRef = FirebaseProvider.userDocument(firebaseUser.uid)
            val snapshot = withTimeout(10_000L) { docRef.get().await() }
            if (snapshot.exists()) {
                val user = User.fromDocument(snapshot)
                    ?: return Result.failure(IllegalStateException("User profile is malformed."))
                Result.success(user)
            } else {
                val fallbackName = firebaseUser.displayName?.takeIf { it.isNotBlank() }
                    ?: firebaseUser.email?.substringBefore("@")?.ifBlank { "TaskBoard User" }
                    ?: "TaskBoard User"
                val email = firebaseUser.email ?: ""
                val map = User.createDocumentMap(firebaseUser.uid, fallbackName, email)
                withTimeout(10_000L) { docRef.set(map).await() }
                Result.success(User(uid = firebaseUser.uid, fullName = fallbackName, email = email))
            }
        } catch (e: Exception) {
            Result.failure(Exception(FirebaseProvider.mapErrorMessage(e, "Unable to load or create user profile.")))
        }
    }

    fun logout() {
        TaskRepository.getInstance().clearSessionData()
        auth.signOut()
    }

    companion object {
        @Volatile
        private var instance: AuthRepository? = null

        fun getInstance(): AuthRepository {
            return instance ?: synchronized(this) {
                instance ?: AuthRepository().also { instance = it }
            }
        }
    }
}
