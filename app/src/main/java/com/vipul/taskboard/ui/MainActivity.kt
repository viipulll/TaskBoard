package com.vipul.taskboard.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.vipul.taskboard.R
import com.vipul.taskboard.data.repository.AuthRepository
import com.vipul.taskboard.databinding.ActivityMainBinding
import com.vipul.taskboard.ui.activity.ActivityFragment
import com.vipul.taskboard.ui.auth.LoginActivity
import com.vipul.taskboard.ui.board.BoardFragment
import com.vipul.taskboard.ui.dashboard.DashboardFragment
import com.vipul.taskboard.ui.profile.ProfileFragment
import com.vipul.taskboard.viewmodel.TaskBoardViewModel

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: TaskBoardViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!AuthRepository.getInstance().isUserLoggedIn()) {
            redirectToLogin()
            return
        }

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        viewModel.startObserving()

        if (savedInstanceState == null) {
            replaceFragment(DashboardFragment(), "home")
        }

        binding.bottomNavigationView.setOnItemSelectedListener { item ->
            val (fragment, tag) = when (item.itemId) {
                R.id.nav_home -> DashboardFragment() to "home"
                R.id.nav_board -> BoardFragment() to "board"
                R.id.nav_activity -> ActivityFragment() to "activity"
                R.id.nav_profile -> ProfileFragment() to "profile"
                else -> DashboardFragment() to "home"
            }
            replaceFragment(fragment, tag)
            true
        }
    }

    override fun onStart() {
        super.onStart()
        if (!AuthRepository.getInstance().isUserLoggedIn()) {
            redirectToLogin()
        } else {
            viewModel.startObserving()
        }
    }

    fun navigateToBoardTab() {
        binding.bottomNavigationView.selectedItemId = R.id.nav_board
    }

    private fun replaceFragment(fragment: Fragment, tag: String) {
        val existing = supportFragmentManager.findFragmentByTag(tag)
        supportFragmentManager.beginTransaction()
            .replace(R.id.navHostFragment, existing ?: fragment, tag)
            .commit()
    }

    private fun redirectToLogin() {
        val intent = Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }
}
