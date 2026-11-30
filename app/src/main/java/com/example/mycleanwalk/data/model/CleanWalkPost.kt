package com.example.mycleanwalk.data.model

data class CleanWalkPost(
    val id: String,
    val title: String,
    val description: String,
    val locationName: String,
    val date: String,
    val organizerId: String,
    val organizerName: String,
    val participantIds: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis()
)
