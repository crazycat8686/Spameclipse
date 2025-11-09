package com.example.spameclipse

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val tabLayout = findViewById<TabLayout>(R.id.tabLayout)
        val viewPager = findViewById<ViewPager2>(R.id.viewPager)
        val enabledListeners =
            Settings.Secure.getString(contentResolver, "enabled_notification_listeners")

        if (enabledListeners == null || !enabledListeners.contains(packageName)) {
            Toast.makeText(
                this,
                "Please enable notification access for SpamEclipse",
                Toast.LENGTH_LONG
            ).show()
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }

        // Attach adapter
        val adapter = TabAdapter(this)
        viewPager.adapter = adapter

        // Link tabs with ViewPager
        TabLayoutMediator(tabLayout, viewPager) { tab, position ->
            when (position) {
                0 -> tab.text = "SMS"
                1 -> tab.text = "Notifications"
            }
        }.attach()
    }
}
