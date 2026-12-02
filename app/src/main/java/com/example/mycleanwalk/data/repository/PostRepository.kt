package com.example.mycleanwalk.data.repository

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.example.mycleanwalk.data.model.CleanWalkPost
import com.example.mycleanwalk.data.model.Resource
import com.example.mycleanwalk.data.model.User
import java.util.UUID

class PostRepository private constructor() {

    private val postsList = mutableListOf<CleanWalkPost>()
    private val _postsLiveData = MutableLiveData<List<CleanWalkPost>>()
    val postsLiveData: LiveData<List<CleanWalkPost>> = _postsLiveData

    init {
        // Sample Clean Walks in Mexico City (CDMX)
        val samplePost1 = CleanWalkPost(
            id = UUID.randomUUID().toString(),
            title = "Limpieza en Bosque de Chapultepec",
            description = "¡Únete a nuestra brigada eco-ciudadana! Nos reuniremos cerca del Lago Mayor para recolectar plásticos y residuos. Trae tus guantes y gorra.",
            locationName = "Chapultepec 1ª Secc, Miguel Hidalgo, CDMX",
            date = "Sábado 15 de Marzo - 09:30 AM",
            organizerId = "admin_1",
            organizerName = "EcoVoluntarios CDMX",
            participantIds = listOf("admin_1", "user_valeria", "user_carlos")
        )

        val samplePost2 = CleanWalkPost(
            id = UUID.randomUUID().toString(),
            title = "Clean Walk Parque México y Condesa",
            description = "Jornada de recolección de colillas de cigarro y botellas en el Parque México. ¡Ayúdanos a mantener limpia la colonia!",
            locationName = "Parque México, La Condesa, Cuauhtémoc",
            date = "Domingo 23 de Marzo - 10:00 AM",
            organizerId = "admin_2",
            organizerName = "Robin (Exchange CDMX)",
            participantIds = listOf("admin_2", "user_mateo")
        )

        val samplePost3 = CleanWalkPost(
            id = UUID.randomUUID().toString(),
            title = "Limpieza en los Canales de Xochimilco",
            description = "Jornada especial ecológica para retirar residuos plásticos en los canales tradicionales. ¡Protejamos la fauna de las chinampas!",
            locationName = "Embarcadero Cuemanco, Xochimilco, CDMX",
            date = "Sábado 29 de Marzo - 08:30 AM",
            organizerId = "admin_3",
            organizerName = "Colectivo Xochimilco Verde",
            participantIds = listOf("admin_3", "user_sofia", "user_lucas", "user_diego")
        )

        postsList.addAll(listOf(samplePost1, samplePost2, samplePost3))
        _postsLiveData.value = postsList.toList()
    }

    fun getPostById(postId: String): CleanWalkPost? {
        return postsList.find { it.id == postId }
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
        if (title.isBlank() || description.isBlank() || locationName.isBlank() || date.isBlank()) {
            return Resource.Error("Todos los campos son obligatorios.")
        }

        val newPost = CleanWalkPost(
            id = UUID.randomUUID().toString(),
            title = title.trim(),
            description = description.trim(),
            locationName = locationName.trim(),
            date = date.trim(),
            organizerId = currentUser.id,
            organizerName = currentUser.name,
            participantIds = listOf(currentUser.id)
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
        currentUser: User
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
            date = date.trim()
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
