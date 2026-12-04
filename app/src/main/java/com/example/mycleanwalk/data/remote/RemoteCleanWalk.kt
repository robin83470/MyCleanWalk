package com.example.mycleanwalk.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RemoteCleanWalk(
    val id: String,
    val title: String,
    val description: String,
    @SerialName("location_name") val locationName: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    @SerialName("event_date") val date: String,
    @SerialName("organizer_id") val organizerId: String,
    @SerialName("organizer_name") val organizerName: String,
    @SerialName("image_path") val imagePath: String? = null,
    @SerialName("created_at") val createdAt: Long
)

@Serializable
data class RemoteParticipant(
    @SerialName("post_id") val postId: String,
    @SerialName("user_id") val userId: String
)
