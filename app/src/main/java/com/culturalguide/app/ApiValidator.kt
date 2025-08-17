package com.culturalguide.app

import android.util.Log
import com.google.gson.Gson
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import java.io.IOException

/**
 * API Validator - Tests if API keys are valid and working
 */
class ApiValidator {
    
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(10, java.util.concurrent.TimeUnit.SECONDS)
        .build()
    
    private val gson = Gson()
    
    companion object {
        private const val TAG = "ApiValidator"
    }
    
    /**
     * Test OpenAI API key
     */
    suspend fun testOpenAI(apiKey: String): Boolean {
        if (apiKey.isBlank() || !apiKey.startsWith("sk-")) {
            return false
        }
        
        return suspendCancellableCoroutine { continuation ->
            try {
                val requestBody = mapOf(
                    "model" to "gpt-3.5-turbo", // Use cheaper model for testing
                    "messages" to listOf(
                        mapOf(
                            "role" to "user",
                            "content" to "Say 'API key is valid' in 5 words or less"
                        )
                    ),
                    "max_tokens" to 10,
                    "temperature" to 0.0
                )
                
                val json = gson.toJson(requestBody)
                val body = json.toRequestBody("application/json".toMediaType())
                
                val request = Request.Builder()
                    .url("https://api.openai.com/v1/chat/completions")
                    .addHeader("Authorization", "Bearer $apiKey")
                    .addHeader("Content-Type", "application/json")
                    .post(body)
                    .build()
                
                client.newCall(request).enqueue(object : Callback {
                    override fun onFailure(call: Call, e: IOException) {
                        Log.e(TAG, "OpenAI test failed", e)
                        continuation.resume(false)
                    }
                    
                    override fun onResponse(call: Call, response: Response) {
                        val isValid = response.isSuccessful
                        Log.d(TAG, "OpenAI test response: ${response.code}")
                        continuation.resume(isValid)
                    }
                })
            } catch (e: Exception) {
                Log.e(TAG, "OpenAI test error", e)
                continuation.resume(false)
            }
        }
    }
    
    /**
     * Test Google Maps API key
     */
    suspend fun testGoogleMaps(apiKey: String): Boolean {
        if (apiKey.isBlank() || !apiKey.startsWith("AIza")) {
            return false
        }
        
        return suspendCancellableCoroutine { continuation ->
            try {
                // Test with Geocoding API
                val testLocation = "40.7128,-74.0060" // New York coordinates
                val url = "https://maps.googleapis.com/maps/api/geocode/json?" +
                         "latlng=$testLocation&key=$apiKey"
                
                val request = Request.Builder()
                    .url(url)
                    .get()
                    .build()
                
                client.newCall(request).enqueue(object : Callback {
                    override fun onFailure(call: Call, e: IOException) {
                        Log.e(TAG, "Google Maps test failed", e)
                        continuation.resume(false)
                    }
                    
                    override fun onResponse(call: Call, response: Response) {
                        val responseBody = response.body?.string()
                        val isValid = response.isSuccessful && 
                                     responseBody?.contains("\"status\" : \"OK\"") == true
                        Log.d(TAG, "Google Maps test response: ${response.code}")
                        continuation.resume(isValid)
                    }
                })
            } catch (e: Exception) {
                Log.e(TAG, "Google Maps test error", e)
                continuation.resume(false)
            }
        }
    }
    
    /**
     * Test ElevenLabs API key
     */
    suspend fun testElevenLabs(apiKey: String): Boolean {
        if (apiKey.isBlank()) {
            return false
        }
        
        return suspendCancellableCoroutine { continuation ->
            try {
                // Test by fetching user info
                val request = Request.Builder()
                    .url("https://api.elevenlabs.io/v1/user")
                    .addHeader("xi-api-key", apiKey)
                    .get()
                    .build()
                
                client.newCall(request).enqueue(object : Callback {
                    override fun onFailure(call: Call, e: IOException) {
                        Log.e(TAG, "ElevenLabs test failed", e)
                        continuation.resume(false)
                    }
                    
                    override fun onResponse(call: Call, response: Response) {
                        val isValid = response.isSuccessful
                        Log.d(TAG, "ElevenLabs test response: ${response.code}")
                        continuation.resume(isValid)
                    }
                })
            } catch (e: Exception) {
                Log.e(TAG, "ElevenLabs test error", e)
                continuation.resume(false)
            }
        }
    }
    
    /**
     * Quick validation test (just checks format, no API calls)
     */
    fun quickValidate(keyType: String, apiKey: String): ValidationResult {
        return when (keyType) {
            ApiKeyManager.OPENAI_KEY -> {
                when {
                    apiKey.isBlank() -> ValidationResult.EMPTY
                    !apiKey.startsWith("sk-") -> ValidationResult.INVALID_FORMAT
                    apiKey.length < 20 -> ValidationResult.TOO_SHORT
                    apiKey.contains("your-") -> ValidationResult.PLACEHOLDER
                    else -> ValidationResult.VALID_FORMAT
                }
            }
            ApiKeyManager.GOOGLE_MAPS_KEY -> {
                when {
                    apiKey.isBlank() -> ValidationResult.EMPTY
                    !apiKey.startsWith("AIza") -> ValidationResult.INVALID_FORMAT
                    apiKey.length != 39 -> ValidationResult.WRONG_LENGTH
                    apiKey.contains("YOUR_") -> ValidationResult.PLACEHOLDER
                    else -> ValidationResult.VALID_FORMAT
                }
            }
            ApiKeyManager.ELEVENLABS_KEY -> {
                when {
                    apiKey.isBlank() -> ValidationResult.EMPTY
                    apiKey.length < 20 -> ValidationResult.TOO_SHORT
                    apiKey.contains("your-") -> ValidationResult.PLACEHOLDER
                    else -> ValidationResult.VALID_FORMAT
                }
            }
            else -> ValidationResult.UNKNOWN
        }
    }
    
    enum class ValidationResult {
        EMPTY,
        INVALID_FORMAT,
        TOO_SHORT,
        WRONG_LENGTH,
        PLACEHOLDER,
        VALID_FORMAT,
        UNKNOWN
    }
    
    /**
     * Get helpful error message for validation result
     */
    fun getValidationMessage(result: ValidationResult, keyType: String): String {
        return when (result) {
            ValidationResult.EMPTY -> "Please enter an API key"
            ValidationResult.INVALID_FORMAT -> when (keyType) {
                ApiKeyManager.OPENAI_KEY -> "OpenAI keys should start with 'sk-'"
                ApiKeyManager.GOOGLE_MAPS_KEY -> "Google Maps keys should start with 'AIza'"
                else -> "Invalid key format"
            }
            ValidationResult.TOO_SHORT -> "API key is too short"
            ValidationResult.WRONG_LENGTH -> "API key has incorrect length"
            ValidationResult.PLACEHOLDER -> "Please replace with your actual API key"
            ValidationResult.VALID_FORMAT -> "Format looks good!"
            ValidationResult.UNKNOWN -> "Unknown key type"
        }
    }
}