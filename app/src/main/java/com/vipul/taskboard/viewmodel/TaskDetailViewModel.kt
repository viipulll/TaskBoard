package com.vipul.taskboard.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vipul.taskboard.data.model.OperationState
import com.vipul.taskboard.data.model.Task
import com.vipul.taskboard.data.model.TaskPriority
import com.vipul.taskboard.data.model.TaskStatus
import com.vipul.taskboard.data.model.UiState
import com.vipul.taskboard.data.repository.TaskRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class TaskDetailViewModel : ViewModel() {

    private val taskRepository = TaskRepository.getInstance()

    private val _taskState = MutableStateFlow<UiState<Task>>(UiState.Loading)
    val taskState: StateFlow<UiState<Task>> = _taskState.asStateFlow()

    private val _mutationState = MutableStateFlow<OperationState>(OperationState.Idle)
    val mutationState: StateFlow<OperationState> = _mutationState.asStateFlow()

    private val _isDeleted = MutableStateFlow(false)
    val isDeleted: StateFlow<Boolean> = _isDeleted.asStateFlow()

    private var observeJob: Job? = null

    fun observeTask(taskId: String) {
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            taskRepository.observeTask(taskId).collect { state ->
                _taskState.value = state
            }
        }
    }

    fun updateTask(
        taskId: String,
        title: String,
        description: String,
        status: TaskStatus,
        priority: TaskPriority,
        dueDate: String
    ) {
        if (_mutationState.value is OperationState.Loading) return
        val trimmedTitle = title.trim()
        if (trimmedTitle.isEmpty()) {
            _mutationState.value = OperationState.Error("Task title cannot be empty.")
            return
        }

        viewModelScope.launch {
            _mutationState.value = OperationState.Loading
            val result = taskRepository.updateTask(
                taskId = taskId,
                title = trimmedTitle,
                description = description.trim(),
                status = status,
                priority = priority,
                dueDate = dueDate.trim().ifEmpty { "No due date" }
            )
            _mutationState.value = result.fold(
                onSuccess = { OperationState.Success("Task updated successfully.") },
                onFailure = { OperationState.Error(it.message ?: "Failed to update task.") }
            )
        }
    }

    fun deleteTask(taskId: String, title: String) {
        if (_mutationState.value is OperationState.Loading) return
        viewModelScope.launch {
            _mutationState.value = OperationState.Loading
            val result = taskRepository.deleteTask(taskId, title)
            if (result.isSuccess) {
                _isDeleted.value = true
                _mutationState.value = OperationState.Success("Task deleted.")
            } else {
                _mutationState.value = OperationState.Error(
                    result.exceptionOrNull()?.message ?: "Failed to delete task."
                )
            }
        }
    }

    fun resetMutationState() {
        _mutationState.value = OperationState.Idle
    }
}
