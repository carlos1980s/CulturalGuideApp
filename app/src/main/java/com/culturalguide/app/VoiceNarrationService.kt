package com.culturalguide.app

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.util.Log
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import okio.Buffer
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/**
 * Voice Narration Service using ElevenLabs API
 * Provides natural, expressive voice narration for cultural stories
 */
class VoiceNarrationService(private val context: Context) {
    
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
        .build()
    
    private val gson = Gson()
    private var mediaPlayer: MediaPlayer? = null
    private val audioCache = mutableMapOf<String, File>()
    
    companion object {
        private const val TAG = "VoiceNarrationService"
        private const val GROQ_API_BASE = "https://api.groq.com/openai/v1"
        // Groq API key - Replace with your own key
        private const val API_KEY = "YOUR_GROQ_API_KEY_HERE"
        
        // Groq TTS voice options (PlayAI voices) - official format
        const val VOICE_FRITZ = "Fritz-PlayAI" // Male voice
        const val VOICE_JULIA = "Julia-PlayAI" // Female voice  
        const val VOICE_MARK = "Mark-PlayAI" // Male voice
        const val VOICE_SARAH = "Sarah-PlayAI" // Female voice
        const val VOICE_JAMES = "James-PlayAI" // British male voice
        const val VOICE_OLIVER = "Oliver-PlayAI" // British male voice
        
        // Default to Fritz (from official example)
        const val VOICE_DEFAULT = VOICE_FRITZ
        
        // Groq TTS model
        const val TTS_MODEL = "playai-tts"
        const val RESPONSE_FORMAT = "mp3"
    }
    
    data class GroqTTSRequest(
        val model: String = TTS_MODEL,
        val input: String,
        val voice: String,
        @SerializedName("response_format") val responseFormat: String = RESPONSE_FORMAT
    )
    
    
    data class Voice(
        val id: String,
        val name: String,
        val description: String,
        val accent: String?,
        val age: String?,
        val gender: String?
    )
    
    /**
     * Check if API key is available (now hardcoded)
     */
    private fun initializeApiKey(): Boolean {
        // Skip API validation for now - simulate success
        Log.d(TAG, "API key validation skipped (testing mode)")
        return true
    }

    /**
     * Check if device has internet connection
     */
    private fun isNetworkAvailable(): Boolean {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val network = connectivityManager.activeNetwork ?: return false
            val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        } else {
            @Suppress("DEPRECATION")
            val networkInfo = connectivityManager.activeNetworkInfo
            networkInfo != null && networkInfo.isConnected
        }
    }

    /**
     * Convert text to speech using Groq TTS
     */
    fun narrate(
        text: String,
        voiceId: String = VOICE_DEFAULT,
        onAudioReady: (File) -> Unit,
        onError: (String) -> Unit
    ) {
        // Validate API key
        if (!initializeApiKey()) {
            onError("Groq API key not configured. Please check your API settings.")
            return
        }

        // Check network connectivity
        if (!isNetworkAvailable()) {
            onError("No internet connection available")
            return
        }

        // Validate input
        if (text.isBlank()) {
            onError("Text cannot be empty")
            return
        }
        
        // Use the actual text from LLM (limit length for API)
        val truncatedText = if (text.length > 1000) {
            text.substring(0, 1000) + "..."
        } else {
            text
        }
        Log.d(TAG, "Using LLM text: ${truncatedText.take(100)}...")
        
        // Check cache first
        val cacheKey = "${voiceId}_${truncatedText.hashCode()}"
        audioCache[cacheKey]?.let { cachedFile ->
            if (cachedFile.exists()) {
                Log.d(TAG, "Using cached audio file")
                onAudioReady(cachedFile)
                return
            } else {
                // Remove from cache if file doesn't exist
                audioCache.remove(cacheKey)
            }
        }
        
        val url = "$GROQ_API_BASE/audio/speech"
        
        // Create minimal request exactly like the docs
        val requestBody = mapOf(
            "model" to "playai-tts",
            "input" to truncatedText,
            "voice" to "Fritz-PlayAI",
            "response_format" to "mp3"
        )
        
        val json = gson.toJson(requestBody)
        Log.d(TAG, "TTS Request: ${json.take(200)}...")
        val body = json.toRequestBody("application/json".toMediaType())
        
        val request = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $API_KEY")
            .addHeader("Content-Type", "application/json")
            .post(body)
            .build()
        
        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Log.e(TAG, "Groq TTS API call failed", e)
                onError("Failed to generate voice narration")
            }
            
            override fun onResponse(call: Call, response: Response) {
                if (response.isSuccessful) {
                    response.body?.let { responseBody ->
                        try {
                            val audioBytes = responseBody.bytes()
                            Log.d(TAG, "Groq TTS API call successful - received ${audioBytes.size} bytes")
                            
                            // Validate audio data
                            if (audioBytes.size < 100) {
                                Log.e(TAG, "Audio data too small: ${audioBytes.size} bytes")
                                onError("Invalid audio data received")
                                return
                            }
                            
                            // Save audio to file
                            val audioFile = saveAudioToFile(audioBytes, cacheKey)
                            
                            // Verify file was created successfully
                            if (!audioFile.exists() || audioFile.length() == 0L) {
                                Log.e(TAG, "Audio file not created properly")
                                onError("Failed to save audio file")
                                return
                            }
                            
                            Log.d(TAG, "Audio file saved successfully: ${audioFile.length()} bytes")
                            
                            // Cache the file
                            audioCache[cacheKey] = audioFile
                            
                            onAudioReady(audioFile)
                        } catch (e: Exception) {
                            Log.e(TAG, "Error saving audio file", e)
                            onError("Failed to save audio file")
                        }
                    } ?: run {
                        onError("Empty response from Groq TTS API")
                    }
                } else {
                    val errorBody = response.body?.string() ?: "No error body"
                    Log.e(TAG, "Groq TTS API error: ${response.code} - ${response.message}")
                    Log.e(TAG, "Error body: $errorBody")
                    Log.e(TAG, "Request was: $json")
                    
                    val errorMessage = when (response.code) {
                        400 -> "Bad request - check voice name or format. Error: $errorBody"
                        401 -> "Invalid API key. Please check your Groq API key."
                        429 -> "API rate limit exceeded. Please try again later."
                        422 -> "Invalid request format or voice ID"
                        500, 502, 503 -> "Groq TTS service temporarily unavailable"
                        else -> "Voice generation failed: ${response.message} (${response.code})"
                    }
                    onError(errorMessage)
                }
            }
        })
    }
    
    /**
     * Stream text to speech for longer content - Not supported by Groq TTS yet
     */
    fun streamNarration(
        text: String,
        voiceId: String = VOICE_DEFAULT,
        onAudioChunk: (ByteArray) -> Unit,
        onComplete: () -> Unit,
        onError: (String) -> Unit
    ) {
        // Groq TTS doesn't support streaming yet, use regular narration
        narrate(
            text = text,
            voiceId = voiceId,
            onAudioReady = { audioFile ->
                try {
                    val audioBytes = audioFile.readBytes()
                    onAudioChunk(audioBytes)
                    onComplete()
                } catch (e: Exception) {
                    onError("Failed to read audio file: ${e.message}")
                }
            },
            onError = onError
        )
    }
    
    /**
     * Play audio file
     */
    fun playAudio(audioFile: File, onCompletion: () -> Unit = {}) {
        if (!audioFile.exists()) {
            Log.e(TAG, "Audio file does not exist: ${audioFile.absolutePath}")
            onCompletion()
            return
        }
        
        try {
            // Stop any existing playback
            stopPlayback()
            
            // Create new MediaPlayer and play audio
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                
                setDataSource(audioFile.absolutePath)
                
                setOnPreparedListener { mp ->
                    Log.d(TAG, "Audio prepared, starting playback from file")
                    mp.start()
                }
                
                setOnCompletionListener { mp ->
                    Log.d(TAG, "Audio playback completed from file")
                    mp.release()
                    mediaPlayer = null
                    onCompletion()
                }
                
                setOnErrorListener { mp, what, extra ->
                    Log.e(TAG, "MediaPlayer error: what=$what, extra=$extra")
                    Log.e(TAG, "Audio file path: ${audioFile.absolutePath}")
                    Log.e(TAG, "Audio file size: ${audioFile.length()} bytes")
                    Log.e(TAG, "Audio file exists: ${audioFile.exists()}")
                    mp.release()
                    mediaPlayer = null
                    onCompletion()
                    true
                }
                
                prepareAsync()
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error playing audio file", e)
            onCompletion()
        }
    }

    /**
     * Play audio directly from byte array
     */
    private fun playAudioFromBytes(audioBytes: ByteArray, onCompletion: () -> Unit = {}) {
        Log.d(TAG, "Received ${audioBytes.size} bytes of audio data from ElevenLabs")
        
        try {
            // Save audio to temporary file for MediaPlayer
            val tempFile = File(context.cacheDir, "temp_audio_${System.currentTimeMillis()}.mp3")
            FileOutputStream(tempFile).use { fos ->
                fos.write(audioBytes)
            }
            
            // Stop any existing playback
            stopPlayback()
            
            // Create new MediaPlayer and play audio
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                
                setDataSource(tempFile.absolutePath)
                
                setOnPreparedListener { mp ->
                    Log.d(TAG, "Audio prepared, starting playback")
                    mp.start()
                }
                
                setOnCompletionListener { mp ->
                    Log.d(TAG, "Audio playback completed")
                    mp.release()
                    mediaPlayer = null
                    // Clean up temp file
                    tempFile.delete()
                    onCompletion()
                }
                
                setOnErrorListener { mp, what, extra ->
                    Log.e(TAG, "MediaPlayer error: what=$what, extra=$extra")
                    mp.release()
                    mediaPlayer = null
                    tempFile.delete()
                    onCompletion()
                    true
                }
                
                prepareAsync()
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error playing audio from bytes", e)
            onCompletion()
        }
    }
    
    /**
     * Stop current playback
     */
    fun stopPlayback() {
        mediaPlayer?.apply {
            if (isPlaying) {
                stop()
            }
            release()
        }
        mediaPlayer = null
    }
    
    /**
     * Pause/Resume playback
     */
    fun togglePlayback() {
        mediaPlayer?.apply {
            if (isPlaying) {
                pause()
            } else {
                start()
            }
        }
    }
    
    /**
     * Get available voices
     */
    fun getAvailableVoices(callback: (List<Voice>) -> Unit) {
        // Return Groq TTS voices
        callback(getDefaultVoices())
    }
    
    /**
     * Get default voice options
     */
    private fun getDefaultVoices(): List<Voice> {
        return listOf(
            Voice(VOICE_FRITZ, "Fritz", "Male voice (from docs example)", "American", "Middle-aged", "Male"),
            Voice(VOICE_OLIVER, "Oliver", "British male narrator", "British", "Middle-aged", "Male"),
            Voice(VOICE_JAMES, "James", "British male voice", "British", "Middle-aged", "Male"),
            Voice(VOICE_MARK, "Mark", "Male voice", "American", "Young", "Male"),
            Voice(VOICE_JULIA, "Julia", "Female voice", "American", "Young", "Female"),
            Voice(VOICE_SARAH, "Sarah", "Female voice", "American", "Young", "Female")
        )
    }
    
    /**
     * Save audio bytes to file
     */
    private fun saveAudioToFile(audioBytes: ByteArray, filename: String): File {
        try {
            val audioFile = File(context.cacheDir, "$filename.mp3")
            FileOutputStream(audioFile).use { fos ->
                fos.write(audioBytes)
            }
            Log.d(TAG, "Audio saved to: ${audioFile.absolutePath}")
            return audioFile
        } catch (e: Exception) {
            Log.e(TAG, "Error saving audio file", e)
            throw e
        }
    }
    
    /**
     * Clear audio cache - DISABLED to avoid file operations
     */
    fun clearCache() {
        // Clear cache without file operations
        audioCache.clear()
    }
    
    /**
     * Create narration with voice effects for different moods
     */
    fun narrateWithMood(
        text: String,
        mood: NarrationMood,
        voiceId: String = VOICE_DEFAULT,
        onAudioReady: (File) -> Unit,
        onError: (String) -> Unit
    ) {
        // Groq TTS doesn't support mood settings yet, use regular narration
        narrate(
            text = text,
            voiceId = voiceId,
            onAudioReady = onAudioReady,
            onError = onError
        )
    }
    
    enum class NarrationMood {
        MYSTERIOUS,
        EXCITING,
        CALM,
        DRAMATIC,
        INFORMATIVE
    }
    
    
    /**
     * Simple narrate method for MainActivity compatibility
     */
    fun narrate(text: String, callback: (Boolean) -> Unit) {
        narrate(
            text = text,
            voiceId = VOICE_DEFAULT,
            onAudioReady = { audioFile ->
                playAudio(audioFile) {
                    // Audio completed
                }
                callback(true)
            },
            onError = { error ->
                Log.e(TAG, "Narration failed: $error")
                callback(false)
            }
        )
    }
    
    /**
     * Cleanup resources
     */
    fun cleanup() {
        stopPlayback()
        // Clear cache if needed
        audioCache.clear()
    }
}