package com.example.system.max.forensics

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.coroutines.resume

/**
 * Google Play Services Fused Location Provider Client wrapper.
 * Provides high-precision real-time GPS coordinate retrieval, altitude, speed,
 * accuracy metrics, and reverse geocoding into real human-readable street addresses.
 */
class MaxPlayServicesLocationProvider(private val context: Context) {

    companion object {
        private const val TAG = "MaxPlayServicesLoc"
    }

    private val fusedLocationClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    data class LiveGpsData(
        val latitude: Double,
        val longitude: Double,
        val altitude: Double,
        val accuracyMeters: Float,
        val speedKmh: Float,
        val bearing: Float,
        val timestamp: Long,
        val formattedTime: String,
        val addressLine: String,
        val city: String,
        val state: String,
        val postalCode: String,
        val country: String,
        val mapsUrl: String,
        val isHardwareGps: Boolean,
        val provider: String
    )

    /**
     * Checks if location permissions (Fine or Coarse) are granted.
     */
    fun hasLocationPermission(): Boolean {
        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fineGranted || coarseGranted
    }

    /**
     * Fetches real-time live GPS coordinates using Google Play Services Fused Location API
     * with Priority.PRIORITY_HIGH_ACCURACY.
     */
    @SuppressLint("MissingPermission")
    suspend fun getLiveLocation(): LiveGpsData? = withContext(Dispatchers.IO) {
        if (!hasLocationPermission()) {
            Log.w(TAG, "Location permission not granted.")
            return@withContext null
        }

        try {
            // First attempt: High Accuracy Current Location with Google Play Services
            val cancellationTokenSource = CancellationTokenSource()
            val location: Location? = suspendCancellableCoroutine { continuation ->
                fusedLocationClient.getCurrentLocation(
                    Priority.PRIORITY_HIGH_ACCURACY,
                    cancellationTokenSource.token
                ).addOnSuccessListener { loc ->
                    if (loc != null) {
                        continuation.resume(loc)
                    } else {
                        // Fallback to lastLocation
                        fusedLocationClient.lastLocation
                            .addOnSuccessListener { lastLoc ->
                                continuation.resume(lastLoc)
                            }
                            .addOnFailureListener {
                                continuation.resume(null)
                            }
                    }
                }.addOnFailureListener { e ->
                    Log.e(TAG, "getCurrentLocation failed, falling back to lastLocation", e)
                    fusedLocationClient.lastLocation
                        .addOnSuccessListener { lastLoc ->
                            continuation.resume(lastLoc)
                        }
                        .addOnFailureListener {
                            continuation.resume(null)
                        }
                }

                continuation.invokeOnCancellation {
                    cancellationTokenSource.cancel()
                }
            }

            if (location != null) {
                return@withContext buildGpsData(location)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to retrieve Google Play Services location", e)
        }

        return@withContext null
    }

    private suspend fun buildGpsData(location: Location): LiveGpsData = withContext(Dispatchers.IO) {
        val lat = location.latitude
        val lon = location.longitude
        val alt = location.altitude
        val accuracy = location.accuracy
        val speedKmh = location.speed * 3.6f
        val bearing = location.bearing
        val timeMs = location.time.takeIf { it > 0 } ?: System.currentTimeMillis()
        val timeFormatted = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(timeMs))
        val mapsUrl = "https://www.google.com/maps/search/?api=1&query=$lat,$lon"

        // Reverse Geocode
        var addressLine = "Street Address Unavailable"
        var city = "Unknown City"
        var state = "Unknown State"
        var postalCode = ""
        var country = "Global"

        try {
            if (Geocoder.isPresent()) {
                val geocoder = Geocoder(context, Locale.getDefault())
                val addresses: List<Address>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    suspendCancellableCoroutine { cont ->
                        geocoder.getFromLocation(lat, lon, 1) { result ->
                            cont.resume(result)
                        }
                    }
                } else {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocation(lat, lon, 1)
                }

                if (!addresses.isNullOrEmpty()) {
                    val addr = addresses[0]
                    addressLine = addr.getAddressLine(0) ?: "${addr.subLocality ?: ""}, ${addr.locality ?: ""}".trim(',', ' ')
                    city = addr.locality ?: addr.subAdminArea ?: city
                    state = addr.adminArea ?: state
                    postalCode = addr.postalCode ?: ""
                    country = addr.countryName ?: country
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Geocoder reverse geocoding exception", e)
            addressLine = "Lat: %.5f, Lon: %.5f (Coordinates Locked)".format(lat, lon)
        }

        LiveGpsData(
            latitude = lat,
            longitude = lon,
            altitude = alt,
            accuracyMeters = accuracy,
            speedKmh = speedKmh,
            bearing = bearing,
            timestamp = timeMs,
            formattedTime = timeFormatted,
            addressLine = addressLine,
            city = city,
            state = state,
            postalCode = postalCode,
            country = country,
            mapsUrl = mapsUrl,
            isHardwareGps = true,
            provider = location.provider ?: "fused_gps"
        )
    }

    /**
     * Calculates distance between two coordinates in kilometers.
     */
    fun calculateDistanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
        val results = FloatArray(1)
        Location.distanceBetween(lat1, lon1, lat2, lon2, results)
        return results[0] / 1000f
    }
}
