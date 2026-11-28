package com.vipul.taskboard.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue

/**
 * Represents a TaskBoard user profile stored at `users/{userId}`.
 */
data class User(
    val uid: String = "",
    val fullName: String = "",
    val email: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun firstName(): String {
        val trimmed = fullName.trim()
        if (trimmed.isEmpty()) return email.substringBefore("@").ifEmpty { "User" }
        return trimmed.substringBefore(" ")
    }

    fun initials(): String {
        val parts = fullName.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return when {
            parts.size >= 2 -> "${parts.first().first()}${parts.last().first()}".uppercase()
            parts.size == 1 -> parts.first().take(2).uppercase()
            email.isNotBlank() -> email.take(2).uppercase()
            else -> "U"
        }
    }

    companion object {
        fun createDocumentMap(uid: String, fullName: String, email: String): Map<String, Any> = mapOf(
            "uid" to uid,
            "fullName" to fullName,
            "email" to email,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        fun fromDocument(doc: DocumentSnapshot): User? {
            if (!doc.exists()) return null
            return User(
                uid = doc.getString("uid") ?: doc.id,
                fullName = doc.getString("fullName") ?: "",
                email = doc.getString("email") ?: "",
                createdAt = doc.getTimestamp("createdAt"),
                updatedAt = doc.getTimestamp("updatedAt")
            )
        }
    }
}
