package com.vipul.taskboard.data.repository

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.vipul.taskboard.data.firebase.FirebaseProvider
import com.vipul.taskboard.data.model.ActivityItem
import com.vipul.taskboard.data.model.Task
import com.vipul.taskboard.data.model.TaskPriority
import com.vipul.taskboard.data.model.TaskStatus
import com.vipul.taskboard.data.model.UiState
import com.vipul.taskboard.data.model.User
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

/**
 * Firestore-backed repository managing real-time tasks, activities, and user profile
 * strictly scoped to the currently authenticated Firebase user's UID.
 */
class TaskRepository {

    private val _tasksState = MutableStateFlow<UiState<List<Task>>>(UiState.Loading)
    val tasksState: StateFlow<UiState<List<Task>>> = _tasksState.asStateFlow()

    private val _activitiesState = MutableStateFlow<UiState<List<ActivityItem>>>(UiState.Loading)
    val activitiesState: StateFlow<UiState<List<ActivityItem>>> = _activitiesState.asStateFlow()

    private val _userProfileState = MutableStateFlow<UiState<User>>(UiState.Loading)
    val userProfileState: StateFlow<UiState<User>> = _userProfileState.asStateFlow()

    private var activeUid: String? = null
    private var tasksListener: ListenerRegistration? = null
    private var activitiesListener: ListenerRegistration? = null
    private var userListener: ListenerRegistration? = null

    /**
     * Attaches real-time Firestore listeners for the currently authenticated user.
     * Prevents duplicate listeners for the same UID and clears previous user data on switch.
     */
    @Synchronized
    fun ensureListeningForCurrentUser() {
        val currentUser = FirebaseProvider.auth.currentUser
        if (currentUser == null) {
            clearSessionData()
            _tasksState.value = UiState.Error("Please sign in to view your tasks.")
            _activitiesState.value = UiState.Error("Please sign in to view your activity.")
            _userProfileState.value = UiState.Error("Please sign in to view your profile.")
            return
        }

        val uid = currentUser.uid
        if (activeUid == uid && tasksListener != null && userListener != null && activitiesListener != null) {
            return
        }

        attachListeners(uid)
    }

    @Synchronized
    fun retryListeners() {
        val uid = FirebaseProvider.auth.currentUser?.uid
        if (uid == null) {
            clearSessionData()
            _tasksState.value = UiState.Error("You are not signed in.")
            _activitiesState.value = UiState.Error("You are not signed in.")
            _userProfileState.value = UiState.Error("You are not signed in.")
            return
        }
        attachListeners(uid)
    }

    @Synchronized
    private fun attachListeners(uid: String) {
        detachListeners()
        activeUid = uid
        _tasksState.value = UiState.Loading
        _activitiesState.value = UiState.Loading
        _userProfileState.value = UiState.Loading

        userListener = FirebaseProvider.userDocument(uid)
            .addSnapshotListener { snapshot, error ->
                if (activeUid != uid) return@addSnapshotListener
                if (error != null) {
                    _userProfileState.value = UiState.Error(
                        FirebaseProvider.mapErrorMessage(error, "Failed to load user profile.")
                    )
                    return@addSnapshotListener
                }
                if (snapshot == null || !snapshot.exists()) {
                    _userProfileState.value = UiState.Error(
                        "User profile not found. Tap Retry to initialize your profile."
                    )
                    return@addSnapshotListener
                }
                val user = User.fromDocument(snapshot)
                if (user != null) {
                    _userProfileState.value = UiState.Success(user)
                } else {
                    _userProfileState.value = UiState.Error("Unable to parse user profile.")
                }
            }

        tasksListener = FirebaseProvider.tasksCollection(uid)
            .addSnapshotListener { snapshot, error ->
                if (activeUid != uid) return@addSnapshotListener
                if (error != null) {
                    _tasksState.value = UiState.Error(
                        FirebaseProvider.mapErrorMessage(error, "Failed to load tasks.")
                    )
                    return@addSnapshotListener
                }
                if (snapshot == null) {
                    _tasksState.value = UiState.Empty
                    return@addSnapshotListener
                }
                val tasks = snapshot.documents
                    .mapNotNull { Task.fromDocument(it) }
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }

                _tasksState.value = if (tasks.isEmpty()) UiState.Empty else UiState.Success(tasks)
            }

        activitiesListener = FirebaseProvider.activitiesCollection(uid)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(50)
            .addSnapshotListener { snapshot, error ->
                if (activeUid != uid) return@addSnapshotListener
                if (error != null) {
                    _activitiesState.value = UiState.Error(
                        FirebaseProvider.mapErrorMessage(error, "Failed to load activity history.")
                    )
                    return@addSnapshotListener
                }
                if (snapshot == null) {
                    _activitiesState.value = UiState.Empty
                    return@addSnapshotListener
                }
                val activities = snapshot.documents
                    .mapNotNull { ActivityItem.fromDocument(it) }
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }

                _activitiesState.value = if (activities.isEmpty()) UiState.Empty else UiState.Success(activities)
            }
    }

    @Synchronized
    private fun detachListeners() {
        tasksListener?.remove()
        tasksListener = null
        activitiesListener?.remove()
        activitiesListener = null
        userListener?.remove()
        userListener = null
    }

    /**
     * Removes all active Firestore snapshot listeners and wipes user-specific in-memory state.
     * Must be called on logout or account switch.
     */
    @Synchronized
    fun clearSessionData() {
        detachListeners()
        activeUid = null
        _tasksState.value = UiState.Loading
        _activitiesState.value = UiState.Loading
        _userProfileState.value = UiState.Loading
    }

    fun observeTask(taskId: String): Flow<UiState<Task>> = callbackFlow {
        val uid = FirebaseProvider.auth.currentUser?.uid
        if (uid == null) {
            trySend(UiState.Error("You must be signed in to view this task."))
            close()
            return@callbackFlow
        }

        trySend(UiState.Loading)
        val registration = FirebaseProvider.tasksCollection(uid).document(taskId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(
                        UiState.Error(
                            FirebaseProvider.mapErrorMessage(error, "Failed to load task details.")
                        )
                    )
                    return@addSnapshotListener
                }
                if (snapshot == null || !snapshot.exists()) {
                    trySend(UiState.Empty)
                    return@addSnapshotListener
                }
                val task = Task.fromDocument(snapshot)
                if (task != null) {
                    trySend(UiState.Success(task))
                } else {
                    trySend(UiState.Error("Unable to read task data."))
                }
            }

        awaitClose {
            registration.remove()
        }
    }

    suspend fun createTask(
        title: String,
        description: String,
        status: TaskStatus,
        priority: TaskPriority,
        dueDate: String
    ): Result<String> {
        val uid = FirebaseProvider.auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("You must be signed in to create a task."))

        return try {
            val docRef = FirebaseProvider.tasksCollection(uid).document()
            val taskId = docRef.id
            val data = Task.createDocumentMap(
                taskId = taskId,
                userId = uid,
                title = title,
                description = description,
                status = status,
                priority = priority,
                dueDate = dueDate
            )
            withTimeout(12_000L) {
                docRef.set(data).await()
            }
            recordActivity(uid = uid, action = "created task", target = title)
            Result.success(taskId)
        } catch (e: TimeoutCancellationException) {
            Result.failure(Exception("Task creation timed out. Check your internet connection and retry."))
        } catch (e: Exception) {
            Result.failure(Exception(FirebaseProvider.mapErrorMessage(e, "Failed to create task.")))
        }
    }

    suspend fun updateTask(
        taskId: String,
        title: String,
        description: String,
        status: TaskStatus,
        priority: TaskPriority,
        dueDate: String
    ): Result<Unit> {
        val uid = FirebaseProvider.auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("You must be signed in to update a task."))

        return try {
            val updates = Task.updateDocumentMap(
                title = title,
                description = description,
                status = status,
                priority = priority,
                dueDate = dueDate
            )
            withTimeout(12_000L) {
                FirebaseProvider.tasksCollection(uid).document(taskId).update(updates).await()
            }
            recordActivity(uid = uid, action = "updated task", target = title)
            Result.success(Unit)
        } catch (e: TimeoutCancellationException) {
            Result.failure(Exception("Task update timed out. Check your internet connection and retry."))
        } catch (e: Exception) {
            Result.failure(Exception(FirebaseProvider.mapErrorMessage(e, "Failed to update task.")))
        }
    }

    suspend fun updateTaskStatus(
        taskId: String,
        taskTitle: String,
        newStatus: TaskStatus
    ): Result<Unit> {
        val uid = FirebaseProvider.auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("You must be signed in to update task status."))

        return try {
            val updates = mapOf(
                "status" to newStatus.firestoreValue,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            withTimeout(12_000L) {
                FirebaseProvider.tasksCollection(uid).document(taskId).update(updates).await()
            }
            recordActivity(
                uid = uid,
                action = "moved task",
                target = "$taskTitle to ${newStatus.displayLabel}"
            )
            Result.success(Unit)
        } catch (e: TimeoutCancellationException) {
            Result.failure(Exception("Status update timed out. Check your internet connection and retry."))
        } catch (e: Exception) {
            Result.failure(Exception(FirebaseProvider.mapErrorMessage(e, "Failed to update task status.")))
        }
    }

    suspend fun deleteTask(taskId: String, taskTitle: String): Result<Unit> {
        val uid = FirebaseProvider.auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("You must be signed in to delete a task."))

        return try {
            withTimeout(12_000L) {
                FirebaseProvider.tasksCollection(uid).document(taskId).delete().await()
            }
            recordActivity(uid = uid, action = "deleted task", target = taskTitle)
            Result.success(Unit)
        } catch (e: TimeoutCancellationException) {
            Result.failure(Exception("Delete timed out. Check your internet connection and retry."))
        } catch (e: Exception) {
            Result.failure(Exception(FirebaseProvider.mapErrorMessage(e, "Failed to delete task.")))
        }
    }

    fun currentUserInitials(): String {
        val profile = (_userProfileState.value as? UiState.Success)?.data
        if (profile != null) return profile.initials()
        val authUser = FirebaseProvider.auth.currentUser
        val name = authUser?.displayName?.takeIf { it.isNotBlank() }
        if (name != null) {
            return User(uid = authUser.uid, fullName = name, email = authUser.email ?: "").initials()
        }
        return authUser?.email?.take(2)?.uppercase() ?: "U"
    }

    private suspend fun recordActivity(uid: String, action: String, target: String) {
        runCatching {
            val profile = (_userProfileState.value as? UiState.Success)?.data
            val authUser = FirebaseProvider.auth.currentUser
            val userName = profile?.fullName?.takeIf { it.isNotBlank() }
                ?: authUser?.displayName?.takeIf { it.isNotBlank() }
                ?: authUser?.email?.substringBefore("@")
                ?: "You"
            val initials = profile?.initials() ?: currentUserInitials()

            val docRef = FirebaseProvider.activitiesCollection(uid).document()
            val data = ActivityItem.createDocumentMap(
                activityId = docRef.id,
                userId = uid,
                userName = userName,
                userInitials = initials,
                action = action,
                target = target
            )
            withTimeout(8_000L) {
                docRef.set(data).await()
            }
        }
    }

    companion object {
        @Volatile
        private var instance: TaskRepository? = null

        fun getInstance(): TaskRepository {
            return instance ?: synchronized(this) {
                instance ?: TaskRepository().also { instance = it }
            }
        }
    }
}
