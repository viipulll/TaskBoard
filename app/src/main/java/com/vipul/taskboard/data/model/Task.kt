package com.vipul.taskboard.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue

/**
 * Represents a personal task stored at `users/{userId}/tasks/{taskId}`.
 */
data class Task(
    val taskId: String = "",
    val title: String = "",
    val description: String = "",
    val status: TaskStatus = TaskStatus.TODO,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val dueDate: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
    val userId: String = ""
) {
    fun shortKey(): String {
        val suffix = taskId.takeLast(4).uppercase()
        return if (suffix.isNotEmpty()) "TB-$suffix" else "TASK"
    }

    companion object {
        fun createDocumentMap(
            taskId: String,
            userId: String,
            title: String,
            description: String,
            status: TaskStatus,
            priority: TaskPriority,
            dueDate: String
        ): Map<String, Any> = mapOf(
            "taskId" to taskId,
            "userId" to userId,
            "title" to title,
            "description" to description,
            "status" to status.firestoreValue,
            "priority" to priority.firestoreValue,
            "dueDate" to dueDate,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        fun updateDocumentMap(
            title: String,
            description: String,
            status: TaskStatus,
            priority: TaskPriority,
            dueDate: String
        ): Map<String, Any> = mapOf(
            "title" to title,
            "description" to description,
            "status" to status.firestoreValue,
            "priority" to priority.firestoreValue,
            "dueDate" to dueDate,
            "updatedAt" to FieldValue.serverTimestamp()
        )

        fun fromDocument(doc: DocumentSnapshot): Task? {
            if (!doc.exists()) return null
            return Task(
                taskId = doc.getString("taskId") ?: doc.id,
                title = doc.getString("title") ?: "",
                description = doc.getString("description") ?: "",
                status = TaskStatus.fromString(doc.getString("status")),
                priority = TaskPriority.fromString(doc.getString("priority")),
                dueDate = doc.getString("dueDate") ?: "",
                createdAt = doc.getTimestamp("createdAt"),
                updatedAt = doc.getTimestamp("updatedAt"),
                userId = doc.getString("userId") ?: ""
            )
        }
    }
}

enum class TaskStatus(val firestoreValue: String, val displayLabel: String) {
    TODO("To Do", "To Do"),
    IN_PROGRESS("In Progress", "In Progress"),
    COMPLETED("Done", "Done");

    companion object {
        fun fromString(value: String?): TaskStatus {
            return when (value?.trim()?.lowercase()) {
                "to do", "todo" -> TODO
                "in progress", "in_progress", "inprogress" -> IN_PROGRESS
                "done", "completed", "complete" -> COMPLETED
                else -> TODO
            }
        }
    }
}

enum class TaskPriority(val firestoreValue: String, val displayLabel: String) {
    LOW("Low", "Low"),
    MEDIUM("Medium", "Medium"),
    HIGH("High", "High");

    companion object {
        fun fromString(value: String?): TaskPriority {
            return when (value?.trim()?.lowercase()) {
                "low" -> LOW
                "high" -> HIGH
                else -> MEDIUM
            }
        }
    }
}
