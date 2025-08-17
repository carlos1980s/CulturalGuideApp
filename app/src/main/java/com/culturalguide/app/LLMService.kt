package com.culturalguide.app

import android.content.Context
import android.util.Log
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

class LLMService(private val context: Context) {
    
    private val client = OkHttpClient.Builder()
        .connectTimeout(120, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(120, java.util.concurrent.TimeUnit.SECONDS)
        .writeTimeout(120, java.util.concurrent.TimeUnit.SECONDS)
        .build()
    private val gson = Gson()
    
    // You can switch between different LLM providers by changing these constants
    companion object {
        private const val GROQ_API_URL = "https://api.groq.com/openai/v1/chat/completions"
        private const val TAG = "LLMService"
        // Groq API key - Replace with your own key
        private const val API_KEY = "YOUR_GROQ_API_KEY_HERE"
        
        // GPT-5 model variants (Released August 2025)
        const val GPT5 = "gpt-5" // Main GPT-5 model (requires registration)
        const val GPT5_MINI = "gpt-5-mini" // Balanced performance 
        const val GPT5_NANO = "gpt-5-nano" // Fast and cost-effective
        const val GPT5_THINKING = "gpt-5-thinking" // Advanced reasoning model
        const val GPT5_THINKING_MINI = "gpt-5-thinking-mini" // Smaller reasoning model
        const val GPT5_THINKING_NANO = "gpt-5-thinking-nano" // Fastest reasoning model
    }
    
    fun generateStory(address: String, callback: (CulturalGuide) -> Unit) {
        Log.d(TAG, "========================================")
        Log.d(TAG, "generateStory called with address: $address")
        Log.d(TAG, "Starting Groq API call...")
        
        val request = createGroqRequest(address)
        Log.d(TAG, "Request created, calling Groq at: $GROQ_API_URL")
        
        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Log.e(TAG, "========================================")
                Log.e(TAG, "API CALL FAILED!", e)
                Log.e(TAG, "Error message: ${e.message}")
                Log.e(TAG, "Using fallback guide instead")
                Log.e(TAG, "========================================")
                callback(createFallbackGuide(address))
            }
            
            override fun onResponse(call: Call, response: Response) {
                response.body?.let { responseBody ->
                    try {
                        val responseText = responseBody.string()
                        
                        // Log the response for debugging
                        Log.d(TAG, "========================================")
                        Log.d(TAG, "API RESPONSE RECEIVED!")
                        Log.d(TAG, "Response Code: ${response.code}")
                        Log.d(TAG, "Response Body (first 500 chars): ${responseText.take(500)}")
                        Log.d(TAG, "========================================")
                        
                        if (!response.isSuccessful) {
                            Log.e(TAG, "========================================")
                            Log.e(TAG, "API ERROR! Response not successful")
                            Log.e(TAG, "Error Code: ${response.code}")
                            Log.e(TAG, "Error Body: $responseText")
                            Log.e(TAG, "Using fallback guide")
                            Log.e(TAG, "========================================")
                            callback(createFallbackGuide(address))
                            return
                        }
                        
                        val groqResponse = gson.fromJson(responseText, OpenAIResponse::class.java)
                        Log.d(TAG, "Parsed Groq Response: choices=${groqResponse.choices?.size}")
                        
                        val content = groqResponse.choices?.firstOrNull()?.message?.content
                        if (content.isNullOrBlank()) {
                            Log.w(TAG, "Empty content received from API - using fallback")
                            callback(createFallbackGuide(address))
                            return
                        }
                        
                        try {
                            Log.d(TAG, "Attempting to parse JSON content: ${content.take(200)}...")
                            val guide = gson.fromJson(content, CulturalGuide::class.java)
                            Log.d(TAG, "========================================")
                            Log.d(TAG, "SUCCESS! Generated guide from Groq")
                            Log.d(TAG, "Title: ${guide.title}")
                            Log.d(TAG, "Story length: ${guide.story.length} chars")
                            Log.d(TAG, "========================================")
                            callback(guide)
                        } catch (e: Exception) {
                            Log.e(TAG, "========================================")
                            Log.e(TAG, "JSON PARSING ERROR!", e)
                            Log.e(TAG, "Content that failed to parse: $content")
                            Log.e(TAG, "Using fallback guide")
                            Log.e(TAG, "========================================")
                            callback(createFallbackGuide(address))
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Error parsing response", e)
                        callback(createFallbackGuide(address))
                    }
                } ?: callback(createFallbackGuide(address))
            }
        })
    }
    
    private fun createGroqRequest(address: String): Request {
        val systemMessage = "You are Winston Churchill. Generate a JSON response with: title, summary, story (250-400 words), nearby_highlights (array with name and why_it_matters), and sources (array with label and url)."
        val userMessage = "Write a detailed cultural story about this location: $address. Include history, interesting facts, and nearby attractions."
        
        val requestBody = OpenAIRequest(
            model = "openai/gpt-oss-120b",
            messages = listOf(
                Message(role = "system", content = systemMessage),
                Message(role = "user", content = userMessage)
            ),
            temperature = 0.7,
            maxTokens = 1500
        )
        
        val json = gson.toJson(requestBody)
        val body = json.toRequestBody("application/json".toMediaType())
        
        return Request.Builder()
            .url(GROQ_API_URL)
            .addHeader("Authorization", "Bearer $API_KEY")
            .addHeader("Content-Type", "application/json")
            .post(body)
            .build()
    }
    
    
    private fun createFallbackGuide(address: String): CulturalGuide {
        return CulturalGuide(
            title = "Discover Singapore",
            summary = "This location in Singapore has a rich cultural heritage waiting to be explored.",
            story = "Singapore's neighborhoods are full of fascinating stories waiting to be discovered. From traditional shophouses to modern developments, every corner tells a tale of the island's remarkable transformation and multicultural spirit. This area reflects Singapore's unique blend of East and West, where traditional Chinese medicine shops sit alongside trendy cafes, and where heritage buildings are preserved within a modern urban landscape.",
            nearbyHighlights = listOf(
                NearbyHighlight(
                    name = "Local Heritage Trail",
                    whyItMatters = "Discover the cultural heritage of this Singapore neighborhood"
                ),
                NearbyHighlight(
                    name = "Traditional Shophouses",
                    whyItMatters = "See classic Singapore architecture and local businesses"
                ),
                NearbyHighlight(
                    name = "Community Center",
                    whyItMatters = "Experience local community life and cultural activities"
                )
            ),
            sources = listOf(
                Source(
                    label = "Singapore Heritage",
                    url = "https://www.nhb.gov.sg/",
                    publisher = "National Heritage Board",
                    date = "2024"
                )
            )
        )
    }
    
    // Alternative method for Claude API (Anthropic)
    fun generateStoryWithClaude(prompt: String, callback: (String) -> Unit) {
        // Implementation for Claude API would go here
        // This would require different request format and endpoint
        callback("Claude integration would be implemented here with different API structure.")
    }
    
    // Fallback method with mock responses for testing without API key
    fun generateMockStory(prompt: String, callback: (String) -> Unit) {
        val mockStories = listOf(
            "This area has a fascinating history! Many of the buildings here date back to the early 1900s, when this was the heart of the city's commercial district.",
            "You're standing in what was once a bustling marketplace. Local merchants would gather here every morning to sell fresh produce and handmade goods.",
            "This location is known for its unique architecture - notice how the building styles reflect the cultural influences of different immigrant communities who settled here.",
            "Legend has it that a famous writer used to frequent the café that once stood here, often spending entire afternoons working on their manuscripts.",
            "This spot offers a perfect view of the old town hall. The clock tower you see was built in 1895 and still keeps perfect time today!"
        )
        
        // Simulate network delay
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            callback(mockStories.random())
        }, 1000)
    }
    
    // Data classes for OpenAI API
    data class OpenAIRequest(
        val model: String,
        val messages: List<Message>,
        val temperature: Double = 0.7,
        @SerializedName("max_tokens") val maxTokens: Int = 1500
    )
    
    data class Message(
        val role: String,
        val content: String
    )
    
    data class OpenAIResponse(
        val choices: List<Choice>?
    )
    
    data class Choice(
        val message: Message?,
        @SerializedName("finish_reason") val finishReason: String?
    )
    
    
    
    // Data classes for the Cultural Guide response
    data class CulturalGuide(
        val title: String,
        val summary: String,
        val story: String,
        @SerializedName("nearby_highlights") val nearbyHighlights: List<NearbyHighlight>,
        val sources: List<Source>
    )
    
    data class NearbyHighlight(
        val name: String,
        @SerializedName("why_it_matters") val whyItMatters: String,
        @SerializedName("distance_m") val distanceM: Double? = null
    )
    
    data class Source(
        val label: String,
        val url: String,
        val publisher: String? = null,
        val date: String? = null
    )
}