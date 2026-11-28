package com.vipul.taskboard.data.firebase

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.TimeoutCancellationException
import java.io.IOException
import java.net.UnknownHostException

/**
 * Central provider for Firebase Auth and Cloud Firestore references and error mapping.
 */
object FirebaseProvider {

    const val COLLECTION_USERS = "users"
    const val COLLECTION_TASKS = "tasks"
    const val COLLECTION_ACTIVITIES = "activities"

    val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    fun usersCollection(): CollectionReference =
        firestore.collection(COLLECTION_USERS)

    fun userDocument(uid: String): DocumentReference =
        usersCollection().document(uid)

    fun tasksCollection(uid: String): CollectionReference =
        userDocument(uid).collection(COLLECTION_TASKS)

    fun activitiesCollection(uid: String): CollectionReference =
        userDocument(uid).collection(COLLECTION_ACTIVITIES)

    fun mapErrorMessage(error: Throwable, fallback: String = "Something went wrong. Please try again."): String {
        return when (error) {
            is FirebaseAuthInvalidUserException ->
                "No account found with this email address."
            is FirebaseAuthInvalidCredentialsException ->
                "Invalid email or password. Please check your credentials."
            is FirebaseAuthUserCollisionException ->
                "An account with this email address already exists."
            is FirebaseAuthWeakPasswordException ->
                "Password is too weak. Please use at least 6 characters."
            is FirebaseNetworkException ->
                "No internet connection. Please check your network and try again."
            is FirebaseTooManyRequestsException ->
                "Too many failed attempts. Please wait a moment and try again."
            is FirebaseAuthException ->
                error.localizedMessage ?: "Authentication failed."
            is FirebaseFirestoreException -> when (error.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    "Permission denied. Please sign in with the correct account."
                FirebaseFirestoreException.Code.UNAVAILABLE,
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                    "Unable to connect to the server. Check your internet connection and retry."
                FirebaseFirestoreException.Code.NOT_FOUND ->
                    "The requested record was not found."
                FirebaseFirestoreException.Code.UNAUTHENTICATED ->
                    "Your session expired. Please sign in again."
                else -> error.localizedMessage ?: fallback
            }
            is TimeoutCancellationException ->
                "Server request timed out. Please check your internet connection and Firebase setup, then try again."
            is UnknownHostException, is IOException ->
                "No internet connection. Please check your network and try again."
            else -> error.localizedMessage?.takeIf { it.isNotBlank() } ?: fallback
        }
    }
}
