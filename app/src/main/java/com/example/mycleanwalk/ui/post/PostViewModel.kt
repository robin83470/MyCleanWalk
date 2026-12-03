package com.example.mycleanwalk.ui.post

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.mycleanwalk.data.model.CleanWalkPost
import com.example.mycleanwalk.data.model.Resource
import com.example.mycleanwalk.data.repository.AuthRepository
import com.example.mycleanwalk.data.repository.PostRepository

class PostViewModel(
    private val postRepository: PostRepository = PostRepository.getInstance(),
    private val authRepository: AuthRepository = AuthRepository.getInstance()
) : ViewModel() {

    private val _createState = MutableLiveData<Resource<CleanWalkPost>?>()
    val createState: LiveData<Resource<CleanWalkPost>?> = _createState

    fun createCleanWalk(title: String, description: String, locationName: String, date: String) {
        val user = authRepository.getCurrentUser()
        if (user == null) {
            _createState.value = Resource.Error("Debes iniciar sesión para crear una Clean Walk.")
            return
        }
        _createState.value = Resource.Loading
        val result = postRepository.createPost(title, description, locationName, date, user)
        _createState.value = result
    }

    fun createCleanWalkFull(
        title: String,
        description: String,
        locationName: String,
        date: String,
        latitude: Double,
        longitude: Double,
        materialsProvided: List<String>,
        materialsRequired: List<String>,
        maxAttendees: Int
    ) {
        val user = authRepository.getCurrentUser()
        if (user == null) {
            _createState.value = Resource.Error("Debes iniciar sesión para crear una Clean Walk.")
            return
        }
        _createState.value = Resource.Loading
        val result = postRepository.createPostFull(
            title = title,
            description = description,
            locationName = locationName,
            date = date,
            latitude = latitude,
            longitude = longitude,
            materialsProvided = materialsProvided,
            materialsRequired = materialsRequired,
            maxAttendees = maxAttendees,
            currentUser = user
        )
        _createState.value = result
    }

    fun updateCleanWalk(
        postId: String,
        title: String,
        description: String,
        locationName: String,
        date: String,
        latitude: Double,
        longitude: Double,
        materialsProvided: List<String>,
        materialsRequired: List<String>,
        maxAttendees: Int
    ) {
        val user = authRepository.getCurrentUser()
        if (user == null) {
            _createState.value = Resource.Error("Vous devez être connecté pour modifier une Clean Walk.")
            return
        }
        _createState.value = Resource.Loading
        _createState.value = postRepository.updatePost(
            postId = postId,
            title = title,
            description = description,
            locationName = locationName,
            date = date,
            currentUser = user,
            latitude = latitude,
            longitude = longitude,
            materialsProvided = materialsProvided,
            materialsRequired = materialsRequired,
            maxAttendees = maxAttendees
        )
    }

    fun getPostForEditing(postId: String): CleanWalkPost? {
        val user = authRepository.getCurrentUser() ?: return null
        return postRepository.getPostById(postId)?.takeIf { it.organizerId == user.id }
    }

    fun getPostDetails(postId: String): CleanWalkPost? {
        return postRepository.getPostById(postId)
    }

    fun toggleParticipation(postId: String): CleanWalkPost? {
        val user = authRepository.getCurrentUser() ?: return null
        val result = postRepository.toggleParticipation(postId, user.id)
        return if (result is Resource.Success) result.data else null
    }

    fun getCurrentUserId(): String? = authRepository.getCurrentUser()?.id

    fun clearState() {
        _createState.value = null
    }
}
