package com.example.mycleanwalk.data.utils

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource

object LocationUtils {

    // Default CDMX center coordinates (Zócalo / Chapultepec)
    const val DEFAULT_LAT = 19.4326
    const val DEFAULT_LNG = -99.1332

    private var cachedLat: Double? = null
    private var cachedLng: Double? = null

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    fun getCurrentDeviceLocation(context: Context, callback: ((Double, Double) -> Unit)? = null): Pair<Double, Double> {
        // 1. If we have a cached location from current session, return it
        cachedLat?.let { lat ->
            cachedLng?.let { lng ->
                callback?.invoke(lat, lng)
                return Pair(lat, lng)
            }
        }

        if (!hasLocationPermission(context)) {
            callback?.invoke(DEFAULT_LAT, DEFAULT_LNG)
            return Pair(DEFAULT_LAT, DEFAULT_LNG)
        }

        // 2. Query LocationManager across all available providers
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        var bestLocation: Location? = null

        if (locationManager != null) {
            val providers = locationManager.getProviders(true)
            for (provider in providers) {
                try {
                    val loc = locationManager.getLastKnownLocation(provider) ?: continue
                    if (bestLocation == null || loc.time > bestLocation.time) {
                        bestLocation = loc
                    }
                } catch (_: Exception) {}
            }
        }

        if (bestLocation != null) {
            cachedLat = bestLocation.latitude
            cachedLng = bestLocation.longitude
            callback?.invoke(bestLocation.latitude, bestLocation.longitude)
            return Pair(bestLocation.latitude, bestLocation.longitude)
        }

        // 3. Query Google FusedLocationProviderClient asynchronously for high-accuracy live GPS location
        try {
            val fusedClient = LocationServices.getFusedLocationProviderClient(context)
            val cts = CancellationTokenSource()
            fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
                .addOnSuccessListener { loc: Location? ->
                    if (loc != null) {
                        cachedLat = loc.latitude
                        cachedLng = loc.longitude
                        callback?.invoke(loc.latitude, loc.longitude)
                    } else {
                        fusedClient.lastLocation.addOnSuccessListener { lastLoc ->
                            if (lastLoc != null) {
                                cachedLat = lastLoc.latitude
                                cachedLng = lastLoc.longitude
                                callback?.invoke(lastLoc.latitude, lastLoc.longitude)
                            } else {
                                callback?.invoke(DEFAULT_LAT, DEFAULT_LNG)
                            }
                        }
                    }
                }
                .addOnFailureListener {
                    callback?.invoke(DEFAULT_LAT, DEFAULT_LNG)
                }
        } catch (_: Exception) {
            callback?.invoke(DEFAULT_LAT, DEFAULT_LNG)
        }

        return Pair(DEFAULT_LAT, DEFAULT_LNG)
    }

    fun formatCoordinates(lat: Double, lng: Double): String {
        return String.format(java.util.Locale.US, "Lat: %.4f, Lng: %.4f", lat, lng)
    }
}
