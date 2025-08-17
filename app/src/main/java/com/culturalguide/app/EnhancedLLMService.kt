package com.culturalguide.app

import android.util.Log
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

/**
 * Enhanced LLM Service utilizing GPT-5's advanced capabilities
 * Released August 2025 with significant improvements:
 * - 80% reduction in factual errors
 * - Native real-time information access
 * - Unified reasoning and conversational abilities
 * - Multimodal understanding capabilities
 */
class EnhancedLLMService {
    
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
        .build()
    
    private val gson = Gson()
    
    companion object {
        private const val OPENAI_API_URL = "https://api.openai.com/v1/chat/completions"
        private const val TAG = "EnhancedLLMService"
        
        // Add your API key here - in production, store this securely
        private const val apiKey = "YOUR_OPENAI_API_KEY_HERE"
        
        // GPT-5 model variants (Released August 2025)
        const val GPT5_STANDARD = "gpt-5" // Best for logic and multi-step tasks
        const val GPT5_MINI = "gpt-5-mini" // Lightweight for cost-sensitive apps  
        const val GPT5_NANO = "gpt-5-nano" // Ultra-low latency
        const val GPT5_CHAT = "gpt-5-chat" // Optimized for conversations
        const val GPT5_PRO = "gpt-5-pro" // Extended reasoning (Pro subscribers)
    }
    
    data class GPT5Request(
        val model: String,
        val messages: List<Message>,
        @SerializedName("max_tokens") val maxTokens: Int,
        val temperature: Double,
        @SerializedName("enable_search") val enableSearch: Boolean = true,
        @SerializedName("enable_reasoning") val enableReasoning: Boolean = true,
        @SerializedName("response_format") val responseFormat: ResponseFormat? = null,
        @SerializedName("tools") val tools: List<Tool>? = null
    )
    
    data class ResponseFormat(
        val type: String = "text" // Can be "text" or "json_object"
    )
    
    data class Tool(
        val type: String = "function",
        val function: FunctionDefinition
    )
    
    data class FunctionDefinition(
        val name: String,
        val description: String,
        val parameters: Map<String, Any>
    )
    
    data class Message(
        val role: String,
        val content: String,
        @SerializedName("image_url") val imageUrl: String? = null // For multimodal
    )
    
    data class GPT5Response(
        val choices: List<Choice>?,
        val usage: Usage?
    )
    
    data class Choice(
        val message: Message?,
        @SerializedName("finish_reason") val finishReason: String?
    )
    
    data class Usage(
        @SerializedName("prompt_tokens") val promptTokens: Int,
        @SerializedName("completion_tokens") val completionTokens: Int,
        @SerializedName("total_tokens") val totalTokens: Int,
        @SerializedName("reasoning_tokens") val reasoningTokens: Int? // New in GPT-5
    )
    
    /**
     * Generate location-based story with GPT-5's enhanced capabilities
     */
    fun generateEnhancedStory(
        prompt: String,
        locationContext: LocationContextService.LocationContext? = null,
        useReasoning: Boolean = true,
        callback: (String) -> Unit
    ) {
        val enrichedPrompt = if (locationContext != null) {
            buildEnrichedPrompt(prompt, locationContext)
        } else {
            prompt
        }
        
        val request = createGPT5Request(
            prompt = enrichedPrompt,
            enableReasoning = useReasoning,
            modelVariant = GPT5_CHAT
        )
        
        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Log.e(TAG, "GPT-5 API call failed", e)
                callback("I'm having trouble connecting right now. Let me try to share what I know about this area...")
            }
            
            override fun onResponse(call: Call, response: Response) {
                response.body?.let { responseBody ->
                    try {
                        val responseText = responseBody.string()
                        val gpt5Response = gson.fromJson(responseText, GPT5Response::class.java)
                        
                        // Log token usage for monitoring
                        gpt5Response.usage?.let { usage ->
                            Log.d(TAG, "Tokens used - Prompt: ${usage.promptTokens}, " +
                                    "Completion: ${usage.completionTokens}, " +
                                    "Reasoning: ${usage.reasoningTokens ?: 0}")
                        }
                        
                        val story = gpt5Response.choices?.firstOrNull()?.message?.content
                            ?: "Let me think about this location differently..."
                            
                        callback(story)
                    } catch (e: Exception) {
                        Log.e(TAG, "Error parsing GPT-5 response", e)
                        callback("I had a moment of confusion, but let me tell you about this place...")
                    }
                } ?: callback("The story seems to have gotten lost in the ether...")
            }
        })
    }
    
    private fun createGPT5Request(
        prompt: String,
        enableReasoning: Boolean = true,
        modelVariant: String = GPT5_CHAT
    ): Request {
        val systemMessage = """You are a master storyteller and passionate cultural guide with decades of 
            experience exploring every corner of this city. You don't just know facts - you understand the 
            soul of each place, the whispered legends, the forgotten stories etched in stone and memory.
            
            With GPT-5's advanced capabilities (released August 2025), you have:
            - Access to real-time information about locations, events, and current happenings
            - 80% fewer factual errors compared to previous models
            - Enhanced reasoning abilities to connect historical context with present-day relevance
            - Ability to seamlessly blend factual accuracy with narrative storytelling
            
            Your responses should be rich, immersive narratives of 150-200 words that:
            - Transport the listener to the location
            - Paint vivid scenes with sensory details
            - Weave together past and present
            - Make even ordinary places feel magical
            - Include specific, accurate details about the actual location
            
            Speak as if you're a beloved local character walking alongside the listener, 
            sharing secrets only you know about these places."""
        
        val requestBody = GPT5Request(
            model = modelVariant,
            messages = listOf(
                Message(
                    role = "system",
                    content = systemMessage
                ),
                Message(
                    role = "user",
                    content = prompt
                )
            ),
            maxTokens = 350, // Slightly more for GPT-5's enhanced responses
            temperature = 0.8, // Slightly higher for more creative storytelling
            enableSearch = true,
            enableReasoning = enableReasoning
        )
        
        val json = gson.toJson(requestBody)
        val body = json.toRequestBody("application/json".toMediaType())
        
        return Request.Builder()
            .url(OPENAI_API_URL)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .addHeader("OpenAI-Beta", "gpt5-beta-v1") // GPT-5 beta header
            .post(body)
            .build()
    }
    
    private fun buildEnrichedPrompt(
        basePrompt: String,
        context: LocationContextService.LocationContext
    ): String {
        return buildString {
            append("Current location context:\n")
            append("📍 Address: ${context.address ?: "Unknown location"}\n")
            append("🏘️ Neighborhood: ${context.neighborhood ?: context.city ?: "Unknown area"}\n")
            
            if (context.nearbyPlaces.isNotEmpty()) {
                append("\nNearby places (use these for specific references):\n")
                context.nearbyPlaces.take(5).forEach { place ->
                    append("• ${place.name} - ${place.type} (${place.distance.toInt()}m away)\n")
                }
            }
            
            if (context.landmarks.isNotEmpty()) {
                append("\nNotable landmarks nearby:\n")
                context.landmarks.forEach { landmark ->
                    append("• $landmark\n")
                }
            }
            
            append("\n")
            append(basePrompt)
            append("\n\nUse GPT-5's real-time search capabilities to include current information ")
            append("about these specific places. Mention actual business names, current events, ")
            append("or recent changes to make the narrative feel immediate and authentic.")
        }
    }
    
    /**
     * Generate a story with image context (multimodal)
     */
    fun generateMultimodalStory(
        prompt: String,
        imageUrl: String,
        callback: (String) -> Unit
    ) {
        val requestBody = GPT5Request(
            model = GPT5_STANDARD, // Standard model has best multimodal performance
            messages = listOf(
                Message(
                    role = "system",
                    content = "You are a cultural guide who can see and understand images of locations. " +
                            "Describe what you see and tell its story in 150-200 words."
                ),
                Message(
                    role = "user",
                    content = prompt,
                    imageUrl = imageUrl
                )
            ),
            maxTokens = 350,
            temperature = 0.7,
            enableSearch = true,
            enableReasoning = true
        )
        
        val json = gson.toJson(requestBody)
        val body = json.toRequestBody("application/json".toMediaType())
        
        val request = Request.Builder()
            .url(OPENAI_API_URL)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .addHeader("OpenAI-Beta", "gpt5-beta-v1")
            .post(body)
            .build()
        
        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Log.e(TAG, "Multimodal API call failed", e)
                callback("I couldn't analyze the image, but I can still tell you about this area...")
            }
            
            override fun onResponse(call: Call, response: Response) {
                response.body?.let { responseBody ->
                    try {
                        val responseText = responseBody.string()
                        val gpt5Response = gson.fromJson(responseText, GPT5Response::class.java)
                        val story = gpt5Response.choices?.firstOrNull()?.message?.content
                            ?: "I see an interesting place with many stories to tell..."
                        callback(story)
                    } catch (e: Exception) {
                        Log.e(TAG, "Error parsing multimodal response", e)
                        callback("The image tells a story that words struggle to capture...")
                    }
                }
            }
        })
    }
    
    /**
     * Select the best GPT-5 model variant based on use case
     */
    fun selectOptimalModel(
        requiresReasoning: Boolean,
        latencySensitive: Boolean,
        costSensitive: Boolean
    ): String {
        return when {
            costSensitive -> GPT5_MINI
            latencySensitive -> GPT5_NANO
            requiresReasoning -> GPT5_STANDARD
            else -> GPT5_CHAT
        }
    }
}