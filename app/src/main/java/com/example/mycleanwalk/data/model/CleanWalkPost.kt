package com.example.mycleanwalk.data.model

data class PostResults(
    val totalKgCollected: Double = 0.0,
    val totalKmCovered: Double = 0.0,
    val actualAttendeesCount: Int = 0,
    val photoUrls: List<String> = emptyList()
)

data class CleanWalkPost(
    val id: String,
    val title: String,
    val description: String,
    val locationName: String,
    val date: String,
    val organizerId: String,
    val organizerName: String,
    val participantIds: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val latitude: Double = 19.4326,
    val longitude: Double = -99.1332,
    val geohash: String = "",
    val startAt: String = "",
    val endAt: String = "",
    val materialsProvided: List<String> = emptyList(),
    val materialsRequired: List<String> = emptyList(),
    val maxAttendees: Int = 20,
    val status: String = "UPCOMING",
    val linkedReportId: String? = null,
    val results: PostResults? = null
)
