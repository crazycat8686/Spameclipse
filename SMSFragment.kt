package com.example.spameclipse

import android.Manifest
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SMSFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var btnAnalyze: Button
    private val smsList = mutableListOf<SMSItem>()
    private lateinit var adapter: SMSAdapter

    companion object {
        private const val SMS_PERMISSION_CODE = 100
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_sms, container, false)

        recyclerView = view.findViewById(R.id.recyclerViewSMS)
        btnAnalyze = view.findViewById(R.id.btnAnalyzeSMS)

        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        adapter = SMSAdapter(smsList)
        recyclerView.adapter = adapter

        btnAnalyze.setOnClickListener {
            analyzeSelectedSMS()
        }

        // Check and request permission
        checkAndRequestSMSPermission()

        return view
    }

    private fun checkAndRequestSMSPermission() {
        when {
            ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.READ_SMS
            ) == PackageManager.PERMISSION_GRANTED -> {
                // Permission already granted
                loadSMS()
            }
            shouldShowRequestPermissionRationale(Manifest.permission.READ_SMS) -> {
                // Show explanation why we need permission
                Toast.makeText(
                    requireContext(),
                    "SMS permission needed to analyze spam messages",
                    Toast.LENGTH_LONG
                ).show()
                requestPermissions(
                    arrayOf(Manifest.permission.READ_SMS),
                    SMS_PERMISSION_CODE
                )
            }
            else -> {
                // Request permission directly
                requestPermissions(
                    arrayOf(Manifest.permission.READ_SMS),
                    SMS_PERMISSION_CODE
                )
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            SMS_PERMISSION_CODE -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    Toast.makeText(requireContext(), "SMS permission granted!", Toast.LENGTH_SHORT).show()
                    loadSMS()
                } else {
                    Toast.makeText(
                        requireContext(),
                        "SMS permission denied. Cannot load messages.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun loadSMS() {
        lifecycleScope.launch {
            val messages = withContext(Dispatchers.IO) {
                fetchSMSFromProvider()
            }
            smsList.clear()
            smsList.addAll(messages)
            adapter.notifyDataSetChanged()
            Log.d("SMSFragment", "Loaded ${smsList.size} SMS messages")

            if (smsList.isEmpty()) {
                Toast.makeText(requireContext(), "No SMS found", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun fetchSMSFromProvider(): List<SMSItem> {
        val list = mutableListOf<SMSItem>()
        try {
            val uri = Uri.parse("content://sms/inbox")
            val cursor: Cursor? = requireContext().contentResolver.query(
                uri,
                null,
                null,
                null,
                "date DESC"
            )

            cursor?.use {
                val addressIndex = it.getColumnIndex("address")
                val bodyIndex = it.getColumnIndex("body")

                while (it.moveToNext() && list.size < 50) {
                    val address = if (addressIndex >= 0) it.getString(addressIndex) else "Unknown"
                    val body = if (bodyIndex >= 0) it.getString(bodyIndex) else ""
                    list.add(SMSItem(address, body))
                }
            }
        } catch (e: Exception) {
            Log.e("SMSFragment", "Error loading SMS", e)
        }
        return list
    }

    private fun analyzeSelectedSMS() {
        val selected = smsList.filter { it.isSelected }
        if (selected.isEmpty()) {
            Toast.makeText(requireContext(), "No SMS selected", Toast.LENGTH_SHORT).show()
            return
        }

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
            Toast.makeText(requireContext(), "Analyzing ${selected.size} messages...", Toast.LENGTH_SHORT).show()

            for (sms in selected) {
                val result = withContext(Dispatchers.IO) {
                    GeminiAPI.analyzeMessage(sms.body)
                }
                sms.analysisLabel = result.label
                sms.analysisScore = result.score
                Log.d("SMSFragment", "${sms.body} -> ${result.label} (${result.score}%)")
            }

            adapter.notifyDataSetChanged()

            // Record this API call batch
            ApiRateLimiter.recordApiCall(requireContext())

            Toast.makeText(requireContext(), "Analysis complete!", Toast.LENGTH_SHORT).show()
        }
    }
}