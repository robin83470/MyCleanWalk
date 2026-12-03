package com.example.mycleanwalk.data.repository

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.example.mycleanwalk.data.model.CleanWalkPost
import com.example.mycleanwalk.data.model.Resource
import com.example.mycleanwalk.data.model.User
import com.example.mycleanwalk.data.utils.GeohashUtils
import java.util.UUID

class PostRepository private constructor() {

    private val postsList = mutableListOf<CleanWalkPost>()
    private val _postsLiveData = MutableLiveData<List<CleanWalkPost>>()
    val postsLiveData: LiveData<List<CleanWalkPost>> = _postsLiveData

    init {
        // Sample Clean Walks in Mexico City (CDMX) with accurate geohashes and coordinates
        val samplePost1 = CleanWalkPost(
            id = "post_chapultepec",
            title = "Limpieza en Bosque de Chapultepec",
            description = "¡Únete a nuestra brigada eco-ciudadana! Nos reuniremos cerca del Lago Mayor para recolectar plásticos y residuos. Trae tu buena energía para dejar nuestro parque impecable.",
            locationName = "Chapultepec 1ª Secc, Miguel Hidalgo, CDMX",
            date = "Sábado 15 de Marzo - 09:30 AM",
            organizerId = "admin_1",
            organizerName = "EcoVoluntarios CDMX",
            participantIds = listOf("admin_1", "user_valeria", "user_carlos", "user_robin"),
            latitude = 19.4204,
            longitude = -99.1820,
            geohash = GeohashUtils.encode(19.4204, -99.1820),
            startAt = "09:30 AM",
            endAt = "12:00 PM",
            materialsProvided = listOf("Bolsas compostables", "Guantes de protección", "Gel antibacterial"),
            materialsRequired = listOf("Gorra / Sombrero", "Botella de agua reutilizable", "Protector solar"),
            maxAttendees = 20,
            status = "UPCOMING"
        )

        val samplePost2 = CleanWalkPost(
            id = "post_condesa",
            title = "Clean Walk Parque México y Condesa",
            description = "Jornada de recolección de colillas de cigarro y botellas en el Parque México. ¡Ayúdanos a mantener limpia la colonia!",
            locationName = "Parque México, La Condesa, Cuauhtémoc",
            date = "Domingo 23 de Marzo - 10:00 AM",
            organizerId = "admin_2",
            organizerName = "Robin (Exchange CDMX)",
            participantIds = listOf("admin_2", "user_mateo"),
            latitude = 19.4124,
            longitude = -99.1697,
            geohash = GeohashUtils.encode(19.4124, -99.1697),
            startAt = "10:00 AM",
            endAt = "12:30 PM",
            materialsProvided = listOf("Contenedores para colillas", "Pinzas de recolección"),
            materialsRequired = listOf("Guantes propios", "Termo de agua"),
            maxAttendees = 15,
            status = "UPCOMING"
        )

        val samplePost3 = CleanWalkPost(
            id = "post_xochimilco",
            title = "Limpieza en los Canales de Xochimilco",
            description = "Jornada especial ecológica para retirar residuos plásticos en los canales tradicionales. ¡Protejamos la fauna de las chinampas!",
            locationName = "Embarcadero Cuemanco, Xochimilco, CDMX",
            date = "Sábado 29 de Marzo - 08:30 AM",
            organizerId = "admin_3",
            organizerName = "Colectivo Xochimilco Verde",
            participantIds = listOf("admin_3", "user_sofia", "user_lucas", "user_diego"),
            latitude = 19.2731,
            longitude = -99.0984,
            geohash = GeohashUtils.encode(19.2731, -99.0984),
            startAt = "08:30 AM",
            endAt = "01:00 PM",
            materialsProvided = listOf("Bolsas de rafia reforzadas", "Chalecos salvavidas", "Guantes industriales"),
            materialsRequired = listOf("Ropa cómoda", "Calzado antiderrapante", "Impermeable"),
            maxAttendees = 30,
            status = "UPCOMING"
        )

        postsList.addAll(listOf(samplePost1, samplePost2, samplePost3))
        _postsLiveData.value = postsList.toList()
    }

    fun getPostById(postId: String): CleanWalkPost? {
        return postsList.find { it.id == postId }
    }

    fun getPostsNearby(userLat: Double, userLng: Double, radiusKm: Double): List<CleanWalkPost> {
        return postsList.filter { post ->
            val dist = GeohashUtils.calculateDistanceKm(userLat, userLng, post.latitude, post.longitude)
            dist <= radiusKm
        }
    }

    fun getPostsForUser(userId: String): List<CleanWalkPost> {
        return postsList.filter {
            it.organizerId == userId || userId in it.participantIds
        }
    }

    fun createPost(
        title: String,
        description: String,
        locationName: String,
        date: String,
        currentUser: User
    ): Resource<CleanWalkPost> {
        return createPostFull(
            title = title,
            description = description,
            locationName = locationName,
            date = date,
            latitude = 19.4326,
            longitude = -99.1332,
            materialsProvided = listOf("Bolsas de basura", "Guantes"),
            materialsRequired = listOf("Botella de agua", "Protector solar"),
            maxAttendees = 20,
            currentUser = currentUser
        )
    }

    fun createPostFull(
        title: String,
        description: String,
        locationName: String,
        date: String,
        latitude: Double,
        longitude: Double,
        materialsProvided: List<String>,
        materialsRequired: List<String>,
        maxAttendees: Int,
        currentUser: User
    ): Resource<CleanWalkPost> {
        if (title.isBlank() || description.isBlank() || locationName.isBlank() || date.isBlank()) {
            return Resource.Error("Por favor completa los campos obligatorios (título, descripción, ubicación y fecha).")
        }

        val computedGeohash = GeohashUtils.encode(latitude, longitude)

        val newPost = CleanWalkPost(
            id = UUID.randomUUID().toString(),
            title = title.trim(),
            description = description.trim(),
            locationName = locationName.trim(),
            date = date.trim(),
            organizerId = currentUser.id,
            organizerName = currentUser.name,
            participantIds = listOf(currentUser.id),
            latitude = latitude,
            longitude = longitude,
            geohash = computedGeohash,
            startAt = date.trim(),
            materialsProvided = if (materialsProvided.isEmpty()) listOf("Bolsas de basura", "Guantes") else materialsProvided,
            materialsRequired = if (materialsRequired.isEmpty()) listOf("Agua reutilizable", "Gorra") else materialsRequired,
            maxAttendees = if (maxAttendees > 0) maxAttendees else 20,
            status = "UPCOMING"
        )

        postsList.add(0, newPost)
        _postsLiveData.value = postsList.toList()
        return Resource.Success(newPost)
    }

    fun updatePost(
        postId: String,
        title: String,
        description: String,
        locationName: String,
        date: String,
        currentUser: User,
        latitude: Double? = null,
        longitude: Double? = null,
        materialsProvided: List<String>? = null,
        materialsRequired: List<String>? = null,
        maxAttendees: Int? = null
    ): Resource<CleanWalkPost> {
        if (title.isBlank() || description.isBlank() || locationName.isBlank() || date.isBlank()) {
            return Resource.Error("Todos los campos son obligatorios.")
        }

        val index = postsList.indexOfFirst { it.id == postId }
        if (index == -1) {
            return Resource.Error("Publicación no encontrada.")
        }

        val post = postsList[index]
        if (post.organizerId != currentUser.id) {
            return Resource.Error("Solo puedes modificar tus propias Clean Walks.")
        }

        val updatedPost = post.copy(
            title = title.trim(),
            description = description.trim(),
            locationName = locationName.trim(),
            date = date.trim(),
            startAt = date.trim(),
            latitude = latitude ?: post.latitude,
            longitude = longitude ?: post.longitude,
            geohash = GeohashUtils.encode(
                latitude ?: post.latitude,
                longitude ?: post.longitude
            ),
            materialsProvided = materialsProvided ?: post.materialsProvided,
            materialsRequired = materialsRequired ?: post.materialsRequired,
            maxAttendees = maxAttendees?.takeIf { it > 0 } ?: post.maxAttendees
        )
        postsList[index] = updatedPost
        _postsLiveData.value = postsList.toList()
        return Resource.Success(updatedPost)
    }

    fun deletePost(postId: String, currentUser: User): Resource<Unit> {
        val post = postsList.find { it.id == postId }
            ?: return Resource.Error("Publicación no encontrada.")

        if (post.organizerId != currentUser.id) {
            return Resource.Error("Solo puedes eliminar tus propias Clean Walks.")
        }

        postsList.remove(post)
        _postsLiveData.value = postsList.toList()
        return Resource.Success(Unit)
    }

    fun toggleParticipation(postId: String, userId: String): Resource<CleanWalkPost> {
        val index = postsList.indexOfFirst { it.id == postId }
        if (index == -1) {
            return Resource.Error("Publicación no encontrada.")
        }

        val post = postsList[index]
        val currentParticipants = post.participantIds.toMutableList()

        if (currentParticipants.contains(userId)) {
            currentParticipants.remove(userId)
        } else {
            if (currentParticipants.size >= post.maxAttendees) {
                return Resource.Error("Este evento ya alcanzó su cupo máximo.")
            }
            currentParticipants.add(userId)
        }

        val updatedPost = post.copy(participantIds = currentParticipants)
        postsList[index] = updatedPost
        _postsLiveData.value = postsList.toList()

        return Resource.Success(updatedPost)
    }

    fun cancelParticipation(postId: String, userId: String): Resource<CleanWalkPost> {
        val index = postsList.indexOfFirst { it.id == postId }
        if (index == -1) {
            return Resource.Error("Publicación no encontrada.")
        }

        val post = postsList[index]
        if (userId !in post.participantIds) {
            return Resource.Error("No estás inscrito en esta Clean Walk.")
        }

        val updatedPost = post.copy(
            participantIds = post.participantIds.filterNot { it == userId }
        )
        postsList[index] = updatedPost
        _postsLiveData.value = postsList.toList()
        return Resource.Success(updatedPost)
    }

    companion object {
        @Volatile
        private var INSTANCE: PostRepository? = null

        fun getInstance(): PostRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: PostRepository().also { INSTANCE = it }
            }
        }
    }
}
