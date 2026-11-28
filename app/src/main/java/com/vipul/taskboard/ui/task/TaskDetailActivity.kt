package com.vipul.taskboard.ui.task

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.vipul.taskboard.data.model.OperationState
import com.vipul.taskboard.data.model.Task
import com.vipul.taskboard.data.model.TaskPriority
import com.vipul.taskboard.data.model.TaskStatus
import com.vipul.taskboard.data.model.UiState
import com.vipul.taskboard.data.repository.AuthRepository
import com.vipul.taskboard.databinding.ActivityTaskDetailBinding
import com.vipul.taskboard.ui.auth.LoginActivity
import com.vipul.taskboard.viewmodel.TaskDetailViewModel
import kotlinx.coroutines.launch

class TaskDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTaskDetailBinding
    private val viewModel: TaskDetailViewModel by viewModels()

    private var taskId: String = ""
    private var selectedStatus = TaskStatus.TODO
    private var selectedPriority = TaskPriority.MEDIUM
    private var selectedDueDate: String = "No due date"
    private var hasBoundInitialTask = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!AuthRepository.getInstance().isUserLoggedIn()) {
            val intent = Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
            finish()
            return
        }

        taskId = intent.getStringExtra(EXTRA_TASK_ID) ?: ""
        if (taskId.isBlank()) {
            Toast.makeText(this, "Invalid task.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        binding = ActivityTaskDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupListeners()
        observeViewModel()
        viewModel.observeTask(taskId)
    }

    private fun setupListeners() {
        binding.btnDetailBack.setOnClickListener { finish() }

        binding.btnDetailRetry.setOnClickListener {
            viewModel.observeTask(taskId)
        }

        binding.layoutDetailDueDate.setOnClickListener {
            TaskUiHelper.showDueDatePicker(this) { formatted ->
                selectedDueDate = formatted
                binding.tvDetailDueDate.text = formatted
            }
        }

        binding.btnDetailStatusTodo.setOnClickListener {
            selectedStatus = TaskStatus.TODO
            updateStatusSelection()
        }
        binding.btnDetailStatusInProgress.setOnClickListener {
            selectedStatus = TaskStatus.IN_PROGRESS
            updateStatusSelection()
        }
        binding.btnDetailStatusDone.setOnClickListener {
            selectedStatus = TaskStatus.COMPLETED
            updateStatusSelection()
        }

        binding.btnDetailPriorityLow.setOnClickListener {
            selectedPriority = TaskPriority.LOW
            updatePrioritySelection()
        }
        binding.btnDetailPriorityMedium.setOnClickListener {
            selectedPriority = TaskPriority.MEDIUM
            updatePrioritySelection()
        }
        binding.btnDetailPriorityHigh.setOnClickListener {
            selectedPriority = TaskPriority.HIGH
            updatePrioritySelection()
        }

        binding.btnSaveTask.setOnClickListener {
            binding.tvDetailMutationError.visibility = View.GONE
            val title = binding.etDetailTitle.text?.toString()?.trim() ?: ""
            val desc = binding.etDetailDesc.text?.toString()?.trim() ?: ""
            if (title.isEmpty()) {
                binding.etDetailTitle.error = "Task title cannot be empty"
                return@setOnClickListener
            }
            viewModel.updateTask(
                taskId = taskId,
                title = title,
                description = desc,
                status = selectedStatus,
                priority = selectedPriority,
                dueDate = selectedDueDate
            )
        }

        binding.btnDeleteTask.setOnClickListener {
            val title = binding.etDetailTitle.text?.toString()?.trim().orEmpty().ifEmpty { "this task" }
            MaterialAlertDialogBuilder(this)
                .setTitle("Delete Task")
                .setMessage("Are you sure you want to delete \"$title\"? This action cannot be undone.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete") { _, _ ->
                    viewModel.deleteTask(taskId, title)
                }
                .show()
        }
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.taskState.collect { state ->
                        when (state) {
                            is UiState.Loading -> {
                                binding.pbDetailLoading.visibility = View.VISIBLE
                                binding.layoutDetailError.visibility = View.GONE
                                binding.cardDetailContent.visibility = View.GONE
                            }
                            is UiState.Empty -> {
                                binding.pbDetailLoading.visibility = View.GONE
                                if (!viewModel.isDeleted.value) {
                                    binding.layoutDetailError.visibility = View.VISIBLE
                                    binding.tvDetailError.text = "This task no longer exists."
                                    binding.cardDetailContent.visibility = View.GONE
                                }
                            }
                            is UiState.Error -> {
                                binding.pbDetailLoading.visibility = View.GONE
                                binding.layoutDetailError.visibility = View.VISIBLE
                                binding.tvDetailError.text = state.message
                                binding.cardDetailContent.visibility = View.GONE
                            }
                            is UiState.Success -> {
                                binding.pbDetailLoading.visibility = View.GONE
                                binding.layoutDetailError.visibility = View.GONE
                                binding.cardDetailContent.visibility = View.VISIBLE
                                bindTask(state.data)
                            }
                        }
                    }
                }

                launch {
                    viewModel.mutationState.collect { state ->
                        when (state) {
                            is OperationState.Idle -> setSaving(false)
                            is OperationState.Loading -> {
                                setSaving(true)
                                binding.tvDetailMutationError.visibility = View.GONE
                            }
                            is OperationState.Success -> {
                                setSaving(false)
                                val msg = state.message ?: "Saved"
                                viewModel.resetMutationState()
                                Toast.makeText(this@TaskDetailActivity, msg, Toast.LENGTH_SHORT).show()
                                if (viewModel.isDeleted.value) {
                                    finish()
                                }
                            }
                            is OperationState.Error -> {
                                setSaving(false)
                                binding.tvDetailMutationError.text = state.message
                                binding.tvDetailMutationError.visibility = View.VISIBLE
                                viewModel.resetMutationState()
                            }
                        }
                    }
                }
            }
        }
    }

    private fun bindTask(task: Task) {
        binding.tvDetailKey.text = task.shortKey()
        if (!hasBoundInitialTask) {
            hasBoundInitialTask = true
            binding.etDetailTitle.setText(task.title)
            binding.etDetailDesc.setText(task.description)
            selectedStatus = task.status
            selectedPriority = task.priority
            selectedDueDate = task.dueDate.ifBlank { "No due date" }
            binding.tvDetailDueDate.text = selectedDueDate
            updateStatusSelection()
            updatePrioritySelection()
        }
    }

    private fun setSaving(isSaving: Boolean) {
        binding.pbDetailSaving.visibility = if (isSaving) View.VISIBLE else View.GONE
        binding.btnSaveTask.isEnabled = !isSaving
        binding.btnDeleteTask.isEnabled = !isSaving
        binding.btnSaveTask.text = if (isSaving) "Saving..." else "Save Changes"
    }

    private fun updateStatusSelection() {
        TaskUiHelper.updateStatusButtons(
            context = this,
            selected = selectedStatus,
            btnTodo = binding.btnDetailStatusTodo,
            btnInProgress = binding.btnDetailStatusInProgress,
            btnDone = binding.btnDetailStatusDone
        )
    }

    private fun updatePrioritySelection() {
        TaskUiHelper.updatePriorityButtons(
            context = this,
            selected = selectedPriority,
            btnLow = binding.btnDetailPriorityLow,
            btnMedium = binding.btnDetailPriorityMedium,
            btnHigh = binding.btnDetailPriorityHigh
        )
    }

    companion object {
        private const val EXTRA_TASK_ID = "extra_task_id"

        fun newIntent(context: Context, taskId: String): Intent {
            return Intent(context, TaskDetailActivity::class.java).apply {
                putExtra(EXTRA_TASK_ID, taskId)
            }
        }
    }
}
