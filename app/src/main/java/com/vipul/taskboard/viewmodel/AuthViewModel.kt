package com.vipul.taskboard.viewmodel

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vipul.taskboard.data.model.OperationState
import com.vipul.taskboard.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AuthViewModel : ViewModel() {

    private val authRepository = AuthRepository.getInstance()

    private val _loginState = MutableStateFlow<OperationState>(OperationState.Idle)
    val loginState: StateFlow<OperationState> = _loginState.asStateFlow()

    private val _registerState = MutableStateFlow<OperationState>(OperationState.Idle)
    val registerState: StateFlow<OperationState> = _registerState.asStateFlow()

    private val _resetPasswordState = MutableStateFlow<OperationState>(OperationState.Idle)
    val resetPasswordState: StateFlow<OperationState> = _resetPasswordState.asStateFlow()

    fun isLoggedIn(): Boolean = authRepository.isUserLoggedIn()

    fun login(email: String, password: String) {
        if (_loginState.value is OperationState.Loading) return

        val trimmedEmail = email.trim()
        if (trimmedEmail.isEmpty()) {
            _loginState.value = OperationState.Error("Please enter your email address.")
            return
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
            _loginState.value = OperationState.Error("Please enter a valid email address.")
            return
        }
        if (password.isEmpty()) {
            _loginState.value = OperationState.Error("Please enter your password.")
            return
        }

        viewModelScope.launch {
            _loginState.value = OperationState.Loading
            val result = authRepository.login(trimmedEmail, password)
            _loginState.value = result.fold(
                onSuccess = { OperationState.Success("Signed in successfully.") },
                onFailure = { OperationState.Error(it.message ?: "Sign in failed.") }
            )
        }
    }

    fun register(
        fullName: String,
        email: String,
        password: String,
        termsAccepted: Boolean
    ) {
        if (_registerState.value is OperationState.Loading) return

        val trimmedName = fullName.trim()
        val trimmedEmail = email.trim()

        when {
            trimmedName.length < 2 -> {
                _registerState.value = OperationState.Error("Please enter your full name (at least 2 characters).")
                return
            }
            trimmedEmail.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches() -> {
                _registerState.value = OperationState.Error("Please enter a valid email address.")
                return
            }
            password.length < 6 -> {
                _registerState.value = OperationState.Error("Password must be at least 6 characters long.")
                return
            }
            !termsAccepted -> {
                _registerState.value = OperationState.Error("Please accept the Terms of Service and Privacy Policy.")
                return
            }
        }

        viewModelScope.launch {
            _registerState.value = OperationState.Loading
            val result = authRepository.register(trimmedName, trimmedEmail, password)
            _registerState.value = result.fold(
                onSuccess = { OperationState.Success("Account created successfully.") },
                onFailure = { OperationState.Error(it.message ?: "Registration failed.") }
            )
        }
    }

    fun sendPasswordReset(email: String) {
        if (_resetPasswordState.value is OperationState.Loading) return

        val trimmedEmail = email.trim()
        if (trimmedEmail.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
            _resetPasswordState.value = OperationState.Error("Enter a valid email address above first.")
            return
        }

        viewModelScope.launch {
            _resetPasswordState.value = OperationState.Loading
            val result = authRepository.sendPasswordResetEmail(trimmedEmail)
            _resetPasswordState.value = result.fold(
                onSuccess = { OperationState.Success("Password reset email sent to $trimmedEmail.") },
                onFailure = { OperationState.Error(it.message ?: "Failed to send password reset email.") }
            )
        }
    }

    fun resetLoginState() {
        _loginState.value = OperationState.Idle
    }

    fun resetRegisterState() {
        _registerState.value = OperationState.Idle
    }

    fun resetPasswordResetState() {
        _resetPasswordState.value = OperationState.Idle
    }
}
