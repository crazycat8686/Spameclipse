package com.example.spameclipse

import android.graphics.Color
import android.view.*
import android.widget.*
import androidx.recyclerview.widget.RecyclerView

class SMSAdapter(private val smsList: List<SMSItem>) :
    RecyclerView.Adapter<SMSAdapter.SMSViewHolder>() {

    class SMSViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val checkBox: CheckBox = view.findViewById(R.id.checkboxSelect)
        val textView: TextView = view.findViewById(R.id.textSMS)
        val statusView: TextView = view.findViewById(R.id.statusView)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SMSViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_sms, parent, false)
        return SMSViewHolder(view)
    }

    override fun onBindViewHolder(holder: SMSViewHolder, position: Int) {
        val sms = smsList[position]
        holder.textView.text = "📩 From: ${sms.address}\n${sms.body}"
        holder.checkBox.isChecked = sms.isSelected
        holder.checkBox.setOnCheckedChangeListener { _, isChecked ->
            sms.isSelected = isChecked
        }

        if (sms.analysisLabel.isNotEmpty()) {
            holder.statusView.visibility = View.VISIBLE
            holder.statusView.text = "${sms.analysisLabel} (${sms.analysisScore}%)"

            val drawable = android.graphics.drawable.GradientDrawable()
            drawable.cornerRadius = 24f

            when (sms.analysisLabel.uppercase()) {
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

    override fun getItemCount() = smsList.size
}