package com.vipul.taskboard

import com.vipul.taskboard.data.model.ActivityItem
import com.vipul.taskboard.data.model.DashboardStats
import com.vipul.taskboard.data.model.Task
import com.vipul.taskboard.data.model.TaskPriority
import com.vipul.taskboard.data.model.TaskStatus
import com.vipul.taskboard.data.model.User
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskBoardModelsTest {

    @Test
    fun userHelpers_computeFirstNameAndInitials() {
        val twoPart = User(uid = "u1", fullName = "Vipul Sharma", email = "vipul@example.com")
        assertEquals("Vipul", twoPart.firstName())
        assertEquals("VS", twoPart.initials())

        val singlePart = User(uid = "u2", fullName = "Priya", email = "priya@example.com")
        assertEquals("Priya", singlePart.firstName())
        assertEquals("PR", singlePart.initials())

        val blankName = User(uid = "u3", fullName = "", email = "alex@example.com")
        assertEquals("alex", blankName.firstName())
        assertEquals("AL", blankName.initials())
    }

    @Test
    fun taskStatus_parsesAllSupportedLabels() {
        assertEquals(TaskStatus.TODO, TaskStatus.fromString("To Do"))
        assertEquals(TaskStatus.TODO, TaskStatus.fromString("TODO"))
        assertEquals(TaskStatus.IN_PROGRESS, TaskStatus.fromString("In Progress"))
        assertEquals(TaskStatus.IN_PROGRESS, TaskStatus.fromString("IN_PROGRESS"))
        assertEquals(TaskStatus.COMPLETED, TaskStatus.fromString("Done"))
        assertEquals(TaskStatus.COMPLETED, TaskStatus.fromString("Completed"))
        assertEquals(TaskStatus.COMPLETED, TaskStatus.fromString("COMPLETED"))
    }

    @Test
    fun taskPriority_parsesAllSupportedLevels() {
        assertEquals(TaskPriority.LOW, TaskPriority.fromString("Low"))
        assertEquals(TaskPriority.LOW, TaskPriority.fromString("LOW"))
        assertEquals(TaskPriority.MEDIUM, TaskPriority.fromString("Medium"))
        assertEquals(TaskPriority.HIGH, TaskPriority.fromString("High"))
        assertEquals(TaskPriority.HIGH, TaskPriority.fromString("HIGH"))
    }

    @Test
    fun taskDocumentMaps_includeRequiredFirestoreFields() {
        val createMap = Task.createDocumentMap(
            taskId = "task_1234",
            userId = "uid_abc",
            title = "Wire Firestore",
            description = "Use snapshot listeners",
            status = TaskStatus.IN_PROGRESS,
            priority = TaskPriority.HIGH,
            dueDate = "Dec 01, 2026"
        )
        assertEquals("task_1234", createMap["taskId"])
        assertEquals("uid_abc", createMap["userId"])
        assertEquals("Wire Firestore", createMap["title"])
        assertEquals("In Progress", createMap["status"])
        assertEquals("High", createMap["priority"])
        assertTrue(createMap.containsKey("createdAt"))
        assertTrue(createMap.containsKey("updatedAt"))

        val task = Task(taskId = "task_1234", userId = "uid_abc", title = "Wire Firestore")
        assertEquals("TB-1234", task.shortKey())
    }

    @Test
    fun dashboardStats_calculatesCompletionPercentage() {
        val empty = DashboardStats()
        assertEquals(0, empty.completionPercent)

        val partial = DashboardStats(total = 4, todo = 1, inProgress = 1, completed = 2)
        assertEquals(50, partial.completionPercent)
    }

    @Test
    fun activityDocumentMap_includesOwnerAndTargetFields() {
        val map = ActivityItem.createDocumentMap(
            activityId = "act_1",
            userId = "uid_abc",
            userName = "Vipul Sharma",
            userInitials = "VS",
            action = "created task",
            target = "Wire Firestore"
        )
        assertEquals("act_1", map["activityId"])
        assertEquals("uid_abc", map["userId"])
        assertEquals("created task", map["action"])
        assertEquals("Wire Firestore", map["target"])
        assertTrue(map.containsKey("createdAt"))
    }
}
