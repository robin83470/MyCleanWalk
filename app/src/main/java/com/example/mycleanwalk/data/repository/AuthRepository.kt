package com.example.mycleanwalk.data.repository

import android.content.Context
import android.util.Log
import com.example.mycleanwalk.data.local.SessionManager
import com.example.mycleanwalk.data.model.Resource
import com.example.mycleanwalk.data.model.User
import com.example.mycleanwalk.data.remote.CleanWalkSyncScheduler
import com.example.mycleanwalk.data.remote.SupabaseClientProvider
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.user.UserInfo
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.util.UUID

class AuthRepository private constructor(
    private val sessionManager: SessionManager? = null,
    private val supabase: SupabaseClient? = null,
    private val appContext: Context? = null
) {

    private val users = mutableMapOf<String, Pair<User, String>>()
    private var currentUser: User? = sessionManager?.getUser()

    init {
        val defaultUser = User(
            id = UUID.randomUUID().toString(),
            name = "Robin Eco",
            email = "robin@cleanwalk.org",
            bio = "Voluntario activo en brigadas de limpieza en CDMX."
        )
        users[defaultUser.email] = Pair(defaultUser, "password123")
    }

    fun getCurrentUser(): User? =
        supabase?.auth?.currentUserOrNull()?.toAppUser()
            ?: sessionManager?.getUser()
            ?: currentUser

    suspend fun login(email: String, password: String): Resource<User> {
        if (email.isBlank() || password.isBlank()) {
            return Resource.Error("Por favor completa todos los campos.")
        }

        if (supabase != null) {
            return try {
                supabase.auth.signInWith(Email) {
                    this.email = email.trim()
                    this.password = password
                }
                val user = supabase.auth.currentUserOrNull()?.toAppUser()
                    ?: return Resource.Error("No se pudo recuperar el usuario autenticado.")
                saveSession(user)
                Resource.Success(user)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                Log.e(TAG, "Supabase sign-in failed", exception)
                Resource.Error(exception.message ?: "No se pudo iniciar sesión. Inténtalo de nuevo.")
            }
        }

        val pair = users[email.trim()]
        return if (pair != null && pair.second == password) {
            saveSession(pair.first)
            Resource.Success(pair.first)
        } else if (pair != null) {
            Resource.Error("Contraseña incorrecta.")
        } else {
            Resource.Error("Cuenta no encontrada. Por favor regístrate.")
        }
    }

    suspend fun register(name: String, email: String, password: String): Resource<User> {
        if (name.isBlank() || email.isBlank() || password.isBlank()) {
            return Resource.Error("Por favor completa todos los campos.")
        }

        if (supabase != null) {
            return try {
                val createdUser = supabase.auth.signUpWith(Email) {
                    this.email = email.trim()
                    this.password = password
                    data = buildJsonObject {
                        put("name", name.trim())
                        put("bio", "")
                    }
                }
                if (supabase.auth.currentSessionOrNull() == null) {
                    return Resource.Error(
                        "Cuenta creada. Confirma tu correo antes de iniciar sesión."
                    )
                }
                val user = (supabase.auth.currentUserOrNull() ?: createdUser)
                    ?.toAppUser()
                    ?: return Resource.Error("La cuenta fue creada, pero no se pudo cargar el perfil.")
                saveSession(user)
                Resource.Success(user)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                Log.e(TAG, "Supabase sign-up failed", exception)
                Resource.Error(exception.message ?: "No se pudo crear la cuenta. Inténtalo de nuevo.")
            }
        }

        val normalizedEmail = email.trim()
        if (users.containsKey(normalizedEmail)) {
            return Resource.Error("Ya existe una cuenta con este correo electrónico.")
        }
        val newUser = User(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            email = normalizedEmail,
            bio = ""
        )
        users[normalizedEmail] = Pair(newUser, password)
        saveSession(newUser)
        return Resource.Success(newUser)
    }

    suspend fun updateProfile(name: String, bio: String): Resource<User> {
        val user = getCurrentUser() ?: return Resource.Error("Usuario no autenticado.")
        if (name.isBlank()) {
            return Resource.Error("El nombre no puede estar vacío.")
        }

        if (supabase != null) {
            return try {
                val updatedUser = supabase.auth.updateUser {
                    data {
                        put("name", name.trim())
                        put("bio", bio.trim())
                    }
                }.toAppUser()
                saveSession(updatedUser)
                Resource.Success(updatedUser)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                Log.e(TAG, "Supabase profile update failed", exception)
                Resource.Error(exception.message ?: "No se pudo actualizar el perfil.")
            }
        }

        val updatedUser = user.copy(name = name.trim(), bio = bio.trim())
        val password = users[user.email]?.second ?: "password123"
        users[user.email] = Pair(updatedUser, password)
        saveSession(updatedUser)
        return Resource.Success(updatedUser)
    }

    suspend fun logout() {
        if (supabase != null) {
            try {
                supabase.auth.signOut()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                Log.e(TAG, "Supabase sign-out failed", exception)
                supabase.auth.clearSession()
            }
        }
        currentUser = null
        sessionManager?.clearSession()
    }

    private fun saveSession(user: User) {
        currentUser = user
        sessionManager?.saveUser(user)
        appContext?.let(CleanWalkSyncScheduler::schedule)
    }

    private fun UserInfo.toAppUser(): User {
        val metadata = userMetadata
        return User(
            id = id,
            name = metadata?.get("name")?.jsonPrimitive?.contentOrNull
                ?: email?.substringBefore('@')
                ?: "Eco-voluntario",
            email = email.orEmpty(),
            bio = metadata?.get("bio")?.jsonPrimitive?.contentOrNull.orEmpty()
        )
    }

    companion object {
        private const val TAG = "AuthRepository"

        @Volatile
        private var INSTANCE: AuthRepository? = null

        fun initialize(context: Context) {
            if (INSTANCE == null) {
                synchronized(this) {
                    if (INSTANCE == null) {
                        val appContext = context.applicationContext
                        INSTANCE = AuthRepository(
                            SessionManager(appContext),
                            SupabaseClientProvider.create(),
                            appContext
                        )
                    }
                }
            }
        }

        fun getInstance(): AuthRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: AuthRepository().also { INSTANCE = it }
            }
        }
    }
}
