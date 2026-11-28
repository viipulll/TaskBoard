package com.vipul.taskboard.ui.board

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.vipul.taskboard.data.model.OperationState
import com.vipul.taskboard.data.model.Task
import com.vipul.taskboard.data.model.TaskStatus
import com.vipul.taskboard.data.model.UiState
import com.vipul.taskboard.databinding.FragmentBoardBinding
import com.vipul.taskboard.ui.task.CreateTaskBottomSheet
import com.vipul.taskboard.ui.task.TaskDetailActivity
import com.vipul.taskboard.viewmodel.TaskBoardViewModel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class BoardFragment : Fragment() {

    private var _binding: FragmentBoardBinding? = null
    private val binding get() = _binding!!
    private val viewModel: TaskBoardViewModel by activityViewModels()

    private lateinit var todoAdapter: KanbanAdapter
    private lateinit var inProgressAdapter: KanbanAdapter
    private lateinit var completedAdapter: KanbanAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentBoardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val openDetail = { task: Task ->
            startActivity(TaskDetailActivity.newIntent(requireContext(), task.taskId))
        }
        val moveStatus = { task: Task, newStatus: TaskStatus ->
            viewModel.updateTaskStatus(task.taskId, task.title, newStatus)
        }
        val initialsProvider = { viewModel.currentUserInitials() }

        todoAdapter = KanbanAdapter(initialsProvider, openDetail, moveStatus)
        inProgressAdapter = KanbanAdapter(initialsProvider, openDetail, moveStatus)
        completedAdapter = KanbanAdapter(initialsProvider, openDetail, moveStatus)

        binding.rvColumnTodo.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = todoAdapter
        }
        binding.rvColumnInProgress.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = inProgressAdapter
        }
        binding.rvColumnCompleted.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = completedAdapter
        }

        binding.btnAddKanbanTask.setOnClickListener {
            CreateTaskBottomSheet.newInstance(TaskStatus.TODO).show(parentFragmentManager, "CreateTaskBottomSheet")
        }
        binding.btnAddTodoColumn.setOnClickListener {
            CreateTaskBottomSheet.newInstance(TaskStatus.TODO).show(parentFragmentManager, "CreateTaskBottomSheet")
        }
        binding.btnAddInProgressColumn.setOnClickListener {
            CreateTaskBottomSheet.newInstance(TaskStatus.IN_PROGRESS).show(parentFragmentManager, "CreateTaskBottomSheet")
        }
        binding.btnAddCompletedColumn.setOnClickListener {
            CreateTaskBottomSheet.newInstance(TaskStatus.COMPLETED).show(parentFragmentManager, "CreateTaskBottomSheet")
        }

        binding.btnBoardRetry.setOnClickListener {
            viewModel.retryAll()
        }

        binding.etSearchBoard.doAfterTextChanged { text ->
            viewModel.setSearchQuery(text?.toString() ?: "")
        }

        observeBoard()
    }

    private fun observeBoard() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    combine(viewModel.tasksState, viewModel.searchQuery) { state, query ->
                        state to query.trim().lowercase()
                    }.collect { (state, query) ->
                        when (state) {
                            is UiState.Loading -> {
                                binding.pbBoardLoading.visibility = View.VISIBLE
                                binding.layoutBoardError.visibility = View.GONE
                                binding.tvBoardEmptyHint.visibility = View.GONE
                                binding.horizontalBoardScroll.visibility = View.GONE
                            }
                            is UiState.Error -> {
                                binding.pbBoardLoading.visibility = View.GONE
                                binding.layoutBoardError.visibility = View.VISIBLE
                                binding.tvBoardError.text = state.message
                                binding.tvBoardEmptyHint.visibility = View.GONE
                                binding.horizontalBoardScroll.visibility = View.GONE
                            }
                            is UiState.Empty -> {
                                binding.pbBoardLoading.visibility = View.GONE
                                binding.layoutBoardError.visibility = View.GONE
                                binding.tvBoardEmptyHint.visibility = View.VISIBLE
                                binding.horizontalBoardScroll.visibility = View.VISIBLE
                                updateColumns(emptyList())
                            }
                            is UiState.Success -> {
                                binding.pbBoardLoading.visibility = View.GONE
                                binding.layoutBoardError.visibility = View.GONE
                                binding.horizontalBoardScroll.visibility = View.VISIBLE
                                val filtered = if (query.isEmpty()) {
                                    state.data
                                } else {
                                    state.data.filter { task ->
                                        task.title.lowercase().contains(query) ||
                                            task.description.lowercase().contains(query) ||
                                            task.priority.displayLabel.lowercase().contains(query) ||
                                            task.shortKey().lowercase().contains(query)
                                    }
                                }
                                binding.tvBoardEmptyHint.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
                                updateColumns(filtered)
                            }
                        }
                    }
                }

                launch {
                    viewModel.mutationState.collect { mutation ->
                        if (mutation is OperationState.Error) {
                            Toast.makeText(requireContext(), mutation.message, Toast.LENGTH_LONG).show()
                            viewModel.resetMutationState()
                        }
                    }
                }
            }
        }
    }

    private fun updateColumns(tasks: List<Task>) {
        val todo = tasks.filter { it.status == TaskStatus.TODO }
        val inProgress = tasks.filter { it.status == TaskStatus.IN_PROGRESS }
        val done = tasks.filter { it.status == TaskStatus.COMPLETED }

        binding.tvTodoHeader.text = "To Do (${todo.size})"
        binding.tvInProgressHeader.text = "In Progress (${inProgress.size})"
        binding.tvCompletedHeader.text = "Done (${done.size})"

        todoAdapter.submitList(todo)
        inProgressAdapter.submitList(inProgress)
        completedAdapter.submitList(done)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
