package com.vipul.taskboard.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vipul.taskboard.data.model.ActivityItem
import com.vipul.taskboard.data.model.DashboardStats
import com.vipul.taskboard.data.model.OperationState
import com.vipul.taskboard.data.model.Task
import com.vipul.taskboard.data.model.TaskPriority
import com.vipul.taskboard.data.model.TaskStatus
import com.vipul.taskboard.data.model.UiState
import com.vipul.taskboard.data.model.User
import com.vipul.taskboard.data.repository.AuthRepository
import com.vipul.taskboard.data.repository.TaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TaskBoardViewModel : ViewModel() {

    private val taskRepository = TaskRepository.getInstance()
    private val authRepository = AuthRepository.getInstance()

    val tasksState: StateFlow<UiState<List<Task>>> = taskRepository.tasksState
    val activitiesState: StateFlow<UiState<List<ActivityItem>>> = taskRepository.activitiesState
    val userProfileState: StateFlow<UiState<User>> = taskRepository.userProfileState

    val dashboardStats: StateFlow<DashboardStats> = tasksState
        .map { state ->
            if (state is UiState.Success) {
                val tasks = state.data
                DashboardStats(
                    total = tasks.size,
                    todo = tasks.count { it.status == TaskStatus.TODO },
                    inProgress = tasks.count { it.status == TaskStatus.IN_PROGRESS },
                    completed = tasks.count { it.status == TaskStatus.COMPLETED }
                )
            } else {
                DashboardStats()
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardStats())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _mutationState = MutableStateFlow<OperationState>(OperationState.Idle)
    val mutationState: StateFlow<OperationState> = _mutationState.asStateFlow()

    fun startObserving() {
        taskRepository.ensureListeningForCurrentUser()
    }

    fun retryAll() {
        taskRepository.retryListeners()
    }

    fun repairMissingProfile() {
        if (_mutationState.value is OperationState.Loading) return
        viewModelScope.launch {
            _mutationState.value = OperationState.Loading
            val result = authRepository.ensureOrRepairUserProfile()
            if (result.isSuccess) {
                taskRepository.retryListeners()
                _mutationState.value = OperationState.Success("Profile initialized.")
            } else {
                _mutationState.value = OperationState.Error(
                    result.exceptionOrNull()?.message ?: "Failed to initialize profile."
                )
            }
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun createTask(
        title: String,
        description: String,
        status: TaskStatus,
        priority: TaskPriority,
        dueDate: String
    ) {
        if (_mutationState.value is OperationState.Loading) return
        val trimmedTitle = title.trim()
        if (trimmedTitle.isEmpty()) {
            _mutationState.value = OperationState.Error("Please enter a task title.")
            return
        }

        viewModelScope.launch {
            _mutationState.value = OperationState.Loading
            val result = taskRepository.createTask(
                title = trimmedTitle,
                description = description.trim(),
                status = status,
                priority = priority,
                dueDate = dueDate.trim().ifEmpty { "No due date" }
            )
            _mutationState.value = result.fold(
                onSuccess = { OperationState.Success("Task created successfully.") },
                onFailure = { OperationState.Error(it.message ?: "Failed to create task.") }
            )
        }
    }

    fun updateTaskStatus(taskId: String, taskTitle: String, newStatus: TaskStatus) {
        viewModelScope.launch {
            val result = taskRepository.updateTaskStatus(taskId, taskTitle, newStatus)
            if (result.isFailure) {
                _mutationState.value = OperationState.Error(
                    result.exceptionOrNull()?.message ?: "Failed to update task status."
                )
            }
        }
    }

    fun deleteTask(taskId: String, taskTitle: String) {
        if (_mutationState.value is OperationState.Loading) return
        viewModelScope.launch {
            _mutationState.value = OperationState.Loading
            val result = taskRepository.deleteTask(taskId, taskTitle)
            _mutationState.value = result.fold(
                onSuccess = { OperationState.Success("Task deleted.") },
                onFailure = { OperationState.Error(it.message ?: "Failed to delete task.") }
            )
        }
    }

    fun currentUserInitials(): String = taskRepository.currentUserInitials()

    fun logout() {
        authRepository.logout()
    }

    fun resetMutationState() {
        _mutationState.value = OperationState.Idle
    }
}
