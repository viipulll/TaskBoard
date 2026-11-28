package com.vipul.taskboard.ui.activity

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
import com.vipul.taskboard.data.model.UiState
import com.vipul.taskboard.databinding.FragmentActivityBinding
import com.vipul.taskboard.viewmodel.TaskBoardViewModel
import kotlinx.coroutines.launch

class ActivityFragment : Fragment() {

    private var _binding: FragmentActivityBinding? = null
    private val binding get() = _binding!!
    private val viewModel: TaskBoardViewModel by activityViewModels()
    private lateinit var adapter: ActivityAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentActivityBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = ActivityAdapter()
        binding.rvActivityFeed.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@ActivityFragment.adapter
        }

        binding.btnActivityRetry.setOnClickListener {
            viewModel.retryAll()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.activitiesState.collect { state ->
                    when (state) {
                        is UiState.Loading -> {
                            binding.pbActivityLoading.visibility = View.VISIBLE
                            binding.layoutActivityEmpty.visibility = View.GONE
                            binding.layoutActivityError.visibility = View.GONE
                            binding.rvActivityFeed.visibility = View.GONE
                        }
                        is UiState.Empty -> {
                            binding.pbActivityLoading.visibility = View.GONE
                            binding.layoutActivityEmpty.visibility = View.VISIBLE
                            binding.layoutActivityError.visibility = View.GONE
                            binding.rvActivityFeed.visibility = View.GONE
                            adapter.submitList(emptyList())
                        }
                        is UiState.Error -> {
                            binding.pbActivityLoading.visibility = View.GONE
                            binding.layoutActivityEmpty.visibility = View.GONE
                            binding.layoutActivityError.visibility = View.VISIBLE
                            binding.tvActivityError.text = state.message
                            binding.rvActivityFeed.visibility = View.GONE
                        }
                        is UiState.Success -> {
                            binding.pbActivityLoading.visibility = View.GONE
                            binding.layoutActivityEmpty.visibility = View.GONE
                            binding.layoutActivityError.visibility = View.GONE
                            binding.rvActivityFeed.visibility = View.VISIBLE
                            adapter.submitList(state.data)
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
