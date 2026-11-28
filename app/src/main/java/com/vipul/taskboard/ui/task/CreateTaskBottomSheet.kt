package com.vipul.taskboard.ui.task

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.vipul.taskboard.data.model.OperationState
import com.vipul.taskboard.data.model.TaskPriority
import com.vipul.taskboard.data.model.TaskStatus
import com.vipul.taskboard.databinding.DialogCreateTaskBinding
import com.vipul.taskboard.viewmodel.TaskBoardViewModel
import kotlinx.coroutines.launch

class CreateTaskBottomSheet : BottomSheetDialogFragment() {

    private var _binding: DialogCreateTaskBinding? = null
    private val binding get() = _binding!!
    private val viewModel: TaskBoardViewModel by viewModels({ requireActivity() })

    private var selectedStatus = TaskStatus.TODO
    private var selectedPriority = TaskPriority.MEDIUM
    private var selectedDueDate: String = "No due date"
    private var submittedFromHere = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val argStatus = arguments?.getString(ARG_INITIAL_STATUS)
        if (!argStatus.isNullOrBlank()) {
            selectedStatus = TaskStatus.fromString(argStatus)
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = DialogCreateTaskBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        updateStatusSelection()
        updatePrioritySelection()
        binding.tvDueDateValue.text = selectedDueDate

        binding.btnCloseDialog.setOnClickListener {
            dismiss()
        }

        binding.layoutDueDatePicker.setOnClickListener {
            TaskUiHelper.showDueDatePicker(requireContext()) { formatted ->
                selectedDueDate = formatted
                binding.tvDueDateValue.text = formatted
            }
        }

        binding.btnStatusTodo.setOnClickListener {
            selectedStatus = TaskStatus.TODO
            updateStatusSelection()
        }
        binding.btnStatusInProgress.setOnClickListener {
            selectedStatus = TaskStatus.IN_PROGRESS
            updateStatusSelection()
        }
        binding.btnStatusDone.setOnClickListener {
            selectedStatus = TaskStatus.COMPLETED
            updateStatusSelection()
        }

        binding.btnPriorityLow.setOnClickListener {
            selectedPriority = TaskPriority.LOW
            updatePrioritySelection()
        }
        binding.btnPriorityMedium.setOnClickListener {
            selectedPriority = TaskPriority.MEDIUM
            updatePrioritySelection()
        }
        binding.btnPriorityHigh.setOnClickListener {
            selectedPriority = TaskPriority.HIGH
            updatePrioritySelection()
        }

        binding.btnSubmitTask.setOnClickListener {
            binding.tvCreateTaskError.visibility = View.GONE
            val title = binding.etTaskTitle.text?.toString()?.trim() ?: ""
            val desc = binding.etTaskDesc.text?.toString()?.trim() ?: ""

            if (title.isEmpty()) {
                binding.etTaskTitle.error = "Please enter task title"
                return@setOnClickListener
            }

            submittedFromHere = true
            viewModel.createTask(
                title = title,
                description = desc,
                status = selectedStatus,
                priority = selectedPriority,
                dueDate = selectedDueDate
            )
        }

        observeMutationState()
    }

    private fun observeMutationState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.mutationState.collect { state ->
                    if (!submittedFromHere) return@collect
                    when (state) {
                        is OperationState.Idle -> setLoading(false)
                        is OperationState.Loading -> {
                            setLoading(true)
                            binding.tvCreateTaskError.visibility = View.GONE
                        }
                        is OperationState.Success -> {
                            setLoading(false)
                            submittedFromHere = false
                            viewModel.resetMutationState()
                            Toast.makeText(requireContext(), "Task created!", Toast.LENGTH_SHORT).show()
                            dismiss()
                        }
                        is OperationState.Error -> {
                            setLoading(false)
                            submittedFromHere = false
                            binding.tvCreateTaskError.text = state.message
                            binding.tvCreateTaskError.visibility = View.VISIBLE
                            viewModel.resetMutationState()
                        }
                    }
                }
            }
        }
    }

    private fun setLoading(isLoading: Boolean) {
        binding.pbCreateTask.visibility = if (isLoading) View.VISIBLE else View.GONE
        binding.btnSubmitTask.isEnabled = !isLoading
        binding.btnSubmitTask.text = if (isLoading) "Saving..." else "Create Task"
        binding.etTaskTitle.isEnabled = !isLoading
        binding.etTaskDesc.isEnabled = !isLoading
    }

    private fun updateStatusSelection() {
        TaskUiHelper.updateStatusButtons(
            context = requireContext(),
            selected = selectedStatus,
            btnTodo = binding.btnStatusTodo,
            btnInProgress = binding.btnStatusInProgress,
            btnDone = binding.btnStatusDone
        )
    }

    private fun updatePrioritySelection() {
        TaskUiHelper.updatePriorityButtons(
            context = requireContext(),
            selected = selectedPriority,
            btnLow = binding.btnPriorityLow,
            btnMedium = binding.btnPriorityMedium,
            btnHigh = binding.btnPriorityHigh
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val ARG_INITIAL_STATUS = "arg_initial_status"

        fun newInstance(initialStatus: TaskStatus = TaskStatus.TODO): CreateTaskBottomSheet {
            return CreateTaskBottomSheet().apply {
                arguments = Bundle().apply {
                    putString(ARG_INITIAL_STATUS, initialStatus.firestoreValue)
                }
            }
        }
    }
}
