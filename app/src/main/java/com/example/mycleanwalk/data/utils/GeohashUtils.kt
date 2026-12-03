package com.example.mycleanwalk.data.utils

import kotlin.math.*

object GeohashUtils {

    private const val BASE32 = "0123456789bcdefghjkmnpqrstuvwxyz"

    fun encode(latitude: Double, longitude: Double, precision: Int = 7): String {
        var isEven = true
        var latMin = -90.0
        var latMax = 90.0
        var lonMin = -180.0
        var lonMax = 180.0
        var bit = 0
        var ch = 0
        val geohash = StringBuilder()

        while (geohash.length < precision) {
            if (isEven) {
                val lonMid = (lonMin + lonMax) / 2
                if (longitude >= lonMid) {
                    ch = ch or (1 shl (4 - bit))
                    lonMin = lonMid
                } else {
                    lonMax = lonMid
                }
            } else {
                val latMid = (latMin + latMax) / 2
                if (latitude >= latMid) {
                    ch = ch or (1 shl (4 - bit))
                    latMin = latMid
                } else {
                    latMax = latMid
                }
            }
            isEven = !isEven
            if (bit < 4) {
                bit++
            } else {
                geohash.append(BASE32[ch])
                bit = 0
                ch = 0
            }
        }
        return geohash.toString()
    }

    /**
     * Calculates the distance between two geographical points using the Haversine formula.
     * @return distance in kilometers.
     */
    fun calculateDistanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0 // Earth's radius in kilometers
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    fun formatDistance(distKm: Double): String {
        return if (distKm < 1.0) {
            val meters = (distKm * 1000).toInt()
            "$meters m"
        } else {
            String.format(java.util.Locale.US, "%.1f km", distKm)
        }
    }
}
