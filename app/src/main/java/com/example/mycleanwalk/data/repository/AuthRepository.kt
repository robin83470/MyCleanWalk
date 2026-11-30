package com.example.mycleanwalk.data.repository

import com.example.mycleanwalk.data.model.Resource
import com.example.mycleanwalk.data.model.User
import java.util.UUID

class AuthRepository private constructor() {

    private val users = mutableMapOf<String, Pair<User, String>>() // email -> (User, Password)
    private var currentUser: User? = null

    init {
        // Mock user for testing
        val defaultUser = User(
            id = UUID.randomUUID().toString(),
            name = "Robin (Exchange CDMX)",
            email = "robin@cdmx.cleanwalk.org",
            bio = "Estudiante de intercambio en CDMX apasionado por la ecología."
        )
        users[defaultUser.email] = Pair(defaultUser, "password123")
    }

    fun getCurrentUser(): User? = currentUser

    fun login(email: String, password: String): Resource<User> {
        if (email.isBlank() || password.isBlank()) {
            return Resource.Error("Por favor completa todos los campos.")
        }
        val pair = users[email]
        return if (pair != null && pair.second == password) {
            currentUser = pair.first
            Resource.Success(pair.first)
        } else if (pair != null) {
            Resource.Error("Contraseña incorrecta.")
        } else {
            Resource.Error("Cuenta no encontrada. Por favor regístrate.")
        }
    }

    fun register(name: String, email: String, password: String): Resource<User> {
        if (name.isBlank() || email.isBlank() || password.isBlank()) {
            return Resource.Error("Por favor completa todos los campos.")
        }
        if (users.containsKey(email)) {
            return Resource.Error("Ya existe una cuenta con este correo electrónico.")
        }
        val newUser = User(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            email = email.trim(),
            bio = ""
        )
        users[email] = Pair(newUser, password)
        currentUser = newUser
        return Resource.Success(newUser)
    }

    fun logout() {
        currentUser = null
    }

    companion object {
        @Volatile
        private var INSTANCE: AuthRepository? = null

        fun getInstance(): AuthRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: AuthRepository().also { INSTANCE = it }
            }
        }
    }
}
