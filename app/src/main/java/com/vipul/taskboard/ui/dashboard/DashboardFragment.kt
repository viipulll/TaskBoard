package com.vipul.taskboard.ui.dashboard

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.vipul.taskboard.data.firebase.FirebaseProvider
import com.vipul.taskboard.data.model.UiState
import com.vipul.taskboard.databinding.FragmentDashboardBinding
import com.vipul.taskboard.ui.MainActivity
import com.vipul.taskboard.ui.task.CreateTaskBottomSheet
import com.vipul.taskboard.ui.task.TaskDetailActivity
import com.vipul.taskboard.viewmodel.TaskBoardViewModel
import kotlinx.coroutines.launch

class DashboardFragment : Fragment() {

    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!
    private val viewModel: TaskBoardViewModel by activityViewModels()
    private lateinit var taskAdapter: TaskAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        taskAdapter = TaskAdapter(
            initialsProvider = { viewModel.currentUserInitials() },
            onTaskClick = { task ->
                startActivity(TaskDetailActivity.newIntent(requireContext(), task.taskId))
            }
        )
        binding.rvRecentTasks.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = taskAdapter
        }

        binding.fabAddTask.setOnClickListener {
            CreateTaskBottomSheet.newInstance().show(parentFragmentManager, "CreateTaskBottomSheet")
        }

        binding.tvSeeAllTasks.setOnClickListener {
            (activity as? MainActivity)?.navigateToBoardTab()
        }

        binding.btnWorkspace.setOnClickListener {
            (activity as? MainActivity)?.navigateToBoardTab()
        }

        binding.btnDashboardRetry.setOnClickListener {
            viewModel.retryAll()
        }

        observeDashboard()
    }

    private fun observeDashboard() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.userProfileState.collect { profileState ->
                        val fallbackName = FirebaseProvider.auth.currentUser?.displayName
                            ?.takeIf { it.isNotBlank() }
                            ?.substringBefore(" ")
                            ?: FirebaseProvider.auth.currentUser?.email?.substringBefore("@")
                            ?: "there"

                        val firstName = when (profileState) {
                            is UiState.Success -> profileState.data.firstName()
                            else -> fallbackName
                        }
                        binding.tvGreeting.text = "Hello, $firstName!"
                    }
                }

                launch {
                    viewModel.dashboardStats.collect { stats ->
                        binding.tvStatTotal.text = stats.total.toString()
                        binding.tvStatInProgress.text = stats.inProgress.toString()
                        binding.tvStatCompleted.text = stats.completed.toString()
                        binding.tvStatTodo.text = stats.todo.toString()
                        binding.tvProgressCount.text = "${stats.completed} / ${stats.total} tasks"
                        binding.progressBarSprint.progress = stats.completionPercent
                    }
                }

                launch {
                    viewModel.tasksState.collect { state ->
                        when (state) {
                            is UiState.Loading -> {
                                binding.pbDashboardLoading.visibility = View.VISIBLE
                                binding.layoutDashboardEmpty.visibility = View.GONE
                                binding.layoutDashboardError.visibility = View.GONE
                                binding.rvRecentTasks.visibility = View.GONE
                            }
                            is UiState.Empty -> {
                                binding.pbDashboardLoading.visibility = View.GONE
                                binding.layoutDashboardEmpty.visibility = View.VISIBLE
                                binding.layoutDashboardError.visibility = View.GONE
                                binding.rvRecentTasks.visibility = View.GONE
                                taskAdapter.submitList(emptyList())
                            }
                            is UiState.Error -> {
                                binding.pbDashboardLoading.visibility = View.GONE
                                binding.layoutDashboardEmpty.visibility = View.GONE
                                binding.layoutDashboardError.visibility = View.VISIBLE
                                binding.tvDashboardError.text = state.message
                                binding.rvRecentTasks.visibility = View.GONE
                            }
                            is UiState.Success -> {
                                binding.pbDashboardLoading.visibility = View.GONE
                                binding.layoutDashboardEmpty.visibility = View.GONE
                                binding.layoutDashboardError.visibility = View.GONE
                                binding.rvRecentTasks.visibility = View.VISIBLE
                                taskAdapter.submitList(state.data.take(5))
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
