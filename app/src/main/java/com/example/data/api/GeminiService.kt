package com.example.data.api

import android.util.Log
import com.example.BuildConfig
import com.example.data.model.Question
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object GeminiService {
    private const val TAG = "GeminiService"
    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun generate30QuestionsFromText(text: String): List<Question> = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            throw Exception("Gemini API Key is not configured in the Secrets panel in AI Studio.")
        }

        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=$apiKey"

        val prompt = """
            Generate exactly 30 diverse, professional, multiple-choice questions based on the following text content.
            If the text is too short or doesn't have enough content to formulate 30 distinct questions, supplement them with high-quality, general education questions that fit the topic or theme of the text to reach EXACTLY 30 questions.
            
            Return the output strictly as a JSON array of objects. Do not wrap it in markdown code blocks or add extra explanations.
            Each object in the array must have these fields exactly:
            - "questionText": The text of the question.
            - "optionA": Choice A.
            - "optionB": Choice B.
            - "optionC": Choice C.
            - "optionD": Choice D.
            - "correctOption": Must be exactly "A", "B", "C", or "D".
            
            Source content:
            $text
        """.trimIndent()

        val jsonRequest = JSONObject().apply {
            put("contents", JSONArray().put(
                JSONObject().apply {
                    put("parts", JSONArray().put(
                        JSONObject().apply {
                            put("text", prompt)
                        }
                    ))
                }
            ))
            put("generationConfig", JSONObject().apply {
                put("responseMimeType", "application/json")
                put("temperature", 0.3)
            })
        }

        val requestBody = jsonRequest.toString().toRequestBody("application/json".toMediaType())
        val request = Request.Builder()
            .url(url)
            .post(requestBody)
            .build()

        try {
            val response = client.newCall(request).execute()
            val bodyString = response.body?.string() ?: throw Exception("Empty response body")
            if (!response.isSuccessful) {
                Log.e(TAG, "Gemini call failed: $bodyString")
                throw Exception("API call failed with code ${response.code}: $bodyString")
            }

            val responseJson = JSONObject(bodyString)
            val candidates = responseJson.optJSONArray("candidates")
            val firstCandidate = candidates?.optJSONObject(0)
            val content = firstCandidate?.optJSONObject("content")
            val parts = content?.optJSONArray("parts")
            val firstPart = parts?.optJSONObject(0)
            val responseText = firstPart?.optString("text") ?: throw Exception("No text in candidate response")

            // Parse responseText as a JSON Array of questions
            val questionsArray = JSONArray(responseText.trim())
            val questions = mutableListOf<Question>()
            for (i in 0 until questionsArray.length()) {
                val qObj = questionsArray.getJSONObject(i)
                questions.add(
                    Question(
                        examId = 0,
                        questionText = qObj.getString("questionText"),
                        optionA = qObj.getString("optionA"),
                        optionB = qObj.getString("optionB"),
                        optionC = qObj.getString("optionC"),
                        optionD = qObj.getString("optionD"),
                        correctOption = qObj.getString("correctOption").uppercase().trim()
                    )
                )
            }
            questions
        } catch (e: Exception) {
            Log.e(TAG, "Error generating questions", e)
            throw e
        }
    }
}
