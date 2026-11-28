package com.vipul.taskboard.ui.board

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.PopupMenu
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.vipul.taskboard.R
import com.vipul.taskboard.data.model.Task
import com.vipul.taskboard.data.model.TaskPriority
import com.vipul.taskboard.data.model.TaskStatus
import com.vipul.taskboard.databinding.ItemKanbanCardBinding

class KanbanAdapter(
    private val initialsProvider: () -> String,
    private val onTaskClick: (Task) -> Unit,
    private val onStatusChange: (Task, TaskStatus) -> Unit
) : ListAdapter<Task, KanbanAdapter.KanbanViewHolder>(KanbanDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): KanbanViewHolder {
        val binding = ItemKanbanCardBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return KanbanViewHolder(binding)
    }

    override fun onBindViewHolder(holder: KanbanViewHolder, position: Int) {
        holder.bind(getItem(position), initialsProvider(), onTaskClick, onStatusChange)
    }

    class KanbanViewHolder(private val binding: ItemKanbanCardBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(
            task: Task,
            initials: String,
            onTaskClick: (Task) -> Unit,
            onStatusChange: (Task, TaskStatus) -> Unit
        ) {
            val context = binding.root.context
            binding.tvKanbanTaskKey.text = task.shortKey()
            binding.tvKanbanTitle.text = task.title
            binding.tvKanbanDesc.text = task.description.ifBlank { "No description" }
            binding.tvKanbanDueDate.text = task.dueDate.ifBlank { "No due date" }
            binding.tvKanbanAssignee.text = initials
            binding.tvKanbanPriority.text = task.priority.displayLabel

            val priorityColorRes = when (task.priority) {
                TaskPriority.HIGH -> R.color.error
                TaskPriority.MEDIUM -> R.color.primary
                TaskPriority.LOW -> R.color.tertiary
            }
            binding.tvKanbanPriority.setTextColor(ContextCompat.getColor(context, priorityColorRes))

            binding.root.setOnClickListener {
                onTaskClick(task)
            }

            binding.tvKanbanMoveStatus.setOnClickListener { anchor ->
                val popup = PopupMenu(context, anchor)
                TaskStatus.entries
                    .filter { it != task.status }
                    .forEachIndexed { index, targetStatus ->
                        popup.menu.add(0, index, index, "Move to ${targetStatus.displayLabel}")
                    }
                popup.setOnMenuItemClickListener { menuItem ->
                    val available = TaskStatus.entries.filter { it != task.status }
                    val chosen = available.getOrNull(menuItem.itemId) ?: return@setOnMenuItemClickListener false
                    onStatusChange(task, chosen)
                    true
                }
                popup.show()
            }
        }
    }

    class KanbanDiffCallback : DiffUtil.ItemCallback<Task>() {
        override fun areItemsTheSame(oldItem: Task, newItem: Task): Boolean = oldItem.taskId == newItem.taskId
        override fun areContentsTheSame(oldItem: Task, newItem: Task): Boolean = oldItem == newItem
    }
}
