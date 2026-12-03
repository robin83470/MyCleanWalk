package com.example.mycleanwalk.data.model

data class WasteReport(
    val id: String,
    val authorId: String,
    val authorName: String,
    val title: String,
    val description: String,
    val locationName: String,
    val latitude: Double = 19.4326,
    val longitude: Double = -99.1332,
    val geohash: String = "",
    val wasteType: String = "PLASTIC",
    val severity: String = "MODERATE",
    val status: String = "PENDING",
    val photoUrl: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
