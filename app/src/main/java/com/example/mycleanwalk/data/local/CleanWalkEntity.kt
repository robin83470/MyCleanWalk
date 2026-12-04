package com.example.mycleanwalk.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.mycleanwalk.data.model.CleanWalkPost

@Entity(tableName = "clean_walk_posts")
data class CleanWalkEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val description: String,
    val locationName: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val date: String,
    val organizerId: String,
    val organizerName: String,
    val participantIdsJson: String = "[]",
    val imageUri: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = true,
    val isDeleted: Boolean = false
)

fun CleanWalkEntity.toPost(): CleanWalkPost {
    val ids = if (participantIdsJson.isBlank() || participantIdsJson == "[]") {
        emptyList()
    } else {
        participantIdsJson.replace("[", "").replace("]", "").replace("\"", "").split(",").map { it.trim() }
    }
    return CleanWalkPost(
        id = id,
        title = title,
        description = description,
        locationName = locationName,
        latitude = latitude,
        longitude = longitude,
        date = date,
        organizerId = organizerId,
        organizerName = organizerName,
        participantIds = ids,
        imageUri = imageUri,
        createdAt = createdAt,
        isSynced = isSynced
    )
}

fun CleanWalkPost.toEntity(): CleanWalkEntity {
    val json = "[" + participantIds.joinToString(",") { "\"$it\"" } + "]"
    return CleanWalkEntity(
        id = id,
        title = title,
        description = description,
        locationName = locationName,
        latitude = latitude,
        longitude = longitude,
        date = date,
        organizerId = organizerId,
        organizerName = organizerName,
        participantIdsJson = json,
        imageUri = imageUri,
        createdAt = createdAt,
        isSynced = false,
        isDeleted = false
    )
}
