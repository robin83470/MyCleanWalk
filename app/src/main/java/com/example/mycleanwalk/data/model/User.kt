package com.example.mycleanwalk.data.model

data class User(
    val id: String,
    val name: String,
    val email: String,
    val bio: String = ""
)
