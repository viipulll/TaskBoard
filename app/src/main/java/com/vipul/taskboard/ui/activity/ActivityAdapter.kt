package com.vipul.taskboard.ui.activity

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.vipul.taskboard.data.model.ActivityItem
import com.vipul.taskboard.databinding.ItemActivityBinding

class ActivityAdapter : ListAdapter<ActivityItem, ActivityAdapter.ActivityViewHolder>(ActivityDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ActivityViewHolder {
        val binding = ItemActivityBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ActivityViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ActivityViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class ActivityViewHolder(private val binding: ItemActivityBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: ActivityItem) {
            binding.tvActivityInitials.text = item.userInitials
            binding.tvActivityDescription.text = "${item.userName} ${item.action} ${item.target}".trim()
            binding.tvActivityTimestamp.text = item.relativeTime()
        }
    }

    class ActivityDiffCallback : DiffUtil.ItemCallback<ActivityItem>() {
        override fun areItemsTheSame(oldItem: ActivityItem, newItem: ActivityItem): Boolean =
            oldItem.activityId == newItem.activityId

        override fun areContentsTheSame(oldItem: ActivityItem, newItem: ActivityItem): Boolean =
            oldItem == newItem
    }
}
