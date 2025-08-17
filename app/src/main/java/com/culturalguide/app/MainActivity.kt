package com.culturalguide.app

import android.Manifest
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.SeekBar
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.culturalguide.app.databinding.ActivityMainBinding
import com.google.android.gms.location.*
import com.google.android.gms.location.Priority
import java.util.Locale

class MainActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityMainBinding
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback
    private lateinit var llmService: LLMService
    private lateinit var voiceNarrationService: VoiceNarrationService
    private lateinit var geocoder: Geocoder
    
    private var currentLocation: Location? = null
    private var currentAddress: String = "Unknown location"
    private var isPlaying = false
    private var frequencyMinutes = 3
    private val handler = Handler(Looper.getMainLooper())
    private var narrateRunnable: Runnable? = null
    
    companion object {
        private const val LOCATION_PERMISSION_REQUEST_CODE = 1000
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        initializeServices()
        setupUI()
        checkLocationPermissions()
    }
    
    private fun initializeServices() {
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        llmService = LLMService(this)
        voiceNarrationService = VoiceNarrationService(this)
        geocoder = Geocoder(this, Locale.getDefault())
        
        // Setup location callback
        locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                locationResult.lastLocation?.let { location ->
                    currentLocation = location
                    updateLocationDisplay(location)
                    getAddressFromLocation(location)
                    
                    // Log the location update for debugging
                    android.util.Log.d("LocationUpdate", "New location: ${location.latitude}, ${location.longitude} at ${System.currentTimeMillis()}")
                    
                    // If playing, check if we should generate a new story
                    if (isPlaying) {
                        // Location updated, story will be generated based on frequency setting
                    }
                }
            }
        }
    }
    
    private fun setupUI() {
        // Play/Stop button
        binding.playStopButton.setOnClickListener {
            togglePlayStop()
        }
        
        // Location details button
        binding.locationDetailsButton.setOnClickListener {
            showLocationDetailsDialog()
        }
        
        // Frequency selector (1-10 minutes range)
        binding.frequencySeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                frequencyMinutes = progress + 1
                binding.frequencyLabel.text = "Every $frequencyMinutes minute${if (frequencyMinutes == 1) "" else "s"}"
                
                // Restart timer with new frequency if playing
                if (isPlaying) {
                    stopNarration()
                    startNarration()
                }
            }
            
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
        
        // Set initial frequency label
        binding.frequencyLabel.text = "Every $frequencyMinutes minutes"
    }
    
    private fun togglePlayStop() {
        if (isPlaying) {
            stopNarration()
        } else {
            startNarration()
        }
    }
    
    private fun startNarration() {
        if (currentLocation == null) {
            // Try to get location first
            getCurrentLocation()
            return
        }
        
        isPlaying = true
        binding.playStopButton.setImageResource(com.culturalguide.app.R.drawable.ic_pause)
        binding.statusText.text = "Playing stories..."
        
        // Start immediate narration
        generateAndNarrate()
        
        // Schedule recurring narration
        scheduleNextNarration()
    }
    
    private fun stopNarration() {
        isPlaying = false
        binding.playStopButton.setImageResource(com.culturalguide.app.R.drawable.ic_play)
        binding.statusText.text = "Tap to start narration"
        voiceNarrationService.stopPlayback()
        
        // Cancel scheduled narration
        narrateRunnable?.let { handler.removeCallbacks(it) }
    }
    
    private fun scheduleNextNarration() {
        if (!isPlaying) return
        
        narrateRunnable = Runnable {
            if (isPlaying) {
                generateAndNarrate()
                scheduleNextNarration()
            }
        }
        
        handler.postDelayed(narrateRunnable!!, (frequencyMinutes * 60 * 1000).toLong())
    }
    
    private fun generateAndNarrate() {
        currentLocation?.let { location ->
            val address = getDetailedAddressInfo(location)
            
            llmService.generateStory(address) { guide ->
                runOnUiThread {
                    if (isPlaying) {
                        // Update status with title
                        binding.statusText.text = "Telling: ${guide.title}"
                        
                        // Narrate the full story
                        voiceNarrationService.narrate(guide.story) { success ->
                            runOnUiThread {
                                if (success) {
                                    binding.statusText.text = "Playing stories..."
                                } else {
                                    binding.statusText.text = "Story narration failed"
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    
    
    private fun getCurrentLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) 
            == PackageManager.PERMISSION_GRANTED) {
            
            val locationRequest = LocationRequest.Builder(
                Priority.PRIORITY_HIGH_ACCURACY,
                60000 // 60 seconds (1 minute)
            ).apply {
                setMinUpdateIntervalMillis(60000) // 60 seconds minimum
                setMaxUpdateDelayMillis(60000) // Force updates every minute
            }.build()
            
            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                locationCallback,
                mainLooper
            )
        }
    }
    
    private fun updateLocationDisplay(location: Location) {
        val simpleLocation = "📍 ${String.format("%.4f", location.latitude)}, ${String.format("%.4f", location.longitude)}"
        binding.locationDisplay.text = if (currentAddress != "Unknown location") {
            "📍 $currentAddress"
        } else {
            simpleLocation
        }
    }
    
    private fun getAddressFromLocation(location: Location) {
        // Move geocoding to background thread to avoid blocking UI
        Thread {
            try {
                android.util.Log.d("Geocoding", "Starting geocoding for ${location.latitude}, ${location.longitude}")
                val addresses = geocoder.getFromLocation(location.latitude, location.longitude, 1)
                android.util.Log.d("Geocoding", "Geocoding result: ${addresses?.size} addresses found")
                
                if (!addresses.isNullOrEmpty()) {
                    val address = addresses[0]
                    android.util.Log.d("Geocoding", "Address details: thoroughfare=${address.thoroughfare}, locality=${address.locality}, country=${address.countryName}")
                    val addressString = buildString {
                        address.thoroughfare?.let { append(it) }
                        address.locality?.let { 
                            if (isNotEmpty()) append(", ")
                            append(it)
                        }
                        address.countryName?.let {
                            if (isNotEmpty()) append(", ")
                            append(it)
                        }
                    }
                    
                    // Update UI on main thread
                    runOnUiThread {
                        currentAddress = addressString.ifEmpty { "Location found" }
                        android.util.Log.d("Geocoding", "Address set to: $currentAddress")
                        updateLocationDisplay(location)
                    }
                } else {
                    android.util.Log.w("Geocoding", "No addresses returned from geocoder")
                    runOnUiThread {
                        currentAddress = "Location found"
                        updateLocationDisplay(location)
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("Geocoding", "Error during geocoding", e)
                runOnUiThread {
                    currentAddress = "Location found"
                    updateLocationDisplay(location)
                }
            }
        }.start()
    }
    
    private fun getDetailedAddressInfo(location: Location): String {
        return try {
            val addresses = geocoder.getFromLocation(location.latitude, location.longitude, 1)
            if (!addresses.isNullOrEmpty()) {
                val address = addresses[0]
                buildString {
                    address.thoroughfare?.let { append("$it ") }
                    address.subThoroughfare?.let { append("$it, ") }
                    address.subLocality?.let { append("$it, ") }
                    address.locality?.let { append("$it, ") }
                    address.adminArea?.let { append("$it, ") }
                    address.countryName?.let { append(it) }
                }.ifEmpty { "Location at ${location.latitude}, ${location.longitude}" }
            } else {
                "Location at ${location.latitude}, ${location.longitude}"
            }
        } catch (e: Exception) {
            "Location at ${location.latitude}, ${location.longitude}"
        }
    }
    
    
    private fun showLocationDetailsDialog() {
        currentLocation?.let { location ->
            val message = buildString {
                appendLine("📍 Current Position:")
                appendLine()
                appendLine("Latitude: ${String.format("%.6f", location.latitude)}")
                appendLine("Longitude: ${String.format("%.6f", location.longitude)}")
                appendLine()
                appendLine("Address:")
                appendLine(currentAddress)
                appendLine()
                appendLine("Accuracy: ${location.accuracy.toInt()} meters")
                location.altitude.takeIf { it != 0.0 }?.let {
                    appendLine("Altitude: ${it.toInt()} meters")
                }
            }
            
            AlertDialog.Builder(this)
                .setTitle("Location Details")
                .setMessage(message)
                .setPositiveButton("OK") { dialog, _ ->
                    dialog.dismiss()
                }
                .show()
        } ?: run {
            AlertDialog.Builder(this)
                .setTitle("Location Not Available")
                .setMessage("Please wait for GPS to find your location")
                .setPositiveButton("OK") { dialog, _ ->
                    dialog.dismiss()
                }
                .show()
        }
    }
    
    private fun checkLocationPermissions() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) 
            != PackageManager.PERMISSION_GRANTED) {
            
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                LOCATION_PERMISSION_REQUEST_CODE
            )
        } else {
            getCurrentLocation()
        }
    }
    
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                getCurrentLocation()
            }
        }
    }
    
    override fun onDestroy() {
        super.onDestroy()
        stopNarration()
        fusedLocationClient.removeLocationUpdates(locationCallback)
        voiceNarrationService.cleanup()
    }
}