package com.alguiendeaqui.app

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.alguiendeaqui.app.databinding.ActivityMainBinding
import java.util.concurrent.TimeUnit
import androidx.core.content.edit

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var dbHelper: DatabaseHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        IdentityManager.ensureIdentity(this)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        dbHelper = DatabaseHelper(this)

        if (savedInstanceState == null) {
            showFragment(HomeFragment())
        }

        binding.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> showFragment(HomeFragment())
                R.id.nav_trends -> showFragment(TrendsFragment())
                R.id.nav_notifications -> {
                    showFragment(NotificationFragment())
                    clearNotificationBadge()
                }
                R.id.nav_profile -> showFragment(ProfileFragment())
            }
            true
        }

        binding.fabCreate.setOnClickListener {
            PostComposerSheet.show(this) { draft ->
                dbHelper.insertPost(draft)
                (supportFragmentManager.findFragmentById(R.id.fragmentContainer) as? RefreshableScreen)
                    ?.refreshContent()
            }
        }

        scheduleNotifications()
        updateNotificationBadge()
    }

    override fun onResume() {
        super.onResume()
        updateNotificationBadge()
    }

    private fun showFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }

    private fun scheduleNotifications() {
        val request = PeriodicWorkRequestBuilder<NotificationWorker>(15, TimeUnit.MINUTES).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "local-notification-check",
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    private fun updateNotificationBadge() {
        val hasNews = getSharedPreferences("notifications", MODE_PRIVATE)
            .getBoolean("has_new_notifications", false)
        val badge = binding.bottomNav.getOrCreateBadge(R.id.nav_notifications)
        badge.isVisible = hasNews
        badge.backgroundColor = getColor(R.color.neon_ice)
    }

    private fun clearNotificationBadge() {
        getSharedPreferences("notifications", MODE_PRIVATE).edit {
            putBoolean("has_new_notifications", false)
        }
        binding.bottomNav.removeBadge(R.id.nav_notifications)
    }

}
