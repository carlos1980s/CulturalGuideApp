package com.culturalguide.app

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.util.Log
import com.google.android.gms.maps.model.LatLng
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.model.Place
import com.google.android.libraries.places.api.model.PlaceLikelihood
import com.google.android.libraries.places.api.net.FindCurrentPlaceRequest
import com.google.android.libraries.places.api.net.PlacesClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Locale

class LocationContextService(private val context: Context) {
    
    private val geocoder = Geocoder(context, Locale.getDefault())
    private lateinit var placesClient: PlacesClient
    private val httpClient = OkHttpClient()
    
    companion object {
        private const val TAG = "LocationContextService"
        private const val GOOGLE_MAPS_API_KEY = "AIzaSyCO08ccYjfkLoOs-yWms_548Q7oEp7ZuXU"
        private const val SEARCH_RADIUS = 200 // meters
    }
    
    init {
        // Initialize Places API
        if (!Places.isInitialized()) {
            Places.initialize(context, GOOGLE_MAPS_API_KEY)
        }
        placesClient = Places.createClient(context)
    }
    
    data class LocationContext(
        val coordinates: LatLng,
        val address: String?,
        val neighborhood: String?,
        val city: String?,
        val country: String?,
        val nearbyPlaces: List<PlaceInfo>,
        val landmarks: List<String>,
        val currentEvents: List<String>?
    )
    
    data class PlaceInfo(
        val name: String,
        val type: String,
        val distance: Float,
        val description: String?
    )
    
    suspend fun getEnrichedLocationContext(location: Location): LocationContext {
        return withContext(Dispatchers.IO) {
            val latLng = LatLng(location.latitude, location.longitude)
            
            // Get address from coordinates
            val addressInfo = getAddressFromLocation(location)
            
            // Get nearby places
            val nearbyPlaces = getNearbyPlaces(location)
            
            // Get landmarks
            val landmarks = getHistoricalLandmarks(location)
            
            // Get current events (optional - requires news API)
            val events = getCurrentEvents(addressInfo?.city)
            
            LocationContext(
                coordinates = latLng,
                address = addressInfo?.fullAddress,
                neighborhood = addressInfo?.neighborhood,
                city = addressInfo?.city,
                country = addressInfo?.country,
                nearbyPlaces = nearbyPlaces,
                landmarks = landmarks,
                currentEvents = events
            )
        }
    }
    
    private data class AddressInfo(
        val fullAddress: String?,
        val street: String?,
        val neighborhood: String?,
        val city: String?,
        val state: String?,
        val country: String?,
        val postalCode: String?
    )
    
    private fun getAddressFromLocation(location: Location): AddressInfo? {
        return try {
            val addresses = geocoder.getFromLocation(location.latitude, location.longitude, 1)
            if (!addresses.isNullOrEmpty()) {
                val address = addresses[0]
                AddressInfo(
                    fullAddress = address.getAddressLine(0),
                    street = address.thoroughfare,
                    neighborhood = address.subLocality ?: address.locality,
                    city = address.locality ?: address.subAdminArea,
                    state = address.adminArea,
                    country = address.countryName,
                    postalCode = address.postalCode
                )
            } else null
        } catch (e: Exception) {
            Log.e(TAG, "Geocoding failed", e)
            null
        }
    }
    
    private suspend fun getNearbyPlaces(location: Location): List<PlaceInfo> {
        return withContext(Dispatchers.IO) {
            try {
                // Use Google Places Nearby Search API
                val url = buildNearbySearchUrl(location)
                val request = Request.Builder()
                    .url(url)
                    .build()
                
                val response = httpClient.newCall(request).execute()
                val jsonResponse = response.body?.string()
                
                if (jsonResponse != null) {
                    parseNearbyPlaces(jsonResponse, location)
                } else {
                    emptyList()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to get nearby places", e)
                emptyList()
            }
        }
    }
    
    private fun buildNearbySearchUrl(location: Location): String {
        return "https://maps.googleapis.com/maps/api/place/nearbysearch/json?" +
                "location=${location.latitude},${location.longitude}" +
                "&radius=$SEARCH_RADIUS" +
                "&type=point_of_interest" +
                "&key=$GOOGLE_MAPS_API_KEY"
    }
    
    private fun parseNearbyPlaces(jsonString: String, userLocation: Location): List<PlaceInfo> {
        val places = mutableListOf<PlaceInfo>()
        try {
            val json = JSONObject(jsonString)
            val results = json.getJSONArray("results")
            
            for (i in 0 until minOf(results.length(), 5)) {
                val place = results.getJSONObject(i)
                val name = place.getString("name")
                val types = place.getJSONArray("types")
                val type = if (types.length() > 0) types.getString(0) else "place"
                
                val placeLocation = place.getJSONObject("geometry").getJSONObject("location")
                val placeLat = placeLocation.getDouble("lat")
                val placeLng = placeLocation.getDouble("lng")
                
                val placeLocationObj = Location("").apply {
                    latitude = placeLat
                    longitude = placeLng
                }
                
                val distance = userLocation.distanceTo(placeLocationObj)
                
                places.add(PlaceInfo(
                    name = name,
                    type = type.replace("_", " "),
                    distance = distance,
                    description = null
                ))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing places", e)
        }
        
        return places.sortedBy { it.distance }
    }
    
    private suspend fun getHistoricalLandmarks(location: Location): List<String> {
        // This would query a historical database or Wikipedia API
        // For now, return based on nearby places with historical significance
        return withContext(Dispatchers.IO) {
            try {
                val url = buildNearbySearchUrl(location).replace("point_of_interest", "tourist_attraction")
                val request = Request.Builder()
                    .url(url)
                    .build()
                
                val response = httpClient.newCall(request).execute()
                val jsonResponse = response.body?.string()
                
                if (jsonResponse != null) {
                    parseLandmarks(jsonResponse)
                } else {
                    emptyList()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to get landmarks", e)
                emptyList()
            }
        }
    }
    
    private fun parseLandmarks(jsonString: String): List<String> {
        val landmarks = mutableListOf<String>()
        try {
            val json = JSONObject(jsonString)
            val results = json.getJSONArray("results")
            
            for (i in 0 until minOf(results.length(), 3)) {
                val place = results.getJSONObject(i)
                landmarks.add(place.getString("name"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing landmarks", e)
        }
        return landmarks
    }
    
    private suspend fun getCurrentEvents(city: String?): List<String>? {
        // This would query a news/events API
        // For demonstration, return null (to be implemented)
        return null
    }
    
    fun createEnrichedPrompt(context: LocationContext, basePrompt: String): String {
        val locationDetails = buildString {
            append("Current location details:\n")
            append("- Address: ${context.address ?: "Unknown"}\n")
            append("- Neighborhood: ${context.neighborhood ?: "Unknown"}\n")
            append("- City: ${context.city ?: "Unknown"}\n")
            
            if (context.nearbyPlaces.isNotEmpty()) {
                append("\nNearby places:\n")
                context.nearbyPlaces.take(3).forEach { place ->
                    append("- ${place.name} (${place.type}, ${place.distance.toInt()}m away)\n")
                }
            }
            
            if (context.landmarks.isNotEmpty()) {
                append("\nNearby landmarks:\n")
                context.landmarks.forEach { landmark ->
                    append("- $landmark\n")
                }
            }
            
            if (!context.currentEvents.isNullOrEmpty()) {
                append("\nCurrent local events:\n")
                context.currentEvents.forEach { event ->
                    append("- $event\n")
                }
            }
        }
        
        return """
        $locationDetails
        
        Using this rich location context, $basePrompt
        
        You have access to current information about this location. Feel free to mention specific 
        street names, nearby establishments, and current happenings. Make your narrative specific 
        to THIS exact spot, not generic city information.
        """.trimIndent()
    }
}