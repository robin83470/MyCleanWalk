package com.example.mycleanwalk.data.repository

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.lifecycle.map
import com.example.mycleanwalk.data.local.AppDatabase
import com.example.mycleanwalk.data.local.CleanWalkDao
import com.example.mycleanwalk.data.local.CleanWalkEntity
import com.example.mycleanwalk.data.local.toEntity
import com.example.mycleanwalk.data.local.toPost
import com.example.mycleanwalk.data.model.CleanWalkPost
import com.example.mycleanwalk.data.model.Resource
import com.example.mycleanwalk.data.model.User
import com.example.mycleanwalk.data.remote.CleanWalkSyncScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.UUID

class PostRepository internal constructor(
    private val dao: CleanWalkDao,
    private val appContext: Context? = null
) {

    val postsLiveData: LiveData<List<CleanWalkPost>> =
        dao.getAllPosts().map { posts -> posts.map(CleanWalkEntity::toPost) }

    suspend fun getPostById(postId: String): CleanWalkPost? =
        dao.getPostById(postId)?.takeUnless { it.isDeleted }?.toPost()

    fun observePostById(postId: String): LiveData<CleanWalkPost?> =
        dao.observePostById(postId).map { it?.toPost() }

    fun getPostsForUser(userId: String): List<CleanWalkPost> =
        postsLiveData.value.orEmpty().filter {
            it.organizerId == userId || userId in it.participantIds
        }

    suspend fun createPost(
        title: String,
        description: String,
        locationName: String,
        date: String,
        currentUser: User,
        latitude: Double? = null,
        longitude: Double? = null,
        imageUri: String? = null
    ): Resource<CleanWalkPost> {
        if (title.isBlank() || description.isBlank() || locationName.isBlank() || date.isBlank()) {
            return Resource.Error("Todos los campos son obligatorios.")
        }

        val newPost = CleanWalkPost(
            id = UUID.randomUUID().toString(),
            title = title.trim(),
            description = description.trim(),
            locationName = locationName.trim(),
            latitude = latitude,
            longitude = longitude,
            date = date.trim(),
            organizerId = currentUser.id,
            organizerName = currentUser.name,
            participantIds = listOf(currentUser.id),
            imageUri = imageUri
        )
        dao.insertPost(newPost.toEntity())
        scheduleSync()
        return Resource.Success(newPost)
    }

    suspend fun updatePost(
        postId: String,
        title: String,
        description: String,
        locationName: String,
        date: String,
        currentUser: User,
        latitude: Double? = null,
        longitude: Double? = null,
        imageUri: String? = null
    ): Resource<CleanWalkPost> {
        if (title.isBlank() || description.isBlank() || locationName.isBlank() || date.isBlank()) {
            return Resource.Error("Todos los campos son obligatorios.")
        }

        val entity = dao.getPostById(postId)
            ?.takeUnless { it.isDeleted }
            ?: return Resource.Error("Publicación no encontrada.")
        val post = entity.toPost()
        if (post.organizerId != currentUser.id) {
            return Resource.Error("Solo puedes modificar tus propias Clean Walks.")
        }

        val updatedPost = post.copy(
            title = title.trim(),
            description = description.trim(),
            locationName = locationName.trim(),
            latitude = latitude ?: post.latitude,
            longitude = longitude ?: post.longitude,
            date = date.trim(),
            imageUri = imageUri ?: post.imageUri
        )
        dao.updatePost(updatedPost.toEntity())
        scheduleSync()
        return Resource.Success(updatedPost)
    }

    suspend fun deletePost(postId: String, currentUser: User): Resource<Unit> {
        val post = dao.getPostById(postId)
            ?.takeUnless { it.isDeleted }
            ?: return Resource.Error("Publicación no encontrada.")
        if (post.organizerId != currentUser.id) {
            return Resource.Error("Solo puedes eliminar tus propias Clean Walks.")
        }

        if (post.isSynced) {
            dao.markPostDeleted(postId)
            scheduleSync()
        } else {
            dao.deletePost(postId)
        }
        return Resource.Success(Unit)
    }

    suspend fun toggleParticipation(postId: String, userId: String): Resource<CleanWalkPost> {
        val entity = dao.getPostById(postId)
            ?.takeUnless { it.isDeleted }
            ?: return Resource.Error("Publicación no encontrada.")
        val post = entity.toPost()
        val participantIds = post.participantIds.toMutableList()
        if (userId in participantIds) {
            participantIds.remove(userId)
        } else {
            participantIds.add(userId)
        }

        val updatedPost = post.copy(participantIds = participantIds)
        dao.updatePost(updatedPost.toEntity())
        scheduleSync()
        return Resource.Success(updatedPost)
    }

    suspend fun cancelParticipation(postId: String, userId: String): Resource<CleanWalkPost> {
        val entity = dao.getPostById(postId)
            ?.takeUnless { it.isDeleted }
            ?: return Resource.Error("Publicación no encontrada.")
        val post = entity.toPost()
        if (userId !in post.participantIds) {
            return Resource.Error("No estás inscrito en esta Clean Walk.")
        }

        val updatedPost = post.copy(
            participantIds = post.participantIds.filterNot { it == userId }
        )
        dao.updatePost(updatedPost.toEntity())
        scheduleSync()
        return Resource.Success(updatedPost)
    }

    private fun scheduleSync() {
        appContext?.let(CleanWalkSyncScheduler::schedule)
    }

    companion object {
        @Volatile
        private var INSTANCE: PostRepository? = null

        fun initialize(context: Context) {
            if (INSTANCE == null) {
                synchronized(this) {
                    if (INSTANCE == null) {
                        val repository = PostRepository(
                            AppDatabase.getInstance(context).cleanWalkDao(),
                            context.applicationContext
                        )
                        INSTANCE = repository
                        repository.initializeLocalPosts()
                    }
                }
            }
        }

        fun getInstance(): PostRepository =
            checkNotNull(INSTANCE) { "PostRepository must be initialized by the application." }

        private fun PostRepository.initializeLocalPosts() {
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                if (com.example.mycleanwalk.data.remote.SupabaseClientProvider.isConfigured) {
                    dao.deleteSamplePosts()
                } else if (dao.getPostCount() == 0) {
                    dao.insertPosts(samplePosts())
                }
            }
        }

        private fun samplePosts() = listOf(
            CleanWalkPost(
                id = "sample-chapultepec",
                title = "Limpieza en Bosque de Chapultepec",
                description = "¡Únete a nuestra brigada eco-ciudadana! Nos reuniremos cerca del Lago Mayor para recolectar plásticos y residuos. Trae tus guantes y gorra.",
                locationName = "Chapultepec 1ª Secc, Miguel Hidalgo, CDMX",
                latitude = 19.4204,
                longitude = -99.1822,
                date = "Sábado 15 de Marzo - 09:30 AM",
                organizerId = "admin_1",
                organizerName = "EcoVoluntarios CDMX",
                participantIds = listOf("admin_1", "user_valeria", "user_carlos")
            ).toEntity().copy(isSynced = true),
            CleanWalkPost(
                id = "sample-parque-mexico",
                title = "Clean Walk Parque México y Condesa",
                description = "Jornada de recolección de colillas de cigarro y botellas en el Parque México. ¡Ayúdanos a mantener limpia la colonia!",
                locationName = "Parque México, La Condesa, Cuauhtémoc",
                latitude = 19.4124,
                longitude = -99.1691,
                date = "Domingo 23 de Marzo - 10:00 AM",
                organizerId = "admin_2",
                organizerName = "Robin Eco",
                participantIds = listOf("admin_2", "user_mateo")
            ).toEntity().copy(isSynced = true),
            CleanWalkPost(
                id = "sample-xochimilco",
                title = "Limpieza en los Canales de Xochimilco",
                description = "Jornada especial ecológica para retirar residuos plásticos en los canales tradicionales. ¡Protejamos la fauna de las chinampas!",
                locationName = "Embarcadero Cuemanco, Xochimilco, CDMX",
                latitude = 19.2818,
                longitude = -99.1023,
                date = "Sábado 29 de Marzo - 08:30 AM",
                organizerId = "admin_3",
                organizerName = "Colectivo Xochimilco Verde",
                participantIds = listOf("admin_3", "user_sofia", "user_lucas", "user_diego")
            ).toEntity().copy(isSynced = true)
        )
    }
}
