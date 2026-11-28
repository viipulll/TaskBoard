package com.vipul.taskboard.ui.dashboard

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.vipul.taskboard.R
import com.vipul.taskboard.data.model.Task
import com.vipul.taskboard.data.model.TaskStatus
import com.vipul.taskboard.databinding.ItemTaskBinding

class TaskAdapter(
    private val initialsProvider: () -> String,
    private val onTaskClick: (Task) -> Unit
) : ListAdapter<Task, TaskAdapter.TaskViewHolder>(TaskDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskViewHolder {
        val binding = ItemTaskBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return TaskViewHolder(binding)
    }

    override fun onBindViewHolder(holder: TaskViewHolder, position: Int) {
        holder.bind(getItem(position), initialsProvider(), onTaskClick)
    }

    class TaskViewHolder(private val binding: ItemTaskBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(task: Task, initials: String, onTaskClick: (Task) -> Unit) {
            val context = binding.root.context
            binding.tvTaskTitle.text = task.title
            binding.tvTaskDueDate.text = task.dueDate.ifBlank { "No due date" }
            binding.tvAssigneeInitials.text = initials
            binding.tvTaskStatusBadge.text = task.status.displayLabel

            val tintRes = when (task.status) {
                TaskStatus.TODO -> R.color.on_surface_variant
                TaskStatus.IN_PROGRESS -> R.color.primary
                TaskStatus.COMPLETED -> R.color.tertiary
            }
            binding.ivTaskStatusIcon.setColorFilter(ContextCompat.getColor(context, tintRes))

            binding.root.setOnClickListener {
                onTaskClick(task)
            }
        }
    }

    class TaskDiffCallback : DiffUtil.ItemCallback<Task>() {
        override fun areItemsTheSame(oldItem: Task, newItem: Task): Boolean = oldItem.taskId == newItem.taskId
        override fun areContentsTheSame(oldItem: Task, newItem: Task): Boolean = oldItem == newItem
    }
}
