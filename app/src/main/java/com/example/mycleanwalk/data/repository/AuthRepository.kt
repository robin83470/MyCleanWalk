package com.example.mycleanwalk.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.example.mycleanwalk.data.model.Resource
import com.example.mycleanwalk.data.model.User
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import java.util.UUID

class AuthRepository private constructor(private val appContext: Context? = null) {

    private val prefs: SharedPreferences? = appContext?.getSharedPreferences("ecostep_auth_prefs", Context.MODE_PRIVATE)
    private var currentUser: User? = null

    // Persistent storage for multiple registered users (email -> Pair(User, Password))
    private val localUsers = mutableMapOf<String, Pair<User, String>>()

    init {
        // Default Robin user
        val defaultUser = User(
            id = "user_robin",
            name = "Robin (Exchange CDMX)",
            email = "robin@cdmx.cleanwalk.org",
            username = "robin_eco",
            bio = "Estudiante de intercambio en CDMX apasionado por la ecología y las brigadas comunitarias.",
            city = "Ciudad de México",
            role = "volunteer",
            isOrganization = false,
            kgCollected = 42.5,
            kmWalked = 18.0,
            eventsAttended = 5,
            badges = listOf("Guardián Verde", "Primer Paso", "Limpiador Pro", "Héroe CDMX")
        )
        localUsers[defaultUser.email.lowercase()] = Pair(defaultUser, "password123")

        // Load pre-registered users from SharedPreferences
        loadAllUsersFromPrefs()

        // Load persisted current user ID from SharedPreferences if available
        prefs?.getString("current_user_email", null)?.let { savedEmail ->
            loadUserFromPrefs(savedEmail)?.let { user ->
                currentUser = user
            }
        }
    }

    private fun isFirebaseAvailable(): Boolean {
        return try {
            appContext != null && FirebaseApp.getApps(appContext).isNotEmpty()
        } catch (_: Exception) {
            false
        }
    }

    fun getCurrentUser(): User? {
        if (currentUser == null && isFirebaseAvailable()) {
            val firebaseUser = try { FirebaseAuth.getInstance().currentUser } catch (_: Exception) { null }
            if (firebaseUser != null) {
                currentUser = User(
                    id = firebaseUser.uid,
                    name = firebaseUser.displayName ?: firebaseUser.email?.substringBefore("@") ?: "Voluntario",
                    email = firebaseUser.email ?: "",
                    username = firebaseUser.email?.substringBefore("@") ?: "voluntario",
                    city = "Ciudad de México",
                    badges = listOf("Primer Paso")
                )
            }
        }
        return currentUser
    }

    fun login(email: String, password: String): Resource<User> {
        val trimmedEmail = email.trim()
        val trimmedPass = password.trim()

        if (trimmedEmail.isBlank() || trimmedPass.isBlank()) {
            return Resource.Error("Por favor completa todos los campos.")
        }

        val normalizedEmail = trimmedEmail.lowercase()

        // 1. Try Firebase Authentication if initialized
        if (isFirebaseAvailable()) {
            try {
                val auth = FirebaseAuth.getInstance()
                auth.signInWithEmailAndPassword(trimmedEmail, trimmedPass)
                    .addOnSuccessListener { result ->
                        val fbUser = result.user
                        if (fbUser != null) {
                            val user = User(
                                id = fbUser.uid,
                                name = fbUser.displayName ?: trimmedEmail.substringBefore("@"),
                                email = trimmedEmail,
                                username = trimmedEmail.substringBefore("@"),
                                city = "Ciudad de México",
                                badges = listOf("Primer Paso")
                            )
                            setCurrentUserSession(user)
                        }
                    }
            } catch (_: Exception) {}
        }

        // 2. Check local accounts database
        val pair = localUsers[normalizedEmail]
        return if (pair != null && pair.second == trimmedPass) {
            val loggedInUser = pair.first
            setCurrentUserSession(loggedInUser)
            Resource.Success(loggedInUser)
        } else if (pair != null) {
            Resource.Error("Contraseña incorrecta.")
        } else {
            // Auto-register new user for smooth multi-account demo experience
            val newUser = User(
                id = UUID.randomUUID().toString(),
                name = trimmedEmail.substringBefore("@").replace(".", " ").replaceFirstChar { if (it.isLowerCase()) it.titlecase(java.util.Locale.US) else it.toString() },
                email = trimmedEmail,
                username = trimmedEmail.substringBefore("@"),
                city = "Ciudad de México",
                badges = listOf("Primer Paso")
            )
            localUsers[normalizedEmail] = Pair(newUser, trimmedPass)
            saveUserToPrefs(newUser, trimmedPass)
            setCurrentUserSession(newUser)
            Resource.Success(newUser)
        }
    }

    fun register(name: String, email: String, password: String): Resource<User> {
        val trimmedName = name.trim()
        val trimmedEmail = email.trim()
        val trimmedPass = password.trim()

        if (trimmedName.isBlank() || trimmedEmail.isBlank() || trimmedPass.isBlank()) {
            return Resource.Error("Por favor completa todos los campos.")
        }

        val normalizedEmail = trimmedEmail.lowercase()
        if (localUsers.containsKey(normalizedEmail)) {
            return Resource.Error("Ya existe una cuenta con este correo electrónico. Por favor inicia sesión.")
        }

        val newId = UUID.randomUUID().toString()
        val newUser = User(
            id = newId,
            name = trimmedName,
            email = trimmedEmail,
            username = trimmedEmail.substringBefore("@"),
            bio = "Eco-voluntario en EcoStep",
            city = "Ciudad de México",
            kgCollected = 0.0,
            kmWalked = 0.0,
            eventsAttended = 0,
            badges = listOf("Primer Paso")
        )

        // Firebase Auth & Realtime Database registration if available
        if (isFirebaseAvailable()) {
            try {
                val auth = FirebaseAuth.getInstance()
                auth.createUserWithEmailAndPassword(trimmedEmail, trimmedPass)
                    .addOnSuccessListener { authResult ->
                        val uid = authResult.user?.uid ?: newId
                        val fbUser = newUser.copy(id = uid)
                        try {
                            FirebaseDatabase.getInstance().getReference("users").child(uid).setValue(fbUser)
                        } catch (_: Exception) {}
                    }
            } catch (_: Exception) {}
        }

        localUsers[normalizedEmail] = Pair(newUser, trimmedPass)
        saveUserToPrefs(newUser, trimmedPass)
        setCurrentUserSession(newUser)

        return Resource.Success(newUser)
    }

    fun logout() {
        if (isFirebaseAvailable()) {
            try {
                FirebaseAuth.getInstance().signOut()
            } catch (_: Exception) {}
        }
        currentUser = null
        prefs?.edit()?.remove("current_user_email")?.apply()
    }

    private fun setCurrentUserSession(user: User) {
        currentUser = user
        prefs?.edit()?.putString("current_user_email", user.email.lowercase())?.apply()
    }

    private fun saveUserToPrefs(user: User, pass: String) {
        prefs?.edit()?.apply {
            putString("user_name_${user.email.lowercase()}", user.name)
            putString("user_pass_${user.email.lowercase()}", pass)
            putString("user_id_${user.email.lowercase()}", user.id)
            apply()
        }
    }

    private fun loadUserFromPrefs(email: String): User? {
        val name = prefs?.getString("user_name_$email", null)
        val pass = prefs?.getString("user_pass_$email", "password123") ?: "password123"
        val id = prefs?.getString("user_id_$email", UUID.randomUUID().toString()) ?: UUID.randomUUID().toString()

        val user = if (name != null) {
            User(
                id = id,
                name = name,
                email = email,
                username = email.substringBefore("@"),
                city = "Ciudad de México",
                badges = listOf("Primer Paso")
            )
        } else if (localUsers.containsKey(email)) {
            localUsers[email]?.first
        } else null

        if (user != null && !localUsers.containsKey(email)) {
            localUsers[email] = Pair(user, pass)
        }
        return user
    }

    private fun loadAllUsersFromPrefs() {
        prefs?.all?.forEach { (key, value) ->
            if (key.startsWith("user_name_") && value is String) {
                val email = key.removePrefix("user_name_")
                val pass = prefs.getString("user_pass_$email", "password123") ?: "password123"
                val id = prefs.getString("user_id_$email", UUID.randomUUID().toString()) ?: UUID.randomUUID().toString()
                val user = User(
                    id = id,
                    name = value,
                    email = email,
                    username = email.substringBefore("@"),
                    city = "Ciudad de México",
                    badges = listOf("Primer Paso")
                )
                localUsers[email] = Pair(user, pass)
            }
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: AuthRepository? = null

        fun init(context: Context) {
            if (INSTANCE == null) {
                synchronized(this) {
                    if (INSTANCE == null) {
                        INSTANCE = AuthRepository(context.applicationContext)
                    }
                }
            }
        }

        fun getInstance(context: Context? = null): AuthRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: AuthRepository(context?.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
