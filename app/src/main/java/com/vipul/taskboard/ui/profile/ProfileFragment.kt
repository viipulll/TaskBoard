package com.vipul.taskboard.ui.profile

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.vipul.taskboard.data.firebase.FirebaseProvider
import com.vipul.taskboard.data.model.UiState
import com.vipul.taskboard.data.model.User
import com.vipul.taskboard.databinding.FragmentProfileBinding
import com.vipul.taskboard.ui.auth.LoginActivity
import com.vipul.taskboard.viewmodel.TaskBoardViewModel
import kotlinx.coroutines.launch

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!
    private val viewModel: TaskBoardViewModel by activityViewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnProfileRetry.setOnClickListener {
            viewModel.repairMissingProfile()
        }

        binding.btnLogout.setOnClickListener {
            viewModel.logout()
            Toast.makeText(requireContext(), "Signed out", Toast.LENGTH_SHORT).show()
            val intent = Intent(requireContext(), LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
            requireActivity().finish()
        }

        observeProfile()
    }

    private fun observeProfile() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.userProfileState.collect { state ->
                    when (state) {
                        is UiState.Loading -> {
                            binding.pbProfileLoading.visibility = View.VISIBLE
                            binding.layoutProfileError.visibility = View.GONE
                            bindAuthFallback()
                        }
                        is UiState.Empty -> {
                            binding.pbProfileLoading.visibility = View.GONE
                            binding.layoutProfileError.visibility = View.VISIBLE
                            binding.tvProfileError.text = "User profile not found."
                            bindAuthFallback()
                        }
                        is UiState.Error -> {
                            binding.pbProfileLoading.visibility = View.GONE
                            binding.layoutProfileError.visibility = View.VISIBLE
                            binding.tvProfileError.text = state.message
                            bindAuthFallback()
                        }
                        is UiState.Success -> {
                            binding.pbProfileLoading.visibility = View.GONE
                            binding.layoutProfileError.visibility = View.GONE
                            val user = state.data
                            binding.tvProfileName.text = user.fullName.ifBlank { user.firstName() }
                            binding.tvProfileEmail.text = user.email
                            binding.tvProfileInitials.text = user.initials()
                            binding.tvProfileRole.text = "Personal Workspace"
                        }
                    }
                }
            }
        }
    }

    private fun bindAuthFallback() {
        val authUser = FirebaseProvider.auth.currentUser
        if (authUser != null) {
            val fallbackUser = User(
                uid = authUser.uid,
                fullName = authUser.displayName ?: "",
                email = authUser.email ?: ""
            )
            binding.tvProfileName.text = fallbackUser.fullName.ifBlank { fallbackUser.firstName() }
            binding.tvProfileEmail.text = fallbackUser.email
            binding.tvProfileInitials.text = fallbackUser.initials()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
