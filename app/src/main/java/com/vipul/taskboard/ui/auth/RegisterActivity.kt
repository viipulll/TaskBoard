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
import com.vipul.taskboard.databinding.ActivityRegisterBinding
import com.vipul.taskboard.ui.MainActivity
import com.vipul.taskboard.viewmodel.AuthViewModel
import kotlinx.coroutines.launch

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private val authViewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener {
            finish()
        }

        binding.btnRegister.setOnClickListener {
            binding.tvRegisterError.visibility = View.GONE
            val fullName = binding.etFullName.text?.toString() ?: ""
            val email = binding.etWorkEmail.text?.toString() ?: ""
            val password = binding.etPasswordReg.text?.toString() ?: ""
            val termsAccepted = binding.cbTerms.isChecked
            authViewModel.register(fullName, email, password, termsAccepted)
        }

        binding.tvGoToLogin.setOnClickListener {
            finish()
        }

        observeRegisterState()
    }

    private fun observeRegisterState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                authViewModel.registerState.collect { state ->
                    when (state) {
                        is OperationState.Idle -> setLoading(false)
                        is OperationState.Loading -> {
                            setLoading(true)
                            binding.tvRegisterError.visibility = View.GONE
                        }
                        is OperationState.Success -> {
                            setLoading(false)
                            authViewModel.resetRegisterState()
                            Toast.makeText(
                                this@RegisterActivity,
                                "Account created successfully!",
                                Toast.LENGTH_SHORT
                            ).show()
                            val intent = Intent(this@RegisterActivity, MainActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                            }
                            startActivity(intent)
                            finish()
                        }
                        is OperationState.Error -> {
                            setLoading(false)
                            binding.tvRegisterError.text = state.message
                            binding.tvRegisterError.visibility = View.VISIBLE
                        }
                    }
                }
            }
        }
    }

    private fun setLoading(isLoading: Boolean) {
        binding.progressRegister.visibility = if (isLoading) View.VISIBLE else View.GONE
        binding.btnRegister.isEnabled = !isLoading
        binding.btnRegister.text = if (isLoading) "Creating Account..." else "Create Account"
        binding.etFullName.isEnabled = !isLoading
        binding.etWorkEmail.isEnabled = !isLoading
        binding.etPasswordReg.isEnabled = !isLoading
        binding.cbTerms.isEnabled = !isLoading
        binding.tvGoToLogin.isEnabled = !isLoading
    }
}
