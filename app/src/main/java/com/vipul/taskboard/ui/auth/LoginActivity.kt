package com.vipul.taskboard.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.vipul.taskboard.data.model.OperationState
import com.vipul.taskboard.databinding.ActivityLoginBinding
import com.vipul.taskboard.ui.MainActivity
import com.vipul.taskboard.viewmodel.AuthViewModel
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val authViewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (authViewModel.isLoggedIn()) {
            navigateToDashboard()
            return
        }

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupClickListeners()
        observeAuthStates()
    }

    private fun setupClickListeners() {
        binding.btnLogin.setOnClickListener {
            binding.tvLoginError.visibility = View.GONE
            val email = binding.etEmail.text?.toString() ?: ""
            val password = binding.etPassword.text?.toString() ?: ""
            authViewModel.login(email, password)
        }

        binding.tvGoToRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }

        binding.tvForgotPassword.setOnClickListener {
            binding.tvLoginError.visibility = View.GONE
            val email = binding.etEmail.text?.toString() ?: ""
            authViewModel.sendPasswordReset(email)
        }
    }

    private fun observeAuthStates() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    authViewModel.loginState.collect { state ->
                        when (state) {
                            is OperationState.Idle -> setLoading(false)
                            is OperationState.Loading -> {
                                setLoading(true)
                                binding.tvLoginError.visibility = View.GONE
                            }
                            is OperationState.Success -> {
                                setLoading(false)
                                authViewModel.resetLoginState()
                                Toast.makeText(this@LoginActivity, "Signed in successfully!", Toast.LENGTH_SHORT).show()
                                navigateToDashboard()
                            }
                            is OperationState.Error -> {
                                setLoading(false)
                                binding.tvLoginError.text = state.message
                                binding.tvLoginError.visibility = View.VISIBLE
                            }
                        }
                    }
                }

                launch {
                    authViewModel.resetPasswordState.collect { state ->
                        when (state) {
                            is OperationState.Idle -> Unit
                            is OperationState.Loading -> {
                                binding.tvForgotPassword.isEnabled = false
                            }
                            is OperationState.Success -> {
                                binding.tvForgotPassword.isEnabled = true
                                Toast.makeText(this@LoginActivity, state.message ?: "Reset email sent.", Toast.LENGTH_LONG).show()
                                authViewModel.resetPasswordResetState()
                            }
                            is OperationState.Error -> {
                                binding.tvForgotPassword.isEnabled = true
                                binding.tvLoginError.text = state.message
                                binding.tvLoginError.visibility = View.VISIBLE
                                authViewModel.resetPasswordResetState()
                            }
                        }
                    }
                }
            }
        }
    }

    private fun setLoading(isLoading: Boolean) {
        binding.progressLogin.visibility = if (isLoading) View.VISIBLE else View.GONE
        binding.btnLogin.isEnabled = !isLoading
        binding.btnLogin.text = if (isLoading) "Signing In..." else "Sign In"
        binding.etEmail.isEnabled = !isLoading
        binding.etPassword.isEnabled = !isLoading
        binding.tvGoToRegister.isEnabled = !isLoading
    }

    private fun navigateToDashboard() {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }
}
