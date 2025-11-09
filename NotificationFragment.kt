package com.example.spameclipse

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class NotificationFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var btnAnalyze: Button
    private lateinit var adapter: NotificationAdapter
    private val notificationList = mutableListOf<NotificationEntity>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_notifications, container, false)

        recyclerView = view.findViewById(R.id.recyclerViewNotifications)
        btnAnalyze = view.findViewById(R.id.btnSendNotifications)

        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        adapter = NotificationAdapter(notificationList)
        recyclerView.adapter = adapter

        btnAnalyze.setOnClickListener {
            analyzeNotifications()
        }

        loadNotifications()

        return view
    }

    private fun loadNotifications() {
        lifecycleScope.launch {
            val db = AppDatabase.getDatabase(requireContext())
            db.notificationDao().getAllNotifications().collectLatest { notifications ->
                notificationList.clear()
                notificationList.addAll(notifications)
                adapter.notifyDataSetChanged()
            }
        }
    }

    private fun analyzeNotifications() {
        // Check rate limit
        if (!ApiRateLimiter.canMakeApiCall(requireContext())) {
            val minutes = ApiRateLimiter.getMinutesUntilNextCall(requireContext())
            Toast.makeText(
                requireContext(),
                "Please wait $minutes more minutes before analyzing again",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        lifecycleScope.launch {
            val db = AppDatabase.getDatabase(requireContext())
            val dao = db.notificationDao()
            val notifications = dao.getLastTenNotifications()

            if (notifications.isEmpty()) {
                Toast.makeText(requireContext(), "No notifications to analyze", Toast.LENGTH_SHORT).show()
                return@launch
            }

            Toast.makeText(requireContext(), "Analyzing ${notifications.size} notifications...", Toast.LENGTH_SHORT).show()

            for (notif in notifications) {
                if (notif.text.isEmpty()) continue

                val result = withContext(Dispatchers.IO) {
                    GeminiAPI.analyzeMessage(notif.text)
                }

                val updated = notif.copy(label = result.label, score = result.score)
                dao.update(updated)

                Log.d("NotificationFragment", "${notif.text} -> ${result.label} (${result.score}%)")
            }

            // Record this API call batch
            ApiRateLimiter.recordApiCall(requireContext())

            Toast.makeText(requireContext(), "Analysis complete!", Toast.LENGTH_SHORT).show()
        }
    }
}