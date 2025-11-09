package com.example.spameclipse

import android.content.Context
import android.util.Log

object ApiRateLimiter {
    private const val PREFS_NAME = "api_rate_limiter"
    private const val KEY_LAST_API_CALL = "last_api_call_time"
    private const val KEY_API_CALL_COUNT = "api_call_count_today"
    private const val KEY_LAST_RESET_DATE = "last_reset_date"

    // Rate limits
    private const val MIN_INTERVAL_MS = 30 * 60 * 1000L // 30 minutes
    private const val MAX_CALLS_PER_DAY = 50 // Maximum API calls per day

    /**
     * Check if we can make an API call based on rate limits
     */
    fun canMakeApiCall(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val lastCall = prefs.getLong(KEY_LAST_API_CALL, 0)

        // Check time interval (30 minutes)
        if (now - lastCall < MIN_INTERVAL_MS) {
            val remainingMinutes = ((MIN_INTERVAL_MS - (now - lastCall)) / 60000).toInt()
            Log.w("ApiRateLimiter", "Too soon! Wait $remainingMinutes more minutes")
            return false
        }

        // Check daily limit
        resetDailyCountIfNeeded(context)
        val callCount = prefs.getInt(KEY_API_CALL_COUNT, 0)
        if (callCount >= MAX_CALLS_PER_DAY) {
            Log.w("ApiRateLimiter", "Daily limit reached ($MAX_CALLS_PER_DAY calls)")
            return false
        }

        return true
    }

    /**
     * Record that an API call was made
     */
    fun recordApiCall(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val callCount = prefs.getInt(KEY_API_CALL_COUNT, 0)

        prefs.edit()
            .putLong(KEY_LAST_API_CALL, System.currentTimeMillis())
            .putInt(KEY_API_CALL_COUNT, callCount + 1)
            .apply()

        Log.d("ApiRateLimiter", "API call recorded. Total today: ${callCount + 1}")
    }

    /**
     * Reset daily counter if it's a new day
     */
    private fun resetDailyCountIfNeeded(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val today = java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_YEAR)
        val lastResetDay = prefs.getInt(KEY_LAST_RESET_DATE, -1)

        if (today != lastResetDay) {
            prefs.edit()
                .putInt(KEY_API_CALL_COUNT, 0)
                .putInt(KEY_LAST_RESET_DATE, today)
                .apply()
            Log.d("ApiRateLimiter", "Daily counter reset")
        }
    }

    /**
     * Get remaining API calls for today
     */
    fun getRemainingCalls(context: Context): Int {
        resetDailyCountIfNeeded(context)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val callCount = prefs.getInt(KEY_API_CALL_COUNT, 0)
        return MAX_CALLS_PER_DAY - callCount
    }

    /**
     * Get time until next API call is allowed (in minutes)
     */
    fun getMinutesUntilNextCall(context: Context): Int {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastCall = prefs.getLong(KEY_LAST_API_CALL, 0)
        val now = System.currentTimeMillis()
        val elapsed = now - lastCall

        if (elapsed >= MIN_INTERVAL_MS) return 0

        return ((MIN_INTERVAL_MS - elapsed) / 60000).toInt()
    }
}