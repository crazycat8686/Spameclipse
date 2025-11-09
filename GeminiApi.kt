package com.example.spameclipse

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

object GeminiAPI {
    // 5 API keys - will rotate between them
    private val API_KEYS = listOf(
        "AIzaSyBLouM3VHzY9fDgoCnjCcY4oAPI4nqNYHQ",
        "AIzaSyDvZRElTb1LK8qfT3N_UQfA4zDoGg4H4YY",
        "AIzaSyA3BNj3lasOczqT-YwYmg3SMRUAF_sYSPM",//clg
        "AIzaSyD7tdbVSfX0FyLpXrXtg_si5ilx9-xBxp0",
        "AIzaSyA3BNj3lasOczqT-YwYmg3SMRUAF_sYSPM"
    )

    private var currentKeyIndex = 0
    private val client = OkHttpClient()

    data class GeminiResult(val label: String, val score: Int)

    suspend fun analyzeMessage(message: String): GeminiResult = withContext(Dispatchers.IO) {
        // Try each API key
        for (attempt in 0 until API_KEYS.size) {
            val apiKey = API_KEYS[currentKeyIndex]
            val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=$apiKey"

            try {
                val requestJson = """
                    {
                      "contents": [
                        {
                          "parts": [
                            { "text": "Classify this message as either SAFE or SPAM and give a confidence score (0-100). Respond in JSON like {\"label\": \"SPAM\", \"score\": 87}. Message: $message" }
                          ]
                        }
                      ]
                    }
                """.trimIndent()

                val mediaType = "application/json".toMediaType()
                val requestBody = requestJson.toRequestBody(mediaType)

                val request = Request.Builder()
                    .url(url)
                    .post(requestBody)
                    .build()

                val response = client.newCall(request).execute()
                val body = response.body?.string() ?: ""
                Log.d("GeminiAPI", "Response with key ${currentKeyIndex + 1}: ${response.code}")

                if (!response.isSuccessful) {
                    Log.e("GeminiAPI", "HTTP error with key ${currentKeyIndex + 1}: ${response.code}")
                    response.close()
                    // Rotate to next key and try again
                    currentKeyIndex = (currentKeyIndex + 1) % API_KEYS.size
                } else {
                    response.close()

                    val json = JSONObject(body)
                    val text = json.getJSONArray("candidates")
                        .getJSONObject(0)
                        .getJSONObject("content")
                        .getJSONArray("parts")
                        .getJSONObject(0)
                        .getString("text")

                    val cleaned = text.replace("```json", "")
                        .replace("```", "")
                        .trim()

                    val resultJson = try {
                        JSONObject(cleaned)
                    } catch (e: Exception) {
                        Log.e("GeminiAPI", "Could not parse response JSON", e)
                        return@withContext GeminiResult("ERROR", 0)
                    }

                    return@withContext GeminiResult(
                        label = resultJson.optString("label", "UNKNOWN"),
                        score = resultJson.optInt("score", 0)
                    )
                }
            } catch (e: Exception) {
                Log.e("GeminiAPI", "Error with key ${currentKeyIndex + 1}", e)
                // Rotate to next key
                currentKeyIndex = (currentKeyIndex + 1) % API_KEYS.size
            }
        }

        // All keys failed
        Log.e("GeminiAPI", "All API keys failed")
        return@withContext GeminiResult("ERROR", 0)
    }
}