package com.culturalguide.app

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.culturalguide.app.databinding.ActivitySettingsBinding
import kotlinx.coroutines.launch

class SettingsActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivitySettingsBinding
    private lateinit var apiKeyManager: ApiKeyManager
    private lateinit var apiValidator: ApiValidator
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        apiKeyManager = ApiKeyManager(this)
        apiValidator = ApiValidator()
        
        setupUI()
        loadCurrentKeys()
    }
    
    private fun setupUI() {
        // Back button
        binding.backButton.setOnClickListener {
            finish()
        }
        
        // Save buttons
        binding.saveOpenAIButton.setOnClickListener {
            saveOpenAIKey()
        }
        
        binding.saveGoogleMapsButton.setOnClickListener {
            saveGoogleMapsKey()
        }
        
        binding.saveElevenLabsButton.setOnClickListener {
            saveElevenLabsKey()
        }
        
        // Test buttons
        binding.testOpenAIButton.setOnClickListener {
            testOpenAIKey()
        }
        
        binding.testGoogleMapsButton.setOnClickListener {
            testGoogleMapsKey()
        }
        
        binding.testElevenLabsButton.setOnClickListener {
            testElevenLabsKey()
        }
        
        // Clear all button
        binding.clearAllButton.setOnClickListener {
            clearAllKeys()
        }
    }
    
    private fun loadCurrentKeys() {
        // Load existing keys (masked for security)
        val openAIKey = apiKeyManager.getApiKey(ApiKeyManager.OPENAI_KEY)
        val googleMapsKey = apiKeyManager.getApiKey(ApiKeyManager.GOOGLE_MAPS_KEY)
        val elevenLabsKey = apiKeyManager.getApiKey(ApiKeyManager.ELEVENLABS_KEY)
        
        binding.openaiKeyInput.hint = if (!openAIKey.isNullOrEmpty()) "Key configured (${maskKey(openAIKey)})" else "Enter OpenAI API key"
        binding.googleMapsKeyInput.hint = if (!googleMapsKey.isNullOrEmpty()) "Key configured (${maskKey(googleMapsKey)})" else "Enter Google Maps API key"
        binding.elevenLabsKeyInput.hint = if (!elevenLabsKey.isNullOrEmpty()) "Key configured (${maskKey(elevenLabsKey)})" else "Enter ElevenLabs API key"
    }
    
    private fun maskKey(key: String): String {
        if (key.length <= 8) return "*".repeat(key.length)
        return key.take(4) + "*".repeat(key.length - 8) + key.takeLast(4)
    }
    
    private fun saveOpenAIKey() {
        val key = binding.openaiKeyInput.text?.toString()?.trim() ?: ""
        if (key.isEmpty()) {
            Toast.makeText(this, "Please enter an OpenAI API key", Toast.LENGTH_SHORT).show()
            return
        }
        
        val validation = apiValidator.quickValidate("openai", key)
        if (validation != ApiValidator.ValidationResult.VALID_FORMAT) {
            val message = apiValidator.getValidationMessage(validation, ApiKeyManager.OPENAI_KEY)
            Toast.makeText(this, "Invalid OpenAI key: $message", Toast.LENGTH_LONG).show()
            return
        }
        
        apiKeyManager.saveApiKey(ApiKeyManager.OPENAI_KEY, key)
        binding.openaiKeyInput.text?.clear()
        loadCurrentKeys()
        Toast.makeText(this, "OpenAI key saved successfully", Toast.LENGTH_SHORT).show()
    }
    
    private fun saveGoogleMapsKey() {
        val key = binding.googleMapsKeyInput.text?.toString()?.trim() ?: ""
        if (key.isEmpty()) {
            Toast.makeText(this, "Please enter a Google Maps API key", Toast.LENGTH_SHORT).show()
            return
        }
        
        val validation = apiValidator.quickValidate("googlemaps", key)
        if (validation != ApiValidator.ValidationResult.VALID_FORMAT) {
            val message = apiValidator.getValidationMessage(validation, ApiKeyManager.GOOGLE_MAPS_KEY)
            Toast.makeText(this, "Invalid Google Maps key: $message", Toast.LENGTH_LONG).show()
            return
        }
        
        apiKeyManager.saveApiKey(ApiKeyManager.GOOGLE_MAPS_KEY, key)
        binding.googleMapsKeyInput.text?.clear()
        loadCurrentKeys()
        Toast.makeText(this, "Google Maps key saved successfully", Toast.LENGTH_SHORT).show()
    }
    
    private fun saveElevenLabsKey() {
        val key = binding.elevenLabsKeyInput.text?.toString()?.trim() ?: ""
        if (key.isEmpty()) {
            Toast.makeText(this, "Please enter an ElevenLabs API key", Toast.LENGTH_SHORT).show()
            return
        }
        
        val validation = apiValidator.quickValidate("elevenlabs", key)
        if (validation != ApiValidator.ValidationResult.VALID_FORMAT) {
            val message = apiValidator.getValidationMessage(validation, ApiKeyManager.ELEVENLABS_KEY)
            Toast.makeText(this, "Invalid ElevenLabs key: $message", Toast.LENGTH_LONG).show()
            return
        }
        
        apiKeyManager.saveApiKey(ApiKeyManager.ELEVENLABS_KEY, key)
        binding.elevenLabsKeyInput.text?.clear()
        loadCurrentKeys()
        Toast.makeText(this, "ElevenLabs key saved successfully", Toast.LENGTH_SHORT).show()
    }
    
    private fun testOpenAIKey() {
        val key = apiKeyManager.getApiKey(ApiKeyManager.OPENAI_KEY)
        if (key.isNullOrEmpty()) {
            Toast.makeText(this, "No OpenAI key configured", Toast.LENGTH_SHORT).show()
            return
        }
        
        binding.testOpenAIButton.isEnabled = false
        binding.testOpenAIButton.text = "Testing..."
        
        lifecycleScope.launch {
            val isValid = apiValidator.testOpenAI(key)
            runOnUiThread {
                binding.testOpenAIButton.isEnabled = true
                binding.testOpenAIButton.text = "Test OpenAI"
                
                if (isValid) {
                    Toast.makeText(this@SettingsActivity, "✅ OpenAI connection successful!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this@SettingsActivity, "❌ OpenAI connection failed", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    
    private fun testGoogleMapsKey() {
        val key = apiKeyManager.getApiKey(ApiKeyManager.GOOGLE_MAPS_KEY)
        if (key.isNullOrEmpty()) {
            Toast.makeText(this, "No Google Maps key configured", Toast.LENGTH_SHORT).show()
            return
        }
        
        binding.testGoogleMapsButton.isEnabled = false
        binding.testGoogleMapsButton.text = "Testing..."
        
        lifecycleScope.launch {
            val isValid = apiValidator.testGoogleMaps(key)
            runOnUiThread {
                binding.testGoogleMapsButton.isEnabled = true
                binding.testGoogleMapsButton.text = "Test Google Maps"
                
                if (isValid) {
                    Toast.makeText(this@SettingsActivity, "✅ Google Maps connection successful!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this@SettingsActivity, "❌ Google Maps connection failed", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    
    private fun testElevenLabsKey() {
        val key = apiKeyManager.getApiKey(ApiKeyManager.ELEVENLABS_KEY)
        if (key.isNullOrEmpty()) {
            Toast.makeText(this, "No ElevenLabs key configured", Toast.LENGTH_SHORT).show()
            return
        }
        
        binding.testElevenLabsButton.isEnabled = false
        binding.testElevenLabsButton.text = "Testing..."
        
        lifecycleScope.launch {
            val isValid = apiValidator.testElevenLabs(key)
            runOnUiThread {
                binding.testElevenLabsButton.isEnabled = true
                binding.testElevenLabsButton.text = "Test ElevenLabs"
                
                if (isValid) {
                    Toast.makeText(this@SettingsActivity, "✅ ElevenLabs connection successful!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this@SettingsActivity, "❌ ElevenLabs connection failed", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    
    private fun clearAllKeys() {
        apiKeyManager.clearAllKeys()
        loadCurrentKeys()
        Toast.makeText(this, "All API keys cleared", Toast.LENGTH_SHORT).show()
    }
}