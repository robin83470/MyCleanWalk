package com.example.mycleanwalk.data.model

data class CleanWalkPost(
    val id: String,
    val title: String,
    val description: String,
    val locationName: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val date: String,
    val organizerId: String,
    val organizerName: String,
    val participantIds: List<String> = emptyList(),
    val imageUri: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = true
)
