package com.vipul.taskboard.data.model

import android.text.format.DateUtils
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue

/**
 * Represents a genuine per-user task activity log stored at `users/{userId}/activities/{activityId}`.
 */
data class ActivityItem(
    val activityId: String = "",
    val userId: String = "",
    val userName: String = "",
    val userInitials: String = "",
    val action: String = "",
    val target: String = "",
    val createdAt: Timestamp? = null
) {
    fun relativeTime(): String {
        val timeMs = createdAt?.toDate()?.time ?: return "Just now"
        val now = System.currentTimeMillis()
        return if (now - timeMs < DateUtils.MINUTE_IN_MILLIS) {
            "Just now"
        } else {
            DateUtils.getRelativeTimeSpanString(timeMs, now, DateUtils.MINUTE_IN_MILLIS).toString()
        }
    }

    companion object {
        fun createDocumentMap(
            activityId: String,
            userId: String,
            userName: String,
            userInitials: String,
            action: String,
            target: String
        ): Map<String, Any> = mapOf(
            "activityId" to activityId,
            "userId" to userId,
            "userName" to userName,
            "userInitials" to userInitials,
            "action" to action,
            "target" to target,
            "createdAt" to FieldValue.serverTimestamp()
        )

        fun fromDocument(doc: DocumentSnapshot): ActivityItem? {
            if (!doc.exists()) return null
            return ActivityItem(
                activityId = doc.getString("activityId") ?: doc.id,
                userId = doc.getString("userId") ?: "",
                userName = doc.getString("userName") ?: "",
                userInitials = doc.getString("userInitials") ?: "U",
                action = doc.getString("action") ?: "",
                target = doc.getString("target") ?: "",
                createdAt = doc.getTimestamp("createdAt")
            )
        }
    }
}
