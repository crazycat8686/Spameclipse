package com.example.spameclipse

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.*

class NotificationAdapter(private val notificationList: List<NotificationEntity>) :
    RecyclerView.Adapter<NotificationAdapter.NotificationViewHolder>() {

    class NotificationViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val titleView: TextView = view.findViewById(R.id.notifTitle)
        val textView: TextView = view.findViewById(R.id.notifText)
        val statusView: TextView = view.findViewById(R.id.notifStatus)
        val timestampView: TextView = view.findViewById(R.id.notifTimestamp)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NotificationViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_notification, parent, false)
        return NotificationViewHolder(view)
    }

    override fun onBindViewHolder(holder: NotificationViewHolder, position: Int) {
        val notif = notificationList[position]

        holder.titleView.text = notif.title.ifEmpty { "No Title" }
        holder.textView.text = notif.text

        // Format timestamp
        val sdf = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault())
        holder.timestampView.text = sdf.format(Date(notif.timestamp))

        // Show analysis result if available
        if (notif.label.isNotEmpty()) {
            holder.statusView.visibility = View.VISIBLE
            holder.statusView.text = "${notif.label} (${notif.score}%)"

            val drawable = android.graphics.drawable.GradientDrawable()
            drawable.cornerRadius = 24f

            when (notif.label.uppercase()) {
                "SAFE" -> {
                    drawable.setColor(Color.parseColor("#C8E6C9"))
                    holder.statusView.setTextColor(Color.parseColor("#1B5E20"))
                }
                "SUSPICIOUS" -> {
                    drawable.setColor(Color.parseColor("#FFF9C4"))
                    holder.statusView.setTextColor(Color.parseColor("#F57F17"))
                }
                "SPAM" -> {
                    drawable.setColor(Color.parseColor("#FFCDD2"))
                    holder.statusView.setTextColor(Color.parseColor("#C62828"))
                }
                else -> {
                    drawable.setColor(Color.parseColor("#E0E0E0"))
                    holder.statusView.setTextColor(Color.parseColor("#616161"))
                }
            }
            holder.statusView.background = drawable
        } else {
            holder.statusView.visibility = View.GONE
        }
    }

    override fun getItemCount() = notificationList.size
}