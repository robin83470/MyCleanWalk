package com.example.mycleanwalk.data.model

data class User(
    val id: String,
    val name: String,
    val email: String,
    val bio: String = "",
    val username: String = "",
    val photoUrl: String = "",
    val city: String = "CDMX",
    val role: String = "volunteer",
    val isOrganization: Boolean = false,
    val kgCollected: Double = 0.0,
    val kmWalked: Double = 0.0,
    val eventsAttended: Int = 0,
    val badges: List<String> = emptyList()
)
