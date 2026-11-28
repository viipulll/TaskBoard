package com.vipul.taskboard.data.model

sealed class UiState<out T> {
    data object Loading : UiState<Nothing>()
    data class Success<T>(val data: T) : UiState<T>()
    data object Empty : UiState<Nothing>()
    data class Error(val message: String) : UiState<Nothing>()
}

sealed class OperationState {
    data object Idle : OperationState()
    data object Loading : OperationState()
    data class Success(val message: String? = null) : OperationState()
    data class Error(val message: String) : OperationState()
}

data class DashboardStats(
    val total: Int = 0,
    val todo: Int = 0,
    val inProgress: Int = 0,
    val completed: Int = 0
) {
    val completionPercent: Int
        get() = if (total > 0) (completed * 100) / total else 0
}
